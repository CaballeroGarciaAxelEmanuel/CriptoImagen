package criptoimagen.interfaz;

import criptoimagen.criptografia.Algoritmo;
import criptoimagen.criptografia.ModosOperacion;
import criptoimagen.criptografia.MotorCifrado;
import criptoimagen.criptografia.Modo;
import criptoimagen.criptografia.RSA;
import criptoimagen.imagen.AnalisisImagen;
import criptoimagen.imagen.DatosImagen;
import criptoimagen.archivos.PaqueteCifrado;
import criptoimagen.archivos.PaqueteCifrado.Contenido;
import criptoimagen.llaves.CodificadorLlaves;
import criptoimagen.llaves.GeneradorLlaves;
import criptoimagen.llaves.Llave;
import criptoimagen.llaves.ValidadorLlaves;
import criptoimagen.llaves.ParLlavesRsa;
import criptoimagen.utilidades.FuncionHash;
import criptoimagen.utilidades.Hexadecimal;
import criptoimagen.utilidades.ObservadorProgreso;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

public final class VentanaPrincipal extends JFrame {
    private static final Font MONO = Tema.mono(12.5f);

    private DatosImagen original;
    private PaqueteCifrado paqueteCifrado;
    private Path origenCifrado;
    private byte[] bytesRecuperados;
    private Contenido contenidoRecuperado;
    private BufferedImage imagenRecuperada;
    private boolean recuperadaValida;
    private final Map<Algoritmo, String> textosLlave = new EnumMap<>(Algoritmo.class);
    private boolean ocupado;

    private final BarraEncabezado encabezado = new BarraEncabezado();
    private final JLabel valorNombreArchivo = new JLabel("Ninguna imagen cargada");
    private final Map<String, JLabel> estadisticas = new java.util.LinkedHashMap<>();
    private final JComboBox<Algoritmo> cajaAlgoritmo = new JComboBox<>(Algoritmo.values());
    private final JComboBox<Modo> cajaModo = new JComboBox<>(Modo.values());
    private final JComboBox<Algoritmo.TamanoLlave> cajaTamanoLlave = new JComboBox<>();
    private final JComboBox<Contenido> cajaContenido = new JComboBox<>(Contenido.values());
    private final JCheckBox potenciaPropia = new JCheckBox("Exponenciación modular propia (más lenta)");
    private final JLabel pistaConfiguracion = new JLabel();
    private final JTextArea areaLlave = new JTextArea(6, 28);
    private final JTextField campoIv = new JTextField();
    private final JLabel estadoLlave = new JLabel(" ");
    private final BotonRedondeado botonGenerarIv = new BotonRedondeado("Generar IV", BotonRedondeado.Variante.SECUNDARIO);
    private final BotonRedondeado botonExportarPublica = new BotonRedondeado("Exportar llave pública", BotonRedondeado.Variante.SECUNDARIO);
    private final PanelImagen panelOriginal = new PanelImagen("Original", new Color(0x3C7BE0), "Abra una imagen (BMP, PNG, JPG, JPEG)");
    private final PanelImagen panelCifrada = new PanelImagen("Cifrada", new Color(0xD0466F), "Aún no hay datos cifrados");
    private final PanelImagen panelRecuperada = new PanelImagen("Recuperada", new Color(0x2DBE85), "Aún no se ha descifrado");
    private final JLabel infoPixel = new JLabel(" ");
    private final JLabel hashOriginal = new JLabel("—");
    private final JLabel hashRecuperada = new JLabel("—");
    private final JLabel tipoHash = new JLabel("SHA-256");
    private final Pildora resultadoHash = new Pildora();
    private final JTextArea registro = new JTextArea(5, 80);
    private final JProgressBar progreso = new JProgressBar(0, 100);
    private final JLabel etiquetaEstado = new JLabel("Listo");
    private final List<JComponent> componentesAccion = new ArrayList<>();

    public VentanaPrincipal() {
        super("CriptoImagen - Cifrado de imágenes con Hill, DES, AES y RSA");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Tema.FONDO);
        setLayout(new BorderLayout());
        add(encabezado, BorderLayout.NORTH);

        JPanel contenedorControles = new PanelAnchoAjustable();
        contenedorControles.setBackground(Tema.FONDO);
        contenedorControles.add(construirControles(), BorderLayout.NORTH);
        JScrollPane controles = new JScrollPane(contenedorControles,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        controles.setBorder(BorderFactory.createEmptyBorder());
        controles.getViewport().setBackground(Tema.FONDO);
        Tema.barrasPlanas(controles);
        controles.setMinimumSize(new Dimension(380, 200));
        controles.setPreferredSize(new Dimension(450, 700));

        JSplitPane division = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, controles, construirAreaTrabajo());
        division.setUI(new javax.swing.plaf.basic.BasicSplitPaneUI() {
            @Override
            public javax.swing.plaf.basic.BasicSplitPaneDivider createDefaultDivider() {
                javax.swing.plaf.basic.BasicSplitPaneDivider d = new javax.swing.plaf.basic.BasicSplitPaneDivider(this) {
                    @Override
                    public void paint(Graphics g) {
                        g.setColor(Tema.FONDO);
                        g.fillRect(0, 0, getWidth(), getHeight());
                    }
                };
                d.setBorder(null);
                return d;
            }
        });
        division.setBorder(BorderFactory.createEmptyBorder());
        division.setBackground(Tema.FONDO);
        division.setDividerSize(6);
        division.setDividerLocation(450);
        division.setResizeWeight(0);
        add(division, BorderLayout.CENTER);

        cajaAlgoritmo.addActionListener(e -> alCambiarAlgoritmo());
        cajaModo.addActionListener(e -> actualizarEstadoConfiguracion());
        cajaContenido.addActionListener(e -> actualizarEstadoConfiguracion());
        cajaTamanoLlave.addActionListener(e -> actualizarEncabezado());
        potenciaPropia.addActionListener(e -> RSA.usarPotenciaPropia(potenciaPropia.isSelected()));
        cajaAlgoritmo.setSelectedItem(Algoritmo.AES);
        cajaModo.setSelectedItem(Modo.CBC);
        alCambiarAlgoritmo();
        actualizarInfoImagen();
        actualizarValidacion();

        setSize(1500, 960);
        setMinimumSize(new Dimension(1150, 720));
        setLocationRelativeTo(null);
        registro("Bienvenido. 1) Abra una imagen  2) Elija algoritmo y modo  3) Genere o cargue una llave  4) Cifre  5) Descifre y valide con SHA-256.");
    }

    private JPanel construirControles() {
        JPanel raiz = new JPanel();
        raiz.setOpaque(false);
        raiz.setLayout(new BoxLayout(raiz, BoxLayout.Y_AXIS));
        raiz.setBorder(Tema.margen(14, 14, 14, 8));

        Tarjeta cargar = new Tarjeta("1", "Carga de archivo");
        cargar.elemento(fila(accion(new BotonRedondeado("Abrir imagen…", BotonRedondeado.Variante.PRIMARIO), e -> abrirImagen()),
                accion(new BotonRedondeado("Exportar RGB (CSV)…", BotonRedondeado.Variante.SECUNDARIO), e -> exportarCsv())), 0);
        cargar.elemento(construirDatosImagen(), 10);
        raiz.add(cargar);
        raiz.add(Box.createVerticalStrut(12));

        Tarjeta configuracion = new Tarjeta("2", "Configuración");
        for (JComboBox<?> b : List.of(cajaAlgoritmo, cajaModo, cajaTamanoLlave, cajaContenido)) Tema.estilizarCombo(b);
        configuracion.elemento(conEtiqueta("Algoritmo", cajaAlgoritmo), 0);
        configuracion.elemento(conEtiqueta("Modo de operación", cajaModo), 6);
        configuracion.elemento(conEtiqueta("Tamaño de llave", cajaTamanoLlave), 6);
        configuracion.elemento(conEtiqueta("Datos a cifrar", cajaContenido), 6);
        cajaContenido.setToolTipText("<html><b>Píxeles RGB:</b> se cifra la secuencia R,G,B(,A) de cada píxel; permite ver la imagen cifrada.<br>"
                + "<b>Archivo completo:</b> se cifran los bytes del archivo; la recuperación es idéntica byte a byte.</html>");
        potenciaPropia.setOpaque(false);
        potenciaPropia.setForeground(Tema.TEXTO);
        potenciaPropia.setFocusPainted(false);
        configuracion.elemento(potenciaPropia, 6);
        pistaConfiguracion.setFont(Tema.fuente(Font.PLAIN, 12f));
        pistaConfiguracion.setForeground(Tema.TENUE);
        configuracion.elemento(pistaConfiguracion, 8);
        componentesAccion.add(cajaAlgoritmo);
        componentesAccion.add(cajaModo);
        componentesAccion.add(cajaContenido);
        componentesAccion.add(cajaTamanoLlave);
        raiz.add(configuracion);
        raiz.add(Box.createVerticalStrut(12));

        Tarjeta llaves = new Tarjeta("3", "Generación y validación de llaves");
        llaves.elemento(fila(accion(new BotonRedondeado("Generar llave", BotonRedondeado.Variante.PRIMARIO), e -> generarLlave()),
                accion(new BotonRedondeado("Validar llave", BotonRedondeado.Variante.SECUNDARIO), e -> validarLlave())), 0);
        llaves.elemento(fila(accion(new BotonRedondeado("Guardar llave…", BotonRedondeado.Variante.SECUNDARIO), e -> guardarLlave()),
                accion(new BotonRedondeado("Cargar llave…", BotonRedondeado.Variante.SECUNDARIO), e -> cargarLlave())));
        llaves.elemento(fila(accion(botonExportarPublica, e -> exportarLlavePublica())));
        areaLlave.setLineWrap(true);
        areaLlave.setWrapStyleWord(false);
        JScrollPane desplazamientoLlave = Tema.estilizarAreaTexto(areaLlave, true);
        desplazamientoLlave.setPreferredSize(new Dimension(380, 128));
        desplazamientoLlave.setMaximumSize(new Dimension(Integer.MAX_VALUE, 128));
        llaves.elemento(pie("Llave"), 12);
        llaves.elemento(desplazamientoLlave, 4);
        Tema.estilizarCampo(campoIv);
        JPanel filaIv = new JPanel(new BorderLayout(8, 0));
        filaIv.setOpaque(false);
        filaIv.add(campoIv, BorderLayout.CENTER);
        botonGenerarIv.setPreferredSize(new Dimension(110, 34));
        filaIv.add(accion(botonGenerarIv, e -> generarIv()), BorderLayout.EAST);
        filaIv.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        llaves.elemento(pie("Vector de inicialización (IV, hex)"), 10);
        llaves.elemento(filaIv, 4);
        estadoLlave.setFont(Tema.fuente(Font.PLAIN, 12f));
        llaves.elemento(estadoLlave, 8);
        raiz.add(llaves);
        raiz.add(Box.createVerticalStrut(12));

        Tarjeta cifrado = new Tarjeta("4", "Cifrado y descifrado");
        cifrado.elemento(fila(accion(new BotonRedondeado("Cifrar", BotonRedondeado.Variante.PRIMARIO).grande(), e -> cifrar()),
                accion(new BotonRedondeado("Descifrar", BotonRedondeado.Variante.ACENTO).grande(), e -> descifrar())), 0);
        cifrado.elemento(fila(accion(new BotonRedondeado("Exportar cifrado (.enc)…", BotonRedondeado.Variante.SECUNDARIO), e -> exportarCifrado()),
                accion(new BotonRedondeado("Abrir cifrado (.enc)…", BotonRedondeado.Variante.SECUNDARIO), e -> abrirCifrado())), 10);
        cifrado.elemento(fila(accion(new BotonRedondeado("Guardar recuperada…", BotonRedondeado.Variante.SECUNDARIO), e -> guardarRecuperada()),
                accion(new BotonRedondeado("Guardar vista cifrada…", BotonRedondeado.Variante.SECUNDARIO), e -> guardarVistaCifrada())));
        raiz.add(cifrado);
        raiz.add(Box.createVerticalStrut(12));

        Tarjeta valida = new Tarjeta("5", "Validación SHA-256");
        valida.elemento(fila(accion(new BotonRedondeado("Comparar original vs. recuperada", BotonRedondeado.Variante.ACENTO), e -> compararHashes())), 0);
        valida.elemento(fila(accion(new BotonRedondeado("Verificar dos archivos…", BotonRedondeado.Variante.SECUNDARIO), e -> verificarDosArchivos())));
        raiz.add(valida);
        return raiz;
    }

    private JComponent construirDatosImagen() {
        JPanel caja = new JPanel(new BorderLayout(0, 8));
        caja.setOpaque(false);
        valorNombreArchivo.setFont(Tema.fuente(Font.BOLD, 13f));
        valorNombreArchivo.setForeground(Tema.AZUL_MARINO);
        caja.add(mosaico("Archivo", valorNombreArchivo), BorderLayout.NORTH);
        JPanel cuadricula = new JPanel(new GridLayout(3, 2, 8, 8));
        cuadricula.setOpaque(false);
        for (String k : List.of("Formato", "Dimensiones", "Tamaño del archivo", "Canales", "Píxeles", "Bytes de píxeles")) {
            JLabel v = new JLabel("—");
            v.setFont(Tema.fuente(Font.BOLD, 13f));
            v.setForeground(Tema.AZUL_MARINO);
            estadisticas.put(k, v);
            cuadricula.add(mosaico(k, v));
        }
        caja.add(cuadricula, BorderLayout.CENTER);
        return caja;
    }

    private static JPanel mosaico(String etiqueta, JLabel valor) {
        JPanel t = new JPanel(new BorderLayout(0, 2)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Tema.suavizar(g);
                g2.setColor(Tema.CAMPO);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.setColor(new Color(0xE3E8F1));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        t.setOpaque(false);
        t.setBorder(Tema.margen(6, 10, 7, 10));
        JLabel l = new JLabel(etiqueta.toUpperCase(Locale.ROOT));
        l.setFont(Tema.fuente(Font.BOLD, 10f));
        l.setForeground(Tema.TENUE);
        t.add(l, BorderLayout.NORTH);
        t.add(valor, BorderLayout.CENTER);
        return t;
    }

    private JComponent construirAreaTrabajo() {
        JPanel cuadricula = new JPanel(new GridLayout(1, 3, 12, 0));
        cuadricula.setOpaque(false);
        cuadricula.add(panelOriginal);
        cuadricula.add(panelCifrada);
        cuadricula.add(panelRecuperada);
        for (PanelImagen p : new PanelImagen[]{panelOriginal, panelCifrada, panelRecuperada})
            p.ponerOyenteCursor(this::mostrarPixel);

        JPanel barraPixel = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Tema.suavizar(g);
                g2.setColor(Tema.TARJETA);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(Tema.BORDE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        barraPixel.setOpaque(false);
        barraPixel.setBorder(Tema.margen(8, 14, 8, 14));
        infoPixel.setFont(Tema.mono(12.5f));
        infoPixel.setForeground(Tema.AZUL_MARINO);
        barraPixel.add(infoPixel, BorderLayout.CENTER);
        mostrarPixel(-1, -1);

        Tarjeta validacion = new Tarjeta(null, "Validación SHA-256  ·  imagen original vs. imagen recuperada");
        JPanel hashes = new JPanel(new GridBagLayout());
        hashes.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(2, 0, 2, 12);
        for (JLabel h : new JLabel[]{hashOriginal, hashRecuperada}) {
            h.setFont(Tema.mono(12.5f));
            h.setForeground(Tema.TEXTO);
        }
        tipoHash.setFont(Tema.fuente(Font.PLAIN, 11.5f));
        tipoHash.setForeground(Tema.TENUE);
        c.gridx = 0; c.gridy = 0; hashes.add(punto("Original", new Color(0x3C7BE0)), c);
        c.gridx = 1; c.weightx = 1; hashes.add(hashOriginal, c);
        c.gridx = 0; c.gridy = 1; c.weightx = 0; hashes.add(punto("Recuperada", new Color(0x2DBE85)), c);
        c.gridx = 1; c.weightx = 1; hashes.add(hashRecuperada, c);
        c.gridx = 0; c.gridy = 2; c.gridwidth = 2; hashes.add(tipoHash, c);
        c.gridx = 2; c.gridy = 0; c.gridheight = 3; c.gridwidth = 1; c.weightx = 0;
        c.anchor = GridBagConstraints.CENTER; c.insets = new Insets(0, 8, 0, 0);
        hashes.add(resultadoHash, c);
        validacion.elemento(hashes, 0);

        JPanel consola = new JPanel(new BorderLayout(0, 6)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Tema.suavizar(g);
                g2.setColor(Tema.CONSOLA);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g2.dispose();
            }
        };
        consola.setOpaque(false);
        consola.setBorder(Tema.margen(10, 14, 12, 14));
        JPanel encabezadoConsola = new JPanel(new BorderLayout(10, 0));
        encabezadoConsola.setOpaque(false);
        JLabel tituloConsola = new JLabel("REGISTRO DE ACTIVIDAD");
        tituloConsola.setFont(Tema.fuente(Font.BOLD, 11f));
        tituloConsola.setForeground(new Color(0x7F93BD));
        etiquetaEstado.setFont(Tema.fuente(Font.BOLD, 11.5f));
        etiquetaEstado.setForeground(new Color(0x9CC0FF));
        encabezadoConsola.add(tituloConsola, BorderLayout.WEST);
        encabezadoConsola.add(etiquetaEstado, BorderLayout.EAST);
        consola.add(encabezadoConsola, BorderLayout.NORTH);
        registro.setEditable(false);
        registro.setLineWrap(true);
        registro.setWrapStyleWord(true);
        registro.setFont(Tema.mono(12f));
        registro.setBackground(Tema.CONSOLA);
        registro.setForeground(Tema.TEXTO_CONSOLA);
        registro.setCaretColor(Tema.TEXTO_CONSOLA);
        registro.setBorder(Tema.margen(2, 0, 2, 0));
        JScrollPane sp = new JScrollPane(registro, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Tema.CONSOLA);
        Tema.barrasPlanas(sp);
        sp.setPreferredSize(new Dimension(800, 118));
        consola.add(sp, BorderLayout.CENTER);
        progreso.setUI(new javax.swing.plaf.basic.BasicProgressBarUI() {
            @Override
            public void paint(Graphics g, JComponent comp) {
                Graphics2D g2 = Tema.suavizar(g);
                int w = comp.getWidth(), h = comp.getHeight();
                g2.setColor(new Color(0x1D2C4F));
                g2.fillRoundRect(0, 0, w, h, h, h);
                JProgressBar pb = (JProgressBar) comp;
                if (pb.isIndeterminate()) {
                    int seg = w / 4, pos = (int) ((System.currentTimeMillis() / 4) % (w + seg)) - seg;
                    g2.setPaint(new java.awt.GradientPaint(pos, 0, new Color(0x3C7BE0), pos + seg, 0, new Color(0xD0466F)));
                    g2.fillRoundRect(Math.max(0, pos), 0, Math.min(seg, w - Math.max(0, pos)), h, h, h);
                    comp.repaint(40);
                } else if (pb.getValue() > 0) {
                    int fw = (int) (w * pb.getPercentComplete());
                    g2.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x3C7BE0), w, 0, new Color(0xD0466F)));
                    g2.fillRoundRect(0, 0, fw, h, h, h);
                }
                g2.dispose();
            }
        });
        progreso.setOpaque(false);
        progreso.setBorderPainted(false);
        progreso.setPreferredSize(new Dimension(100, 6));
        consola.add(progreso, BorderLayout.SOUTH);

        JPanel sur = new JPanel();
        sur.setOpaque(false);
        sur.setLayout(new BoxLayout(sur, BoxLayout.Y_AXIS));
        for (JComponent comp : new JComponent[]{barraPixel, validacion, consola}) {
            comp.setAlignmentX(Component.LEFT_ALIGNMENT);
            sur.add(Box.createVerticalStrut(10));
            sur.add(comp);
        }
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setBorder(Tema.margen(14, 6, 14, 14));
        panel.add(cuadricula, BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }

    private static JLabel punto(String texto, Color color) {
        JLabel l = new JLabel(texto) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Tema.suavizar(g);
                g2.setColor(color);
                g2.fillOval(0, (getHeight() - 8) / 2, 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        l.setBorder(Tema.margen(0, 14, 0, 0));
        l.setFont(Tema.fuente(Font.BOLD, 12.5f));
        l.setForeground(Tema.AZUL_MARINO);
        return l;
    }

    private static JLabel pie(String texto) {
        JLabel l = new JLabel(texto);
        l.setFont(Tema.fuente(Font.BOLD, 11.5f));
        l.setForeground(Tema.TENUE);
        return l;
    }

    private static JPanel fila(JComponent... comps) {
        JPanel p = new JPanel(new GridLayout(1, comps.length, 8, 0));
        p.setOpaque(false);
        for (JComponent c : comps) p.add(c);
        int h = 0;
        for (JComponent c : comps) h = Math.max(h, c.getPreferredSize().height);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        p.setPreferredSize(new Dimension(200, h));
        return p;
    }

    private static JPanel conEtiqueta(String etiqueta, JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(etiqueta);
        l.setFont(Tema.fuente(Font.PLAIN, 13f));
        l.setForeground(Tema.TENUE);
        l.setPreferredSize(new Dimension(128, 32));
        p.add(l, BorderLayout.WEST);
        comp.setPreferredSize(new Dimension(150, 34));
        p.add(comp, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        return p;
    }

    private <B extends JButton> B accion(B b, java.awt.event.ActionListener l) {
        b.addActionListener(l);
        componentesAccion.add(b);
        return b;
    }

    private static final class Pildora extends JLabel {
        private Color colorRelleno = Tema.FONDO;

        Pildora() {
            setFont(Tema.fuente(Font.BOLD, 13f));
            setHorizontalAlignment(CENTER);
            setBorder(Tema.margen(8, 18, 8, 18));
        }

        void establecer(String texto, Color colorRelleno, Color fg) {
            setText(texto);
            this.colorRelleno = colorRelleno;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Tema.suavizar(g);
            g2.setColor(colorRelleno);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class PanelAnchoAjustable extends JPanel implements javax.swing.Scrollable {
        PanelAnchoAjustable() { super(new BorderLayout()); }

        @Override
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) { return 16; }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) { return r.height - 32; }

        @Override
        public boolean getScrollableTracksViewportWidth() { return true; }

        @Override
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private Algoritmo algoritmo() { return (Algoritmo) cajaAlgoritmo.getSelectedItem(); }

    private Modo modo() { return algoritmo().admiteModos() ? (Modo) cajaModo.getSelectedItem() : Modo.ECB; }

    private Contenido contenido() { return (Contenido) cajaContenido.getSelectedItem(); }

    private Algoritmo ultimoAlgoritmo;
    private Modo modoAntesRsa;

    private void alCambiarAlgoritmo() {
        Algoritmo alg = algoritmo();
        if (alg == ultimoAlgoritmo) {
            actualizarEstadoConfiguracion();
            return;
        }
        if (ultimoAlgoritmo != null) textosLlave.put(ultimoAlgoritmo, areaLlave.getText());
        if (alg == Algoritmo.RSA) {
            modoAntesRsa = (Modo) cajaModo.getSelectedItem();
            cajaModo.setSelectedItem(Modo.ECB);
        } else if (ultimoAlgoritmo == Algoritmo.RSA && modoAntesRsa != null) {
            cajaModo.setSelectedItem(modoAntesRsa);
        }
        ultimoAlgoritmo = alg;
        cajaTamanoLlave.removeAllItems();
        for (Algoritmo.TamanoLlave s : alg.tamanosLlave()) cajaTamanoLlave.addItem(s);
        cajaTamanoLlave.setSelectedItem(alg.tamanoLlavePorDefecto());
        areaLlave.setText(textosLlave.getOrDefault(alg, ""));
        areaLlave.setCaretPosition(0);
        campoIv.setText("");
        if (areaLlave.getText().isBlank()) ponerEstadoLlave("Sin llave: genere una o cárguela desde archivo.", Tema.TENUE);
        else ponerEstadoLlave(" ", Tema.TENUE);
        actualizarEstadoConfiguracion();
    }

    private void actualizarEstadoConfiguracion() {
        Algoritmo alg = algoritmo();
        boolean modos = alg.admiteModos();
        cajaModo.setEnabled(modos && !ocupado);
        boolean iv = modos && modo().requiereIv();
        campoIv.setEnabled(iv && !ocupado);
        botonGenerarIv.setEnabled(iv && !ocupado);
        potenciaPropia.setVisible(alg == Algoritmo.RSA);
        botonExportarPublica.setEnabled(alg == Algoritmo.RSA && !ocupado);
        String pista = switch (alg) {
            case HILL -> "Llave: matriz n×n (una fila por línea, valores 0-255), det impar.";
            case DES -> "Llave: 16 dígitos hex. Bloque de 8 bytes.";
            case AES -> "Llave: 32/48/64 dígitos hex. Bloque de 16 bytes.";
            case RSA -> "RSA se aplica bloque a bloque (equivalente a ECB). Llave: n, e, d, p, q en hex.";
        };
        if (modos) pista += modo().requiereIv() ? " " + modo().name() + " requiere IV." : " ECB no usa IV.";
        pistaConfiguracion.setText("<html><div style='width:300px'>" + pista + "</div></html>");
        actualizarEncabezado();
    }

    private void ponerEstadoLlave(String texto, Color color) {
        estadoLlave.setText(texto);
        estadoLlave.setForeground(color);
    }

    private void actualizarEncabezado() {
        Algoritmo alg = algoritmo();
        Algoritmo.TamanoLlave tl = (Algoritmo.TamanoLlave) cajaTamanoLlave.getSelectedItem();
        String tamano = tl == null ? "—" : alg == Algoritmo.HILL ? tl.valor() + "×" + tl.valor() : tl.valor() + " bits";
        encabezado.ponerChips(List.of(
                new String[]{"ALGORITMO", alg.name()},
                new String[]{"MODO", alg.admiteModos() ? modo().name() : "Bloque a bloque"},
                new String[]{"LLAVE", tamano},
                new String[]{"DATOS", contenido() == Contenido.PIXELES ? "Píxeles RGB" : "Archivo completo"}));
    }

    private void abrirImagen() {
        JFileChooser fc = selector();
        fc.setFileFilter(new FileNameExtensionFilter("Imágenes (BMP, PNG, JPG, JPEG)", "bmp", "png", "jpg", "jpeg"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path p = fc.getSelectedFile().toPath();
        ejecutarTarea("Cargando imagen", () -> DatosImagen.cargar(p), img -> {
            original = img;
            panelOriginal.ponerImagen(img.imagen(), img.nombreFormato() + "  " + img.ancho() + "×" + img.alto()
                    + "  " + String.format(Locale.US, "%,d", img.tamanoArchivo()) + " bytes");
            limpiarRecuperada();
            actualizarInfoImagen();
            registro("Imagen cargada: " + img.nombreArchivo() + " (" + img.nombreFormato() + ", " + img.ancho() + "×" + img.alto()
                    + " px, " + img.canales() + " canales, " + img.tamanoArchivo() + " bytes)");
            registro("  Secuencia de bytes de píxeles: " + (long) img.ancho() * img.alto() * img.canales()
                    + " bytes. SHA-256 archivo: " + FuncionHash.sha256(img.bytesArchivo()));
            if (img.conPerdida() && contenido() == Contenido.PIXELES)
                registro("  Nota: JPEG es un formato con pérdida. La imagen recuperada se guardará en PNG para conservar los píxeles exactos.");
        });
    }

    private void actualizarInfoImagen() {
        if (original == null) {
            valorNombreArchivo.setText("Ninguna imagen cargada");
            estadisticas.values().forEach(l -> l.setText("—"));
            return;
        }
        long pixeles = (long) original.ancho() * original.alto();
        valorNombreArchivo.setText(original.nombreArchivo());
        estadisticas.get("Formato").setText(original.nombreFormato() + (original.conPerdida() ? " · con pérdida" : " · sin pérdida"));
        estadisticas.get("Dimensiones").setText(original.ancho() + " × " + original.alto() + " px");
        estadisticas.get("Tamaño del archivo").setText(String.format(Locale.US, "%,d bytes", original.tamanoArchivo()));
        estadisticas.get("Canales").setText(original.canales() == 4 ? "RGBA · 4 B/píxel" : "RGB · 3 B/píxel");
        estadisticas.get("Píxeles").setText(String.format(Locale.US, "%,d", pixeles));
        estadisticas.get("Bytes de píxeles").setText(String.format(Locale.US, "%,d bytes", pixeles * original.canales()));
    }

    private void exportarCsv() {
        if (!requerirImagen()) return;
        JFileChooser fc = selector();
        fc.setSelectedFile(new File(nombreBase(original.nombreArchivo()) + "_rgb.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path salida = asegurarExtension(fc.getSelectedFile().toPath(), "csv");
        ejecutarTarea("Exportando componentes RGB", () -> {
            original.exportarRgbCsv(salida);
            return salida;
        }, p -> registro("Componentes RGB de " + (long) original.ancho() * original.alto() + " píxeles exportados a " + p));
    }

    private void generarLlave() {
        Algoritmo alg = algoritmo();
        Algoritmo.TamanoLlave tamano = (Algoritmo.TamanoLlave) cajaTamanoLlave.getSelectedItem();
        if (tamano == null) return;
        ejecutarTarea("Generando llave " + alg.name(), () -> {
            long t0 = System.nanoTime();
            Llave k = GeneradorLlaves.generar(alg, tamano.valor());
            return new Object[]{k, (System.nanoTime() - t0) / 1_000_000};
        }, res -> {
            Llave k = (Llave) res[0];
            areaLlave.setText(CodificadorLlaves.aTexto(k));
            areaLlave.setCaretPosition(0);
            ponerEstadoLlave("● Llave generada: " + k.resumen() + " (" + res[1] + " ms)", Tema.EXITO);
            registro("Llave generada: " + k.resumen() + " en " + res[1] + " ms");
            if (k instanceof ParLlavesRsa lr)
                registro("  RSA: e = " + lr.e() + ", |p| = " + lr.p().bitLength() + " bits, |q| = " + lr.q().bitLength() + " bits (primos por Miller-Rabin)");
            if (alg.admiteModos() && modo().requiereIv()) generarIv();
        });
    }

    private void validarLlave() {
        Llave llave;
        try {
            llave = interpretarLlave();
        } catch (IllegalArgumentException ex) {
            error("Llave inválida", ex.getMessage());
            return;
        }
        ejecutarTarea("Validando llave", () -> ValidadorLlaves.validar(llave), resultado -> {
            if (resultado.esValida()) ponerEstadoLlave("● Llave válida: " + llave.resumen(), Tema.EXITO);
            else ponerEstadoLlave("● La llave NO es válida (ver detalle)", Tema.PELIGRO);
            registro("Validación de " + llave.resumen() + ":\n" + sangrar(resultado.informe()));
            JTextArea ta = new JTextArea(resultado.informe());
            ta.setFont(MONO);
            ta.setEditable(false);
            JScrollPane sp = new JScrollPane(ta);
            sp.setPreferredSize(new Dimension(640, 260));
            JOptionPane.showMessageDialog(this, sp, "Validación de llave", resultado.esValida()
                    ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        });
    }

    private Llave interpretarLlave() {
        return CodificadorLlaves.desdeTexto(algoritmo(), areaLlave.getText());
    }

    private void guardarLlave() {
        Llave llave;
        try {
            llave = interpretarLlave();
        } catch (IllegalArgumentException ex) {
            error("No hay una llave válida", ex.getMessage());
            return;
        }
        JFileChooser fc = selector();
        fc.setFileFilter(new FileNameExtensionFilter("Llave (*.key)", "key"));
        fc.setSelectedFile(new File("llave_" + llave.algoritmo().name().toLowerCase(Locale.ROOT) + ".key"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path salida = asegurarExtension(fc.getSelectedFile().toPath(), "key");
        try {
            CodificadorLlaves.guardar(salida, llave);
            registro("Llave guardada en " + salida + (llave instanceof ParLlavesRsa lr && lr.esPrivada()
                    ? "  (contiene la llave PRIVADA: no la comparta)" : ""));
        } catch (IOException ex) {
            error("No se pudo guardar la llave", ex.getMessage());
        }
    }

    private void exportarLlavePublica() {
        Llave llave;
        try {
            llave = interpretarLlave();
        } catch (IllegalArgumentException ex) {
            error("No hay una llave RSA", ex.getMessage());
            return;
        }
        if (!(llave instanceof ParLlavesRsa lr)) return;
        JFileChooser fc = selector();
        fc.setSelectedFile(new File("llave_rsa_publica.key"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path salida = asegurarExtension(fc.getSelectedFile().toPath(), "key");
        try {
            CodificadorLlaves.guardar(salida, lr.soloPublica());
            registro("Llave pública RSA (n, e) exportada en " + salida + ". Con ella se puede cifrar pero no descifrar.");
        } catch (IOException ex) {
            error("No se pudo guardar la llave", ex.getMessage());
        }
    }

    private void cargarLlave() {
        JFileChooser fc = selector();
        fc.setFileFilter(new FileNameExtensionFilter("Llave (*.key)", "key"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        try {
            CodificadorLlaves.ArchivoLlave archLlave = CodificadorLlaves.cargar(fc.getSelectedFile().toPath());
            cajaAlgoritmo.setSelectedItem(archLlave.algoritmo());
            areaLlave.setText(CodificadorLlaves.aTexto(archLlave.llave()));
            areaLlave.setCaretPosition(0);
            ponerEstadoLlave("● Llave cargada: " + archLlave.llave().resumen(), Tema.EXITO);
            registro("Llave cargada desde " + fc.getSelectedFile() + ": " + archLlave.llave().resumen());
        } catch (Exception ex) {
            error("No se pudo cargar la llave", ex.getMessage());
        }
    }

    private void generarIv() {
        try {
            int tamano = MotorCifrado.tamanoIv(interpretarLlave());
            campoIv.setText(Hexadecimal.codificar(GeneradorLlaves.generarIv(tamano)));
            registro("IV aleatorio de " + tamano + " bytes generado.");
        } catch (IllegalArgumentException ex) {
            Algoritmo.TamanoLlave tl = (Algoritmo.TamanoLlave) cajaTamanoLlave.getSelectedItem();
            int tamano = switch (algoritmo()) {
                case DES -> 8;
                case AES -> 16;
                case HILL -> tl != null ? tl.valor() : 0;
                case RSA -> 0;
            };
            if (tamano == 0) return;
            campoIv.setText(Hexadecimal.codificar(GeneradorLlaves.generarIv(tamano)));
            registro("IV aleatorio de " + tamano + " bytes generado.");
        }
    }

    private void cifrar() {
        if (!requerirImagen()) return;
        Algoritmo alg = algoritmo();
        Modo modo = modo();
        Contenido contenido = contenido();
        Llave llave;
        try {
            llave = interpretarLlave();
        } catch (IllegalArgumentException ex) {
            error("Llave inválida", ex.getMessage() + "\n\nUse \"Generar llave\" o corrija el texto de la llave.");
            return;
        }
        ValidadorLlaves.Resultado vr = ValidadorLlaves.validar(llave);
        if (!vr.esValida()) {
            error("La llave no es válida", vr.informe());
            return;
        }
        byte[] iv = new byte[0];
        if (alg.admiteModos() && modo.requiereIv()) {
            int tamano = MotorCifrado.tamanoIv(llave);
            if (campoIv.getText().isBlank()) {
                campoIv.setText(Hexadecimal.codificar(GeneradorLlaves.generarIv(tamano)));
                registro("No había IV: se generó uno aleatorio de " + tamano + " bytes.");
            }
            try {
                iv = Hexadecimal.decodificar(campoIv.getText());
            } catch (IllegalArgumentException ex) {
                error("IV inválido", ex.getMessage());
                return;
            }
            if (iv.length != tamano) {
                error("IV inválido", "El IV debe medir " + tamano + " bytes (" + 2 * tamano + " dígitos hex) para "
                        + llave.resumen() + "; mide " + iv.length + ".");
                return;
            }
        }
        final byte[] ivFinal = iv;
        final DatosImagen img = original;
        ejecutarTarea("Cifrando con " + alg.name() + (alg.admiteModos() ? "-" + modo.name() : ""), () -> {
            byte[] claro = contenido == Contenido.PIXELES ? img.bytesPixeles() : img.bytesArchivo();
            long t0 = System.nanoTime();
            byte[] criptograma = MotorCifrado.cifrar(alg, modo, llave, ivFinal, claro, this::ponerProgreso);
            long ms = (System.nanoTime() - t0) / 1_000_000;
            PaqueteCifrado paq = new PaqueteCifrado(alg, modo, contenido, img.ancho(), img.alto(), img.canales(),
                    img.extension(), claro.length, ivFinal, criptograma);
            return new Object[]{paq, ms, construirVistaCifrada(paq)};
        }, res -> {
            paqueteCifrado = (PaqueteCifrado) res[0];
            origenCifrado = null;
            long ms = (Long) res[1];
            mostrarCifrada((BufferedImage) res[2]);
            limpiarRecuperada();
            registro(String.format(Locale.US, "Cifrado %s%s de %s: %,d bytes claros -> %,d bytes cifrados en %d ms (%.1f MB/s).",
                    alg.name(), alg.admiteModos() ? "-" + modo.name() : "", nombreContenido(contenido),
                    paqueteCifrado.longitudClaro(), paqueteCifrado.criptograma().length, ms,
                    paqueteCifrado.longitudClaro() / 1e6 / Math.max(ms, 1) * 1000));
            if (paqueteCifrado.iv().length > 0) registro("  IV usado: " + Hexadecimal.codificar(paqueteCifrado.iv()));
            registro("  SHA-256 de los datos cifrados: " + FuncionHash.sha256(paqueteCifrado.criptograma()));
        });
    }

    private void mostrarCifrada(BufferedImage vista) {
        String pie = paqueteCifrado.algoritmo().name()
                + (paqueteCifrado.algoritmo().admiteModos() ? " / " + paqueteCifrado.modo().name() : "")
                + "  " + String.format(Locale.US, "%,d", paqueteCifrado.criptograma().length) + " bytes"
                + (paqueteCifrado.contenido() == Contenido.ARCHIVO ? "  (bytes del archivo como imagen)" : "");
        panelCifrada.ponerImagen(vista, pie);
    }

    private static BufferedImage construirVistaCifrada(PaqueteCifrado paq) {
        if (paq.contenido() == Contenido.PIXELES)
            return DatosImagen.visualizar(paq.criptograma(), paq.ancho(), paq.alto(), paq.canales());
        int[] dim = AnalisisImagen.dimensionesCuadradas(paq.criptograma().length);
        return DatosImagen.desdeBytesPixeles(paq.criptograma(), dim[0], dim[1], 3);
    }

    private void exportarCifrado() {
        if (paqueteCifrado == null) {
            error("Sin datos", "Primero cifre una imagen.");
            return;
        }
        JFileChooser fc = selector();
        fc.setFileFilter(new FileNameExtensionFilter("Datos cifrados (*.enc)", "enc"));
        String base = original != null ? nombreBase(original.nombreArchivo()) : "imagen";
        fc.setSelectedFile(new File(base + "_" + paqueteCifrado.algoritmo().name().toLowerCase(Locale.ROOT)
                + (paqueteCifrado.algoritmo().admiteModos() ? "_" + paqueteCifrado.modo().name().toLowerCase(Locale.ROOT) : "") + ".enc"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path salida = asegurarExtension(fc.getSelectedFile().toPath(), "enc");
        try {
            paqueteCifrado.guardar(salida);
            registro("Datos cifrados exportados a " + salida + " (" + Files.size(salida) + " bytes; cabecera + IV + criptograma. La llave NO se incluye).");
        } catch (IOException ex) {
            error("No se pudo exportar", ex.getMessage());
        }
    }

    private void abrirCifrado() {
        JFileChooser fc = selector();
        fc.setFileFilter(new FileNameExtensionFilter("Datos cifrados (*.enc)", "enc"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path p = fc.getSelectedFile().toPath();
        ejecutarTarea("Abriendo datos cifrados", () -> {
            PaqueteCifrado paq = PaqueteCifrado.leer(p);
            return new Object[]{paq, construirVistaCifrada(paq)};
        }, res -> {
            paqueteCifrado = (PaqueteCifrado) res[0];
            origenCifrado = p;
            cajaAlgoritmo.setSelectedItem(paqueteCifrado.algoritmo());
            if (paqueteCifrado.algoritmo().admiteModos()) cajaModo.setSelectedItem(paqueteCifrado.modo());
            cajaContenido.setSelectedItem(paqueteCifrado.contenido());
            campoIv.setText(Hexadecimal.codificar(paqueteCifrado.iv()));
            mostrarCifrada((BufferedImage) res[1]);
            limpiarRecuperada();
            registro("Archivo cifrado abierto: " + p.getFileName() + " -> " + paqueteCifrado.algoritmo().name()
                    + (paqueteCifrado.algoritmo().admiteModos() ? "/" + paqueteCifrado.modo().name() : "") + ", " + nombreContenido(paqueteCifrado.contenido())
                    + ", " + paqueteCifrado.ancho() + "×" + paqueteCifrado.alto() + ", " + paqueteCifrado.criptograma().length + " bytes cifrados.");
            if (areaLlave.getText().isBlank()) registro("  Cargue la llave correspondiente para descifrar.");
        });
    }

    private void descifrar() {
        if (paqueteCifrado == null) {
            error("Sin datos cifrados", "Cifre una imagen o abra un archivo .enc.");
            return;
        }
        PaqueteCifrado paq = paqueteCifrado;
        if (algoritmo() != paq.algoritmo()) cajaAlgoritmo.setSelectedItem(paq.algoritmo());
        Llave llave;
        try {
            llave = interpretarLlave();
        } catch (IllegalArgumentException ex) {
            error("Llave inválida", "Se necesita una llave " + paq.algoritmo().name() + ": " + ex.getMessage());
            return;
        }
        if (llave instanceof ParLlavesRsa lr && !lr.esPrivada()) {
            error("Llave privada requerida", "La llave cargada solo contiene (n, e). Para descifrar RSA se necesita d.");
            return;
        }
        int ivEsperado = paq.algoritmo().admiteModos() && paq.modo().requiereIv() ? MotorCifrado.tamanoIv(llave) : 0;
        if (ivEsperado != paq.iv().length && paq.algoritmo().admiteModos() && paq.modo().requiereIv()) {
            error("Llave incompatible", "El IV del archivo mide " + paq.iv().length + " bytes, pero la llave usa bloques de "
                    + ivEsperado + " bytes. ¿La llave corresponde a este archivo?");
            return;
        }
        if (paq.iv().length > 0) campoIv.setText(Hexadecimal.codificar(paq.iv()));
        ejecutarTarea("Descifrando", () -> {
            long t0 = System.nanoTime();
            byte[] claro;
            boolean valida = true;
            try {
                claro = MotorCifrado.descifrar(paq.algoritmo(), paq.modo(), llave, paq.iv(), paq.criptograma(),
                        (int) paq.longitudClaro(), this::ponerProgreso);
            } catch (ModosOperacion.ExcepcionRellenoInvalido ex) {
                claro = ex.claroCrudo();
                valida = false;
            }
            long ms = (System.nanoTime() - t0) / 1_000_000;
            BufferedImage img = construirImagenRecuperada(paq, claro);
            return new Object[]{claro, img, ms, valida};
        }, res -> {
            bytesRecuperados = (byte[]) res[0];
            imagenRecuperada = (BufferedImage) res[1];
            contenidoRecuperado = paq.contenido();
            recuperadaValida = (Boolean) res[3];
            long ms = (Long) res[2];
            panelRecuperada.ponerImagen(imagenRecuperada, (recuperadaValida ? "" : "¡RELLENO INVÁLIDO!  ")
                    + imagenRecuperada.getWidth() + "×" + imagenRecuperada.getHeight()
                    + "  SHA-256: " + FuncionHash.sha256(bytesRecuperados).substring(0, 16) + "…");
            registro(String.format(Locale.US, "Descifrado %s%s: %,d bytes en %d ms.", paq.algoritmo().name(),
                    paq.algoritmo().admiteModos() ? "-" + paq.modo().name() : "", bytesRecuperados.length, ms));
            registrarComparacionHash();
            actualizarValidacion();
            if (!recuperadaValida) {
                registro("  ¡ATENCIÓN! El relleno PKCS#7 es inválido: la llave o el IV no corresponden. Se muestra el resultado basura.");
                JOptionPane.showMessageDialog(this, "El relleno PKCS#7 del último bloque es inválido.\n"
                                + "La llave o el IV no corresponden al criptograma.\nSe muestra el resultado (incorrecto) para su análisis.",
                        "Descifrado incorrecto", JOptionPane.WARNING_MESSAGE);
            }
        });
    }

    private static BufferedImage construirImagenRecuperada(PaqueteCifrado paq, byte[] claro) {
        if (paq.contenido() == Contenido.PIXELES)
            return DatosImagen.desdeBytesPixeles(claro, paq.ancho(), paq.alto(), paq.canales());
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(claro));
            if (img != null) return img;
        } catch (IOException | RuntimeException ignorada) {
        }
        int[] dim = AnalisisImagen.dimensionesCuadradas(claro.length);
        return DatosImagen.visualizar(claro, dim[0], dim[1], 3);
    }

    private void guardarRecuperada() {
        if (bytesRecuperados == null) {
            error("Sin imagen recuperada", "Primero descifre.");
            return;
        }
        JFileChooser fc = selector();
        String base = original != null ? nombreBase(original.nombreArchivo()) : (origenCifrado != null ? nombreBase(origenCifrado.getFileName().toString()) : "imagen");
        Path salida;
        if (contenidoRecuperado == Contenido.ARCHIVO) {
            String ext = paqueteCifrado != null && !paqueteCifrado.formatoOriginal().isBlank() ? paqueteCifrado.formatoOriginal() : "png";
            fc.setSelectedFile(new File(base + "_recuperada." + ext));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            salida = fc.getSelectedFile().toPath();
            try {
                Files.write(salida, bytesRecuperados);
            } catch (IOException ex) {
                error("No se pudo guardar", ex.getMessage());
                return;
            }
        } else {
            fc.setFileFilter(new FileNameExtensionFilter("PNG o BMP (sin pérdida)", "png", "bmp"));
            fc.setSelectedFile(new File(base + "_recuperada.png"));
            if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            salida = fc.getSelectedFile().toPath();
            String ext = DatosImagen.extensionDe(salida);
            if (ext.equals("jpg") || ext.equals("jpeg")) {
                int r = JOptionPane.showConfirmDialog(this, "JPEG comprime con pérdida: los píxeles guardados NO serán idénticos\n"
                        + "y el SHA-256 no coincidirá. ¿Guardar de todos modos?", "Formato con pérdida", JOptionPane.YES_NO_OPTION);
                if (r != JOptionPane.YES_OPTION) return;
            } else if (!ext.equals("png") && !ext.equals("bmp")) {
                salida = asegurarExtension(salida, "png");
                ext = "png";
            }
            try {
                BufferedImage aEscribir = imagenRecuperada;
                if (!ext.equals("png") && imagenRecuperada.getColorModel().hasAlpha()) {
                    registro("  Aviso: " + ext.toUpperCase(Locale.ROOT) + " no guarda transparencia; se usará solo RGB.");
                    aEscribir = DatosImagen.desdeBytesPixeles(DatosImagen.aBytesPixeles(imagenRecuperada, 3),
                            imagenRecuperada.getWidth(), imagenRecuperada.getHeight(), 3);
                }
                if (!ImageIO.write(aEscribir, ext.equals("jpeg") ? "jpg" : ext, salida.toFile()))
                    throw new IOException("No hay codificador para " + ext);
            } catch (IOException ex) {
                error("No se pudo guardar", ex.getMessage());
                return;
            }
        }
        registro("Imagen recuperada guardada en " + salida);
        try {
            String hashArchivoGuardado = FuncionHash.sha256(salida);
            registro("  SHA-256 del archivo guardado:      " + hashArchivoGuardado);
            if (original != null) {
                String archivoOriginal = FuncionHash.sha256(original.bytesArchivo());
                registro("  SHA-256 del archivo original:      " + archivoOriginal + (hashArchivoGuardado.equals(archivoOriginal) ? "  => IGUALES" : ""));
                DatosImagen guardada = DatosImagen.cargar(salida);
                String a = FuncionHash.sha256(original.bytesPixeles()), b = FuncionHash.sha256(guardada.bytesPixeles());
                registro("  SHA-256 píxeles original/guardada: " + (a.equals(b) ? "IGUALES (" + a + ")" : "DIFERENTES"));
            }
        } catch (IOException ex) {
            registro("  No se pudo releer el archivo guardado: " + ex.getMessage());
        }
    }

    private void guardarVistaCifrada() {
        if (panelCifrada.imagen() == null) {
            error("Sin datos", "Primero cifre una imagen.");
            return;
        }
        JFileChooser fc = selector();
        fc.setSelectedFile(new File("vista_cifrada.png"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path salida = asegurarExtension(fc.getSelectedFile().toPath(), "png");
        try {
            ImageIO.write(panelCifrada.imagen(), "png", salida.toFile());
            registro("Visualización de los datos cifrados guardada en " + salida + " (solo para observar; para descifrar use el .enc).");
        } catch (IOException ex) {
            error("No se pudo guardar", ex.getMessage());
        }
    }

    private void limpiarRecuperada() {
        bytesRecuperados = null;
        imagenRecuperada = null;
        contenidoRecuperado = null;
        panelRecuperada.limpiar("Aún no se ha descifrado");
        actualizarValidacion();
    }

    private record FilaHash(String etiqueta, String hash) { }

    private List<FilaHash[]> paresHash() {
        List<FilaHash[]> filas = new ArrayList<>();
        if (original == null || bytesRecuperados == null) return filas;
        if (contenidoRecuperado == Contenido.ARCHIVO) {
            filas.add(new FilaHash[]{new FilaHash("Archivo original", FuncionHash.sha256(original.bytesArchivo())),
                    new FilaHash("Archivo recuperado", FuncionHash.sha256(bytesRecuperados))});
        }
        String pixelesRecuperada = contenidoRecuperado == Contenido.PIXELES
                ? FuncionHash.sha256(bytesRecuperados)
                : FuncionHash.sha256(DatosImagen.aBytesPixeles(imagenRecuperada, imagenRecuperada.getColorModel().hasAlpha() ? 4 : 3));
        filas.add(new FilaHash[]{new FilaHash("Píxeles original", FuncionHash.sha256(original.bytesPixeles())),
                new FilaHash("Píxeles recuperada", pixelesRecuperada)});
        return filas;
    }

    private void registrarComparacionHash() {
        if (original == null) {
            registro("  (Abra la imagen original para comparar su SHA-256 con la recuperada.)");
            return;
        }
        for (FilaHash[] par : paresHash()) {
            boolean sonIguales = par[0].hash().equals(par[1].hash());
            registro(String.format("  SHA-256 %-19s %s", par[0].etiqueta() + ":", par[0].hash()));
            registro(String.format("  SHA-256 %-19s %s  => %s", par[1].etiqueta() + ":", par[1].hash(), sonIguales ? "IGUALES ✔" : "DIFERENTES ✘"));
        }
    }

    private void compararHashes() {
        if (original == null || bytesRecuperados == null) {
            error("Comparación SHA-256", "Se necesita la imagen original cargada y una imagen descifrada.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        boolean todosIguales = true;
        for (FilaHash[] par : paresHash()) {
            boolean sonIguales = par[0].hash().equals(par[1].hash());
            todosIguales &= sonIguales;
            sb.append(String.format("%-20s %s%n", par[0].etiqueta() + ":", par[0].hash()));
            sb.append(String.format("%-20s %s%n", par[1].etiqueta() + ":", par[1].hash()));
            sb.append("Resultado: ").append(sonIguales ? "IGUALES" : "DIFERENTES").append("\n\n");
        }
        sb.append(todosIguales
                ? "La imagen recuperada es idéntica a la original: el descifrado es correcto."
                : "Los resúmenes difieren: la imagen recuperada NO es idéntica (llave/IV incorrectos o datos alterados).");
        if (contenidoRecuperado == Contenido.PIXELES)
            sb.append("\n\nSe cifraron los píxeles: se compara el SHA-256 de la secuencia de bytes RGB(A).\n"
                    + "Para comparar archivos idénticos byte a byte use \"Archivo completo\".");
        mostrarMonoespaciado("Validación SHA-256", sb.toString(), todosIguales);
        registro("Validación SHA-256: " + (todosIguales ? "IGUALES" : "DIFERENTES"));
    }

    private void verificarDosArchivos() {
        JFileChooser fc = selector();
        fc.setDialogTitle("Seleccione la imagen ORIGINAL");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path a = fc.getSelectedFile().toPath();
        fc.setDialogTitle("Seleccione la imagen RECUPERADA");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        Path b = fc.getSelectedFile().toPath();
        ejecutarTarea("Calculando SHA-256", () -> {
            StringBuilder sb = new StringBuilder();
            String ha = FuncionHash.sha256(a), hb = FuncionHash.sha256(b);
            sb.append("Archivo 1: ").append(a.getFileName()).append('\n').append("  SHA-256: ").append(ha).append('\n');
            sb.append("Archivo 2: ").append(b.getFileName()).append('\n').append("  SHA-256: ").append(hb).append('\n');
            sb.append("Archivos: ").append(ha.equals(hb) ? "IDÉNTICOS" : "DIFERENTES").append("\n\n");
            boolean iguales = ha.equals(hb);
            try {
                DatosImagen ia = DatosImagen.cargar(a), ib = DatosImagen.cargar(b);
                String pa = FuncionHash.sha256(DatosImagen.aBytesPixeles(ia.imagen(), 4));
                String pb = FuncionHash.sha256(DatosImagen.aBytesPixeles(ib.imagen(), 4));
                sb.append("Píxeles 1 SHA-256: ").append(pa).append('\n');
                sb.append("Píxeles 2 SHA-256: ").append(pb).append('\n');
                sb.append("Píxeles: ").append(pa.equals(pb) ? "IDÉNTICOS" : "DIFERENTES");
                iguales |= pa.equals(pb);
            } catch (IOException ex) {
                sb.append("(No se compararon píxeles: ").append(ex.getMessage()).append(')');
            }
            return new Object[]{sb.toString(), iguales};
        }, res -> {
            mostrarMonoespaciado("Verificación SHA-256", (String) res[0], (Boolean) res[1]);
            registro("Verificación de archivos:\n" + sangrar((String) res[0]));
        });
    }

    private void mostrarPixel(int x, int y) {
        for (PanelImagen p : new PanelImagen[]{panelOriginal, panelCifrada, panelRecuperada}) p.marcarPixel(x, y);
        if (x < 0) {
            infoPixel.setFont(Tema.fuente(Font.PLAIN, 12f));
            infoPixel.setForeground(Tema.TENUE);
            infoPixel.setText("Pase el cursor sobre una imagen para ver los componentes RGB del mismo píxel en las tres  ·  doble clic = tamaño real");
            return;
        }
        infoPixel.setFont(Tema.mono(12.5f));
        infoPixel.setForeground(Tema.AZUL_MARINO);
        StringBuilder sb = new StringBuilder("Píxel (" + x + ", " + y + ")   ");
        agregarPixel(sb, "Original", panelOriginal.imagen(), x, y);
        agregarPixel(sb, "Cifrada", panelCifrada.imagen(), x, y);
        agregarPixel(sb, "Recuperada", panelRecuperada.imagen(), x, y);
        infoPixel.setText(sb.toString());
    }

    private static void agregarPixel(StringBuilder sb, String nombre, BufferedImage img, int x, int y) {
        if (img == null || x >= img.getWidth() || y >= img.getHeight()) return;
        int[] c = DatosImagen.rgba(img, x, y);
        sb.append(String.format("%s: R=%3d G=%3d B=%3d", nombre, c[0], c[1], c[2]));
        if (img.getColorModel().hasAlpha()) sb.append(String.format(" A=%3d", c[3]));
        sb.append("   ");
    }

    private void actualizarValidacion() {
        hashOriginal.setText(original == null ? "— (abra una imagen)" : FuncionHash.sha256(
                contenidoRecuperado == Contenido.ARCHIVO ? original.bytesArchivo() : original.bytesPixeles()));
        if (bytesRecuperados == null) {
            hashRecuperada.setText("— (descifre para obtener la imagen recuperada)");
            tipoHash.setText("Se compara el SHA-256 de la secuencia de píxeles RGB(A) o del archivo completo, según lo que se cifró.");
            resultadoHash.establecer("PENDIENTE", Tema.FONDO, Tema.TENUE);
            panelRecuperada.ponerInsignia(null, null);
            return;
        }
        List<FilaHash[]> pares = paresHash();
        if (pares.isEmpty()) {
            hashRecuperada.setText(FuncionHash.sha256(bytesRecuperados));
            tipoHash.setText("Abra la imagen original para comparar.");
            resultadoHash.establecer("SIN ORIGINAL", Tema.FONDO, Tema.TENUE);
            return;
        }
        FilaHash[] main = pares.get(0);
        hashOriginal.setText(main[0].hash());
        hashRecuperada.setText(main[1].hash());
        tipoHash.setText("Comparación: " + main[0].etiqueta().toLowerCase(Locale.ROOT) + " vs. "
                + main[1].etiqueta().toLowerCase(Locale.ROOT) + (pares.size() > 1 ? "  (los píxeles también se verificaron)" : ""));
        boolean iguales = pares.stream().allMatch(p -> p[0].hash().equals(p[1].hash()));
        if (iguales) {
            resultadoHash.establecer("IGUALES", Tema.EXITO_SUAVE, Tema.EXITO);
            panelRecuperada.ponerInsignia("SHA-256 IGUAL", Tema.EXITO);
        } else {
            resultadoHash.establecer("DIFERENTES", Tema.PELIGRO_SUAVE, Tema.PELIGRO);
            panelRecuperada.ponerInsignia("SHA-256 DISTINTO", Tema.PELIGRO);
        }
    }

    private <T> void ejecutarTarea(String nombre, Callable<T> tarea, Consumer<T> alTerminar) {
        if (ocupado) return;
        ponerOcupado(true, nombre);
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception { return tarea.call(); }

            @Override
            protected void done() {
                ponerOcupado(false, null);
                try {
                    alTerminar.accept(get());
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    registro("ERROR en \"" + nombre + "\": " + causa.getMessage());
                    error(nombre, causa.getMessage() == null ? causa.toString() : causa.getMessage());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException ex) {
                    registro("ERROR: " + ex);
                    error(nombre, String.valueOf(ex.getMessage()));
                }
            }
        }.execute();
    }

    private void ponerOcupado(boolean valor, String nombre) {
        ocupado = valor;
        for (JComponent c : componentesAccion) c.setEnabled(!valor);
        areaLlave.setEditable(!valor);
        if (!valor) actualizarEstadoConfiguracion();
        else { campoIv.setEnabled(false); botonGenerarIv.setEnabled(false); botonExportarPublica.setEnabled(false); }
        progreso.setIndeterminate(valor);
        progreso.setValue(0);
        etiquetaEstado.setText(valor ? nombre + "…" : "Listo");
        progreso.repaint();
        setCursor(valor ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR) : null);
    }

    private void ponerProgreso(int porcentaje) {
        SwingUtilities.invokeLater(() -> {
            if (!ocupado) return;
            progreso.setIndeterminate(false);
            progreso.setValue(porcentaje);
            etiquetaEstado.setText(etiquetaEstado.getText().replaceAll(" \\d+%$", "") + " " + porcentaje + "%");
        });
    }

    private void registro(String mensaje) {
        String hora = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        registro.append("[" + hora + "] " + mensaje + "\n");
        registro.setCaretPosition(registro.getDocument().getLength());
    }

    private void error(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarMonoespaciado(String titulo, String texto, boolean ok) {
        JTextArea ta = new JTextArea(texto);
        ta.setFont(MONO);
        ta.setEditable(false);
        JScrollPane sp = new JScrollPane(ta);
        sp.setPreferredSize(new Dimension(760, 260));
        JOptionPane.showMessageDialog(this, sp, titulo, ok ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
    }

    private boolean requerirImagen() {
        if (original == null) {
            error("Sin imagen", "Primero abra una imagen (BMP, PNG, JPG o JPEG).");
            return false;
        }
        return true;
    }

    private File ultimoDirectorio = new File(System.getProperty("user.home"));

    private JFileChooser selector() {
        JFileChooser fc = new JFileChooser(ultimoDirectorio) {
            @Override
            public void approveSelection() {
                ultimoDirectorio = getCurrentDirectory();
                if (getDialogType() == SAVE_DIALOG && getSelectedFile().exists()) {
                    int r = JOptionPane.showConfirmDialog(this, "El archivo ya existe. ¿Reemplazarlo?", "Confirmar", JOptionPane.YES_NO_OPTION);
                    if (r != JOptionPane.YES_OPTION) return;
                }
                super.approveSelection();
            }
        };
        return fc;
    }

    private static Path asegurarExtension(Path p, String ext) {
        String nombre = p.getFileName().toString();
        return nombre.toLowerCase(Locale.ROOT).endsWith("." + ext) ? p : p.resolveSibling(nombre + "." + ext);
    }

    private static String nombreBase(String nombreArchivo) {
        int punto = nombreArchivo.lastIndexOf('.');
        return punto > 0 ? nombreArchivo.substring(0, punto) : nombreArchivo;
    }

    private static String nombreContenido(Contenido p) { return p == Contenido.PIXELES ? "píxeles RGB" : "archivo completo"; }

    private static String sangrar(String s) { return "    " + s.replace("\n", "\n    "); }

    private static String escapar(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    void demoCargar(Path imagen) throws IOException {
        original = DatosImagen.cargar(imagen);
        panelOriginal.ponerImagen(original.imagen(), original.nombreFormato() + "  " + original.ancho() + "×" + original.alto()
                + "  " + String.format(Locale.US, "%,d", original.tamanoArchivo()) + " bytes");
        actualizarInfoImagen();
    }

    void demoConfigurar(Algoritmo alg, Modo modo) {
        cajaAlgoritmo.setSelectedItem(alg);
        if (modo != null) cajaModo.setSelectedItem(modo);
    }

    void demoGenerarLlave() { generarLlave(); }

    void demoCifrar() { cifrar(); }

    void demoDescifrar() { descifrar(); }

    boolean estaOcupado() { return ocupado; }

    void demoContenido(Contenido p) { cajaContenido.setSelectedItem(p); }

    String demoRegistro() { return registro.getText(); }
}
