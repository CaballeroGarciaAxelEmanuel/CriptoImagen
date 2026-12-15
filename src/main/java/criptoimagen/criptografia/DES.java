package criptoimagen.criptografia;

public final class DES implements CifradorBloque {
    private static final int[] IP = {
            58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
            62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
            57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
            61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7};

    private static final int[] FP = {
            40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
            38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
            36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
            34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25};

    private static final int[] P = {
            16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
            2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25};

    private static final int[] PC1 = {
            57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18,
            10, 2, 59, 51, 43, 35, 27, 19, 11, 3, 60, 52, 44, 36,
            63, 55, 47, 39, 31, 23, 15, 7, 62, 54, 46, 38, 30, 22,
            14, 6, 61, 53, 45, 37, 29, 21, 13, 5, 28, 20, 12, 4};

    private static final int[] PC2 = {
            14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10,
            23, 19, 12, 4, 26, 8, 16, 7, 27, 20, 13, 2,
            41, 52, 31, 37, 47, 55, 30, 40, 51, 45, 33, 48,
            44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32};

    private static final int[] DESPLAZAMIENTOS = {1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1};

    private static final int[][] S = {
            {14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
                    0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
                    4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
                    15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13},
            {15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
                    3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
                    0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
                    13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9},
            {10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
                    13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
                    13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
                    1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12},
            {7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
                    13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
                    10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
                    3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14},
            {2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
                    14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
                    4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
                    11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3},
            {12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
                    10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
                    9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
                    4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13},
            {4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
                    13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
                    1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
                    6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12},
            {13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
                    1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
                    7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
                    2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11}};

    private static final int[][] SP = new int[8][64];

    public static final long[] LLAVES_DEBILES = {
            0x0101010101010101L, 0xFEFEFEFEFEFEFEFEL, 0xE0E0E0E0F1F1F1F1L, 0x1F1F1F1F0E0E0E0EL};

    public static final long[] LLAVES_SEMIDEBILES = {
            0x011F011F010E010EL, 0x1F011F010E010E01L, 0x01E001E001F101F1L, 0xE001E001F101F101L,
            0x01FE01FE01FE01FEL, 0xFE01FE01FE01FE01L, 0x1FE01FE00EF10EF1L, 0xE01FE01FF10EF10EL,
            0x1FFE1FFE0EFE0EFEL, 0xFE1FFE1FFE0EFE0EL, 0xE0FEE0FEF1FEF1FEL, 0xFEE0FEE0FEF1FEF1L};

    static {
        for (int caja = 0; caja < 8; caja++) {
            for (int entrada = 0; entrada < 64; entrada++) {
                int fila = ((entrada & 0x20) >>> 4) | (entrada & 1);
                int col = (entrada >>> 1) & 0xF;
                int salidaS = S[caja][fila * 16 + col];
                int colocado = salidaS << (28 - 4 * caja);
                SP[caja][entrada] = (int) permutar(colocado & 0xFFFFFFFFL, 32, P);
            }
        }
    }

    private final int[][] subllaves = new int[16][8];

    public DES(byte[] llave) {
        if (llave == null || llave.length != 8)
            throw new IllegalArgumentException("DES requiere una llave de 8 bytes (64 bits)");
        long k = bytesALong(llave, 0);
        long cd = permutar(k, 64, PC1);
        int c = (int) (cd >>> 28) & 0x0FFFFFFF;
        int d = (int) cd & 0x0FFFFFFF;
        for (int r = 0; r < 16; r++) {
            c = rotarIzquierda28(c, DESPLAZAMIENTOS[r]);
            d = rotarIzquierda28(d, DESPLAZAMIENTOS[r]);
            long unido = ((long) c << 28) | d;
            long subllave = permutar(unido, 56, PC2);
            for (int i = 0; i < 8; i++)
                subllaves[r][i] = (int) (subllave >>> (42 - 6 * i)) & 0x3F;
        }
    }

    @Override
    public int tamanoBloque() { return 8; }

    @Override
    public String nombre() { return "DES"; }

    @Override
    public void cifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        longABytes(procesar(bytesALong(entrada, despEntrada), false), salida, despSalida);
    }

    @Override
    public void descifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        longABytes(procesar(bytesALong(entrada, despEntrada), true), salida, despSalida);
    }

    private long procesar(long bloque, boolean descifrar) {
        long ip = permutar(bloque, 64, IP);
        int l = (int) (ip >>> 32);
        int r = (int) ip;
        for (int ronda = 0; ronda < 16; ronda++) {
            int[] k = subllaves[descifrar ? 15 - ronda : ronda];
            int tmp = r;
            r = l ^ f(r, k);
            l = tmp;
        }
        long preSalida = ((long) r << 32) | (l & 0xFFFFFFFFL);
        return permutar(preSalida, 64, FP);
    }

    private static int f(int r, int[] k) {
        int resultado = 0;
        for (int i = 0; i < 8; i++) {
            int fragmento = (Integer.rotateLeft(r, 4 * i - 1) >>> 26) & 0x3F;
            resultado |= SP[i][fragmento ^ k[i]];
        }
        return resultado;
    }

    private static long permutar(long valorEntrada, int bitsEntrada, int[] tabla) {
        long salida = 0;
        for (int pos : tabla) {
            salida = (salida << 1) | ((valorEntrada >>> (bitsEntrada - pos)) & 1L);
        }
        return salida;
    }

    private static int rotarIzquierda28(int v, int n) {
        return ((v << n) | (v >>> (28 - n))) & 0x0FFFFFFF;
    }

    static long bytesALong(byte[] b, int desp) {
        long v = 0;
        for (int i = 0; i < 8; i++) v = (v << 8) | (b[desp + i] & 0xFFL);
        return v;
    }

    static void longABytes(long v, byte[] b, int desp) {
        for (int i = 7; i >= 0; i--) {
            b[desp + i] = (byte) v;
            v >>>= 8;
        }
    }

    public static byte[] ajustarParidad(byte[] llave) {
        byte[] salida = llave.clone();
        for (int i = 0; i < salida.length; i++) {
            int b = salida[i] & 0xFE;
            int unos = Integer.bitCount(b);
            salida[i] = (byte) (b | ((unos % 2 == 0) ? 1 : 0));
        }
        return salida;
    }

    public static boolean tieneParidadImpar(byte[] llave) {
        for (byte b : llave) if (Integer.bitCount(b & 0xFF) % 2 == 0) return false;
        return true;
    }

    public static boolean esDebil(byte[] llave) {
        long k = bytesALong(ajustarParidad(llave), 0);
        for (long w : LLAVES_DEBILES) if (w == k) return true;
        return false;
    }

    public static boolean esSemidebil(byte[] llave) {
        long k = bytesALong(ajustarParidad(llave), 0);
        for (long w : LLAVES_SEMIDEBILES) if (w == k) return true;
        return false;
    }
}
