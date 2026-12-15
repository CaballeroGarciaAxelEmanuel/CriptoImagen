package criptoimagen.criptografia;

import criptoimagen.utilidades.ObservadorProgreso;

public final class ModosOperacion {
    private ModosOperacion() { }

    public static final class ExcepcionRellenoInvalido extends RuntimeException {
        private final transient byte[] claroCrudo;

        public ExcepcionRellenoInvalido(String mensaje, byte[] claroCrudo) {
            super(mensaje);
            this.claroCrudo = claroCrudo;
        }

        public byte[] claroCrudo() { return claroCrudo; }
    }

    public static byte[] cifrar(CifradorBloque cifrador, Modo modo, byte[] iv, byte[] datos, ObservadorProgreso progreso) {
        int tamBloque = cifrador.tamanoBloque();
        verificarIv(modo, iv, tamBloque);
        return switch (modo) {
            case ECB -> cifrarEcb(cifrador, Relleno.rellenar(datos, tamBloque), progreso);
            case CBC -> cifrarCbc(cifrador, iv, Relleno.rellenar(datos, tamBloque), progreso);
            case CFB -> cfb(cifrador, iv, datos, true, progreso);
        };
    }

    public static byte[] descifrar(CifradorBloque cifrador, Modo modo, byte[] iv, byte[] datos, ObservadorProgreso progreso) {
        int tamBloque = cifrador.tamanoBloque();
        verificarIv(modo, iv, tamBloque);
        if (modo.requiereRelleno() && (datos.length == 0 || datos.length % tamBloque != 0))
            throw new IllegalArgumentException("La longitud del criptograma (" + datos.length
                    + ") no es múltiplo del bloque (" + tamBloque + " bytes)");
        byte[] crudo = switch (modo) {
            case ECB -> descifrarEcb(cifrador, datos, progreso);
            case CBC -> descifrarCbc(cifrador, iv, datos, progreso);
            case CFB -> cfb(cifrador, iv, datos, false, progreso);
        };
        if (!modo.requiereRelleno()) return crudo;
        try {
            return Relleno.quitarRelleno(crudo, tamBloque);
        } catch (IllegalArgumentException e) {
            throw new ExcepcionRellenoInvalido("Relleno PKCS#7 inválido: la llave o el IV no corresponden al criptograma", crudo);
        }
    }

    private static byte[] cifrarEcb(CifradorBloque c, byte[] datos, ObservadorProgreso p) {
        int tamBloque = c.tamanoBloque();
        byte[] salida = new byte[datos.length];
        int bloques = datos.length / tamBloque;
        for (int i = 0; i < bloques; i++) {
            c.cifrarBloque(datos, i * tamBloque, salida, i * tamBloque);
            notificarAvance(i, bloques, p);
        }
        return salida;
    }

    private static byte[] descifrarEcb(CifradorBloque c, byte[] datos, ObservadorProgreso p) {
        int tamBloque = c.tamanoBloque();
        byte[] salida = new byte[datos.length];
        int bloques = datos.length / tamBloque;
        for (int i = 0; i < bloques; i++) {
            c.descifrarBloque(datos, i * tamBloque, salida, i * tamBloque);
            notificarAvance(i, bloques, p);
        }
        return salida;
    }

    private static byte[] cifrarCbc(CifradorBloque c, byte[] iv, byte[] datos, ObservadorProgreso p) {
        int tamBloque = c.tamanoBloque();
        byte[] salida = new byte[datos.length];
        byte[] anterior = iv.clone();
        byte[] bufer = new byte[tamBloque];
        int bloques = datos.length / tamBloque;
        for (int i = 0; i < bloques; i++) {
            int desp = i * tamBloque;
            for (int j = 0; j < tamBloque; j++) bufer[j] = (byte) (datos[desp + j] ^ anterior[j]);
            c.cifrarBloque(bufer, 0, salida, desp);
            System.arraycopy(salida, desp, anterior, 0, tamBloque);
            notificarAvance(i, bloques, p);
        }
        return salida;
    }

    private static byte[] descifrarCbc(CifradorBloque c, byte[] iv, byte[] datos, ObservadorProgreso p) {
        int tamBloque = c.tamanoBloque();
        byte[] salida = new byte[datos.length];
        byte[] bufer = new byte[tamBloque];
        int bloques = datos.length / tamBloque;
        for (int i = 0; i < bloques; i++) {
            int desp = i * tamBloque;
            c.descifrarBloque(datos, desp, bufer, 0);
            for (int j = 0; j < tamBloque; j++) {
                byte anterior = (i == 0) ? iv[j] : datos[desp - tamBloque + j];
                salida[desp + j] = (byte) (bufer[j] ^ anterior);
            }
            notificarAvance(i, bloques, p);
        }
        return salida;
    }

    private static byte[] cfb(CifradorBloque c, byte[] iv, byte[] datos, boolean cifrar, ObservadorProgreso p) {
        int tamBloque = c.tamanoBloque();
        byte[] salida = new byte[datos.length];
        byte[] registro = iv.clone();
        byte[] flujoLlave = new byte[tamBloque];
        int bloques = (datos.length + tamBloque - 1) / tamBloque;
        for (int i = 0; i < bloques; i++) {
            int desp = i * tamBloque;
            int longitud = Math.min(tamBloque, datos.length - desp);
            c.cifrarBloque(registro, 0, flujoLlave, 0);
            for (int j = 0; j < longitud; j++) salida[desp + j] = (byte) (datos[desp + j] ^ flujoLlave[j]);
            byte[] bloqueCifrado = cifrar ? salida : datos;
            System.arraycopy(bloqueCifrado, desp, registro, 0, longitud);
            notificarAvance(i, bloques, p);
        }
        return salida;
    }

    private static void verificarIv(Modo modo, byte[] iv, int tamBloque) {
        if (modo.requiereIv() && (iv == null || iv.length != tamBloque))
            throw new IllegalArgumentException("El modo " + modo.name() + " requiere un IV de " + tamBloque + " bytes");
    }

    private static void notificarAvance(int i, int total, ObservadorProgreso p) {
        int paso = Math.max(1, total / 100);
        if (i % paso == 0 || i == total - 1) p.progreso((int) (100L * (i + 1) / total));
    }
}
