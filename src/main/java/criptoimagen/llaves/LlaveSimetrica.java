package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;

public record LlaveSimetrica(Algoritmo algoritmo, byte[] bytes) implements Llave {
    public LlaveSimetrica {
        if (algoritmo != Algoritmo.DES && algoritmo != Algoritmo.AES)
            throw new IllegalArgumentException("SymmetricKey solo aplica a DES y AES");
        bytes = bytes.clone();
    }

    @Override
    public byte[] bytes() { return bytes.clone(); }

    @Override
    public String resumen() {
        return algoritmo.name() + " de " + (bytes.length * 8) + " bits";
    }
}
