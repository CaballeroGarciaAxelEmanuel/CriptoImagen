package criptoimagen;

import criptoimagen.interfaz.VentanaPrincipal;
import criptoimagen.interfaz.Tema;

import javax.swing.SwingUtilities;

public final class Aplicacion {
    private Aplicacion() { }

    public static void main(String[] args) {
        if (Runtime.version().feature() < 21) {
            System.err.println("Se requiere Java 21 o superior (versión actual: " + Runtime.version() + ")");
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> {
            Tema.instalar();
            new VentanaPrincipal().setVisible(true);
        });
    }
}
