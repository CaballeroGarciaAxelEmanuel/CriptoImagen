package criptoimagen.criptografia;

import criptoimagen.llaves.LlaveHill;
import criptoimagen.llaves.Llave;
import criptoimagen.llaves.ParLlavesRsa;
import criptoimagen.llaves.LlaveSimetrica;
import criptoimagen.utilidades.ObservadorProgreso;

public final class MotorCifrado {
    private MotorCifrado() { }

    public static CifradorBloque cifradorBloque(Llave llave) {
        return switch (llave) {
            case LlaveSimetrica ls when ls.algoritmo() == Algoritmo.DES -> new DES(ls.bytes());
            case LlaveSimetrica ls -> new AES(ls.bytes());
            case LlaveHill lh -> new Hill(lh.matriz());
            case ParLlavesRsa lr -> throw new IllegalArgumentException("RSA no es un cifrador de bloque simétrico");
        };
    }

    public static int tamanoIv(Llave llave) {
        if (llave instanceof ParLlavesRsa) return 0;
        return cifradorBloque(llave).tamanoBloque();
    }

    public static byte[] cifrar(Algoritmo algoritmo, Modo modo, Llave llave, byte[] iv,
                                 byte[] datos, ObservadorProgreso progreso) {
        verificarLlave(algoritmo, llave);
        if (llave instanceof ParLlavesRsa lr) return RSA.cifrar(datos, lr, progreso);
        return ModosOperacion.cifrar(cifradorBloque(llave), modo, iv, datos, progreso);
    }

    public static byte[] descifrar(Algoritmo algoritmo, Modo modo, Llave llave, byte[] iv,
                                 byte[] datos, int longitudOriginal, ObservadorProgreso progreso) {
        verificarLlave(algoritmo, llave);
        if (llave instanceof ParLlavesRsa lr) return RSA.descifrar(datos, lr, longitudOriginal, progreso);
        return ModosOperacion.descifrar(cifradorBloque(llave), modo, iv, datos, progreso);
    }

    private static void verificarLlave(Algoritmo algoritmo, Llave llave) {
        if (llave == null) throw new IllegalArgumentException("No hay llave cargada");
        if (llave.algoritmo() != algoritmo)
            throw new IllegalArgumentException("La llave es de " + llave.algoritmo().name()
                    + " pero el algoritmo seleccionado es " + algoritmo.name());
    }
}
