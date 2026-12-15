package criptoimagen.archivos;

import criptoimagen.criptografia.Algoritmo;
import criptoimagen.criptografia.Modo;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public record PaqueteCifrado(Algoritmo algoritmo, Modo modo, Contenido contenido,
                               int ancho, int alto, int canales, String formatoOriginal,
                               long longitudClaro, byte[] iv, byte[] criptograma) {
    private static final byte[] FIRMA = "CRIPTIMG".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    private static final int VERSION = 1;

    public enum Contenido {
        PIXELES("Píxeles RGB"),
        ARCHIVO("Archivo completo");

        private final String etiqueta;

        Contenido(String etiqueta) { this.etiqueta = etiqueta; }

        @Override
        public String toString() { return etiqueta; }
    }

    public PaqueteCifrado {
        iv = iv == null ? new byte[0] : iv;
    }

    public void guardar(Path archivo) throws IOException {
        try (DataOutputStream salida = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(archivo)))) {
            salida.write(FIRMA);
            salida.writeInt(VERSION);
            salida.writeUTF(algoritmo.name());
            salida.writeUTF(modo.name());
            salida.writeUTF(contenido.name());
            salida.writeInt(ancho);
            salida.writeInt(alto);
            salida.writeInt(canales);
            salida.writeUTF(formatoOriginal == null ? "" : formatoOriginal);
            salida.writeLong(longitudClaro);
            salida.writeInt(iv.length);
            salida.write(iv);
            salida.writeLong(criptograma.length);
            salida.write(criptograma);
        }
    }

    public static PaqueteCifrado leer(Path archivo) throws IOException {
        try (DataInputStream entrada = new DataInputStream(new BufferedInputStream(Files.newInputStream(archivo)))) {
            byte[] firma = new byte[FIRMA.length];
            entrada.readFully(firma);
            if (!Arrays.equals(firma, FIRMA)) throw new IOException("No es un archivo cifrado de CriptoImagen");
            int version = entrada.readInt();
            if (version != VERSION) throw new IOException("Versión de archivo no soportada: " + version);
            Algoritmo alg = Algoritmo.valueOf(entrada.readUTF());
            Modo modo = Modo.valueOf(entrada.readUTF());
            Contenido contenido = Contenido.valueOf(entrada.readUTF());
            int w = entrada.readInt(), h = entrada.readInt(), ch = entrada.readInt();
            String formato = entrada.readUTF();
            long longClaro = entrada.readLong();
            int longIv = entrada.readInt();
            if (longIv < 0 || longIv > 1024) throw new IOException("Cabecera dañada (IV)");
            byte[] iv = new byte[longIv];
            entrada.readFully(iv);
            long longCriptograma = entrada.readLong();
            if (longCriptograma < 0 || longCriptograma > Integer.MAX_VALUE - 16) throw new IOException("Cabecera dañada (longitud)");
            byte[] criptograma = new byte[(int) longCriptograma];
            entrada.readFully(criptograma);
            return new PaqueteCifrado(alg, modo, contenido, w, h, ch, formato, longClaro, iv, criptograma);
        }
    }

    public long tamanoArchivo() {
        return FIRMA.length + 4 + 2 + algoritmo.name().length() + 2 + modo.name().length() + 2 + contenido.name().length()
                + 12 + 2 + (formatoOriginal == null ? 0 : formatoOriginal.length()) + 8 + 4 + iv.length + 8 + criptograma.length;
    }
}
