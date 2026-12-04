package Vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/**
 * Piezas para armar documentos imprimibles (presupuesto, factura) con el mismo diseño
 * de la orden de ingreso, y la ventana que los muestra con el botón Imprimir.
 */
public final class Hoja {

    public static final String EMPRESA = "ServiPC";
    public static final String SLOGAN = "Soluciones Informáticas";
    public static final String DIRECCION = "San Pedro Sula, Cortés, Honduras";
    public static final String CONTACTO = "Tel: (504) 2200-0000  ·  DarwinR@servipc.com";

    static final Color AZUL_MARINO = UI.AZUL_MARINO;
    static final Color AZUL_ELECTRICO = UI.AZUL_ELECTRICO;
    static final Color GRIS_MEDIO = UI.GRIS_MEDIO;
    static final Color GRIS_CLARO = UI.GRIS_CLARO;
    static final Color GRIS_OSCURO = UI.GRIS_OSCURO;
    static final Color BORDE = new Color(209, 213, 219);

    public static final int ANCHO_HOJA = 680 + 20 * Util.Letra.EXTRA;   // más ancha si la letra es más grande
    public static final int ANCHO_UTIL = ANCHO_HOJA - 88;

    private Hoja() {
    }

    /** Hoja blanca vacía; se le agregan las piezas con agregar(). */
    public static JPanel nueva() {
        JPanel h = new JPanel();
        h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBackground(Color.WHITE);
        h.setBorder(new EmptyBorder(30, 44, 30, 44));
        return h;
    }

    public static void agregar(JPanel hoja, JComponent c, int espacio) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        hoja.add(c);
        if (espacio > 0) {
            hoja.add(Box.createVerticalStrut(espacio));
        }
    }

    /** Fija el tamaño final de la hoja (mínimo alto de una página). */
    public static void cerrar(JPanel hoja) {
        Dimension pref = hoja.getPreferredSize();
        hoja.setPreferredSize(new Dimension(ANCHO_HOJA, Math.max(pref.height, 900)));
    }

    /** Logo y datos de la empresa a la izquierda; recuadro con título, número y fecha a la derecha. */
    public static JPanel encabezado(String titulo, String numero, String fecha) {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110 + 2 * Util.Letra.EXTRA));
        java.net.URL url = Hoja.class.getResource("/imagenes/logo.png");
        if (url != null) {
            Image img = new ImageIcon(url).getImage().getScaledInstance(-1, 70, Image.SCALE_SMOOTH);
            p.add(new JLabel(new ImageIcon(img)), BorderLayout.WEST);
        }
        JPanel datos = new JPanel();
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.setOpaque(false);
        datos.add(texto(EMPRESA, 20, true, AZUL_MARINO));
        datos.add(texto(SLOGAN, 12, false, GRIS_MEDIO));
        datos.add(texto(DIRECCION, 9, false, GRIS_MEDIO));
        for (String parte : CONTACTO.split("  ·  ")) {
            datos.add(texto(parte, 9, false, GRIS_MEDIO));
        }
        p.add(datos, BorderLayout.CENTER);
        JPanel caja = new JPanel();
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBackground(GRIS_CLARO);
        caja.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE), new EmptyBorder(8, 14, 8, 14)));
        caja.add(texto(titulo, 11, true, GRIS_MEDIO));
        caja.add(texto(numero, 18, true, AZUL_ELECTRICO));
        caja.add(texto("Fecha: " + fecha, 11, false, GRIS_OSCURO));
        p.add(caja, BorderLayout.EAST);
        return p;
    }

    public static JPanel seccion(String titulo) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AZUL_MARINO);
        p.setBorder(new EmptyBorder(5, 10, 5, 10));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28 + Util.Letra.EXTRA));
        JLabel l = new JLabel(titulo);
        l.setFont(new Font("SansSerif", Font.BOLD, 12 + Util.Letra.EXTRA));
        l.setForeground(Color.WHITE);
        p.add(l, BorderLayout.WEST);
        return p;
    }

    public static JPanel campo(String etiqueta, String valor) {
        JPanel p = new JPanel(new BorderLayout(0, 1));
        p.setOpaque(false);
        JLabel e = new JLabel(etiqueta);
        e.setFont(new Font("SansSerif", Font.BOLD, 11 + Util.Letra.EXTRA));
        e.setForeground(GRIS_MEDIO);
        JLabel v = new JLabel(dato(valor));
        v.setFont(new Font("SansSerif", Font.PLAIN, 14 + Util.Letra.EXTRA));
        v.setForeground(GRIS_OSCURO);
        p.add(e, BorderLayout.NORTH);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    public static JPanel dosColumnas(JPanel a, JPanel b) {
        JPanel p = new JPanel(new GridLayout(1, 2, 16, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44 + 2 * Util.Letra.EXTRA));
        p.add(a);
        p.add(b);
        return p;
    }

    public static JPanel cuadroTexto(String contenido, int altoMinimo) {
        JTextArea a = areaPlana(dato(contenido), 13, GRIS_OSCURO);
        a.setSize(ANCHO_UTIL - 24, Short.MAX_VALUE);
        int alto = Math.max(altoMinimo, a.getPreferredSize().height + 18);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDE), new EmptyBorder(8, 10, 8, 10)));
        p.add(a, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(ANCHO_UTIL, alto));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
        return p;
    }

    public static JTextArea parrafo(String contenido, int tamano, Color color, boolean negrita) {
        JTextArea a = areaPlana(contenido, tamano, color);
        if (negrita) {
            a.setFont(a.getFont().deriveFont(Font.BOLD));
        }
        a.setSize(ANCHO_UTIL, Short.MAX_VALUE);
        Dimension d = new Dimension(ANCHO_UTIL, a.getPreferredSize().height);
        a.setPreferredSize(d);
        a.setMaximumSize(new Dimension(Integer.MAX_VALUE, d.height));
        return a;
    }

    private static JTextArea areaPlana(String contenido, int tamano, Color color) {
        JTextArea a = new JTextArea(contenido);
        a.setFont(new Font("SansSerif", Font.PLAIN, tamano + 1 + Util.Letra.EXTRA));
        a.setForeground(color);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        a.setBorder(null);
        return a;
    }

    public static JPanel nota(String contenido) {
        JTextArea a = areaPlana(contenido, 11, GRIS_OSCURO);
        a.setSize(ANCHO_UTIL - 28, Short.MAX_VALUE);
        int alto = a.getPreferredSize().height + 20;
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(GRIS_CLARO);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 3, 0, 0, AZUL_ELECTRICO),
                new EmptyBorder(10, 12, 10, 12)));
        p.add(a, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(ANCHO_UTIL, alto));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
        return p;
    }

    /** Fila "concepto ........ monto". total = resaltada. */
    public static JPanel filaMonto(String concepto, String monto, boolean total) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setBackground(total ? AZUL_MARINO : Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE),
                new EmptyBorder(6, 10, 6, 10)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32 + Util.Letra.EXTRA));
        JLabel a = texto(concepto, 12, total, total ? Color.WHITE : GRIS_OSCURO);
        JLabel b = texto(monto, 12, true, total ? Color.WHITE : AZUL_MARINO);
        b.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(a, BorderLayout.CENTER);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    /** Tabla sencilla de 4 columnas (concepto, cantidad, precio, importe). */
    public static JPanel filaTabla(String c1, String c2, String c3, String c4, boolean cabecera) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setBackground(cabecera ? GRIS_CLARO : Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE),
                new EmptyBorder(5, 10, 5, 10)));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30 + Util.Letra.EXTRA));
        p.add(texto(c1, 12, cabecera, GRIS_OSCURO), BorderLayout.CENTER);
        JPanel der = new JPanel(new GridLayout(1, 3, 8, 0));
        der.setOpaque(false);
        for (String c : new String[]{c2, c3, c4}) {
            JLabel l = texto(c, 12, cabecera, GRIS_OSCURO);
            l.setHorizontalAlignment(SwingConstants.RIGHT);
            der.add(l);
        }
        der.setPreferredSize(new Dimension(300 + 6 * Util.Letra.EXTRA, der.getPreferredSize().height));
        p.add(der, BorderLayout.EAST);
        return p;
    }

    public static JPanel firmas(String t1, String s1, String t2, String s2) {
        JPanel p = new JPanel(new GridLayout(1, 2, 60, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100 + 3 * Util.Letra.EXTRA));
        p.add(bloqueFirma(t1, s1));
        p.add(bloqueFirma(t2, s2));
        return p;
    }

    private static JPanel bloqueFirma(String titulo, String subtitulo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, GRIS_OSCURO),
                new EmptyBorder(6, 0, 0, 0)));
        JLabel t = texto("<html><center>" + titulo.replace(" · ", "<br>") + "</center></html>", 12, true, GRIS_OSCURO);
        t.setHorizontalAlignment(SwingConstants.CENTER);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel s = texto(dato(subtitulo), 10, false, GRIS_MEDIO);
        s.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(t);
        p.add(s);
        return p;
    }

    public static JLabel texto(String t, int size, boolean negrita, Color color) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", negrita ? Font.BOLD : Font.PLAIN, size + 1 + Util.Letra.EXTRA));
        l.setForeground(color);
        return l;
    }

    public static String dato(String s) {
        return s == null || s.trim().isEmpty() ? "—" : s.trim();
    }

    // ===================== Ventana con la hoja =====================

    /** Muestra la hoja en una ventana con los botones Cerrar e Imprimir (o guardar como PDF). */
    public static void mostrar(Component origen, String tituloVentana, JPanel hoja, String nombreTrabajo) {
        Window owner = origen == null ? null : SwingUtilities.getWindowAncestor(origen);
        JDialog v = new JDialog(owner, tituloVentana, JDialog.ModalityType.APPLICATION_MODAL);
        JPanel mesa = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 24));
        mesa.setBackground(new Color(209, 213, 219));
        mesa.add(hoja);
        JScrollPane scroll = new JScrollPane(mesa);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Color.WHITE);
        JButton cerrar = boton("Cerrar", false);
        JButton imprimir = boton("Imprimir / guardar PDF", true);
        cerrar.addActionListener(e -> v.dispose());
        imprimir.addActionListener(e -> imprimir(v, hoja, nombreTrabajo));
        barra.add(cerrar);
        barra.add(imprimir);

        v.setLayout(new BorderLayout());
        v.add(scroll, BorderLayout.CENTER);
        v.add(barra, BorderLayout.SOUTH);
        int alto = Toolkit.getDefaultToolkit().getScreenSize().height;
        v.setSize(ANCHO_HOJA + 60, Math.min(900, alto - 80));
        v.setLocationRelativeTo(owner);
        v.setVisible(true);
    }

    private static JButton boton(String texto, boolean principal) {
        JButton b = new JButton(texto);
        b.setFont(new Font("SansSerif", Font.BOLD, 14 + Util.Letra.EXTRA));
        b.setOpaque(true);
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setBackground(principal ? AZUL_ELECTRICO : GRIS_CLARO);
        b.setForeground(principal ? Color.WHITE : GRIS_OSCURO);
        b.setBorder(new EmptyBorder(10, 18, 10, 18));
        b.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return b;
    }

    /** Escala la hoja a una página. En el diálogo de impresión se puede elegir "Guardar como PDF". */
    private static void imprimir(Component padre, JPanel hoja, String nombre) {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName(nombre);
        job.setPrintable((g, pf, pagina) -> {
            if (pagina > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double escala = Math.min(pf.getImageableWidth() / hoja.getWidth(), pf.getImageableHeight() / hoja.getHeight());
            g2.scale(escala, escala);
            hoja.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                Dialogo.error(padre, "No se pudo imprimir. Revise que haya una impresora disponible.");
            }
        }
    }
}
