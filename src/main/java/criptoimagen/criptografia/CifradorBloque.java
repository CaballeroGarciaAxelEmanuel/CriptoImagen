package criptoimagen.criptografia;

public interface CifradorBloque {
    int tamanoBloque();

    void cifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida);

    void descifrarBloque(byte[] entrada, int despEntrada, byte[] salida, int despSalida);

    String nombre();
}
