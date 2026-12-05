package com.pry.farmaciapos;
import com.pry.farmaciapos.config.Conexion;
import java.nio.file.*;
import java.sql.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ConexionTest {
    @TempDir Path temporal;
    private String carpetaUsuario;
    @BeforeEach void aislar() {
        carpetaUsuario = System.getProperty("user.home");
        System.setProperty("user.home", temporal.toString());
        System.clearProperty("farmacia.db");
        System.clearProperty("farmacia.db.path");
    }
    @AfterEach void limpiar() {
        System.setProperty("user.home", carpetaUsuario);
        System.clearProperty("farmacia.db");
        System.clearProperty("farmacia.db.path");
    }
    @Test void archivoAusenteNoSeCrea() {
        Path archivo=temporal.resolve("carpeta/base.db");
        System.setProperty("farmacia.db",archivo.toString());
        assertThrows(SQLException.class,Conexion::initialize);
        assertFalse(Files.exists(archivo.getParent()));
    }
    @Test void exigeRutaConfiguradaSinCrearCopiaLocal() {
        assertThrows(SQLException.class,Conexion::initialize);
        assertFalse(Files.exists(temporal.resolve("farmacia-pos")));
    }
    @Test void rechazaBaseVaciaSinCrearTablas() throws Exception {
        Path archivo=temporal.resolve("vacia.db");
        Files.createFile(archivo);
        System.setProperty("farmacia.db",archivo.toString());
        assertThrows(SQLException.class,Conexion::initialize);
        try(Connection c=DriverManager.getConnection("jdbc:sqlite:"+archivo);
            Statement s=c.createStatement(); ResultSet r=s.executeQuery("SELECT count(*) FROM sqlite_master")) {
            assertTrue(r.next()); assertEquals(0,r.getInt(1));
        }
    }
    @Test void abrirBaseExistenteNoModificaSuContenido() throws Exception {
        Path archivo=temporal.resolve("base con espacios.db");
        BasePruebas.crear(archivo);
        byte[] antes=Files.readAllBytes(archivo);
        System.setProperty("farmacia.db",archivo.toString());
        Conexion.initialize();
        assertArrayEquals(antes,Files.readAllBytes(archivo));
    }
}
