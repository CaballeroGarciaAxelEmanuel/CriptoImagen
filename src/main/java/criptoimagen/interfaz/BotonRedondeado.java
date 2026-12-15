package criptoimagen.interfaz;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public final class BotonRedondeado extends JButton {
    public enum Variante {
        PRIMARIO,
        ACENTO,
        SECUNDARIO
    }

    private final Variante variante;
    private boolean encima;

    public BotonRedondeado(String texto, Variante variante) {
        super(texto);
        this.variante = variante;
        setFont(Tema.fuente(variante == Variante.SECUNDARIO ? Font.PLAIN : Font.BOLD, 13f));
        setFocusPainted(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { encima = true; repaint(); }

            @Override
            public void mouseExited(MouseEvent e) { encima = false; repaint(); }
        });
    }

    public BotonRedondeado grande() {
        setFont(Tema.fuente(Font.BOLD, 14.5f));
        return this;
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int h = getFont().getSize2D() > 14 ? 42 : 34;
        return new Dimension(fm.stringWidth(getText()) + 28, h);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int w = getWidth(), h = getHeight();
        boolean presionado = getModel().isPressed() && getModel().isArmed();
        boolean habilitado = isEnabled();
        Color colorRelleno, texto, borde = null;
        switch (variante) {
            case PRIMARIO -> {
                colorRelleno = !habilitado ? new Color(0xB9C6DD) : presionado ? Tema.AZUL_PRESIONADO : encima ? Tema.AZUL_RESALTADO : Tema.AZUL;
                texto = Color.WHITE;
            }
            case ACENTO -> {
                colorRelleno = !habilitado ? new Color(0xD8B9C4) : presionado ? Tema.GRANA_PRESIONADO : encima ? Tema.GRANA_RESALTADO : Tema.GRANA;
                texto = Color.WHITE;
            }
            default -> {
                colorRelleno = !habilitado ? Tema.FONDO : presionado ? new Color(0xD5E2F8) : encima ? Tema.AZUL_SUAVE : Color.WHITE;
                texto = habilitado ? Tema.AZUL_MARINO : new Color(0xA3ADBF);
                borde = habilitado && encima ? new Color(0x9DB6E3) : Tema.BORDE;
            }
        }
        g2.setColor(colorRelleno);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 10, 10);
        if (borde != null) {
            g2.setColor(borde);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 10, 10);
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        String etiqueta = getText();
        int disponible = w - 12;
        if (fm.stringWidth(etiqueta) > disponible) {
            while (etiqueta.length() > 1 && fm.stringWidth(etiqueta + "…") > disponible) etiqueta = etiqueta.substring(0, etiqueta.length() - 1);
            etiqueta = etiqueta + "…";
        }
        g2.setColor(texto);
        g2.drawString(etiqueta, (w - fm.stringWidth(etiqueta)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}
