package com.pry.farmaciapos;

import com.pry.farmaciapos.config.Conexion;
import com.pry.farmaciapos.service.FarmaciaService;
import com.pry.farmaciapos.model.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class FarmaciaServiceTest {

    @TempDir
    Path temporal;
    FarmaciaService servicio;

    @BeforeEach
    void iniciar() throws Exception {
        System.setProperty("farmacia.db", temporal.resolve("pruebas.sqlite").toString());
        BasePruebas.crear(temporal.resolve("pruebas.sqlite"));
        Conexion.initialize();
        servicio = new FarmaciaService();
    }

    @AfterEach
    void limpiar() {
        System.clearProperty("farmacia.db");
    }

    @Test
    void modelosYPrecioExacto() throws Exception {
        Producto p = servicio.productos().stream().filter(x -> x.getId() == 1).findFirst().get();
        assertEquals(new BigDecimal("32.50"), p.getPrecio());
        assertEquals(52, p.getStock());
    }

    @Test
    void registrarYDesactivar() throws Exception {
        servicio.crearProducto("NUEVO", "Producto", new BigDecimal("12.34"), 4, 2);
        Producto p = servicio.productos().stream().filter(x -> x.getCodigo().equals("NUEVO")).findFirst().get();
        assertEquals(1234, p.getPrecioCentavos());
        assertEquals(4, p.getStock());
        servicio.desactivarProducto(p.getId());
        assertFalse(servicio.productos().stream().anyMatch(x -> x.getId() == p.getId()));
    }

    @Test
    void ventaFefoVariosLotes() throws Exception {
        servicio.vender(Arrays.asList(new LineaVenta(1, 15), new LineaVenta(2, 2)));
        Venta v = servicio.ventas().get(0);
        assertEquals(57750, v.getTotalCentavos());
        assertEquals(3, v.getPartidas());
        try (java.sql.Connection c = Conexion.open(); java.sql.Statement s = c.createStatement(); java.sql.ResultSet r = s.executeQuery("SELECT existencias FROM lotes WHERE id_lote=2")) {
            assertTrue(r.next());
            assertEquals(0, r.getInt(1));
        }
    }

    @Test
    void rollbackDeVentaParcial() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> servicio.vender(Arrays.asList(new LineaVenta(1, 2), new LineaVenta(2, 999))));
        assertTrue(servicio.ventas().isEmpty());
        assertEquals(52, servicio.productos().stream().filter(x -> x.getId() == 1).findFirst().get().getStock());
    }

    @Test
    void rechazarCaducados() {
        assertThrows(IllegalArgumentException.class, () -> servicio.vender(Arrays.asList(new LineaVenta(5, 1))));
    }

    @Test
    void validaciones() {
        assertThrows(IllegalArgumentException.class, () -> servicio.vender(Collections.emptyList()));
        assertThrows(IllegalArgumentException.class, () -> servicio.crearProducto("", "Nombre", BigDecimal.ONE, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> servicio.crearProducto("A", "Nombre", new BigDecimal("1.001"), 0, 0));
    }

    @Test
    void persistencia() throws Exception {
        servicio.vender(Arrays.asList(new LineaVenta(1, 1)));
        Conexion.initialize();
        assertEquals(1, new FarmaciaService().ventas().size());
        assertEquals(51, servicio.productos().stream().filter(x -> x.getId() == 1).findFirst().get().getStock());
    }
    @Test
    void reiniciarNoReinsertaDatosIniciales() throws Exception {
        try (java.sql.Connection c = Conexion.open(); java.sql.Statement s = c.createStatement()) {
            s.executeUpdate("DELETE FROM categorias WHERE id_categoria=5");
        }
        Conexion.initialize();
        try (java.sql.Connection c = Conexion.open(); java.sql.Statement s = c.createStatement();
             java.sql.ResultSet r = s.executeQuery("SELECT COUNT(*) FROM categorias WHERE id_categoria=5")) {
            assertTrue(r.next());
            assertEquals(0, r.getInt(1));
        }
    }
}
