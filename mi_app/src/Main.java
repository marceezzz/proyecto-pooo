package src;

import java.io.IOException;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import src.interfaz.InterfazRestaurante;

/** Punto de entrada de la aplicación. */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new InterfazRestaurante().setVisible(true);
            } catch (IOException | ClassNotFoundException e) {
                JOptionPane.showMessageDialog(null,
                        "No se pudieron cargar los datos: " + e.getMessage(),
                        "Error de inicio", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
