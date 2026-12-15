package criptoimagen.interfaz;

import javax.swing.JComponent;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

public final class BarraEncabezado extends JComponent {
    private List<String[]> chips = new ArrayList<>();

    public BarraEncabezado() {
        setPreferredSize(new Dimension(1000, 76));
    }

    public void ponerChips(List<String[]> chips) {
        this.chips = chips;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Tema.suavizar(g);
        int w = getWidth(), h = getHeight();
        g2.setPaint(new LinearGradientPaint(new Point2D.Float(0, 0), new Point2D.Float(w, 0),
                new float[]{0f, 0.42f, 1f}, new Color[]{Tema.AZUL_MARINO, Tema.AZUL_MARINO_2, new Color(0x9A1F47)}));
        g2.fillRect(0, 0, w, h);
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.07f));
        g2.setColor(Color.WHITE);
        g2.fillOval(w - 260, -120, 300, 300);
        g2.fillOval(w - 420, 30, 160, 160);
        g2.setComposite(AlphaComposite.SrcOver);
        g2.setPaint(new GradientPaint(0, 0, new Color(0x3C7BE0), w, 0, new Color(0xD0466F)));
        g2.fillRect(0, h - 3, w, 3);

        dibujarLogo(g2, 22, (h - 3 - 44) / 2);
        g2.setColor(Color.WHITE);
        g2.setFont(Tema.fuente(Font.BOLD, 21f));
        g2.drawString("CriptoImagen", 78, 34);
        g2.setColor(new Color(0xC9D7F2));
        g2.setFont(Tema.fuente(Font.PLAIN, 12.5f));
        g2.drawString("Cifrado y descifrado de imágenes  ·  Hill  ·  DES  ·  AES  ·  RSA", 78, 54);

        int x = w - 20, cy = (h - 3) / 2;
        for (int i = chips.size() - 1; i >= 0; i--) {
            String etiqueta = chips.get(i)[0], valor = chips.get(i)[1];
            Font lf = Tema.fuente(Font.PLAIN, 11f), vf = Tema.fuente(Font.BOLD, 13f);
            FontMetrics lm = g2.getFontMetrics(lf), vm = g2.getFontMetrics(vf);
            int cw = Math.max(lm.stringWidth(etiqueta), vm.stringWidth(valor)) + 28, ch = 44;
            x -= cw;
            g2.setColor(new Color(255, 255, 255, 30));
            g2.fill(new RoundRectangle2D.Double(x, cy - ch / 2.0, cw, ch, 12, 12));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.draw(new RoundRectangle2D.Double(x, cy - ch / 2.0, cw, ch, 12, 12));
            g2.setColor(new Color(0xBFD0F0));
            g2.setFont(lf);
            g2.drawString(etiqueta, x + 14, cy - 5);
            g2.setColor(Color.WHITE);
            g2.setFont(vf);
            g2.drawString(valor, x + 14, cy + 13);
            x -= 10;
        }
        g2.dispose();
    }

    private static void dibujarLogo(Graphics2D g2, int x, int y) {
        g2.setColor(new Color(255, 255, 255, 38));
        g2.fillRoundRect(x, y, 44, 44, 12, 12);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.drawArc(x + 14, y + 8, 16, 18, 0, 180);
        g2.drawLine(x + 14, y + 17, x + 14, y + 20);
        g2.drawLine(x + 30, y + 17, x + 30, y + 20);
        g2.fillRoundRect(x + 10, y + 20, 24, 17, 5, 5);
        g2.setColor(Tema.GRANA);
        g2.fillOval(x + 19, y + 25, 6, 6);
        g2.fillRect(x + 21, y + 29, 2, 5);
    }
}
