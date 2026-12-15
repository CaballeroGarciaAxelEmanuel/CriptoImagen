package criptoimagen.criptografia;

public enum Modo {
    ECB("ECB - Electronic Codebook", false, true),
    CBC("CBC - Cipher Block Chaining", true, true),
    CFB("CFB - Cipher Feedback", true, false);

    private final String descripcion;
    private final boolean requiereIv;
    private final boolean requiereRelleno;

    Modo(String descripcion, boolean requiereIv, boolean requiereRelleno) {
        this.descripcion = descripcion;
        this.requiereIv = requiereIv;
        this.requiereRelleno = requiereRelleno;
    }

    public boolean requiereIv() { return requiereIv; }

    public boolean requiereRelleno() { return requiereRelleno; }

    public String descripcion() { return descripcion; }

    @Override
    public String toString() { return descripcion; }
}
