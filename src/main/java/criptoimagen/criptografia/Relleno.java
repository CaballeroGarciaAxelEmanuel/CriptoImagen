package criptoimagen.criptografia;

public final class Relleno {
    private Relleno() { }

    public static byte[] rellenar(byte[] datos, int tamanoBloque) {
        if (tamanoBloque < 1 || tamanoBloque > 255) throw new IllegalArgumentException("Tamaño de bloque inválido para PKCS#7");
        int longRelleno = tamanoBloque - (datos.length % tamanoBloque);
        byte[] salida = new byte[datos.length + longRelleno];
        System.arraycopy(datos, 0, salida, 0, datos.length);
        for (int i = datos.length; i < salida.length; i++) salida[i] = (byte) longRelleno;
        return salida;
    }

    public static byte[] quitarRelleno(byte[] datos, int tamanoBloque) {
        if (datos.length == 0 || datos.length % tamanoBloque != 0)
            throw new IllegalArgumentException("Longitud inválida para quitar el relleno");
        int longRelleno = datos[datos.length - 1] & 0xFF;
        if (longRelleno < 1 || longRelleno > tamanoBloque) throw new IllegalArgumentException("Relleno inválido");
        for (int i = datos.length - longRelleno; i < datos.length; i++)
            if ((datos[i] & 0xFF) != longRelleno) throw new IllegalArgumentException("Relleno inválido");
        byte[] salida = new byte[datos.length - longRelleno];
        System.arraycopy(datos, 0, salida, 0, salida.length);
        return salida;
    }
}
