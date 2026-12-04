package com.pry.farmaciapos.dao;
import java.sql.*;
import java.util.*;
import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.model.*;
import static com.pry.farmaciapos.dao.JdbcUtil.*;
public final class VentaDao {
    public void registrar(List<LineaVenta> lineas) throws Exception {
        Map<Long, Integer> requested = new LinkedHashMap<>();
        for (LineaVenta linea : lineas) {
            requested.put(linea.getProductoId(), Math.addExact(requested.getOrDefault(linea.getProductoId(), 0), linea.getCantidad()));
        }
        try (Connection c = Conexion.open()) {
            c.setAutoCommit(false);
            try {
                long userId;
                try (PreparedStatement p = c.prepareStatement("SELECT id_usuario FROM usuarios WHERE nombre_usuario='luis.cajero.demo' AND activo=1"); ResultSet r = p.executeQuery()) {
                    if (!r.next()) {
                        throw new SQLException("No existe el usuario de caja inicial.");
                    }
                    userId = r.getLong(1);
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO ventas(id_usuario,total_centavos,metodo_pago) VALUES(? ,0,'efectivo')")) {
                    p.setLong(1, userId);
                    p.executeUpdate();
                }
                long saleId = ultimoId(c);
                for (Map.Entry<Long, Integer> item : requested.entrySet()) {
                    long productId = item.getKey();
                    int remaining = item.getValue();
                    int price;
                    try (PreparedStatement p = c.prepareStatement("SELECT precio_venta_centavos FROM productos WHERE id_producto=? AND activo=1")) {
                        p.setLong(1, productId);
                        try (ResultSet r = p.executeQuery()) {
                            if (!r.next()) {
                                throw new IllegalArgumentException("Producto inexistente o inactivo.");
                            }
                            price = r.getInt(1);
                        }
                    }
                    String lotsSql = "SELECT id_lote,existencias FROM lotes WHERE id_producto=? AND existencias>0 AND (fecha_caducidad IS NULL OR fecha_caducidad>=date('now','localtime')) ORDER BY CASE WHEN fecha_caducidad IS NULL THEN 1 ELSE 0 END,fecha_caducidad,id_lote";
                    List<long[]> lots = new ArrayList<long[]>();
                    try (PreparedStatement p = c.prepareStatement(lotsSql)) {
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
                        int sold = (int) Math.min(remaining, lot[1]);
                        try (PreparedStatement p = c.prepareStatement("INSERT INTO detalle_ventas(id_venta,id_producto,id_lote,cantidad,precio_unitario_centavos,subtotal_centavos) VALUES(?,?,?,?,?,?)")) {
                            p.setLong(1, saleId);
                            p.setLong(2, productId);
                            p.setLong(3, lot[0]);
                            p.setInt(4, sold);
                            p.setInt(5, price);
                            p.setInt(6, Math.multiplyExact(sold, price));
                            p.executeUpdate();
                        }
                        remaining -= sold;
                    }
                    if (remaining > 0) {
                        throw new IllegalArgumentException("Existencia disponible insuficiente para el producto " + productId + ".");
                    }
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public List<Venta> listar() throws SQLException {
        List<Venta> ventas = new ArrayList<>();
        String sql="SELECT v.id_venta,v.fecha_hora,v.total_centavos,COUNT(d.id_detalle) FROM ventas v LEFT JOIN detalle_ventas d ON d.id_venta=v.id_venta GROUP BY v.id_venta ORDER BY v.fecha_hora DESC,v.id_venta DESC LIMIT 100";
        try(Connection c=Conexion.open(); PreparedStatement p=c.prepareStatement(sql); ResultSet r=p.executeQuery()) {
            while(r.next()) ventas.add(new Venta(r.getLong(1),Timestamp.valueOf(r.getString(2)),r.getLong(3),r.getInt(4)));
        }
        return ventas;
    }
}
