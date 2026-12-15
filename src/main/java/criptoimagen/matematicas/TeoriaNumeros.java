package criptoimagen.matematicas;

import java.math.BigInteger;
import java.security.SecureRandom;

public final class TeoriaNumeros {
    private static final BigInteger DOS = BigInteger.TWO;

    private static final int[] PRIMOS_PEQUENOS = criba(2000);

    private TeoriaNumeros() { }

    public static BigInteger mcd(BigInteger a, BigInteger b) {
        a = a.abs();
        b = b.abs();
        while (b.signum() != 0) {
            BigInteger r = a.mod(b);
            a = b;
            b = r;
        }
        return a;
    }

    public static long mcd(long a, long b) {
        a = Math.abs(a);
        b = Math.abs(b);
        while (b != 0) {
            long r = a % b;
            a = b;
            b = r;
        }
        return a;
    }

    public static BigInteger[] euclidesExtendido(BigInteger a, BigInteger b) {
        BigInteger rAnterior = a, r = b;
        BigInteger sAnterior = BigInteger.ONE, s = BigInteger.ZERO;
        BigInteger tAnterior = BigInteger.ZERO, t = BigInteger.ONE;
        while (r.signum() != 0) {
            BigInteger q = rAnterior.divide(r);
            BigInteger tmp;
            tmp = r; r = rAnterior.subtract(q.multiply(r)); rAnterior = tmp;
            tmp = s; s = sAnterior.subtract(q.multiply(s)); sAnterior = tmp;
            tmp = t; t = tAnterior.subtract(q.multiply(t)); tAnterior = tmp;
        }
        return new BigInteger[]{rAnterior, sAnterior, tAnterior};
    }

    public static BigInteger inversoModular(BigInteger a, BigInteger m) {
        BigInteger[] egcd = euclidesExtendido(a.mod(m), m);
        if (!egcd[0].equals(BigInteger.ONE))
            throw new ArithmeticException("No existe inverso: mcd(" + a + ", m) != 1");
        return egcd[1].mod(m);
    }

    public static int inversoModular(int a, int m) {
        int rAnterior = Math.floorMod(a, m), r = m, sAnterior = 1, s = 0;
        while (r != 0) {
            int q = rAnterior / r, tmp;
            tmp = r; r = rAnterior - q * r; rAnterior = tmp;
            tmp = s; s = sAnterior - q * s; sAnterior = tmp;
        }
        if (rAnterior != 1) throw new ArithmeticException("No existe inverso de " + a + " módulo " + m);
        return Math.floorMod(sAnterior, m);
    }

    public static BigInteger potenciaModular(BigInteger base, BigInteger exp, BigInteger m) {
        if (m.equals(BigInteger.ONE)) return BigInteger.ZERO;
        if (exp.signum() < 0) throw new ArithmeticException("Exponente negativo");
        BigInteger resultado = BigInteger.ONE;
        BigInteger b = base.mod(m);
        for (int i = exp.bitLength() - 1; i >= 0; i--) {
            resultado = resultado.multiply(resultado).mod(m);
            if (exp.testBit(i)) resultado = resultado.multiply(b).mod(m);
        }
        return resultado;
    }

    public static boolean esProbablePrimo(BigInteger n, int rondas, SecureRandom aleatorio) {
        if (n.compareTo(DOS) < 0) return false;
        for (int p : PRIMOS_PEQUENOS) {
            BigInteger bp = BigInteger.valueOf(p);
            if (n.equals(bp)) return true;
            if (n.mod(bp).signum() == 0) return false;
        }
        BigInteger nMenos1 = n.subtract(BigInteger.ONE);
        int s = nMenos1.getLowestSetBit();
        BigInteger d = nMenos1.shiftRight(s);
        for (int i = 0; i < rondas; i++) {
            BigInteger a;
            do {
                a = new BigInteger(n.bitLength(), aleatorio);
            } while (a.compareTo(DOS) < 0 || a.compareTo(n.subtract(DOS)) > 0);
            BigInteger x = potenciaModular(a, d, n);
            if (x.equals(BigInteger.ONE) || x.equals(nMenos1)) continue;
            boolean compuesto = true;
            for (int r = 1; r < s; r++) {
                x = x.multiply(x).mod(n);
                if (x.equals(nMenos1)) { compuesto = false; break; }
            }
            if (compuesto) return false;
        }
        return true;
    }

    public static BigInteger generarPrimo(int bits, SecureRandom aleatorio) {
        while (true) {
            BigInteger candidato = new BigInteger(bits, aleatorio)
                    .setBit(bits - 1).setBit(bits - 2)
                    .setBit(0);
            if (esProbablePrimo(candidato, 40, aleatorio)) return candidato;
        }
    }

    private static int[] criba(int limite) {
        boolean[] compuesto = new boolean[limite + 1];
        int cuenta = 0;
        for (int i = 2; i <= limite; i++) {
            if (!compuesto[i]) {
                cuenta++;
                for (long j = (long) i * i; j <= limite; j += i) compuesto[(int) j] = true;
            }
        }
        int[] primos = new int[cuenta];
        for (int i = 2, k = 0; i <= limite; i++) if (!compuesto[i]) primos[k++] = i;
        return primos;
    }
}
