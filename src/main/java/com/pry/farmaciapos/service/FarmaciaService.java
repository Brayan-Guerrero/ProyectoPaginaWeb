package com.pry.farmaciapos.service;

import com.pry.farmaciapos.dao.*;
import com.pry.farmaciapos.model.*;
import java.math.BigDecimal;
import java.util.*;

/** Validaciones compartidas por los controladores. Los DAO contienen el SQL. */
public final class FarmaciaService {
    private final ProductoDao productos = new ProductoDao();
    private final InventarioDao inventario = new InventarioDao();
    private final VentaDao ventas = new VentaDao();
    private final ResumenDao resumen = new ResumenDao();

    public List<Producto> productos() throws Exception { return productos.listar(); }
    public List<Venta> ventas() throws Exception { return ventas.listar(); }
    public Resumen resumen() throws Exception { return resumen.consultar(); }
    public void crearProducto(String codigo, String nombre, BigDecimal precio, int stock, int minimo) throws Exception {
        if(codigo == null || codigo.trim().isEmpty() || nombre == null || nombre.trim().isEmpty())
            throw new IllegalArgumentException("Captura el código y el nombre del producto.");
        if(codigo.trim().length()>40 || nombre.trim().length()>140)
            throw new IllegalArgumentException("El código admite 40 caracteres y el nombre 140.");
        if(precio == null || precio.signum()<=0 || stock<0 || minimo<0)
            throw new IllegalArgumentException("Revisa el precio, las existencias y el mínimo.");
        try { precio.movePointRight(2).intValueExact(); }
        catch(ArithmeticException e) { throw new IllegalArgumentException("El precio debe tener máximo dos decimales y estar dentro del rango permitido."); }
        productos.registrar(codigo.trim(), nombre.trim(), precio, stock, minimo);
    }
    public void ajustarExistencias(long id, int cantidad) throws Exception {
        if(id<=0 || cantidad<0) throw new IllegalArgumentException("Selecciona un producto y una cantidad no negativa.");
        inventario.ajustarExistencias(id,cantidad);
    }
    public void desactivarProducto(long id) throws Exception {
        if(id<=0) throw new IllegalArgumentException("Selecciona un producto.");
        productos.desactivar(id);
    }
    public void vender(List<LineaVenta> lineas) throws Exception {
        if(lineas==null || lineas.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto.");
        for(LineaVenta l:lineas) if(l==null || l.getProductoId()<=0 || l.getCantidad()<=0)
            throw new IllegalArgumentException("Cada producto necesita una cantidad mayor que cero.");
        ventas.registrar(lineas);
    }
    public void vender(String[] ids, String[] cantidades) throws Exception {
        if(ids==null || cantidades==null || ids.length!=cantidades.length) throw new IllegalArgumentException("Revisa los productos y cantidades.");
        List<LineaVenta> lineas=new ArrayList<>();
        try { for(int i=0;i<ids.length;i++) lineas.add(new LineaVenta(Long.parseLong(ids[i]),Integer.parseInt(cantidades[i]))); }
        catch(NumberFormatException e) { throw new IllegalArgumentException("Introduce cantidades enteras válidas."); }
        vender(lineas);
    }
}
