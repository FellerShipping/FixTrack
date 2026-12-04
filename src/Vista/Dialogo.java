package Vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;

/**
 * Ventanas de mensaje con el estilo del sistema (en lugar de los cuadros grises de Java):
 * éxito, aviso, error, confirmación, pedir un texto y formularios de edición.
 */
public final class Dialogo {

    public enum Tipo { EXITO, AVISO, ERROR, PREGUNTA }

    private Dialogo() {
    }

    private static Color color(Tipo t) {
        switch (t) {
            case EXITO: return UI.VERDE;
            case AVISO: return UI.AMBAR;
            case ERROR: return UI.ROJO;
            default: return UI.AZUL_ELECTRICO;
        }
    }

    private static Icono.Tipo icono(Tipo t) {
        switch (t) {
            case EXITO: return Icono.Tipo.OK;
            case AVISO: return Icono.Tipo.ALERTA;
            case ERROR: return Icono.Tipo.ERROR;
            default: return Icono.Tipo.PREGUNTA;
        }
    }

    /** Círculo de color con el icono. */
    private static JComponent insignia(Tipo t) {
        Color c = color(t);
        int d = 46 + Util.Letra.EXTRA;
        JPanel p = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(c.getRed(), c.getGreen(), c.getBlue(), 35));
                g2.fillOval(0, 0, d, d);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(d, d));
        p.add(new JLabel(new Icono(icono(t), 22 + Util.Letra.EXTRA / 2, c)));
        JPanel env = new JPanel(new BorderLayout());
        env.setOpaque(false);
        env.add(p, BorderLayout.NORTH);
        return env;
    }

    private static JDialog base(Component origen, String titulo) {
        Window w = origen == null ? null : (origen instanceof Window ? (Window) origen : SwingUtilities.getWindowAncestor(origen));
        JDialog d = new JDialog(w, titulo, JDialog.ModalityType.APPLICATION_MODAL);
        d.setResizable(false);
        return d;
    }

    /** Arma la ventana: icono + título + mensaje + botones. Devuelve true si se pulsó el botón principal. */
    private static boolean mostrar(Component origen, Tipo tipo, String titulo, String mensaje, JComponent extra,
                                   String textoSi, String textoNo) {
        JDialog d = base(origen, titulo);
        final boolean[] r = {false};

        JPanel cont = new JPanel(new BorderLayout(18, 0));
        cont.setBackground(Color.WHITE);
        cont.setBorder(new EmptyBorder(24, 26, 18, 26));
        cont.add(insignia(tipo), BorderLayout.WEST);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        JLabel t = UI.etiqueta(titulo, 19, true, UI.GRIS_OSCURO);
        t.setAlignmentX(Component.LEFT_ALIGNMENT);
        textos.add(t);
        textos.add(Box.createVerticalStrut(8));
        if (mensaje != null && !mensaje.isEmpty()) {
            JTextArea m = new JTextArea(mensaje.replace("• ", "•  "));
            m.setFont(UI.fuente(Font.PLAIN, 15));
            m.setForeground(UI.GRIS_OSCURO);
            m.setLineWrap(true);
            m.setWrapStyleWord(true);
            m.setEditable(false);
            m.setFocusable(false);
            m.setOpaque(false);
            m.setBorder(null);
            int ancho = 420 + 12 * Util.Letra.EXTRA;
            m.setSize(new Dimension(ancho, Short.MAX_VALUE));
            m.setPreferredSize(new Dimension(ancho, m.getPreferredSize().height));
            m.setAlignmentX(Component.LEFT_ALIGNMENT);
            textos.add(m);
        }
        if (extra != null) {
            textos.add(Box.createVerticalStrut(12));
            extra.setAlignmentX(Component.LEFT_ALIGNMENT);
            textos.add(extra);
        }
        cont.add(textos, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        botones.setOpaque(false);
        botones.setBorder(new EmptyBorder(18, 0, 0, 0));
        if (textoNo != null) {
            botones.add(UI.boton(textoNo, null, UI.SECUNDARIO, d::dispose));
        }
        UI.Boton si = UI.boton(textoSi, null, tipo == Tipo.ERROR && textoNo != null ? UI.PELIGRO : UI.PRINCIPAL, () -> {
            r[0] = true;
            d.dispose();
        });
        botones.add(si);
        cont.add(botones, BorderLayout.SOUTH);

        d.setContentPane(cont);
        d.getRootPane().setDefaultButton(si);
        d.getRootPane().registerKeyboardAction(e -> d.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        d.pack();
        d.setLocationRelativeTo(d.getOwner());
        if (extra instanceof JTextField) {
            d.addWindowListener(new WindowAdapter() {
                @Override
                public void windowOpened(WindowEvent e) {
                    extra.requestFocusInWindow();
                }
            });
        }
        d.setVisible(true);
        return r[0];
    }

    public static void exito(Component origen, String mensaje) {
        mostrar(origen, Tipo.EXITO, "Listo", mensaje, null, "Aceptar", null);
    }

    public static void aviso(Component origen, String mensaje) {
        mostrar(origen, Tipo.AVISO, "Revise los datos", mensaje, null, "Entendido", null);
    }

    public static void aviso(Component origen, String titulo, String mensaje) {
        mostrar(origen, Tipo.AVISO, titulo, mensaje, null, "Entendido", null);
    }

    public static void error(Component origen, String mensaje) {
        mostrar(origen, Tipo.ERROR, "No se pudo completar", mensaje, null, "Aceptar", null);
    }

    public static boolean confirmar(Component origen, String mensaje) {
        return mostrar(origen, Tipo.PREGUNTA, "Confirmar", mensaje, null, "Sí, continuar", "Cancelar");
    }

    /** Confirmación de algo que no se puede deshacer (botón rojo). */
    public static boolean confirmarPeligro(Component origen, String titulo, String mensaje, String textoSi) {
        return mostrar(origen, Tipo.ERROR, titulo, mensaje, null, textoSi, "Cancelar");
    }

    /**
     * Pide un texto (por ejemplo, el motivo de un rechazo). obligatorio = no deja aceptar vacío.
     * @return el texto, o null si se canceló.
     */
    public static String pedirTexto(Component origen, String titulo, String mensaje, boolean obligatorio, int max) {
        JTextField campo = Entrada.largo(UI.campo(380), max);
        while (true) {
            if (!mostrar(origen, Tipo.PREGUNTA, titulo, mensaje, campo, "Aceptar", "Cancelar")) {
                return null;
            }
            String t = campo.getText().trim();
            if (!obligatorio || t.length() >= 3) {
                return t;
            }
            aviso(origen, "Escriba el motivo (al menos 3 caracteres).");
        }
    }

    /** Muestra un contenido cualquiera (por ejemplo, los datos de un usuario) con un botón Cerrar. */
    public static void contenido(Component origen, String titulo, JComponent contenido) {
        JDialog d = base(origen, titulo);
        JPanel cont = new JPanel(new BorderLayout(0, 16));
        cont.setBackground(Color.WHITE);
        cont.setBorder(new EmptyBorder(22, 26, 18, 26));
        cont.add(UI.etiqueta(titulo, 20, true, UI.GRIS_OSCURO), BorderLayout.NORTH);
        cont.add(contenido, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        b.setOpaque(false);
        b.add(UI.boton("Cerrar", null, UI.PRINCIPAL, d::dispose));
        cont.add(b, BorderLayout.SOUTH);
        d.setContentPane(cont);
        d.pack();
        d.setLocationRelativeTo(d.getOwner());
        d.setVisible(true);
    }

    /** Acción de guardar de un formulario: devuelve true si guardó (y la ventana se cierra). */
    public interface Guardar {
        boolean guardar();
    }

    /**
     * Ventana con un formulario (por ejemplo, editar un cliente). Al cerrar con cambios sin guardar pide confirmación.
     * @return true si se guardó.
     */
    public static boolean formulario(Component origen, String titulo, JComponent formulario, Cambios cambios, Guardar accion) {
        JDialog d = base(origen, titulo);
        d.setResizable(true);
        d.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        final boolean[] r = {false};
        Runnable cerrar = () -> {
            if (cambios == null || !cambios.hayCambios()
                    || confirmar(d, "Hay cambios sin guardar. ¿Desea cerrar y descartarlos?")) {
                d.dispose();
            }
        };
        d.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrar.run();
            }
        });
        JPanel cont = new JPanel(new BorderLayout(0, 16));
        cont.setBackground(UI.GRIS_CLARO);
        cont.setBorder(new EmptyBorder(22, 26, 18, 26));
        cont.add(UI.etiqueta(titulo, 21, true, UI.GRIS_OSCURO), BorderLayout.NORTH);
        UI.Tarjeta t = new UI.Tarjeta();
        t.setLayout(new BorderLayout());
        t.add(formulario, BorderLayout.CENTER);
        JScrollPane s = new JScrollPane(t);
        s.setBorder(null);
        s.getViewport().setBackground(UI.GRIS_CLARO);
        s.getVerticalScrollBar().setUnitIncrement(16);
        cont.add(s, BorderLayout.CENTER);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        b.setOpaque(false);
        b.add(UI.boton("Cancelar", null, UI.SECUNDARIO, cerrar));
        b.add(UI.boton("Guardar cambios", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            if (accion.guardar()) {
                r[0] = true;
                d.dispose();
            }
        }));
        cont.add(b, BorderLayout.SOUTH);
        d.setContentPane(cont);
        d.pack();
        java.awt.Rectangle pantalla = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        d.setSize(Math.min(Math.max(d.getWidth(), 760 + 20 * Util.Letra.EXTRA), pantalla.width - 80),
                Math.min(d.getHeight() + 10, pantalla.height - 80));
        d.setLocationRelativeTo(d.getOwner());
        d.setVisible(true);
        return r[0];
    }

    static void borde(JComponent c, Color color) {
        c.setBorder(BorderFactory.createCompoundBorder(new UI.BordeRedondeado(color), new EmptyBorder(6, 12, 6, 12)));
    }
}
