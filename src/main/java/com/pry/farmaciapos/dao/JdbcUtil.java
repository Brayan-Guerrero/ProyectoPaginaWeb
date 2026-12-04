package com.pry.farmaciapos.dao;
import java.sql.*;
import java.util.*;
import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.model.*;

final class JdbcUtil {
 private JdbcUtil() {}
    static long ultimoId(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
            r.next();
            return r.getLong(1);
        }
    }
    static void registrarMovimiento(Connection c, long lotId, String type, int quantity, long userId, Long saleId, String note) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO movimientos_inventario(id_lote,tipo,cantidad,id_usuario,id_venta,observacion) VALUES(?,?,?,?,?,?)")) {
            p.setLong(1, lotId);
            p.setString(2, type);
            p.setInt(3, quantity);
            p.setLong(4, userId);
            if (saleId == null) {
                p.setNull(5, Types.INTEGER);
            } else {
                p.setLong(5, saleId);
            }
            p.setString(6, note);
            p.executeUpdate();
        }
    }
}
