package criptoimagen.utilidades;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public final class FuncionHash {
    private FuncionHash() { }

    public static String sha256(byte[] datos) {
        return Hexadecimal.codificar(crearCalculadorHash().digest(datos)).toLowerCase();
    }

    public static String sha256(Path archivo) throws IOException {
        MessageDigest md = crearCalculadorHash();
        try (InputStream entrada = Files.newInputStream(archivo)) {
            byte[] bufer = new byte[1 << 16];
            int n;
            while ((n = entrada.read(bufer)) > 0) md.update(bufer, 0, n);
        }
        return Hexadecimal.codificar(md.digest()).toLowerCase();
    }

    private static MessageDigest crearCalculadorHash() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
