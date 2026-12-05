package com.pry.farmaciapos;
import java.io.*;
import java.sql.*;
import java.nio.file.Path;
import java.util.Locale;

/** Crea exclusivamente archivos temporales para las pruebas, nunca la base de entrega. */
final class BasePruebas {
    private BasePruebas() {}
    static void crear(Path archivo) throws Exception {
        Class.forName("org.sqlite.JDBC");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + archivo.toAbsolutePath())) {
            runScript(c, "/sql/01_crear_tablas.sql");
            runScript(c, "/sql/02_datos_iniciales.sql");
        }
    }
    private static void runScript(Connection connection, String resource) throws Exception {
        InputStream stream = BasePruebas.class.getResourceAsStream(resource);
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
