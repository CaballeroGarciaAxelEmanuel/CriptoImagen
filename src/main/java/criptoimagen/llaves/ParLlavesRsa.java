package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;

import java.math.BigInteger;

public record ParLlavesRsa(BigInteger n, BigInteger e, BigInteger d,
                         BigInteger p, BigInteger q,
                         BigInteger dP, BigInteger dQ, BigInteger qInv) implements Llave {
    public ParLlavesRsa {
        if (n == null || e == null) throw new IllegalArgumentException("RSA requiere al menos n y e");
    }

    public static ParLlavesRsa crear(BigInteger n, BigInteger e, BigInteger d, BigInteger p, BigInteger q) {
        if (d != null && p != null && q != null && p.multiply(q).equals(n)) {
            try {
                BigInteger dP = d.mod(p.subtract(BigInteger.ONE));
                BigInteger dQ = d.mod(q.subtract(BigInteger.ONE));
                BigInteger qInv = criptoimagen.matematicas.TeoriaNumeros.inversoModular(q, p);
                return new ParLlavesRsa(n, e, d, p, q, dP, dQ, qInv);
            } catch (ArithmeticException ex) {
            }
        }
        return new ParLlavesRsa(n, e, d, p, q, null, null, null);
    }

    public boolean esPrivada() { return d != null; }

    public boolean tieneCrt() { return p != null && q != null && dP != null && dQ != null && qInv != null; }

    public int bits() { return n.bitLength(); }

    public ParLlavesRsa soloPublica() { return new ParLlavesRsa(n, e, null, null, null, null, null, null); }

    @Override
    public Algoritmo algoritmo() { return Algoritmo.RSA; }

    @Override
    public String resumen() {
        return "RSA de " + n.bitLength() + " bits" + (esPrivada() ? " (pública + privada)" : " (solo pública)");
    }
}
