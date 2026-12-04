package Vista;

import Modelo.Ticket;
import java.awt.BorderLayout;
import java.awt.Color;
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
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * Orden de ingreso: comprobante que se entrega al cliente cuando deja su equipo.
 * Los datos del cliente, del equipo y de la falla salen del ticket guardado en la base de datos.
 * No lleva presupuesto: ese se comunica después del diagnóstico.
 */
public class OrdenIngreso extends JDialog {

    // ---- Datos de la empresa ----
    private static final String EMPRESA = "ServiPC";
    private static final String SLOGAN = "Soluciones Informáticas";
    private static final String DIRECCION = "San Pedro Sula, Cortés, Honduras";
    private static final String CONTACTO = "Tel: (504) 2200-0000  ·  DarwinR@servipc.com";

    // ---- Políticas del servicio ----
    private static final String COSTO_DIAGNOSTICO = "L. 150.00";
    private static final int DIAS_BODEGA = 30;
    private static final int DIAS_ABANDONO = 90;

    private static final Color AZUL_MARINO = Color.decode("#0F2D5B");
    private static final Color AZUL_ELECTRICO = Color.decode("#007BFF");
    private static final Color GRIS_MEDIO = Color.decode("#6B7280");
    private static final Color GRIS_CLARO = Color.decode("#F3F4F6");
    private static final Color GRIS_OSCURO = Color.decode("#1F2937");
    private static final Color BORDE = new Color(209, 213, 219);

    private static final int ANCHO_HOJA = 680 + 20 * Util.Letra.EXTRA;   // más ancha si la letra es más grande
    private static final int ANCHO_UTIL = ANCHO_HOJA - 88;   // ancho menos los márgenes laterales

    private final JPanel hoja;

    public OrdenIngreso(Window owner, Ticket ticket) {
        super(owner, "Orden de ingreso N.º " + numero(ticket), ModalityType.APPLICATION_MODAL);
        hoja = crearHoja(ticket);

        // "Mesa" gris con la hoja blanca centrada, con scroll
        JPanel mesa = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 24));
        mesa.setBackground(new Color(209, 213, 219));
        mesa.add(hoja);
        JScrollPane scroll = new JScrollPane(mesa);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        // Barra inferior con acciones
        JPanel barra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 12));
        barra.setBackground(Color.WHITE);
        JButton btnCerrar = boton("Cerrar", false);
        JButton btnImprimir = boton("Imprimir", true);
        btnCerrar.addActionListener(e -> dispose());
        btnImprimir.addActionListener(e -> imprimir());
        barra.add(btnCerrar);
        barra.add(btnImprimir);

        setLayout(new BorderLayout());
        add(scroll, BorderLayout.CENTER);
        add(barra, BorderLayout.SOUTH);

        int altoPantalla = Toolkit.getDefaultToolkit().getScreenSize().height;
        setSize(ANCHO_HOJA + 60, Math.min(900, altoPantalla - 80));
        setLocationRelativeTo(owner);
    }

    // ---------- La hoja ----------

    static String numero(Ticket t) {
        return String.format("%04d", t.id);
    }

    /** Arma la hoja completa. Es estático para poder probarla sin abrir la ventana. */
    static JPanel crearHoja(Ticket t) {
        JPanel h = new JPanel();
        h.setLayout(new BoxLayout(h, BoxLayout.Y_AXIS));
        h.setBackground(Color.WHITE);
        h.setBorder(new EmptyBorder(30, 44, 30, 44));

        h.add(encabezado(t));
        h.add(Box.createVerticalStrut(16));

        h.add(seccion("DATOS DEL CLIENTE"));
        h.add(Box.createVerticalStrut(8));
        h.add(dosColumnas(campo("Nombre", t.cliente), campo("Identificación (DNI / RTN)", t.identificacion)));
        h.add(Box.createVerticalStrut(6));
        h.add(dosColumnas(campo("Teléfono", t.telefono), campo("Correo electrónico", t.correo)));
        h.add(Box.createVerticalStrut(14));

        h.add(seccion("DATOS DEL EQUIPO"));
        h.add(Box.createVerticalStrut(8));
        h.add(dosColumnas(campo("Tipo de equipo", etiquetaTipo(t.tipoEquipo)), campo("Marca y modelo", t.equipoDescripcion)));
        h.add(Box.createVerticalStrut(6));
        h.add(dosColumnas(campo("Número de serie", t.serie), campo("Servicio solicitado", t.tipoServicio)));
        h.add(Box.createVerticalStrut(14));

        h.add(seccion("ESTADO FÍSICO Y ACCESORIOS RECIBIDOS"));
        h.add(Box.createVerticalStrut(8));
        h.add(cuadroTexto(vacio(t.observaciones) ? "Sin observaciones registradas al momento del ingreso." : t.observaciones, 44));
        h.add(Box.createVerticalStrut(14));

        h.add(seccion("FALLA REPORTADA POR EL CLIENTE"));
        h.add(Box.createVerticalStrut(8));
        h.add(cuadroTexto(t.falla, 52));
        h.add(Box.createVerticalStrut(14));

        h.add(seccion("REVISIÓN Y DIAGNÓSTICO"));
        h.add(Box.createVerticalStrut(8));
        h.add(parrafo("Todo equipo recibido pasa por una revisión técnica para determinar la falla y su posible solución. "
                + "Con su firma, el cliente autoriza esta revisión y acepta el costo indicado.", 12, GRIS_OSCURO, false));
        h.add(Box.createVerticalStrut(6));
        h.add(filaCosto("Costo de revisión y diagnóstico", COSTO_DIAGNOSTICO));
        h.add(Box.createVerticalStrut(4));
        h.add(parrafo("Este costo se cobra aunque el cliente decida no continuar con la reparación.", 11, GRIS_MEDIO, false));
        h.add(Box.createVerticalStrut(12));

        h.add(nota("Este documento es una orden de ingreso: comprueba que el equipo fue recibido y no es un presupuesto "
                + "ni una factura. El presupuesto de la reparación se comunicará al cliente por teléfono o correo "
                + "electrónico, y no se realizará ningún trabajo adicional al diagnóstico sin su aprobación."));
        h.add(Box.createVerticalStrut(14));

        h.add(seccion("CONDICIONES DEL SERVICIO"));
        h.add(Box.createVerticalStrut(8));
        h.add(parrafo(
                "1. Este comprobante es necesario para retirar el equipo. Sin él, el equipo solo se entregará al titular, previa identificación.\n"
                + "2. El taller no se hace responsable por la pérdida de información almacenada en discos duros u otros medios. "
                + "Es responsabilidad del cliente respaldar sus datos antes de entregar el equipo.\n"
                + "3. Una vez notificado que el equipo está listo, el cliente dispone de " + DIAS_BODEGA + " días para retirarlo. "
                + "Pasado ese plazo se aplicará un cargo por almacenamiento en bodega.\n"
                + "4. Los equipos no retirados después de " + DIAS_ABANDONO + " días desde la notificación se considerarán abandonados "
                + "y la empresa podrá disponer de ellos conforme a la ley.\n"
                + "5. Si el cliente no aprueba la reparación, debe retirar su equipo y pagar el costo de revisión y diagnóstico.\n"
                + "6. El taller no responde por fallas ocultas ni por daños anteriores que no sean visibles al recibir el equipo. "
                + "El estado físico indicado en este documento corresponde al momento del ingreso.", 10, GRIS_MEDIO, false));

        h.add(Box.createVerticalGlue());
        h.add(Box.createVerticalStrut(26));
        h.add(firmas(t));
        h.add(Box.createVerticalStrut(10));
        h.add(parrafo("Conserve este comprobante. Para consultar el estado de su equipo, indique el N.º de orden "
                + numero(t) + ".", 10, GRIS_MEDIO, false));

        Dimension pref = h.getPreferredSize();
        h.setPreferredSize(new Dimension(ANCHO_HOJA, Math.max(pref.height, 900)));
        return h;
    }

    private static JPanel encabezado(Ticket t) {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90 + Util.Letra.EXTRA));

        // Logo (si no se encuentra, simplemente no se muestra)
        java.net.URL url = OrdenIngreso.class.getResource("/imagenes/logo.png");
        if (url != null) {
            Image img = new ImageIcon(url).getImage().getScaledInstance(-1, 70, Image.SCALE_SMOOTH);
            p.add(new JLabel(new ImageIcon(img)), BorderLayout.WEST);
        }

        JPanel datos = new JPanel();
        datos.setLayout(new BoxLayout(datos, BoxLayout.Y_AXIS));
        datos.setOpaque(false);
        datos.add(texto(EMPRESA, 20, true, AZUL_MARINO));
        datos.add(texto(SLOGAN, 12, false, GRIS_MEDIO));
        datos.add(texto(DIRECCION, 11, false, GRIS_MEDIO));
        datos.add(texto(CONTACTO, 11, false, GRIS_MEDIO));
        p.add(datos, BorderLayout.CENTER);

        // Recuadro con el número de orden y la fecha
        JPanel caja = new JPanel();
        caja.setLayout(new BoxLayout(caja, BoxLayout.Y_AXIS));
        caja.setBackground(GRIS_CLARO);
        caja.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), new EmptyBorder(8, 14, 8, 14)));
        caja.add(texto("ORDEN DE INGRESO", 11, true, GRIS_MEDIO));
        caja.add(texto("N.º " + numero(t), 20, true, AZUL_ELECTRICO));
        caja.add(texto("Fecha: " + dato(t.fechaIngreso), 11, false, GRIS_OSCURO));
        p.add(caja, BorderLayout.EAST);
        return p;
    }

    private static JPanel seccion(String titulo) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(AZUL_MARINO);
        p.setBorder(new EmptyBorder(5, 10, 5, 10));
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28 + Util.Letra.EXTRA));
        JLabel l = new JLabel(titulo);
        l.setFont(new Font("SansSerif", Font.BOLD, 12 + Util.Letra.EXTRA));
        l.setForeground(Color.WHITE);
        p.add(l, BorderLayout.WEST);
        return p;
    }

    private static JPanel campo(String etiqueta, String valor) {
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

    private static JPanel dosColumnas(JPanel a, JPanel b) {
        JPanel p = new JPanel(new GridLayout(1, 2, 16, 0));
        p.setOpaque(false);
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44 + 2 * Util.Letra.EXTRA));
        p.add(a);
        p.add(b);
        return p;
    }

    /** Recuadro con borde para texto libre; el alto se ajusta al contenido. */
    private static JPanel cuadroTexto(String contenido, int altoMinimo) {
        JTextArea a = areaPlana(contenido, 13, GRIS_OSCURO);
        a.setSize(ANCHO_UTIL - 24, Short.MAX_VALUE);
        int alto = Math.max(altoMinimo, a.getPreferredSize().height + 18);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), new EmptyBorder(8, 10, 8, 10)));
        p.add(a, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(ANCHO_UTIL, alto));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        return p;
    }

    /** Texto de varias líneas sin borde (condiciones, avisos). */
    private static JTextArea parrafo(String contenido, int tamano, Color color, boolean negrita) {
        JTextArea a = areaPlana(contenido, tamano, color);
        if (negrita) {
            a.setFont(a.getFont().deriveFont(Font.BOLD));
        }
        a.setSize(ANCHO_UTIL, Short.MAX_VALUE);
        Dimension d = new Dimension(ANCHO_UTIL, a.getPreferredSize().height);
        a.setPreferredSize(d);
        a.setMaximumSize(new Dimension(Integer.MAX_VALUE, d.height));
        a.setAlignmentX(Box.LEFT_ALIGNMENT);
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

    /** Aviso sobre fondo gris claro. */
    private static JPanel nota(String contenido) {
        JTextArea a = areaPlana(contenido, 11, GRIS_OSCURO);
        a.setSize(ANCHO_UTIL - 28, Short.MAX_VALUE);
        int alto = a.getPreferredSize().height + 20;

        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(GRIS_CLARO);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 0, 0, AZUL_ELECTRICO), new EmptyBorder(10, 12, 10, 12)));
        p.add(a, BorderLayout.CENTER);
        p.setPreferredSize(new Dimension(ANCHO_UTIL, alto));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, alto));
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        return p;
    }

    private static JPanel filaCosto(String concepto, String monto) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(GRIS_CLARO);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE), new EmptyBorder(6, 10, 6, 10)));
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32 + Util.Letra.EXTRA));
        JLabel a = texto(concepto, 13, true, GRIS_OSCURO);
        JLabel b = texto(monto, 13, true, AZUL_MARINO);
        b.setHorizontalAlignment(SwingConstants.RIGHT);
        p.add(a, BorderLayout.WEST);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    private static JPanel firmas(Ticket t) {
        JPanel p = new JPanel(new GridLayout(1, 2, 60, 0));
        p.setOpaque(false);
        p.setAlignmentX(Box.LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82 + 2 * Util.Letra.EXTRA));
        String id = vacio(t.identificacion) ? "" : "  ·  " + t.identificacion;
        p.add(bloqueFirma("Firma del cliente", t.cliente + id));
        p.add(bloqueFirma("<html><center>Recibido por · Firma y sello<br>de " + EMPRESA
                + "</center></html>", t.receptor));
        return p;
    }

    private static JPanel bloqueFirma(String titulo, String subtitulo) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, GRIS_OSCURO), new EmptyBorder(6, 0, 0, 0)));
        JLabel t = texto(titulo, 12, true, GRIS_OSCURO);
        t.setAlignmentX(Box.CENTER_ALIGNMENT);
        JLabel s = texto(dato(subtitulo), 10, false, GRIS_MEDIO);
        s.setAlignmentX(Box.CENTER_ALIGNMENT);
        p.add(t);
        p.add(s);
        return p;
    }

    private static JLabel texto(String t, int size, boolean negrita, Color color) {
        JLabel l = new JLabel(t);
        l.setFont(new Font("SansSerif", negrita ? Font.BOLD : Font.PLAIN, size + 1 + Util.Letra.EXTRA));
        l.setForeground(color);
        return l;
    }

    // ---------- Utilidades ----------

    private static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Un campo sin dato se imprime con un guion para que no quede un hueco. */
    private static String dato(String s) {
        return vacio(s) ? "—" : s.trim();
    }

    static String etiquetaTipo(String codigo) {
        if (codigo == null) {
            return "—";
        }
        switch (codigo) {
            case "LAPTOP":     return "Laptop";
            case "ESCRITORIO": return "PC de escritorio";
            case "IMPRESORA":  return "Impresora";
            case "RED":        return "Equipo de red";
            default:           return "Otro";
        }
    }

    private JButton boton(String texto, boolean principal) {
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

    // ---------- Impresión ----------

    /** Abre el diálogo de impresión; ahí también se puede elegir "Guardar como PDF". */
    private void imprimir() {
        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Orden de ingreso");
        job.setPrintable((g, pf, pagina) -> {
            if (pagina > 0) {
                return Printable.NO_SUCH_PAGE;
            }
            Graphics2D g2 = (Graphics2D) g;
            g2.translate(pf.getImageableX(), pf.getImageableY());
            double escala = Math.min(pf.getImageableWidth() / hoja.getWidth(),
                    pf.getImageableHeight() / hoja.getHeight());
            g2.scale(escala, escala);
            hoja.printAll(g2);
            return Printable.PAGE_EXISTS;
        });
        if (job.printDialog()) {
            try {
                job.print();
            } catch (PrinterException ex) {
                Dialogo.error(this, "No se pudo imprimir. Revise que haya una impresora disponible.");
            }
        }
    }
}
