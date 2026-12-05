package com.pry.farmaciapos.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.StandardCopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Copia una plantilla preparada una sola vez; nunca ejecuta scripts ni sustituye datos locales. */
public final class Conexion {
    private Conexion() {}

    private static String databaseUrl() throws SQLException {
        String configurada = System.getProperty("farmacia.db", System.getProperty("farmacia.db.path"));
        Path archivo;
        if (configurada == null || configurada.trim().isEmpty()) {
            archivo = Paths.get(System.getProperty("user.home"), "farmacia-pos", "farmacia.sqlite")
                    .toAbsolutePath().normalize();
            prepararCopiaLocal(archivo);
        } else {
            // Una ruta explicita siempre abre una base existente, sin sustituirla por el ejemplo.
            archivo = Paths.get(configurada).toAbsolutePath().normalize();
        }
        if (!Files.isRegularFile(archivo)) {
            throw new SQLException("No existe la base indicada. Copia el archivo entregado y revisa -Dfarmacia.db. No se creara otra base.");
        }
        // mode=rw evita que SQLite cree el archivo incluso si desaparece tras la comprobacion.
        return "jdbc:sqlite:" + archivo.toUri().toASCIIString() + "?mode=rw";
    }

    private static synchronized void prepararCopiaLocal(Path archivo) throws SQLException {
        if (Files.exists(archivo)) return;
        Path temporal = null;
        try (InputStream plantilla = Conexion.class.getResourceAsStream("/database/farmacia-ejemplo.db")) {
            if (plantilla == null) throw new SQLException("Falta la plantilla de SQLite en la aplicacion.");
            Files.createDirectories(archivo.getParent());
            temporal = Files.createTempFile(archivo.getParent(), "farmacia-", ".tmp");
            Files.copy(plantilla, temporal, StandardCopyOption.REPLACE_EXISTING);
            // Publicar solo la copia completa. No usar REPLACE_EXISTING en el archivo de trabajo.
            try {
                Files.move(temporal, archivo);
            } catch (FileAlreadyExistsException ex) {
                // Otra instancia ya preparo la copia: conservarla.
            }
        } catch (IOException ex) {
            throw new SQLException("No se pudo copiar la base de ejemplo a " + archivo, ex);
        } finally {
            if (temporal != null) {
                try { Files.deleteIfExists(temporal); }
                catch (IOException ex) { temporal.toFile().deleteOnExit(); }
            }
        }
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
        String[] objetos = {"categorias", "productos", "proveedores", "usuarios", "lotes",
            "ventas", "detalle_ventas", "movimientos_inventario", "vista_inventario",
            "trg_detalle_validar_lote", "trg_detalle_descontar_lote", "trg_detalle_no_borrar"};
        try (Connection c = open(); PreparedStatement p = c.prepareStatement(
                "SELECT 1 FROM sqlite_master WHERE name=? AND type IN ('table','view','trigger')")) {
            for (String objeto : objetos) {
                p.setString(1, objeto);
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) throw new SQLException("La base entregada esta incompleta: falta " + objeto + ". Solicita el archivo correcto.");
                }
            }
        }
    }
}
