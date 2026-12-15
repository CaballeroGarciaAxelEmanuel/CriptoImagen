package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;

import java.util.Arrays;

public record LlaveHill(int[][] matriz) implements Llave {
    public LlaveHill {
        matriz = Arrays.stream(matriz).map(int[]::clone).toArray(int[][]::new);
    }

    @Override
    public int[][] matriz() { return Arrays.stream(matriz).map(int[]::clone).toArray(int[][]::new); }

    public int order() { return matriz.length; }

    @Override
    public Algoritmo algoritmo() { return Algoritmo.HILL; }

    @Override
    public String resumen() { return "Hill " + matriz.length + "x" + matriz.length; }
}
