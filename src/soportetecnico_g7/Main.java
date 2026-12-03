package soportetecnico_g7;

import Vista.Login;
import javax.swing.JFrame;
import javax.swing.UIDefaults;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import java.awt.EventQueue;
import java.awt.Font;
import java.util.Locale;

/**
 * @author GRUPO #1: - OLMAN GARCIA - DAVID FUENTES - DARWIN RIVAS - Angel
 * Punto de entrada del Sistema de Soporte Técnico.
 */
public class Main {

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            ampliarFuentesPredeterminadas();
            JFrame frame = new JFrame("FixTrack - Grupo #1");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setMinimumSize(new java.awt.Dimension(1000, 600));
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setResizable(true);

            CambiarEscena cambiarEscena = new CambiarEscena(frame);

            Login login = new Login(cambiarEscena);
            frame.setContentPane(login);
            frame.setVisible(true);
        });
    }

    private static void ampliarFuentesPredeterminadas() {
        UIDefaults defaults = UIManager.getLookAndFeelDefaults();
        for (Object clave : defaults.keySet().toArray()) {
            if (clave.toString().toLowerCase(Locale.ROOT).endsWith("font")
                    && defaults.get(clave) instanceof Font) {
                Font fuente = defaults.getFont(clave);
                UIManager.put(clave, new FontUIResource(fuente.deriveFont(fuente.getSize2D() + 3f + Util.Letra.EXTRA)));
            }
        }
    }
}
