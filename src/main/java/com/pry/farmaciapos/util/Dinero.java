package com.pry.farmaciapos.util;

import java.math.BigDecimal;

/** Conversiones exactas: nunca redondea silenciosamente un precio capturado. */
public final class Dinero {
    private Dinero() { }
    public static long centavos(String texto) {
        try {
            long valor = new BigDecimal(texto.trim()).movePointRight(2).longValueExact();
            if (valor < 0) throw new IllegalArgumentException("El importe no puede ser negativo.");
            return valor;
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new IllegalArgumentException("Introduce un importe válido con un máximo de dos decimales.");
        }
    }
    public static String mostrar(long centavos) { return "$" + BigDecimal.valueOf(centavos, 2).toPlainString(); }
    public static long subtotal(long precio, int cantidad) {
        if (precio <= 0 || cantidad <= 0) throw new IllegalArgumentException("Precio y cantidad deben ser mayores que cero.");
        return Math.multiplyExact(precio, cantidad);
    }
}
