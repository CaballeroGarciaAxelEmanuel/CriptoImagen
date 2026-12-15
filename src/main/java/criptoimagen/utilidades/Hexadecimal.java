package criptoimagen.utilidades;

public final class Hexadecimal {
    private static final char[] DIGITOS = "0123456789ABCDEF".toCharArray();

    private Hexadecimal() { }

    public static String codificar(byte[] datos) {
        if (datos == null) return "";
        char[] salida = new char[datos.length * 2];
        for (int i = 0; i < datos.length; i++) {
            salida[2 * i] = DIGITOS[(datos[i] >> 4) & 0xF];
            salida[2 * i + 1] = DIGITOS[datos[i] & 0xF];
        }
        return new String(salida);
    }

    public static byte[] decodificar(String texto) {
        if (texto == null) throw new IllegalArgumentException("Texto hexadecimal vacío");
        String limpio = texto.replace("0x", "").replace("0X", "").replaceAll("[\\s:,-]", "");
        if (limpio.length() % 2 != 0)
            throw new IllegalArgumentException("El texto hexadecimal debe tener un número par de dígitos");
        byte[] salida = new byte[limpio.length() / 2];
        for (int i = 0; i < salida.length; i++) {
            int hi = Character.digit(limpio.charAt(2 * i), 16);
            int lo = Character.digit(limpio.charAt(2 * i + 1), 16);
            if (hi < 0 || lo < 0)
                throw new IllegalArgumentException("Carácter no hexadecimal en la posición " + (2 * i));
            salida[i] = (byte) ((hi << 4) | lo);
        }
        return salida;
    }
}
