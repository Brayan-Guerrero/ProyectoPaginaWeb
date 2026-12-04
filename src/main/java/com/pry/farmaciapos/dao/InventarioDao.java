package com.pry.farmaciapos.dao;
import java.sql.*;
import java.util.*;
import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.model.*;
import static com.pry.farmaciapos.dao.JdbcUtil.*;
public final class InventarioDao {
    public void ajustarExistencias(long productId, int targetStock) throws Exception {
        if (targetStock < 0) {
            throw new IllegalArgumentException("La existencia no puede ser negativa.");
        }
        try (Connection c = Conexion.open()) {
            c.setAutoCommit(false);
            try {
                int current;
                try (PreparedStatement p = c.prepareStatement("SELECT COALESCE(SUM(existencias),0) FROM lotes WHERE id_producto=? AND (fecha_caducidad IS NULL OR fecha_caducidad>=date('now','localtime'))")) {
                    p.setLong(1, productId);
                    try (ResultSet r = p.executeQuery()) {
                        r.next();
                        current = r.getInt(1);
                    }
                }
                int difference = targetStock - current;
                if (difference > 0) {
                    String batch = "AJUSTE-" + System.currentTimeMillis();
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO lotes(id_producto,numero_lote,existencias) VALUES(?,?,?)")) {
                        p.setLong(1, productId);
                        p.setString(2, batch);
                        p.setInt(3, difference);
                        p.executeUpdate();
                    }
                    registrarMovimiento(c, ultimoId(c), "ajuste", difference, 1, null, "Ajuste de existencia desde POS; caducidad pendiente");
                } else if (difference < 0) {
                    int remaining = -difference;
                    List<long[]> lots = new ArrayList<long[]>();
                    try (PreparedStatement p = c.prepareStatement("SELECT id_lote,existencias FROM lotes WHERE id_producto=? AND existencias>0 AND (fecha_caducidad IS NULL OR fecha_caducidad>=date('now','localtime')) ORDER BY CASE WHEN fecha_caducidad IS NULL THEN 1 ELSE 0 END,fecha_caducidad,id_lote")) {
                        p.setLong(1, productId);
                        try (ResultSet r = p.executeQuery()) {
                            while (r.next()) {
                                lots.add(new long[]{r.getLong(1), r.getLong(2)});
                            }
                        }
                    }
                    for (long[] lot : lots) {
                        if (remaining == 0) {
                            break;
                        }
                        int adjustment = (int) Math.min(remaining, lot[1]);
                        try (PreparedStatement p = c.prepareStatement("UPDATE lotes SET existencias=existencias-? WHERE id_lote=? AND existencias>=?")) {
                            p.setInt(1, adjustment);
                            p.setLong(2, lot[0]);
                            p.setInt(3, adjustment);
                            if (p.executeUpdate() != 1) {
                                throw new SQLException("No se pudo ajustar el lote.");
                            }
                        }
                        registrarMovimiento(c, lot[0], "ajuste", adjustment, 1, null, "Ajuste manual de existencia desde POS");
                        remaining -= adjustment;
                    }
                    if (remaining > 0) {
                        throw new SQLException("No hay existencia suficiente para aplicar el ajuste.");
                    }
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }
}
