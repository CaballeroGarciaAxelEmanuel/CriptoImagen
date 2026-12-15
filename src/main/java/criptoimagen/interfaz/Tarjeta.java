package criptoimagen.interfaz;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;

public final class Tarjeta extends JPanel {
    private final JPanel cuerpo = new JPanel();

    public Tarjeta(String paso, String titulo) {
        super(new BorderLayout(0, 8));
        setOpaque(false);
        setBorder(Tema.margen(12, 14, 14, 14));
        JPanel encabezado = new JPanel(new BorderLayout(10, 0));
        encabezado.setOpaque(false);
        if (paso != null) encabezado.add(new InsigniaPaso(paso), BorderLayout.WEST);
        JLabel t = new JLabel(titulo);
        t.setFont(Tema.fuente(Font.BOLD, 14.5f));
        t.setForeground(Tema.AZUL_MARINO);
        encabezado.add(t, BorderLayout.CENTER);
        add(encabezado, BorderLayout.NORTH);
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        add(cuerpo, BorderLayout.CENTER);
        setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    public Tarjeta elemento(JComponent c, int espacioAntes) {
        if (cuerpo.getComponentCount() > 0 && espacioAntes > 0) cuerpo.add(javax.swing.Box.createVerticalStrut(espacioAntes));
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        cuerpo.add(c);
        return this;
    }

    public Tarjeta elemento(JComponent c) { return elemento(c, 8); }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int w = getWidth(), h = getHeight();
        g2.setColor(new Color(10, 31, 68, 14));
        g2.fillRoundRect(1, 3, w - 2, h - 3, 16, 16);
        g2.setColor(Tema.TARJETA);
        g2.fillRoundRect(0, 0, w - 1, h - 3, 16, 16);
        g2.setColor(Tema.BORDE);
        g2.drawRoundRect(0, 0, w - 1, h - 3, 16, 16);
        g2.dispose();
    }

    private static final class InsigniaPaso extends JComponent {
        private final String texto;

        InsigniaPaso(String texto) {
            this.texto = texto;
            setPreferredSize(new Dimension(26, 26));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Tema.suavizar(g);
            int s = 24, y = (getHeight() - s) / 2;
            g2.setPaint(new GradientPaint(0, y, Tema.AZUL, s, y + s, Tema.GRANA));
            g2.fillOval(0, y, s, s);
            g2.setColor(Color.WHITE);
            g2.setFont(Tema.fuente(Font.BOLD, 12.5f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(texto, (s - fm.stringWidth(texto)) / 2, y + (s - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }
}
