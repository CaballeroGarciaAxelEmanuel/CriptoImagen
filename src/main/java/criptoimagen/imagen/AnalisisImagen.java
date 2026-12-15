package criptoimagen.imagen;

public final class AnalisisImagen {
    private AnalisisImagen() { }

    public static int[] dimensionesCuadradas(int cantidadBytes) {
        int pixeles = Math.max(1, (cantidadBytes + 2) / 3);
        int lado = (int) Math.ceil(Math.sqrt(pixeles));
        int alto = (pixeles + lado - 1) / lado;
        return new int[]{lado, Math.max(1, alto)};
    }
}
