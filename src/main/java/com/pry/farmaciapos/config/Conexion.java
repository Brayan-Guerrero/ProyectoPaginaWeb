package com.pry.farmaciapos.config;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/** Abre la base entregada por el responsable del proyecto, sin crearla ni poblarla. */
public final class Conexion {
    private Conexion() {}

    private static String databaseUrl() throws SQLException {
        String configurada = System.getProperty("farmacia.db", System.getProperty("farmacia.db.path"));
        if (configurada == null || configurada.trim().isEmpty()) {
            throw new SQLException("Configura -Dfarmacia.db con la ruta absoluta del archivo SQLite entregado.");
        }
        Path archivo = Paths.get(configurada).toAbsolutePath().normalize();
        if (!Files.isRegularFile(archivo)) {
            throw new SQLException("No existe la base indicada. Copia el archivo entregado y revisa -Dfarmacia.db. No se creara otra base.");
        }
        // mode=rw evita que SQLite cree el archivo incluso si desaparece tras la comprobacion.
        return "jdbc:sqlite:" + archivo.toUri().toASCIIString() + "?mode=rw";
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
