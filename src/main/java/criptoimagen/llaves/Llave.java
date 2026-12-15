package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;

public sealed interface Llave permits LlaveSimetrica, LlaveHill, ParLlavesRsa {
    Algoritmo algoritmo();

    String resumen();
}
