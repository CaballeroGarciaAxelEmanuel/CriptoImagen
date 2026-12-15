package criptoimagen.llaves;

import criptoimagen.criptografia.Algoritmo;
import criptoimagen.utilidades.Hexadecimal;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CodificadorLlaves {
    private static final String ENCABEZADO = "# CriptoImagen - archivo de llave";

    private CodificadorLlaves() { }

    public record ArchivoLlave(Algoritmo algoritmo, Llave llave) { }

    public static String aTexto(Llave llave) {
        return switch (llave) {
            case LlaveSimetrica ls -> Hexadecimal.codificar(ls.bytes());
            case LlaveHill lh -> {
                StringBuilder sb = new StringBuilder();
                for (int[] fila : lh.matriz()) {
                    for (int j = 0; j < fila.length; j++) {
                        if (j > 0) sb.append(' ');
                        sb.append(String.format("%3d", fila[j]));
                    }
                    sb.append('\n');
                }
                yield sb.toString().stripTrailing();
            }
            case ParLlavesRsa lr -> {
                StringBuilder sb = new StringBuilder();
                sb.append("n = ").append(hex(lr.n())).append('\n');
                sb.append("e = ").append(hex(lr.e())).append('\n');
                if (lr.d() != null) sb.append("d = ").append(hex(lr.d())).append('\n');
                if (lr.p() != null) sb.append("p = ").append(hex(lr.p())).append('\n');
                if (lr.q() != null) sb.append("q = ").append(hex(lr.q())).append('\n');
                yield sb.toString().stripTrailing();
            }
        };
    }

    public static Llave desdeTexto(Algoritmo algoritmo, String texto) {
        String cuerpo = quitarComentarios(texto);
        if (cuerpo.isBlank()) throw new IllegalArgumentException("No hay llave: genere una o escríbala");
        return switch (algoritmo) {
            case DES, AES -> new LlaveSimetrica(algoritmo, Hexadecimal.decodificar(cuerpo));
            case HILL -> new LlaveHill(interpretarMatriz(cuerpo));
            case RSA -> interpretarRsa(cuerpo);
        };
    }

    private static int[][] interpretarMatriz(String cuerpo) {
        List<int[]> filas = new ArrayList<>();
        for (String linea : cuerpo.split("\\R")) {
            String t = linea.trim().replaceAll("[\\[\\];]", " ").trim();
            if (t.isEmpty()) continue;
            String[] partes = t.split("[\\s,]+");
            int[] fila = new int[partes.length];
            for (int i = 0; i < partes.length; i++) {
                try {
                    fila[i] = Integer.parseInt(partes[i]);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Valor no numérico en la matriz: '" + partes[i] + "'");
                }
            }
            filas.add(fila);
        }
        int n = filas.size();
        for (int[] r : filas)
            if (r.length != n)
                throw new IllegalArgumentException("La matriz debe ser cuadrada: hay " + n + " filas y una fila con " + r.length + " columnas");
        return filas.toArray(new int[0][]);
    }

    private static ParLlavesRsa interpretarRsa(String cuerpo) {
        Map<String, BigInteger> v = new HashMap<>();
        for (String linea : cuerpo.split("\\R")) {
            String t = linea.trim();
            if (t.isEmpty()) continue;
            int sonIguales = t.indexOf('=');
            if (sonIguales < 0) throw new IllegalArgumentException("Línea RSA inválida (se esperaba 'nombre = valor'): " + t);
            String nombre = t.substring(0, sonIguales).trim().toLowerCase(Locale.ROOT);
            String valor = t.substring(sonIguales + 1).trim().replace("0x", "").replaceAll("\\s", "");
            try {
                v.put(nombre, new BigInteger(valor, 16));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Valor hexadecimal inválido para '" + nombre + "'");
            }
        }
        if (!v.containsKey("n") || !v.containsKey("e"))
            throw new IllegalArgumentException("La llave RSA debe incluir al menos n y e");
        return ParLlavesRsa.crear(v.get("n"), v.get("e"), v.get("d"), v.get("p"), v.get("q"));
    }

    public static void guardar(Path archivo, Llave llave) throws IOException {
        String contenidoTexto = ENCABEZADO + "\n# " + llave.resumen() + "\nALGORITMO=" + llave.algoritmo().name() + "\n" + aTexto(llave) + "\n";
        Files.writeString(archivo, contenidoTexto, StandardCharsets.UTF_8);
    }

    public static ArchivoLlave cargar(Path archivo) throws IOException {
        String contenidoTexto = Files.readString(archivo, StandardCharsets.UTF_8);
        Algoritmo alg = null;
        StringBuilder cuerpo = new StringBuilder();
        for (String linea : contenidoTexto.split("\\R")) {
            String t = linea.trim();
            if (t.toUpperCase(Locale.ROOT).startsWith("ALGORITMO=")) {
                alg = Algoritmo.valueOf(t.substring("ALGORITMO=".length()).trim().toUpperCase(Locale.ROOT));
            } else {
                cuerpo.append(linea).append('\n');
            }
        }
        if (alg == null) throw new IllegalArgumentException("El archivo no indica el algoritmo (línea ALGORITMO=...)");
        return new ArchivoLlave(alg, desdeTexto(alg, cuerpo.toString()));
    }

    private static String quitarComentarios(String texto) {
        StringBuilder sb = new StringBuilder();
        for (String linea : texto.split("\\R")) {
            if (linea.trim().startsWith("#")) continue;
            sb.append(linea).append('\n');
        }
        return sb.toString().trim();
    }

    private static String hex(BigInteger v) { return v.toString(16).toUpperCase(Locale.ROOT); }
}
