package com.pry.farmaciapos.util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash de contraseñas con una sal independiente por usuario. */
public final class Contrasenas {
    private static final int ITERACIONES = 600_000;
    private Contrasenas() { }
    public static String crear(char[] clave) {
        if (clave == null || clave.length < 8) throw new IllegalArgumentException("La contraseña debe tener al menos 8 caracteres.");
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        return ITERACIONES + ":" + Base64.getEncoder().encodeToString(sal) + ":" + Base64.getEncoder().encodeToString(derivar(clave, sal, ITERACIONES));
    }
    public static boolean verificar(char[] clave, String almacenada) {
        if (clave == null || almacenada == null) return false;
        try {
            String[] partes = almacenada.split(":");
            if (partes.length != 3) return false;
            int iteraciones = Integer.parseInt(partes[0]);
            if (iteraciones < 100_000 || iteraciones > 2_000_000) return false;
            return MessageDigest.isEqual(Base64.getDecoder().decode(partes[2]), derivar(clave, Base64.getDecoder().decode(partes[1]), iteraciones));
        } catch (IllegalArgumentException ex) { return false; }
    }
    private static byte[] derivar(char[] clave, byte[] sal, int iteraciones) {
        PBEKeySpec spec = new PBEKeySpec(clave, sal, iteraciones, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        catch (java.security.GeneralSecurityException ex) { throw new IllegalStateException("No se pudo calcular el hash de contraseña.", ex); }
        finally { spec.clearPassword(); }
    }
}
