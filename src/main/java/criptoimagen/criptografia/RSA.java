package criptoimagen.criptografia;

import criptoimagen.llaves.ParLlavesRsa;
import criptoimagen.matematicas.TeoriaNumeros;
import criptoimagen.utilidades.ObservadorProgreso;

import java.math.BigInteger;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

public final class RSA {
    private static volatile boolean potenciaPropia = false;

    private RSA() { }

    public static void usarPotenciaPropia(boolean valor) { potenciaPropia = valor; }

    public static boolean usaPotenciaPropia() { return potenciaPropia; }

    private static BigInteger potencia(BigInteger b, BigInteger e, BigInteger m) {
        return potenciaPropia ? TeoriaNumeros.potenciaModular(b, e, m) : b.modPow(e, m);
    }

    public static int tamanoBloqueClaro(BigInteger n) { return bytesModulo(n) - 1; }

    public static int tamanoBloqueCifrado(BigInteger n) { return bytesModulo(n); }

    public static int bytesModulo(BigInteger n) { return (n.bitLength() + 7) / 8; }

    public static BigInteger cifrarNumero(BigInteger m, BigInteger e, BigInteger n) {
        return potencia(m, e, n);
    }

    public static BigInteger descifrarNumero(BigInteger c, ParLlavesRsa llave) {
        if (llave.tieneCrt()) {
            BigInteger m1 = potencia(c.mod(llave.p()), llave.dP(), llave.p());
            BigInteger m2 = potencia(c.mod(llave.q()), llave.dQ(), llave.q());
            BigInteger h = llave.qInv().multiply(m1.subtract(m2)).mod(llave.p());
            return m2.add(h.multiply(llave.q()));
        }
        return potencia(c, llave.d(), llave.n());
    }

    public static byte[] cifrar(byte[] datos, ParLlavesRsa llave, ObservadorProgreso progreso) {
        int tamEntrada = tamanoBloqueClaro(llave.n());
        int tamSalida = tamanoBloqueCifrado(llave.n());
        int bloques = Math.max(1, (datos.length + tamEntrada - 1) / tamEntrada);
        byte[] resultado = new byte[bloques * tamSalida];
        AtomicInteger completados = new AtomicInteger();
        IntStream.range(0, bloques).parallel().forEach(i -> {
            int inicio = i * tamEntrada;
            int longitud = Math.min(tamEntrada, datos.length - inicio);
            byte[] fragmento = new byte[tamEntrada];
            if (longitud > 0) System.arraycopy(datos, inicio, fragmento, 0, longitud);
            BigInteger m = new BigInteger(1, fragmento);
            BigInteger c = cifrarNumero(m, llave.e(), llave.n());
            escribirFijo(c, resultado, i * tamSalida, tamSalida);
            notificarAvance(completados, bloques, progreso);
        });
        return resultado;
    }

    public static byte[] descifrar(byte[] criptograma, ParLlavesRsa llave, int longitudOriginal, ObservadorProgreso progreso) {
        if (!llave.esPrivada()) throw new IllegalArgumentException("Se requiere la llave privada (d) para descifrar");
        int tamEntrada = tamanoBloqueCifrado(llave.n());
        int tamSalida = tamanoBloqueClaro(llave.n());
        if (criptograma.length % tamEntrada != 0)
            throw new IllegalArgumentException("La longitud del criptograma no es múltiplo del tamaño de bloque RSA ("
                    + tamEntrada + " bytes). ¿La llave corresponde al archivo?");
        int bloques = criptograma.length / tamEntrada;
        byte[] claro = new byte[bloques * tamSalida];
        AtomicInteger completados = new AtomicInteger();
        IntStream.range(0, bloques).parallel().forEach(i -> {
            byte[] fragmento = new byte[tamEntrada];
            System.arraycopy(criptograma, i * tamEntrada, fragmento, 0, tamEntrada);
            BigInteger c = new BigInteger(1, fragmento);
            if (c.compareTo(llave.n()) >= 0)
                throw new IllegalArgumentException("Bloque cifrado mayor que n: la llave no corresponde a los datos");
            BigInteger m = descifrarNumero(c, llave);
            escribirFijo(m.mod(BigInteger.ONE.shiftLeft(8 * tamSalida)), claro, i * tamSalida, tamSalida);
            notificarAvance(completados, bloques, progreso);
        });
        if (longitudOriginal > claro.length)
            throw new IllegalArgumentException("Longitud original inválida");
        byte[] resultado = new byte[longitudOriginal];
        System.arraycopy(claro, 0, resultado, 0, longitudOriginal);
        return resultado;
    }

    private static void escribirFijo(BigInteger v, byte[] destino, int desp, int longitud) {
        byte[] crudo = v.toByteArray();
        int copia = Math.min(crudo.length, longitud);
        System.arraycopy(crudo, crudo.length - copia, destino, desp + longitud - copia, copia);
    }

    private static void notificarAvance(AtomicInteger completados, int total, ObservadorProgreso progreso) {
        int d = completados.incrementAndGet();
        int paso = Math.max(1, total / 100);
        if (d % paso == 0 || d == total) progreso.progreso((int) (100L * d / total));
    }
}
