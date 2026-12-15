package criptoimagen.criptografia;

import criptoimagen.matematicas.TeoriaNumeros;

import java.util.Arrays;

public final class Hill implements CifradorBloque {
    public static final int MODULO = 256;

    private final int n;
    private final int[][] llave;
    private final int[][] inversa;

    public Hill(int[][] llave) {
        validarForma(llave);
        this.n = llave.length;
        this.llave = normalizar(llave);
        this.inversa = inversa(this.llave);
    }

    @Override
    public int tamanoBloque() { return n; }

    @Override
    public String nombre() { return "Hill " + n + "x" + n; }

    public int[][] matrizLlave() { return copia(llave); }

    public int[][] matrizInversa() { return copia(inversa); }

    @Override
    public void cifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        multiplicar(llave, entrada, despEntrada, salida, despSalida);
    }

    @Override
    public void descifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        multiplicar(inversa, entrada, despEntrada, salida, despSalida);
    }

    private void multiplicar(int[][] m, byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        int[] v = new int[n];
        for (int i = 0; i < n; i++) v[i] = entrada[despEntrada + i] & 0xFF;
        for (int i = 0; i < n; i++) {
            int acumulado = 0;
            int[] fila = m[i];
            for (int j = 0; j < n; j++) acumulado += fila[j] * v[j];
            salida[despSalida + i] = (byte) acumulado;
        }
    }

    public static int determinante(int[][] matriz) {
        validarForma(matriz);
        int tamano = matriz.length;
        int[][] a = normalizar(matriz);
        int det = 1;
        for (int col = 0; col < tamano; col++) {
            int pivote = buscarPivoteImpar(a, col);
            if (pivote < 0) {
                return determinantePorCofactores(normalizar(matriz));
            }
            if (pivote != col) {
                int[] tmp = a[pivote]; a[pivote] = a[col]; a[col] = tmp;
                det = Math.floorMod(-det, MODULO);
            }
            det = (det * a[col][col]) % MODULO;
            int inv = TeoriaNumeros.inversoModular(a[col][col], MODULO);
            for (int r = col + 1; r < tamano; r++) {
                int factor = (a[r][col] * inv) % MODULO;
                if (factor == 0) continue;
                for (int c = col; c < tamano; c++)
                    a[r][c] = Math.floorMod(a[r][c] - factor * a[col][c], MODULO);
            }
        }
        return det;
    }

    private static int determinantePorCofactores(int[][] m) {
        int tamano = m.length;
        if (tamano == 1) return m[0][0] % MODULO;
        if (tamano == 2) return Math.floorMod(m[0][0] * m[1][1] - m[0][1] * m[1][0], MODULO);
        if (tamano > 8) return 0;
        int det = 0;
        for (int c = 0; c < tamano; c++) {
            int[][] menor = new int[tamano - 1][tamano - 1];
            for (int i = 1; i < tamano; i++) {
                for (int j = 0, k = 0; j < tamano; j++) {
                    if (j != c) menor[i - 1][k++] = m[i][j];
                }
            }
            int signo = (c % 2 == 0) ? 1 : -1;
            det = Math.floorMod(det + signo * m[0][c] * determinantePorCofactores(menor), MODULO);
        }
        return det;
    }

    public static int[][] inversa(int[][] matriz) {
        validarForma(matriz);
        int tamano = matriz.length;
        int[][] a = normalizar(matriz);
        int[][] inv = new int[tamano][tamano];
        for (int i = 0; i < tamano; i++) inv[i][i] = 1;
        for (int col = 0; col < tamano; col++) {
            int pivote = buscarPivoteImpar(a, col);
            if (pivote < 0)
                throw new ArithmeticException("La matriz no es invertible módulo 256 (determinante par)");
            int[] t = a[pivote]; a[pivote] = a[col]; a[col] = t;
            t = inv[pivote]; inv[pivote] = inv[col]; inv[col] = t;
            int pInv = TeoriaNumeros.inversoModular(a[col][col], MODULO);
            for (int c = 0; c < tamano; c++) {
                a[col][c] = (a[col][c] * pInv) % MODULO;
                inv[col][c] = (inv[col][c] * pInv) % MODULO;
            }
            for (int r = 0; r < tamano; r++) {
                if (r == col) continue;
                int factor = a[r][col];
                if (factor == 0) continue;
                for (int c = 0; c < tamano; c++) {
                    a[r][c] = Math.floorMod(a[r][c] - factor * a[col][c], MODULO);
                    inv[r][c] = Math.floorMod(inv[r][c] - factor * inv[col][c], MODULO);
                }
            }
        }
        return inv;
    }

    public static boolean esInvertible(int[][] matriz) {
        return determinante(matriz) % 2 == 1;
    }

    public static int[][] multiplicar(int[][] a, int[][] b) {
        int tamano = a.length;
        int[][] r = new int[tamano][tamano];
        for (int i = 0; i < tamano; i++)
            for (int j = 0; j < tamano; j++) {
                int acumulado = 0;
                for (int k = 0; k < tamano; k++) acumulado += a[i][k] * b[k][j];
                r[i][j] = Math.floorMod(acumulado, MODULO);
            }
        return r;
    }

    public static boolean esIdentidad(int[][] m) {
        for (int i = 0; i < m.length; i++)
            for (int j = 0; j < m.length; j++)
                if (m[i][j] != (i == j ? 1 : 0)) return false;
        return true;
    }

    private static int buscarPivoteImpar(int[][] a, int col) {
        for (int r = col; r < a.length; r++) if ((a[r][col] & 1) == 1) return r;
        return -1;
    }

    private static void validarForma(int[][] m) {
        if (m == null || m.length == 0) throw new IllegalArgumentException("Matriz vacía");
        for (int[] fila : m)
            if (fila == null || fila.length != m.length)
                throw new IllegalArgumentException("La matriz de Hill debe ser cuadrada (n x n)");
        if (m.length > 255)
            throw new IllegalArgumentException("El orden de la matriz debe ser menor que 256");
    }

    private static int[][] normalizar(int[][] m) {
        int[][] r = new int[m.length][];
        for (int i = 0; i < m.length; i++) {
            r[i] = new int[m.length];
            for (int j = 0; j < m.length; j++) r[i][j] = Math.floorMod(m[i][j], MODULO);
        }
        return r;
    }

    private static int[][] copia(int[][] m) {
        return Arrays.stream(m).map(int[]::clone).toArray(int[][]::new);
    }
}
