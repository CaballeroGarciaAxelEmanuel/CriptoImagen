package criptoimagen.llaves;

import criptoimagen.criptografia.AES;
import criptoimagen.criptografia.DES;
import criptoimagen.criptografia.Hill;
import criptoimagen.criptografia.RSA;
import criptoimagen.matematicas.TeoriaNumeros;
import criptoimagen.utilidades.Hexadecimal;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public final class ValidadorLlaves {
    private ValidadorLlaves() { }

    public enum Nivel { OK, AVISO, ERROR }

    public record Comprobacion(Nivel nivel, String mensaje) {
        @Override
        public String toString() {
            String etiquetaNivel = switch (nivel) {
                case OK -> "[OK]   ";
                case AVISO -> "[AVISO]";
                case ERROR -> "[ERROR]";
            };
            return etiquetaNivel + " " + mensaje;
        }
    }

    public record Resultado(List<Comprobacion> comprobaciones) {
        public boolean esValida() { return comprobaciones.stream().noneMatch(c -> c.nivel() == Nivel.ERROR); }

        public String informe() {
            StringBuilder sb = new StringBuilder();
            for (Comprobacion c : comprobaciones) sb.append(c).append('\n');
            sb.append(esValida() ? "=> Llave VÁLIDA" : "=> Llave NO VÁLIDA");
            return sb.toString();
        }
    }

    public static Resultado validar(Llave llave) {
        List<Comprobacion> c = new ArrayList<>();
        switch (llave) {
            case LlaveSimetrica ls when ls.algoritmo() == criptoimagen.criptografia.Algoritmo.DES -> validarDes(ls.bytes(), c);
            case LlaveSimetrica ls -> validarAes(ls.bytes(), c);
            case LlaveHill lh -> validarHill(lh.matriz(), c);
            case ParLlavesRsa lr -> validarRsa(lr, c);
        }
        return new Resultado(c);
    }

    private static void validarDes(byte[] k, List<Comprobacion> c) {
        if (k.length != 8) {
            c.add(new Comprobacion(Nivel.ERROR, "La llave DES debe medir 8 bytes (64 bits); mide " + k.length));
            return;
        }
        c.add(new Comprobacion(Nivel.OK, "Longitud: 64 bits (56 bits efectivos + 8 de paridad)"));
        if (DES.tieneParidadImpar(k)) c.add(new Comprobacion(Nivel.OK, "Paridad impar correcta en los 8 bytes"));
        else c.add(new Comprobacion(Nivel.AVISO, "Paridad incorrecta (DES ignora esos bits; sugerida: "
                + Hexadecimal.codificar(DES.ajustarParidad(k)) + ")"));
        if (DES.esDebil(k)) c.add(new Comprobacion(Nivel.ERROR, "Llave DÉBIL: todas las subllaves son iguales y E_K(E_K(x)) = x"));
        else if (DES.esSemidebil(k)) c.add(new Comprobacion(Nivel.AVISO, "Llave SEMIDÉBIL: existe K' tal que E_K'(E_K(x)) = x"));
        else c.add(new Comprobacion(Nivel.OK, "No es una llave débil ni semidébil"));
        verificarEntropiaBaja(k, c);
        c.add(new Comprobacion(Nivel.AVISO, "DES (56 bits) es vulnerable a búsqueda exhaustiva; úsese solo con fines académicos"));
    }

    private static void validarAes(byte[] k, List<Comprobacion> c) {
        if (k.length != 16 && k.length != 24 && k.length != 32) {
            c.add(new Comprobacion(Nivel.ERROR, "La llave AES debe medir 16, 24 o 32 bytes; mide " + k.length));
            return;
        }
        AES aes = new AES(k);
        c.add(new Comprobacion(Nivel.OK, "Longitud: " + k.length * 8 + " bits -> " + aes.rondas() + " rondas"));
        verificarEntropiaBaja(k, c);
    }

    private static void verificarEntropiaBaja(byte[] k, List<Comprobacion> c) {
        boolean todosIguales = true;
        for (byte b : k) if (b != k[0]) { todosIguales = false; break; }
        if (todosIguales) c.add(new Comprobacion(Nivel.AVISO, "Todos los bytes de la llave son iguales (llave trivial)"));
    }

    private static void validarHill(int[][] m, List<Comprobacion> c) {
        int n = m.length;
        for (int[] fila : m) {
            if (fila.length != n) {
                c.add(new Comprobacion(Nivel.ERROR, "La matriz debe ser cuadrada"));
                return;
            }
        }
        if (n < 2) {
            c.add(new Comprobacion(Nivel.ERROR, "La matriz debe ser al menos de 2x2"));
            return;
        }
        if (n > 255) {
            c.add(new Comprobacion(Nivel.ERROR, "El orden máximo es 255 (relleno PKCS#7)"));
            return;
        }
        c.add(new Comprobacion(Nivel.OK, "Matriz cuadrada de " + n + "x" + n + " (bloque de " + n + " bytes)"));
        boolean enRango = true;
        for (int[] fila : m) for (int v : fila) if (v < 0 || v > 255) enRango = false;
        if (!enRango) c.add(new Comprobacion(Nivel.AVISO, "Hay valores fuera de 0..255; se reducen módulo 256"));
        int det = Hill.determinante(m);
        int g = (int) TeoriaNumeros.mcd(det, 256);
        if (g != 1) {
            c.add(new Comprobacion(Nivel.ERROR, "det(K) mod 256 = " + det + ", mcd(det, 256) = " + g
                    + " -> la matriz NO es invertible en Z_256 (el determinante debe ser impar)"));
            return;
        }
        int detInv = TeoriaNumeros.inversoModular(det, 256);
        c.add(new Comprobacion(Nivel.OK, "det(K) mod 256 = " + det + " (impar), det^-1 mod 256 = " + detInv));
        int[][] inv = Hill.inversa(m);
        boolean identidad = Hill.esIdentidad(Hill.multiplicar(m, inv));
        c.add(new Comprobacion(identidad ? Nivel.OK : Nivel.ERROR, "Verificación K · K^-1 = I (mod 256): " + (identidad ? "correcta" : "falla")));
        if (Hill.esIdentidad(m)) c.add(new Comprobacion(Nivel.ERROR, "K es la identidad: el criptograma sería igual al claro"));
        int ceros = 0;
        for (int[] fila : m) for (int v : fila) if (Math.floorMod(v, 256) == 0) ceros++;
        if (ceros > n * n / 2) c.add(new Comprobacion(Nivel.AVISO, "Muchos ceros en la matriz: poca difusión entre bytes del bloque"));
        c.add(new Comprobacion(Nivel.AVISO, "Hill es lineal: con n bloques conocidos (texto claro, cifrado) se recupera K"));
    }

    private static void validarRsa(ParLlavesRsa k, List<Comprobacion> c) {
        SecureRandom aleatorio = new SecureRandom();
        BigInteger n = k.n(), e = k.e();
        c.add(new Comprobacion(Nivel.OK, "Módulo n de " + n.bitLength() + " bits (bloque claro " + RSA.tamanoBloqueClaro(n)
                + " bytes, bloque cifrado " + RSA.tamanoBloqueCifrado(n) + " bytes)"));
        if (n.bitLength() < 64) {
            c.add(new Comprobacion(Nivel.ERROR, "El módulo es demasiado pequeño para cifrar bloques de bytes"));
            return;
        }
        if (n.bitLength() < 2048) c.add(new Comprobacion(Nivel.AVISO, "Se recomiendan al menos 2048 bits para uso real"));
        if (e.compareTo(BigInteger.ONE) <= 0 || !e.testBit(0))
            c.add(new Comprobacion(Nivel.ERROR, "e debe ser impar y mayor que 1"));
        else c.add(new Comprobacion(Nivel.OK, "e = " + e + " es impar y mayor que 1"));

        if (k.p() != null && k.q() != null) {
            BigInteger p = k.p(), q = k.q();
            boolean pEsPrimo = TeoriaNumeros.esProbablePrimo(p, 40, aleatorio);
            boolean qEsPrimo = TeoriaNumeros.esProbablePrimo(q, 40, aleatorio);
            c.add(new Comprobacion(pEsPrimo ? Nivel.OK : Nivel.ERROR, "p es primo (Miller-Rabin, 40 rondas): " + (pEsPrimo ? "sí" : "NO")));
            c.add(new Comprobacion(qEsPrimo ? Nivel.OK : Nivel.ERROR, "q es primo (Miller-Rabin, 40 rondas): " + (qEsPrimo ? "sí" : "NO")));
            if (p.equals(q)) c.add(new Comprobacion(Nivel.ERROR, "p y q no deben ser iguales"));
            boolean producto = p.multiply(q).equals(n);
            c.add(new Comprobacion(producto ? Nivel.OK : Nivel.ERROR, "n = p · q: " + (producto ? "correcto" : "NO coincide")));
            BigInteger phi = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));
            BigInteger g = TeoriaNumeros.mcd(e, phi);
            c.add(new Comprobacion(g.equals(BigInteger.ONE) ? Nivel.OK : Nivel.ERROR, "mcd(e, φ(n)) = " + g));
            if (k.d() != null) {
                BigInteger lambda = phi.divide(TeoriaNumeros.mcd(p.subtract(BigInteger.ONE), q.subtract(BigInteger.ONE)));
                boolean inversa = e.multiply(k.d()).mod(lambda).equals(BigInteger.ONE);
                c.add(new Comprobacion(inversa ? Nivel.OK : Nivel.ERROR, "e · d ≡ 1 (mod λ(n)): " + (inversa ? "correcto" : "falla")));
            }
        } else {
            c.add(new Comprobacion(Nivel.AVISO, "Sin p y q no se puede verificar la estructura de n (se omite)"));
        }
        if (k.d() == null) {
            c.add(new Comprobacion(Nivel.AVISO, "Solo llave pública: permite cifrar, pero no descifrar"));
            return;
        }
        BigInteger m = new BigInteger(n.bitLength() - 2, aleatorio);
        BigInteger regreso = RSA.descifrarNumero(RSA.cifrarNumero(m, e, n), k);
        boolean ok = regreso.equals(m);
        c.add(new Comprobacion(ok ? Nivel.OK : Nivel.ERROR, "Prueba (m^e)^d mod n = m con m aleatorio: " + (ok ? "correcta" : "falla")));
    }
}
