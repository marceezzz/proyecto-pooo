package src;

import src.interfaz.InterfazRestaurante;

/** Punto de entrada: inicia la interfaz, sin reglas del negocio. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        java.awt.EventQueue.invokeLater(() -> new InterfazRestaurante().setVisible(true));
    }
}
