package criptoimagen.interfaz;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.AbstractBorder;
import javax.swing.border.Border;
import javax.swing.DefaultListCellRenderer;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.plaf.metal.MetalLookAndFeel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.List;

public final class Tema {
    private Tema() { }

    public static final Color AZUL_MARINO = new Color(0x0A1F44);
    public static final Color AZUL_MARINO_2 = new Color(0x14306A);
    public static final Color AZUL = new Color(0x1F56B8);
    public static final Color AZUL_RESALTADO = new Color(0x2C68D4);
    public static final Color AZUL_PRESIONADO = new Color(0x18468F);
    public static final Color AZUL_SUAVE = new Color(0xE6EEFB);
    public static final Color GRANA = new Color(0x8C1D40);
    public static final Color GRANA_RESALTADO = new Color(0xA62750);
    public static final Color GRANA_PRESIONADO = new Color(0x701633);
    public static final Color GRANA_SUAVE = new Color(0xF9E9EF);
    public static final Color FONDO = new Color(0xEDF1F7);
    public static final Color TARJETA = Color.WHITE;
    public static final Color CAMPO = new Color(0xF7F9FC);
    public static final Color BORDE = new Color(0xD9E0EB);
    public static final Color TEXTO = new Color(0x172238);
    public static final Color TENUE = new Color(0x66738A);
    public static final Color EXITO = new Color(0x168A5A);
    public static final Color EXITO_SUAVE = new Color(0xE2F4EC);
    public static final Color PELIGRO = new Color(0xC22B3C);
    public static final Color PELIGRO_SUAVE = new Color(0xFBE7EA);
    public static final Color CONSOLA = new Color(0x0C1730);
    public static final Color TEXTO_CONSOLA = new Color(0xC8D5EF);
    public static final Color VISOR = new Color(0x0F1E3D);

    private static final String FAMILIA = elegirFamilia();

    private static String elegirFamilia() {
        List<String> disponibles = Arrays.asList(GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
        for (String f : new String[]{"Segoe UI", "Inter", "SF Pro Text", "Helvetica Neue", "Roboto", "Noto Sans",
                "Fira Sans", "Open Sans", "DejaVu Sans"}) {
            if (disponibles.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static Font fuente(int estilo, float tamano) { return new Font(FAMILIA, estilo, Math.round(tamano)).deriveFont(tamano); }

    public static Font mono(float tamano) { return new Font(Font.MONOSPACED, Font.PLAIN, Math.round(tamano)).deriveFont(tamano); }

    public static void instalar() {
        try {
            UIManager.put("swing.boldMetal", Boolean.FALSE);
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (Exception ignorada) {
        }
        FontUIResource base = new FontUIResource(fuente(Font.PLAIN, 13f));
        for (Object llave : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (llave.toString().endsWith(".font")) UIManager.put(llave, base);
        }
        poner("Panel.background", FONDO);
        poner("OptionPane.background", TARJETA);
        poner("OptionPane.messageForeground", TEXTO);
        poner("Label.foreground", TEXTO);
        poner("CheckBox.background", TARJETA);
        poner("CheckBox.foreground", TEXTO);
        poner("TextField.background", CAMPO);
        poner("TextField.selectionBackground", AZUL);
        poner("TextField.selectionForeground", Color.WHITE);
        poner("TextArea.selectionBackground", AZUL);
        poner("TextArea.selectionForeground", Color.WHITE);
        poner("ComboBox.background", CAMPO);
        poner("ComboBox.foreground", TEXTO);
        poner("ComboBox.selectionBackground", AZUL);
        poner("ComboBox.selectionForeground", Color.WHITE);
        poner("ComboBox.disabledBackground", FONDO);
        poner("ComboBox.disabledForeground", TENUE);
        poner("List.selectionBackground", AZUL);
        poner("List.selectionForeground", Color.WHITE);
        poner("ToolTip.background", AZUL_MARINO);
        poner("ToolTip.foreground", Color.WHITE);
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 8, 6, 8));
        poner("ProgressBar.foreground", AZUL);
        poner("ProgressBar.background", new Color(0xDCE4F0));
        poner("ProgressBar.selectionForeground", Color.WHITE);
        poner("ProgressBar.selectionBackground", TEXTO);
        UIManager.put("ProgressBar.border", BorderFactory.createEmptyBorder());
        UIManager.put("SplitPane.dividerSize", 6);
        poner("SplitPane.background", FONDO);
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        poner("Button.select", AZUL_SUAVE);
        poner("Button.focus", AZUL_SUAVE);
        UIManager.put("Button.gradient", Arrays.asList(0.3f, 0f, AZUL_SUAVE, Color.WHITE, AZUL_SUAVE));
        poner("FileChooser.listViewBackground", Color.WHITE);
    }

    private static void poner(String llave, Color c) { UIManager.put(llave, new ColorUIResource(c)); }

    public static void estilizarCampo(JTextField f) {
        f.setFont(mono(12.5f));
        f.setBackground(CAMPO);
        f.setForeground(TEXTO);
        f.setCaretColor(AZUL);
        f.setDisabledTextColor(TENUE);
        f.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(8), BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        repintarAlEnfocar(f);
    }

    public static JScrollPane estilizarAreaTexto(JTextArea a, boolean mono) {
        a.setFont(mono ? mono(12.5f) : fuente(Font.PLAIN, 13f));
        a.setBackground(CAMPO);
        a.setForeground(TEXTO);
        a.setCaretColor(AZUL);
        a.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        JScrollPane sp = new JScrollPane(a);
        sp.setBorder(new BordeRedondeado(8));
        sp.getViewport().setBackground(CAMPO);
        barrasPlanas(sp);
        repintarAlEnfocar(a, sp);
        return sp;
    }

    private static void repintarAlEnfocar(JComponent c, JComponent... otros) {
        c.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { rp(); }

            @Override
            public void focusLost(FocusEvent e) { rp(); }

            private void rp() {
                c.repaint();
                for (JComponent o : otros) o.repaint();
            }
        });
    }

    public static void estilizarCombo(JComboBox<?> caja) {
        caja.setUI(new ComboPlanoUI());
        caja.setBackground(CAMPO);
        caja.setForeground(TEXTO);
        caja.setFont(fuente(Font.PLAIN, 13f));
        caja.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(8), BorderFactory.createEmptyBorder(0, 6, 0, 0)));
        caja.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor, int indice, boolean sel, boolean foco) {
                JLabel l = (JLabel) super.getListCellRendererComponent(lista, valor, indice, sel, foco);
                l.setBorder(BorderFactory.createEmptyBorder(5, 6, 5, 6));
                if (indice == -1) {
                    l.setOpaque(false);
                    l.setForeground(caja.isEnabled() ? TEXTO : TENUE);
                }
                return l;
            }
        });
    }

    public static void barrasPlanas(JScrollPane sp) {
        sp.getVerticalScrollBar().setUI(new BarraDesplazamientoPlanaUI());
        sp.getHorizontalScrollBar().setUI(new BarraDesplazamientoPlanaUI());
        sp.getVerticalScrollBar().setPreferredSize(new Dimension(10, 10));
        sp.getHorizontalScrollBar().setPreferredSize(new Dimension(10, 10));
        sp.getVerticalScrollBar().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
    }

    public static Graphics2D suavizar(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        return g2;
    }

    public static final class BordeRedondeado extends AbstractBorder {
        private final int arco;

        public BordeRedondeado(int arco) { this.arco = arco; }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = suavizar(g);
            boolean foco = c.hasFocus() || (c instanceof JScrollPane sp && sp.getViewport().getView() != null
                    && sp.getViewport().getView().hasFocus());
            g2.setColor(foco ? AZUL : BORDE);
            g2.setStroke(new BasicStroke(foco ? 1.6f : 1f));
            g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, w - 1, h - 1, arco, arco));
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) { return new Insets(2, 2, 2, 2); }

        @Override
        public Insets getBorderInsets(Component c, Insets insets) {
            insets.set(2, 2, 2, 2);
            return insets;
        }
    }

    static final class ComboPlanoUI extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = suavizar(g);
                    int cx = getWidth() / 2, cy = getHeight() / 2;
                    Path2D p = new Path2D.Double();
                    p.moveTo(cx - 4, cy - 2);
                    p.lineTo(cx, cy + 2);
                    p.lineTo(cx + 4, cy - 2);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.setColor(comboBox.isEnabled() ? AZUL : TENUE);
                    g2.draw(p);
                    g2.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            b.setPreferredSize(new Dimension(28, 28));
            return b;
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle limites, boolean hasFocus) {
            g.setColor(comboBox.isEnabled() ? CAMPO : FONDO);
            g.fillRect(limites.x, limites.y, limites.width, limites.height);
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            g.setColor(comboBox.isEnabled() ? CAMPO : FONDO);
            g.fillRect(2, 2, c.getWidth() - 4, c.getHeight() - 4);
            super.paint(g, c);
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox);
            popup.setBorder(BorderFactory.createLineBorder(BORDE));
            return popup;
        }

        @Override
        protected Insets getInsets() { return new Insets(2, 4, 2, 2); }

        @Override
        public Dimension getMinimumSize(JComponent c) {
            Dimension d = super.getMinimumSize(c);
            return new Dimension(d.width, Math.max(d.height, 32));
        }
    }

    static final class BarraDesplazamientoPlanaUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = new Color(0xB4C0D3);
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int o) { return cero(); }

        @Override
        protected JButton createIncreaseButton(int o) { return cero(); }

        private static JButton cero() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMinimumSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
            if (r.isEmpty() || !scrollbar.isEnabled()) return;
            Graphics2D g2 = suavizar(g);
            g2.setColor(isThumbRollover() ? new Color(0x8C9BB4) : thumbColor);
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            int rellenar = 2;
            if (vertical) g2.fillRoundRect(r.x + rellenar, r.y + rellenar, r.width - 2 * rellenar, r.height - 2 * rellenar, 6, 6);
            else g2.fillRoundRect(r.x + rellenar, r.y + rellenar, r.width - 2 * rellenar, r.height - 2 * rellenar, 6, 6);
            g2.dispose();
        }
    }

    public static Border margen(int t, int l, int b, int r) { return BorderFactory.createEmptyBorder(t, l, b, r); }
}
