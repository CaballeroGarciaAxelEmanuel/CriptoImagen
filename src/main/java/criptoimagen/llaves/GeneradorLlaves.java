package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;
import criptoimagen.criptografia.DES;
import criptoimagen.criptografia.Hill;
import criptoimagen.matematicas.TeoriaNumeros;

import java.math.BigInteger;
import java.security.SecureRandom;

public final class GeneradorLlaves {
    private static final SecureRandom ALEATORIO = new SecureRandom();
    public static final BigInteger E_POR_DEFECTO = BigInteger.valueOf(65537);

    private GeneradorLlaves() { }

    public static Llave generar(Algoritmo algoritmo, int tamano) {
        return switch (algoritmo) {
            case DES -> generarDes();
            case AES -> generarAes(tamano);
            case HILL -> generarHill(tamano);
            case RSA -> generarRsa(tamano);
        };
    }

    public static LlaveSimetrica generarDes() {
        byte[] k = new byte[8];
        do {
            ALEATORIO.nextBytes(k);
            k = DES.ajustarParidad(k);
        } while (DES.esDebil(k) || DES.esSemidebil(k));
        return new LlaveSimetrica(Algoritmo.DES, k);
    }

    public static LlaveSimetrica generarAes(int bits) {
        if (bits != 128 && bits != 192 && bits != 256)
            throw new IllegalArgumentException("Tamaño AES inválido: " + bits);
        byte[] k = new byte[bits / 8];
        ALEATORIO.nextBytes(k);
        return new LlaveSimetrica(Algoritmo.AES, k);
    }

    public static LlaveHill generarHill(int n) {
        if (n < 2 || n > 64) throw new IllegalArgumentException("Orden de matriz Hill inválido: " + n);
        while (true) {
            int[][] m = new int[n][n];
            for (int i = 0; i < n; i++)
                for (int j = 0; j < n; j++)
                    m[i][j] = ALEATORIO.nextInt(256);
            if (Hill.esInvertible(m) && tieneSuficienteDifusion(m)) return new LlaveHill(m);
        }
    }

    private static boolean tieneSuficienteDifusion(int[][] m) {
        int ceros = 0;
        for (int[] fila : m) for (int v : fila) if (v == 0) ceros++;
        return ceros <= m.length / 2;
    }

    public static ParLlavesRsa generarRsa(int bits) {
        if (bits < 256) throw new IllegalArgumentException("El módulo RSA debe tener al menos 256 bits");
        BigInteger e = E_POR_DEFECTO;
        while (true) {
            BigInteger p = TeoriaNumeros.generarPrimo(bits / 2, ALEATORIO);
            BigInteger q = TeoriaNumeros.generarPrimo(bits - bits / 2, ALEATORIO);
            if (p.equals(q)) continue;
            if (p.subtract(q).abs().bitLength() < bits / 2 - 100) continue;
            BigInteger n = p.multiply(q);
            if (n.bitLength() != bits) continue;
            BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
            if (!TeoriaNumeros.mcd(e, phi).equals(BigInteger.ONE)) continue;
            BigInteger d = TeoriaNumeros.inversoModular(e, phi);
            if (p.compareTo(q) < 0) { BigInteger t = p; p = q; q = t; }
            return ParLlavesRsa.crear(n, e, d, p, q);
        }
    }

    public static byte[] generarIv(int tamano) {
        byte[] iv = new byte[tamano];
        ALEATORIO.nextBytes(iv);
        return iv;
    }
}
