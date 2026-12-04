package com.pry.farmaciapos.config;
import java.io.*;
import java.sql.*;
import java.util.Locale;
public final class Conexion {
 private Conexion() {}
    private static String databaseUrl() throws SQLException {
        String configured = System.getProperty("farmacia.db", System.getProperty("farmacia.db.path"));
        File file = configured == null || configured.trim().isEmpty()
                ? new File(new File(System.getProperty("user.dir"), "farmacia-pos"), "farmacia.sqlite")
                : new File(configured);
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs() && !parent.isDirectory()) {
                throw new SQLException("No se pudo crear la carpeta de datos.");
            }
        }
        return "jdbc:sqlite:" + file.getAbsolutePath().replace('\\', '/');
    }
    public static Connection open() throws SQLException {
        Connection connection = DriverManager.getConnection(databaseUrl());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
            statement.execute("PRAGMA busy_timeout = 5000");
        } catch (SQLException ex) {
            connection.close();
            throw ex;
        }
        return connection;
    }
    public static void initialize() throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection connection = open()) {
            runScript(connection, "/sql/01_crear_tablas.sql");
            // No reinsertar datos de ejemplo en una base que ya está en uso.
            try (Statement s = connection.createStatement();
                 ResultSet r = s.executeQuery("SELECT COUNT(*) FROM usuarios")) {
                if (r.next() && r.getInt(1) == 0) {
                    runScript(connection, "/sql/02_datos_iniciales.sql");
                }
            }
        }
    }
    private static void runScript(Connection connection, String resource) throws Exception {
        InputStream stream = Conexion.class.getResourceAsStream(resource);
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
}
