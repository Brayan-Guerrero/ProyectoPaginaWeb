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
    @Test void copiaPlantillaSinConfiguracionYConservaCambiosAlReiniciar() throws Exception {
        Path archivo=temporal.resolve("farmacia-pos/farmacia.sqlite");
        byte[] plantilla;
        try(java.io.InputStream in=getClass().getResourceAsStream("/database/farmacia-ejemplo.db")) {
            assertNotNull(in);
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            byte[] buffer=new byte[4096]; int leidos;
            while((leidos=in.read(buffer))!=-1) out.write(buffer,0,leidos);
            plantilla=out.toByteArray();
        }
        Conexion.initialize();
        assertArrayEquals(plantilla,Files.readAllBytes(archivo));
        try(Connection c=Conexion.open(); Statement s=c.createStatement()) {
            s.executeUpdate("UPDATE productos SET nombre_comercial='Cambio local' WHERE id_producto=1");
        }
        byte[] modificada=Files.readAllBytes(archivo);
        Conexion.initialize();
        assertArrayEquals(modificada,Files.readAllBytes(archivo));
        assertArrayEquals(plantilla,Files.readAllBytes(Paths.get("database/farmacia-ejemplo.db")));
        try(Connection c=Conexion.open(); Statement s=c.createStatement();
            ResultSet r=s.executeQuery("SELECT nombre_comercial FROM productos WHERE id_producto=1")) {
            assertTrue(r.next()); assertEquals("Cambio local",r.getString(1));
        }
    }
    @Test void noReemplazaCopiaLocalInvalida() throws Exception {
        Path archivo=temporal.resolve("farmacia-pos/farmacia.sqlite");
        Files.createDirectories(archivo.getParent());
        Files.write(archivo,new byte[]{1,2,3});
        assertThrows(SQLException.class,Conexion::initialize);
        assertArrayEquals(new byte[]{1,2,3},Files.readAllBytes(archivo));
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
