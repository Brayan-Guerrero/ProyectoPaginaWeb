package com.pry.farmaciapos.model;

/** Datos del negocio, independientes de la interfaz y de JDBC. */
public final class Producto {
    private final long id;
    private final String codigo;
    private final String nombre;
    private final long precioCentavos;
    private final int stock;
    private final int minimo;
    public Producto(long id, String codigo, String nombre, long precioCentavos, int stock, int minimo) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.precioCentavos = precioCentavos;
        this.stock = stock;
        this.minimo = minimo;
    }
    public long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public long getPrecioCentavos() { return precioCentavos; }
    public int getStock() { return stock; }
    public int getMinimo() { return minimo; }
    public java.math.BigDecimal getPrecio() { return java.math.BigDecimal.valueOf(precioCentavos, 2); }
}
