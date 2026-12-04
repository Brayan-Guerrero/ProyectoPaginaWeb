package com.pry.farmaciapos.model;

/** Datos del negocio, independientes de la interfaz y de JDBC. */
public final class Venta {
    private final long id;
    private final java.sql.Timestamp fecha;
    private final long totalCentavos;
    private final int partidas;
    public Venta(long id, java.sql.Timestamp fecha, long totalCentavos, int partidas) {
        this.id = id;
        this.fecha = fecha;
        this.totalCentavos = totalCentavos;
        this.partidas = partidas;
    }
    public long getId() { return id; }
    public java.sql.Timestamp getFecha() { return fecha; }
    public long getTotalCentavos() { return totalCentavos; }
    public int getPartidas() { return partidas; }
    public java.math.BigDecimal getTotal() { return java.math.BigDecimal.valueOf(totalCentavos, 2); }
}
