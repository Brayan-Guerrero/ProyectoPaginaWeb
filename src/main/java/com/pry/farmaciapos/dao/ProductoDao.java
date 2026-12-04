package com.pry.farmaciapos.dao;
import java.sql.*;
import java.util.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.model.*;
import static com.pry.farmaciapos.dao.JdbcUtil.*;
public final class ProductoDao {
    public void registrar(String code, String name, BigDecimal price, int stock, int minimum) throws Exception {
        if (price.signum() <= 0 || stock < 0 || minimum < 0) {
            throw new IllegalArgumentException("Precio o existencias invalidos.");
        }
        int cents = price.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.UNNECESSARY).intValueExact();
        try (Connection c = Conexion.open()) {
            c.setAutoCommit(false);
            try {
                long categoryId;
                try (PreparedStatement p = c.prepareStatement("SELECT id_categoria FROM categorias WHERE nombre = 'Otros productos'"); ResultSet r = p.executeQuery()) {
                    if (!r.next()) {
                        throw new SQLException("Falta la categoria inicial Otros productos.");
                    }
                    categoryId = r.getLong(1);
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO productos(codigo_barras,nombre_comercial,id_categoria,precio_compra_centavos,precio_venta_centavos,stock_minimo,activo) VALUES(?,?,?,0,?,?,1)")) {
                    p.setString(1, code);
                    p.setString(2, name);
                    p.setLong(3, categoryId);
                    p.setInt(4, cents);
                    p.setInt(5, minimum);
                    p.executeUpdate();
                }
                long productId = ultimoId(c);
                if (stock > 0) {
                    String batch = "INICIAL-" + productId;
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO lotes(id_producto,numero_lote,existencias) VALUES(?,?,?)")) {
                        p.setLong(1, productId);
                        p.setString(2, batch);
                        p.setInt(3, stock);
                        p.executeUpdate();
                    }
                    long lotId = ultimoId(c);
                    registrarMovimiento(c, lotId, "entrada", stock, 1, null, "Existencia inicial capturada desde el POS");
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }
    public void desactivar(long id) throws SQLException {
        try (Connection c = Conexion.open(); PreparedStatement p = c.prepareStatement("UPDATE productos SET activo=0 WHERE id_producto=? AND activo=1")) {
            p.setLong(1, id);
            if (p.executeUpdate() == 0) {
                throw new SQLException("Producto no encontrado o ya inactivo.");
            }
        }
    }

    public List<Producto> listar() throws SQLException {
        List<Producto> productos = new ArrayList<>();
        String sql = "SELECT id_producto,codigo_barras,nombre_comercial,precio_venta_centavos,existencias_disponibles,stock_minimo FROM vista_inventario WHERE activo=1 ORDER BY nombre_comercial";
        try (Connection c=Conexion.open(); PreparedStatement p=c.prepareStatement(sql); ResultSet r=p.executeQuery()) {
            while(r.next()) productos.add(new Producto(r.getLong(1),r.getString(2),r.getString(3),r.getLong(4),r.getInt(5),r.getInt(6)));
        }
        return productos;
    }
}
