package criptoimagen.imagen;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.Locale;
import java.util.Set;

public final class DatosImagen {
    public static final Set<String> EXTENSIONES_SOPORTADAS = Set.of("bmp", "png", "jpg", "jpeg");

    private final Path ruta;
    private final byte[] bytesArchivo;
    private final BufferedImage imagen;
    private final String nombreFormato;
    private final int canales;
    private byte[] cachePixeles;

    private DatosImagen(Path ruta, byte[] bytesArchivo, BufferedImage imagen, String nombreFormato) {
        this.ruta = ruta;
        this.bytesArchivo = bytesArchivo;
        this.imagen = imagen;
        this.nombreFormato = nombreFormato;
        this.canales = imagen.getColorModel().hasAlpha() ? 4 : 3;
    }

    public static DatosImagen cargar(Path ruta) throws IOException {
        String ext = extensionDe(ruta);
        if (!EXTENSIONES_SOPORTADAS.contains(ext))
            throw new IOException("Formato no soportado: ." + ext + " (use BMP, PNG, JPG o JPEG)");
        byte[] bytes = Files.readAllBytes(ruta);
        String formato = detectarFormato(bytes);
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
        if (img == null) throw new IOException("No se pudo decodificar la imagen (¿archivo dañado o formato CMYK?)");
        return new DatosImagen(ruta, bytes, img, formato != null ? formato : ext.toUpperCase(Locale.ROOT));
    }

    private static String detectarFormato(byte[] bytes) throws IOException {
        try (ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(iis);
            if (lectores.hasNext()) {
                String f = lectores.next().getFormatName().toUpperCase(Locale.ROOT);
                return f.equals("JPG") ? "JPEG" : f;
            }
        }
        return null;
    }

    public static String extensionDe(Path p) {
        String nombre = p.getFileName().toString();
        int punto = nombre.lastIndexOf('.');
        return punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
    }

    public Path ruta() { return ruta; }

    public String nombreArchivo() { return ruta.getFileName().toString(); }

    public String extension() { return extensionDe(ruta); }

    public byte[] bytesArchivo() { return bytesArchivo.clone(); }

    public long tamanoArchivo() { return bytesArchivo.length; }

    public BufferedImage imagen() { return imagen; }

    public int ancho() { return imagen.getWidth(); }

    public int alto() { return imagen.getHeight(); }

    public int canales() { return canales; }

    public String nombreFormato() { return nombreFormato; }

    public boolean conPerdida() { return nombreFormato.equals("JPEG"); }

    public int[] rgba(int x, int y) {
        return rgba(imagen, x, y);
    }

    public static int[] rgba(BufferedImage img, int x, int y) {
        int argb = img.getRGB(x, y);
        return new int[]{(argb >> 16) & 0xFF, (argb >> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF};
    }

    public synchronized byte[] bytesPixeles() {
        if (cachePixeles == null) cachePixeles = aBytesPixeles(imagen, canales);
        return cachePixeles.clone();
    }

    public static byte[] aBytesPixeles(BufferedImage img, int canales) {
        int w = img.getWidth(), h = img.getHeight();
        byte[] salida = new byte[w * h * canales];
        int[] fila = new int[w];
        int k = 0;
        for (int y = 0; y < h; y++) {
            img.getRGB(0, y, w, 1, fila, 0, w);
            for (int x = 0; x < w; x++) {
                int argb = fila[x];
                salida[k++] = (byte) (argb >> 16);
                salida[k++] = (byte) (argb >> 8);
                salida[k++] = (byte) argb;
                if (canales == 4) salida[k++] = (byte) (argb >>> 24);
            }
        }
        return salida;
    }

    public static BufferedImage desdeBytesPixeles(byte[] datos, int ancho, int alto, int canales) {
        BufferedImage img = new BufferedImage(ancho, alto,
                canales == 4 ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        int[] fila = new int[ancho];
        int k = 0;
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                int r = k < datos.length ? datos[k] & 0xFF : 0; k++;
                int g = k < datos.length ? datos[k] & 0xFF : 0; k++;
                int b = k < datos.length ? datos[k] & 0xFF : 0; k++;
                int a = 0xFF;
                if (canales == 4) { a = k < datos.length ? datos[k] & 0xFF : 0xFF; k++; }
                fila[x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
            img.setRGB(0, y, ancho, 1, fila, 0, ancho);
        }
        return img;
    }

    public static BufferedImage visualizar(byte[] datos, int ancho, int alto, int canales) {
        BufferedImage img = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_RGB);
        int[] fila = new int[ancho];
        int k = 0;
        for (int y = 0; y < alto; y++) {
            for (int x = 0; x < ancho; x++) {
                int r = k < datos.length ? datos[k] & 0xFF : 0;
                int g = k + 1 < datos.length ? datos[k + 1] & 0xFF : 0;
                int b = k + 2 < datos.length ? datos[k + 2] & 0xFF : 0;
                k += canales;
                fila[x] = (r << 16) | (g << 8) | b;
            }
            img.setRGB(0, y, ancho, 1, fila, 0, ancho);
        }
        return img;
    }

    public void exportarRgbCsv(Path salida) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(salida, StandardCharsets.UTF_8)) {
            w.write(canales == 4 ? "x,y,R,G,B,A\n" : "x,y,R,G,B\n");
            int[] fila = new int[ancho()];
            StringBuilder sb = new StringBuilder(64);
            for (int y = 0; y < alto(); y++) {
                imagen.getRGB(0, y, ancho(), 1, fila, 0, ancho());
                for (int x = 0; x < ancho(); x++) {
                    int p = fila[x];
                    sb.setLength(0);
                    sb.append(x).append(',').append(y).append(',')
                            .append((p >> 16) & 0xFF).append(',').append((p >> 8) & 0xFF).append(',').append(p & 0xFF);
                    if (canales == 4) sb.append(',').append((p >>> 24) & 0xFF);
                    sb.append('\n');
                    w.write(sb.toString());
                }
            }
        }
    }
}
