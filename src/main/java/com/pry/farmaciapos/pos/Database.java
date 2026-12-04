package com.pry.farmaciapos.pos;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.util.*;

public final class Database {

    private Database() {
    }

    private static String databaseUrl() {
        String configured = System.getProperty("farmacia.db");
        File file = configured == null || configured.trim().isEmpty()
                ? new File(new File(System.getProperty("user.dir"), "farmacia-pos"), "farmacia.sqlite")
                : new File(configured);
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        return "jdbc:sqlite:" + file.getAbsolutePath().replace('\\', '/');
    }

    private static Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(databaseUrl());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        }
        return connection;
    }

    public static void initialize() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = open()) {
            runScript(connection, "/sql/01_crear_tablas.sql");
            runScript(connection, "/sql/02_datos_iniciales.sql");
        }
    }

    private static void runScript(Connection connection, String resource) throws Exception {
        InputStream stream = Database.class.getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalStateException("No se encontro el recurso SQL: " + resource);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8")); Statement statement = connection.createStatement()) {
            StringBuilder sql = new StringBuilder();
            String line;
            boolean trigger = false;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                    continue;
                }
                if (sql.length() == 0 && trimmed.toUpperCase(Locale.ROOT).startsWith("CREATE TRIGGER")) {
                    trigger = true;
                }
                sql.append(line).append('\n');
                if ((trigger && "END;".equalsIgnoreCase(trimmed)) || (!trigger && trimmed.endsWith(";"))) {
                    statement.execute(sql.toString());
                    sql.setLength(0);
                    trigger = false;
                }
            }
            if (sql.length() > 0) {
                throw new IllegalStateException("Sentencia SQL incompleta en " + resource);
            }
        }
    }

    private static List<Map<String, Object>> query(String sql) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<Map<String, Object>>();
        try (Connection c = open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            ResultSetMetaData md = r.getMetaData();
            while (r.next()) {
                Map<String, Object> row = new LinkedHashMap<String, Object>();
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    row.put(md.getColumnLabel(i).toLowerCase(Locale.ROOT), r.getObject(i));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    public static List<Map<String, Object>> medicines() throws SQLException {
        return query("SELECT id_producto AS id, codigo_barras AS codigo, nombre_comercial AS nombre, precio_venta_centavos / 100.0 AS precio, existencias_disponibles AS stock, stock_minimo AS minimo FROM vista_inventario WHERE activo = 1 ORDER BY nombre_comercial");
    }

    public static List<Map<String, Object>> sales() throws SQLException {
        List<Map<String, Object>> rows = query("SELECT v.id_venta AS id, v.fecha_hora AS fecha, v.total_centavos / 100.0 AS total, COUNT(d.id_detalle) AS partidas FROM ventas v LEFT JOIN detalle_ventas d ON d.id_venta = v.id_venta GROUP BY v.id_venta ORDER BY v.fecha_hora DESC LIMIT 100");
        for (Map<String, Object> row : rows) {
            Object value = row.get("fecha");
            if (value instanceof String) {
                row.put("fecha", Timestamp.valueOf((String) value));
            }
        }
        return rows;
    }

    public static Map<String, Object> dashboard() throws SQLException {
        Map<String, Object> result = new HashMap<String, Object>();
        String sql = "SELECT (SELECT COUNT(*) FROM productos WHERE activo = 1) AS productos, "
                + "(SELECT COALESCE(SUM(existencias_disponibles), 0) FROM vista_inventario WHERE activo = 1) AS unidades, "
                + "(SELECT COUNT(*) FROM vista_inventario WHERE activo = 1 AND existencias_disponibles <= stock_minimo) AS bajo, "
                + "(SELECT COALESCE(SUM(total_centavos), 0) / 100.0 FROM ventas WHERE date(fecha_hora) = date('now','localtime')) AS hoy, "
                + "(SELECT COUNT(*) FROM ventas WHERE date(fecha_hora) = date('now','localtime')) AS tickets";
        try (Connection c = open(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            r.next();
            result.put("productos", r.getInt("productos"));
            result.put("unidades", r.getInt("unidades"));
            result.put("bajo", r.getInt("bajo"));
            result.put("hoy", r.getDouble("hoy"));
            result.put("tickets", r.getInt("tickets"));
        }
        return result;
    }

    public static void addMedicine(String code, String name, BigDecimal price, int stock, int minimum) throws Exception {
        if (price.signum() <= 0 || stock < 0 || minimum < 0) {
            throw new IllegalArgumentException("Precio o existencias invalidos.");
        }
        int cents = price.multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).intValueExact();
        try (Connection c = open()) {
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
                long productId = lastId(c);
                if (stock > 0) {
                    String batch = "INICIAL-" + productId;
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO lotes(id_producto,numero_lote,existencias) VALUES(?,?,?)")) {
                        p.setLong(1, productId);
                        p.setString(2, batch);
                        p.setInt(3, stock);
                        p.executeUpdate();
                    }
                    long lotId = lastId(c);
                    insertMovement(c, lotId, "entrada", stock, 1, null, "Existencia inicial capturada desde el POS");
                }
                c.commit();
            } catch (Exception ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public static void updateStock(long productId, int targetStock) throws Exception {
        if (targetStock < 0) {
            throw new IllegalArgumentException("La existencia no puede ser negativa.");
        }
        try (Connection c = open()) {
            c.setAutoCommit(false);
            try {
                int current;
                try (PreparedStatement p = c.prepareStatement("SELECT COALESCE(SUM(existencias),0) FROM lotes WHERE id_producto=?")) {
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
                    insertMovement(c, lastId(c), "ajuste", difference, 1, null, "Ajuste de existencia desde POS; caducidad pendiente");
                } else if (difference < 0) {
                    int remaining = -difference;
                    List<long[]> lots = new ArrayList<long[]>();
                    try (PreparedStatement p = c.prepareStatement("SELECT id_lote,existencias FROM lotes WHERE id_producto=? AND existencias>0 ORDER BY CASE WHEN fecha_caducidad IS NULL THEN 1 ELSE 0 END,fecha_caducidad,id_lote")) {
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
                        insertMovement(c, lot[0], "ajuste", adjustment, 1, null, "Ajuste manual de existencia desde POS");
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

    public static void deleteMedicine(long id) throws SQLException {
        try (Connection c = open(); PreparedStatement p = c.prepareStatement("UPDATE productos SET activo=0 WHERE id_producto=? AND activo=1")) {
            p.setLong(1, id);
            if (p.executeUpdate() == 0) {
                throw new SQLException("Producto no encontrado o ya inactivo.");
            }
        }
    }

    public static void recordSale(String[] ids, String[] quantities) throws Exception {
        if (ids == null || quantities == null || ids.length == 0 || ids.length != quantities.length) {
            throw new IllegalArgumentException("Agrega al menos un producto a la venta.");
        }
        Map<Long, Integer> requested = new LinkedHashMap<Long, Integer>();
        for (int i = 0; i < ids.length; i++) {
            long id = Long.parseLong(ids[i]);
            int quantity = Integer.parseInt(quantities[i]);
            if (quantity < 1) {
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }
            requested.put(id, requested.containsKey(id) ? requested.get(id) + quantity : quantity);
        }
        try (Connection c = open()) {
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
                long saleId = lastId(c);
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

    private static long lastId(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT last_insert_rowid()")) {
            r.next();
            return r.getLong(1);
        }
    }

    private static void insertMovement(Connection c, long lotId, String type, int quantity, long userId, Long saleId, String note) throws SQLException {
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
