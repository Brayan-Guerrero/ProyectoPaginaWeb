package com.pry.farmaciapos.model;

/** Datos del negocio, independientes de la interfaz y de JDBC. */
public final class LineaVenta {
    private final long productoId;
    private final int cantidad;
    public LineaVenta(long productoId, int cantidad) {
        this.productoId = productoId;
        this.cantidad = cantidad;
    }
    public long getProductoId() { return productoId; }
    public int getCantidad() { return cantidad; }
}
