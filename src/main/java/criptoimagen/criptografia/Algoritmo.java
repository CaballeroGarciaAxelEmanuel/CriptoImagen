package criptoimagen.criptografia;

import java.util.List;

public enum Algoritmo {
    HILL("Hill (clásico)", "Clásico", true,
            List.of(new TamanoLlave(2, "Matriz 2x2 (bloque de 2 bytes)"),
                    new TamanoLlave(3, "Matriz 3x3 (bloque de 3 bytes)"),
                    new TamanoLlave(4, "Matriz 4x4 (bloque de 4 bytes)"),
                    new TamanoLlave(6, "Matriz 6x6 (bloque de 6 bytes)"),
                    new TamanoLlave(8, "Matriz 8x8 (bloque de 8 bytes)"),
                    new TamanoLlave(16, "Matriz 16x16 (bloque de 16 bytes)")), 2),
    DES("DES (simétrico)", "Simétrico", true,
            List.of(new TamanoLlave(64, "64 bits (56 efectivos)")), 0),
    AES("AES (simétrico)", "Simétrico", true,
            List.of(new TamanoLlave(128, "128 bits (10 rondas)"),
                    new TamanoLlave(192, "192 bits (12 rondas)"),
                    new TamanoLlave(256, "256 bits (14 rondas)")), 0),
    RSA("RSA (asimétrico)", "Asimétrico", false,
            List.of(new TamanoLlave(512, "512 bits (solo didáctico)"),
                    new TamanoLlave(1024, "1024 bits"),
                    new TamanoLlave(2048, "2048 bits"),
                    new TamanoLlave(3072, "3072 bits")), 1);

    public record TamanoLlave(int valor, String etiqueta) {
        @Override
        public String toString() { return etiqueta; }
    }

    private final String etiqueta;
    private final String familia;
    private final boolean admiteModos;
    private final List<TamanoLlave> tamanosLlave;
    private final int indiceTamanoPorDefecto;

    Algoritmo(String etiqueta, String familia, boolean admiteModos, List<TamanoLlave> tamanosLlave, int indiceTamanoPorDefecto) {
        this.etiqueta = etiqueta;
        this.familia = familia;
        this.admiteModos = admiteModos;
        this.tamanosLlave = tamanosLlave;
        this.indiceTamanoPorDefecto = indiceTamanoPorDefecto;
    }

    public String familia() { return familia; }

    public boolean admiteModos() { return admiteModos; }

    public List<TamanoLlave> tamanosLlave() { return tamanosLlave; }

    public TamanoLlave tamanoLlavePorDefecto() { return tamanosLlave.get(indiceTamanoPorDefecto); }

    @Override
    public String toString() { return etiqueta; }
}
