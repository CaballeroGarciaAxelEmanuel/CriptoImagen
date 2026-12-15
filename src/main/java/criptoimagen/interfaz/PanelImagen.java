package criptoimagen.interfaz;

import javax.swing.ImageIcon;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.BiConsumer;

public final class PanelImagen extends JPanel {
    private final String titulo;
    private final Color acento;
    private BufferedImage imagen;
    private String marcador;
    private String pie = "";
    private String insignia;
    private Color colorInsignia;
    private BiConsumer<Integer, Integer> oyenteCursor = (x, y) -> { };
    private Rectangle dibujada = new Rectangle();
    private Punto puntoCursor;

    private record Punto(int x, int y) { }

    public PanelImagen(String titulo, Color acento, String marcador) {
        this.titulo = titulo;
        this.acento = acento;
        this.marcador = marcador;
        setOpaque(false);
        setPreferredSize(new Dimension(320, 300));
        MouseAdapter raton = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (imagen == null || !dibujada.contains(e.getPoint())) {
                    oyenteCursor.accept(-1, -1);
                    return;
                }
                int x = (int) ((e.getX() - dibujada.x) * (double) imagen.getWidth() / dibujada.width);
                int y = (int) ((e.getY() - dibujada.y) * (double) imagen.getHeight() / dibujada.height);
                oyenteCursor.accept(Math.min(x, imagen.getWidth() - 1), Math.min(y, imagen.getHeight() - 1));
            }

            @Override
            public void mouseExited(MouseEvent e) { oyenteCursor.accept(-1, -1); }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && imagen != null) mostrarTamanoReal();
            }
        };
        addMouseListener(raton);
        addMouseMotionListener(raton);
        setToolTipText("Doble clic para ver a tamaño real");
    }

    public void ponerImagen(BufferedImage imagen, String pie) {
        this.imagen = imagen;
        this.pie = pie == null ? "" : pie;
        repaint();
    }

    public void ponerInsignia(String texto, Color color) {
        this.insignia = texto;
        this.colorInsignia = color;
        repaint();
    }

    public void limpiar(String marcador) {
        this.imagen = null;
        this.marcador = marcador;
        this.pie = "";
        this.insignia = null;
        repaint();
    }

    public BufferedImage imagen() { return imagen; }

    public void ponerOyenteCursor(BiConsumer<Integer, Integer> oyente) { this.oyenteCursor = oyente; }

    public void marcarPixel(int x, int y) {
        puntoCursor = x < 0 ? null : new Punto(x, y);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = Tema.suavizar(g0);
        int w = getWidth(), h = getHeight();
        Shape tarjeta = new RoundRectangle2D.Double(0, 0, w - 1, h - 1, 18, 18);
        g.setColor(Tema.VISOR);
        g.fill(tarjeta);
        g.setColor(acento);
        g.fillOval(16, 17, 10, 10);
        g.setColor(Color.WHITE);
        g.setFont(Tema.fuente(Font.BOLD, 13.5f));
        g.drawString(titulo, 34, 27);
        if (insignia != null) {
            g.setFont(Tema.fuente(Font.BOLD, 11.5f));
            FontMetrics fm = g.getFontMetrics();
            int anchoInsignia = fm.stringWidth(insignia) + 18;
            g.setColor(colorInsignia);
            g.fillRoundRect(w - anchoInsignia - 14, 12, anchoInsignia, 22, 22, 22);
            g.setColor(Color.WHITE);
            g.drawString(insignia, w - anchoInsignia - 14 + 9, 27);
        }
        int arriba = 44, abajo = 34, lado = 14;
        int anchoDisponible = w - 2 * lado, altoDisponible = h - arriba - abajo;
        if (imagen == null) {
            g.setColor(new Color(0x2A3B5F));
            float[] guiones = {6f, 5f};
            g.setStroke(new java.awt.BasicStroke(1.4f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND, 1f, guiones, 0f));
            g.drawRoundRect(lado, arriba, anchoDisponible, altoDisponible, 14, 14);
            g.setColor(new Color(0x8A9AC0));
            g.setFont(Tema.fuente(Font.PLAIN, 12.5f));
            FontMetrics fm = g.getFontMetrics();
            int tw = fm.stringWidth(marcador);
            g.drawString(marcador, Math.max(lado + 8, (w - tw) / 2), arriba + altoDisponible / 2 + 4);
            dibujada = new Rectangle();
        } else if (anchoDisponible > 0 && altoDisponible > 0) {
            double escala = Math.min((double) anchoDisponible / imagen.getWidth(), (double) altoDisponible / imagen.getHeight());
            int iw = Math.max(1, (int) (imagen.getWidth() * escala));
            int ih = Math.max(1, (int) (imagen.getHeight() * escala));
            int x = (w - iw) / 2, y = arriba + (altoDisponible - ih) / 2;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, escala >= 1
                    ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            dibujarCuadricula(g, x, y, iw, ih);
            g.drawImage(imagen, x, y, iw, ih, null);
            dibujada = new Rectangle(x, y, iw, ih);
            if (puntoCursor != null && puntoCursor.x() < imagen.getWidth() && puntoCursor.y() < imagen.getHeight()) {
                int px = x + (int) ((puntoCursor.x() + 0.5) * escala), py = y + (int) ((puntoCursor.y() + 0.5) * escala);
                g.setStroke(new java.awt.BasicStroke(1.5f));
                g.setColor(Color.WHITE);
                g.drawOval(px - 6, py - 6, 12, 12);
                g.setColor(acento);
                g.drawOval(px - 7, py - 7, 14, 14);
            }
        }
        g.setColor(new Color(0x9FB0D3));
        g.setFont(Tema.fuente(Font.PLAIN, 11.5f));
        String textoPie = pie;
        FontMetrics cfm = g.getFontMetrics();
        while (textoPie.length() > 1 && cfm.stringWidth(textoPie) > w - 32) textoPie = textoPie.substring(0, textoPie.length() - 2) + "…";
        g.drawString(textoPie, 16, h - 13);
        g.dispose();
    }

    private static void dibujarCuadricula(Graphics2D g, int x, int y, int w, int h) {
        int s = 8;
        for (int yy = 0; yy < h; yy += s)
            for (int xx = 0; xx < w; xx += s) {
                g.setColor(((xx / s + yy / s) % 2 == 0) ? new Color(0x55575C) : new Color(0x3C3E43));
                g.fillRect(x + xx, y + yy, Math.min(s, w - xx), Math.min(s, h - yy));
            }
    }

    private void mostrarTamanoReal() {
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(this), titulo + " - tamaño real ("
                + imagen.getWidth() + " x " + imagen.getHeight() + ")");
        JLabel etiqueta = new JLabel(new ImageIcon(imagen));
        etiqueta.setOpaque(true);
        etiqueta.setBackground(Tema.VISOR);
        JScrollPane sp = new JScrollPane(etiqueta);
        Tema.barrasPlanas(sp);
        d.getContentPane().add(sp, BorderLayout.CENTER);
        d.setSize(Math.min(imagen.getWidth() + 40, 1200), Math.min(imagen.getHeight() + 60, 850));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }
}
