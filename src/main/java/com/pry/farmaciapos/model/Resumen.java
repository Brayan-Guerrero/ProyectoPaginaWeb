package com.pry.farmaciapos.model;

/** Datos del negocio, independientes de la interfaz y de JDBC. */
public final class Resumen {
    private final int productos;
    private final int unidades;
    private final int bajo;
    private final long hoyCentavos;
    private final int tickets;
    public Resumen(int productos, int unidades, int bajo, long hoyCentavos, int tickets) {
        this.productos = productos;
        this.unidades = unidades;
        this.bajo = bajo;
        this.hoyCentavos = hoyCentavos;
        this.tickets = tickets;
    }
    public int getProductos() { return productos; }
    public int getUnidades() { return unidades; }
    public int getBajo() { return bajo; }
    public long getHoyCentavos() { return hoyCentavos; }
    public int getTickets() { return tickets; }
    public java.math.BigDecimal getHoy() { return java.math.BigDecimal.valueOf(hoyCentavos, 2); }
}
