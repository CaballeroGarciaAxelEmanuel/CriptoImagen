package criptoimagen.criptografia;

public final class AES implements CifradorBloque {
    private static final int[] CAJA_S = new int[256];
    private static final int[] CAJA_S_INV = new int[256];
    private static final int[] MUL2 = new int[256], MUL3 = new int[256];
    private static final int[] MUL9 = new int[256], MUL11 = new int[256], MUL13 = new int[256], MUL14 = new int[256];

    static {
        for (int i = 0; i < 256; i++) {
            int inv = (i == 0) ? 0 : inversoGf(i);
            int s = inv ^ rotarIzquierda8(inv, 1) ^ rotarIzquierda8(inv, 2) ^ rotarIzquierda8(inv, 3) ^ rotarIzquierda8(inv, 4) ^ 0x63;
            CAJA_S[i] = s;
            CAJA_S_INV[s] = i;
            MUL2[i] = multiplicarGf(i, 2);
            MUL3[i] = multiplicarGf(i, 3);
            MUL9[i] = multiplicarGf(i, 9);
            MUL11[i] = multiplicarGf(i, 11);
            MUL13[i] = multiplicarGf(i, 13);
            MUL14[i] = multiplicarGf(i, 14);
        }
    }

    private final int rondas;
    private final int[] llavesRonda;

    public AES(byte[] llave) {
        if (llave == null || (llave.length != 16 && llave.length != 24 && llave.length != 32))
            throw new IllegalArgumentException("AES requiere una llave de 16, 24 o 32 bytes (128/192/256 bits)");
        int nk = llave.length / 4;
        this.rondas = nk + 6;
        this.llavesRonda = expandirLlave(llave, nk, rondas);
    }

    @Override
    public int tamanoBloque() { return 16; }

    @Override
    public String nombre() { return "AES-" + ((rondas - 6) * 32); }

    public int rondas() { return rondas; }

    private static int[] expandirLlave(byte[] llave, int nk, int rondas) {
        int totalPalabras = 4 * (rondas + 1);
        int[] w = new int[totalPalabras];
        for (int i = 0; i < nk; i++) {
            w[i] = ((llave[4 * i] & 0xFF) << 24) | ((llave[4 * i + 1] & 0xFF) << 16)
                    | ((llave[4 * i + 2] & 0xFF) << 8) | (llave[4 * i + 3] & 0xFF);
        }
        int rcon = 1;
        for (int i = nk; i < totalPalabras; i++) {
            int temporal = w[i - 1];
            if (i % nk == 0) {
                temporal = sustituirPalabra(Integer.rotateLeft(temporal, 8)) ^ (rcon << 24);
                rcon = multiplicarGf(rcon, 2);
            } else if (nk > 6 && i % nk == 4) {
                temporal = sustituirPalabra(temporal);
            }
            w[i] = w[i - nk] ^ temporal;
        }
        int[] bytes = new int[totalPalabras * 4];
        for (int i = 0; i < totalPalabras; i++) {
            bytes[4 * i] = (w[i] >>> 24) & 0xFF;
            bytes[4 * i + 1] = (w[i] >>> 16) & 0xFF;
            bytes[4 * i + 2] = (w[i] >>> 8) & 0xFF;
            bytes[4 * i + 3] = w[i] & 0xFF;
        }
        return bytes;
    }

    private static int sustituirPalabra(int w) {
        return (CAJA_S[(w >>> 24) & 0xFF] << 24) | (CAJA_S[(w >>> 16) & 0xFF] << 16)
                | (CAJA_S[(w >>> 8) & 0xFF] << 8) | CAJA_S[w & 0xFF];
    }

    @Override
    public void cifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        int[] s = new int[16];
        for (int i = 0; i < 16; i++) s[i] = (entrada[despEntrada + i] & 0xFF) ^ llavesRonda[i];
        int[] t = new int[16];
        for (int ronda = 1; ronda <= rondas; ronda++) {
            for (int c = 0; c < 4; c++) {
                for (int r = 0; r < 4; r++) {
                    t[4 * c + r] = CAJA_S[s[4 * ((c + r) & 3) + r]];
                }
            }
            int base = 16 * ronda;
            if (ronda != rondas) {
                for (int c = 0; c < 4; c++) {
                    int a0 = t[4 * c], a1 = t[4 * c + 1], a2 = t[4 * c + 2], a3 = t[4 * c + 3];
                    s[4 * c] = MUL2[a0] ^ MUL3[a1] ^ a2 ^ a3;
                    s[4 * c + 1] = a0 ^ MUL2[a1] ^ MUL3[a2] ^ a3;
                    s[4 * c + 2] = a0 ^ a1 ^ MUL2[a2] ^ MUL3[a3];
                    s[4 * c + 3] = MUL3[a0] ^ a1 ^ a2 ^ MUL2[a3];
                }
            } else {
                System.arraycopy(t, 0, s, 0, 16);
            }
            for (int i = 0; i < 16; i++) s[i] ^= llavesRonda[base + i];
        }
        for (int i = 0; i < 16; i++) salida[despSalida + i] = (byte) s[i];
    }

    @Override
    public void descifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida) {
        int[] s = new int[16];
        int ultimo = 16 * rondas;
        for (int i = 0; i < 16; i++) s[i] = (entrada[despEntrada + i] & 0xFF) ^ llavesRonda[ultimo + i];
        int[] t = new int[16];
        for (int ronda = rondas - 1; ronda >= 0; ronda--) {
            for (int c = 0; c < 4; c++) {
                for (int r = 0; r < 4; r++) {
                    t[4 * ((c + r) & 3) + r] = CAJA_S_INV[s[4 * c + r]];
                }
            }
            int base = 16 * ronda;
            for (int i = 0; i < 16; i++) t[i] ^= llavesRonda[base + i];
            if (ronda != 0) {
                for (int c = 0; c < 4; c++) {
                    int a0 = t[4 * c], a1 = t[4 * c + 1], a2 = t[4 * c + 2], a3 = t[4 * c + 3];
                    s[4 * c] = MUL14[a0] ^ MUL11[a1] ^ MUL13[a2] ^ MUL9[a3];
                    s[4 * c + 1] = MUL9[a0] ^ MUL14[a1] ^ MUL11[a2] ^ MUL13[a3];
                    s[4 * c + 2] = MUL13[a0] ^ MUL9[a1] ^ MUL14[a2] ^ MUL11[a3];
                    s[4 * c + 3] = MUL11[a0] ^ MUL13[a1] ^ MUL9[a2] ^ MUL14[a3];
                }
            } else {
                System.arraycopy(t, 0, s, 0, 16);
            }
        }
        for (int i = 0; i < 16; i++) salida[despSalida + i] = (byte) s[i];
    }

    static int multiplicarGf(int a, int b) {
        int p = 0;
        while (b != 0) {
            if ((b & 1) != 0) p ^= a;
            boolean bitAlto = (a & 0x80) != 0;
            a = (a << 1) & 0xFF;
            if (bitAlto) a ^= 0x1B;
            b >>>= 1;
        }
        return p;
    }

    static int inversoGf(int a) {
        int resultado = 1, base = a, e = 254;
        while (e > 0) {
            if ((e & 1) != 0) resultado = multiplicarGf(resultado, base);
            base = multiplicarGf(base, base);
            e >>>= 1;
        }
        return resultado;
    }

    private static int rotarIzquierda8(int x, int n) {
        return ((x << n) | (x >>> (8 - n))) & 0xFF;
    }

    public static int cajaS(int i) { return CAJA_S[i & 0xFF]; }
}
