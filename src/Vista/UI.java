package Vista;

import Modelo.ReglaNegocio;
import Util.Letra;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/**
 * Componentes visuales compartidos por las pantallas: paleta, tarjetas, botones, campos,
 * tablas, pestañas, indicadores, mensajes y formatos. Así todas las pantallas se ven iguales.
 */
public final class UI {

    // ---- Paleta corporativa ----
    public static final Color AZUL_MARINO = Color.decode("#0F2D5B");
    public static final Color AZUL_ELECTRICO = Color.decode("#007BFF");
    public static final Color GRIS_MEDIO = Color.decode("#6B7280");
    public static final Color GRIS_CLARO = Color.decode("#F3F4F6");
    public static final Color GRIS_OSCURO = Color.decode("#1F2937");
    public static final Color BORDE = new Color(224, 227, 232);
    public static final Color ROJO = new Color(220, 38, 38);
    public static final Color VERDE = new Color(22, 163, 74);
    public static final Color AMBAR = new Color(217, 119, 6);
    public static final Color NARANJA = new Color(234, 88, 12);
    public static final Color MORADO = new Color(124, 58, 237);

    // Estilos de botón
    public static final int PRINCIPAL = 0, SECUNDARIO = 1, PELIGRO = 2, EXITO = 3, MARINO = 4;

    private static final DateTimeFormatter F_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter F_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Color de cada etiqueta que se muestra como "píldora" en las tablas. */
    private static final Map<String, Color> COLORES = new HashMap<>();

    static {
        COLORES.put("Recibido", AMBAR);
        COLORES.put("En diagnóstico", NARANJA);
        COLORES.put("En reparación", AZUL_ELECTRICO);
        COLORES.put("Reparado", VERDE);
        COLORES.put("No reparado", ROJO);
        COLORES.put("Entregado", GRIS_MEDIO);
        COLORES.put("Alta", ROJO);
        COLORES.put("Media", AMBAR);
        COLORES.put("Baja", VERDE);
        COLORES.put("Activo", VERDE);
        COLORES.put("Inactivo", GRIS_MEDIO);
        COLORES.put("Pendiente", AMBAR);
        COLORES.put("Autorizada", VERDE);
        COLORES.put("Rechazada", ROJO);
        COLORES.put("Disponible", VERDE);
        COLORES.put("Stock bajo", AMBAR);
        COLORES.put("Agotado", ROJO);
        COLORES.put("Entrada", VERDE);
        COLORES.put("Salida", AZUL_ELECTRICO);
        COLORES.put("Ajuste (+)", MORADO);
        COLORES.put("Ajuste (−)", ROJO);
        COLORES.put("Pagada", VERDE);
    }

    private UI() {
    }

    public static Font fuente(int estilo, int tam) {
        return new Font("SansSerif", estilo, tam + Letra.EXTRA);
    }

    public static Color colorEtiqueta(String texto) {
        return texto == null ? null : COLORES.get(texto);
    }

    // ===================== Página y encabezado =====================

    /** Panel vertical con márgenes, para apilar las secciones de una pantalla. */
    public static JPanel pagina() {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(GRIS_CLARO);
        p.setBorder(new EmptyBorder(28, 34, 28, 34));
        return p;
    }

    /** Agrega un componente a la página, alineado a la izquierda y con espacio debajo. */
    public static void apilar(JPanel pagina, JComponent c, int espacio) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        pagina.add(c);
        if (espacio > 0) {
            pagina.add(Box.createVerticalStrut(espacio));
        }
    }

    /** Pone la página dentro de un scroll y la devuelve lista para agregar a la pantalla. */
    public static JScrollPane conScroll(JPanel pagina) {
        // Envoltura que obliga a la página a usar el ancho visible (sin scroll horizontal)
        JPanel envoltura = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                if (getParent() != null) {
                    d.width = getParent().getWidth();
                }
                return d;
            }
        };
        envoltura.setBackground(GRIS_CLARO);
        envoltura.add(pagina, BorderLayout.NORTH);
        JScrollPane s = new JScrollPane(envoltura);
        s.setBorder(null);
        s.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.getViewport().setBackground(GRIS_CLARO);
        // Al abrir, la pantalla empieza arriba (los campos de texto no deben mover el scroll)
        javax.swing.SwingUtilities.invokeLater(() -> s.getViewport().setViewPosition(new java.awt.Point(0, 0)));
        return s;
    }

    /** Panel cuyo alto máximo es siempre su alto preferido (no se estira dentro de una columna). */
    public static class Bloque extends JPanel {
        public Bloque(java.awt.LayoutManager l) {
            super(l);
            setOpaque(false);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Panel con varias "cartas" (CardLayout) que mide solo lo que ocupa la carta visible. */
    public static class Cartas extends JPanel {
        public Cartas() {
            super(new CardLayout());
            setOpaque(false);
        }

        public void mostrar(String nombre) {
            ((CardLayout) getLayout()).show(this, nombre);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            for (Component c : getComponents()) {
                if (c.isVisible()) {
                    return c.getPreferredSize();
                }
            }
            return new Dimension(0, 0);
        }
    }

    /** Pantalla que llena todo el espacio: encabezado arriba y el contenido (sin scroll) en el resto. */
    public static JPanel pantalla(JComponent encabezado, JComponent contenido) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(GRIS_CLARO);
        p.setBorder(new EmptyBorder(24, 32, 22, 32));
        if (encabezado != null) {
            p.add(encabezado, BorderLayout.NORTH);
        }
        p.add(contenido, BorderLayout.CENTER);
        return p;
    }

    /** Tarjeta que llena el espacio: arriba la cabecera (filtros, título), al centro la tabla y abajo un pie. */
    public static Tarjeta listado(JComponent arriba, JComponent tabla, JComponent abajo) {
        Tarjeta t = new Tarjeta() {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
            }
        };
        t.setLayout(new BorderLayout(0, 12));
        if (arriba != null) {
            t.add(arriba, BorderLayout.NORTH);
        }
        t.add(tabla, BorderLayout.CENTER);
        if (abajo != null) {
            t.add(abajo, BorderLayout.SOUTH);
        }
        return t;
    }

    /** Columna vertical: todo lo que se agrega queda alineado a la izquierda y sin estirarse de alto. */
    public static JPanel columna() {
        JPanel p = new JPanel() {
            @Override
            protected void addImpl(Component c, Object k, int i) {
                if (c instanceof JComponent) {
                    ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
                }
                super.addImpl(c, k, i);
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        return p;
    }

    /** Recuadro azul con icono + título grande + subtítulo. */
    public static JPanel encabezado(Icono.Tipo tipo, String titulo, String subtitulo) {
        JPanel p = new Bloque(new BorderLayout(16, 0));
        JPanel recuadro = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(AZUL_MARINO);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                g2.dispose();
            }
        };
        recuadro.setOpaque(false);
        recuadro.setPreferredSize(new Dimension(52 + Letra.EXTRA, 52 + Letra.EXTRA));
        recuadro.add(new JLabel(new Icono(tipo, 28, Color.WHITE), SwingConstants.CENTER));
        JPanel izq = new JPanel(new BorderLayout());
        izq.setOpaque(false);
        izq.add(recuadro, BorderLayout.NORTH);
        p.add(izq, BorderLayout.WEST);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        textos.add(etiqueta(titulo, 29, true, GRIS_OSCURO));
        if (subtitulo != null) {
            textos.add(etiqueta(subtitulo, 16, false, GRIS_MEDIO));
        }
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    public static JLabel etiqueta(String texto, int tam, boolean negrita, Color color) {
        JLabel l = new JLabel(texto);
        l.setFont(fuente(negrita ? Font.BOLD : Font.PLAIN, tam));
        l.setForeground(color);
        return l;
    }

    /** Título de una sección dentro de una tarjeta. */
    public static JLabel tituloSeccion(String texto) {
        return etiqueta(texto, 19, true, GRIS_OSCURO);
    }

    /** Texto de ayuda gris, con salto de línea automático. */
    public static JComponent ayuda(String texto) {
        return textoLargo(texto, 14, GRIS_MEDIO);
    }

    // ===================== Tarjetas =====================

    /** Panel blanco con esquinas redondeadas. */
    public static class Tarjeta extends JPanel {
        public Tarjeta() {
            setOpaque(false);
            setBorder(new EmptyBorder(20, 24, 20, 24));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.setColor(BORDE);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    /** Tarjeta con un título arriba y el contenido debajo. */
    public static Tarjeta seccion(String titulo, JComponent contenido) {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BorderLayout(0, 14));
        if (titulo != null) {
            t.add(tituloSeccion(titulo), BorderLayout.NORTH);
        }
        t.add(contenido, BorderLayout.CENTER);
        return t;
    }

    /** Tarjeta de aviso (mensaje gris dentro de una tarjeta). */
    public static Tarjeta mensaje(String texto) {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BorderLayout());
        t.add(ayuda(texto), BorderLayout.CENTER);
        return t;
    }

    /** Barra de color a la izquierda con un texto (avisos dentro de un formulario). */
    public static JPanel nota(String texto, Color color) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 22));
        p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, color),
                new EmptyBorder(10, 14, 10, 14)));
        p.add(textoLargo(texto, 15, GRIS_OSCURO), BorderLayout.CENTER);
        return p;
    }

    /** Indicador grande (número + título). */
    public static JPanel kpi(String titulo, String valor, Color color) {
        Tarjeta t = new Tarjeta();
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.setBorder(new EmptyBorder(16, 18, 16, 18));
        JLabel v = etiqueta(valor, 34, true, color);
        JLabel l = etiqueta("<html>" + titulo + "</html>", 15, false, GRIS_MEDIO);
        t.add(v);
        t.add(l);
        return t;
    }

    /** Fila de indicadores del mismo ancho. */
    public static JPanel filaKpis(JPanel... kpis) {
        JPanel p = new Bloque(new GridLayout(1, kpis.length, 16, 0));
        for (JPanel k : kpis) {
            p.add(k);
        }
        return p;
    }

    // ===================== Botones =====================

    /** Botón redondeado con icono. Estilos: PRINCIPAL, SECUNDARIO, PELIGRO, EXITO, MARINO. */
    public static class Boton extends JButton {
        private final int estilo;
        private boolean encima = false;

        public Boton(String texto, Icono.Tipo tipo, int estilo) {
            super(texto);
            this.estilo = estilo;
            Color fg = (estilo == PRINCIPAL || estilo == EXITO || estilo == MARINO) ? Color.WHITE
                    : (estilo == PELIGRO ? ROJO : GRIS_OSCURO);
            setForeground(fg);
            if (tipo != null) {
                setIcon(new Icono(tipo, 16 + Letra.EXTRA / 2, fg));
                setIconTextGap(8);
            }
            setFont(fuente(Font.BOLD, 15));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(10, 16, 10, 16));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) { encima = true; repaint(); }
                @Override
                public void mouseExited(MouseEvent e) { encima = false; repaint(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            if (!isEnabled()) {
                g2.setColor(new Color(229, 231, 235));
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (estilo == PRINCIPAL || estilo == EXITO || estilo == MARINO) {
                Color base = estilo == PRINCIPAL ? AZUL_ELECTRICO : (estilo == EXITO ? VERDE : AZUL_MARINO);
                g2.setColor(encima ? base.darker() : base);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else {
                g2.setColor(encima ? (estilo == PELIGRO ? new Color(254, 242, 242) : GRIS_CLARO) : Color.WHITE);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.setColor(estilo == PELIGRO ? ROJO : BORDE);
                g2.drawRoundRect(0, 0, w, h, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static Boton boton(String texto, Icono.Tipo tipo, int estilo, Runnable accion) {
        Boton b = new Boton(texto, tipo, estilo);
        b.addActionListener(e -> accion.run());
        return b;
    }

    /**
     * FlowLayout que pasa a la siguiente línea cuando no caben los componentes
     * y calcula bien el alto (el FlowLayout normal solo reserva una línea).
     */
    public static class FlujoLayout extends FlowLayout {
        public FlujoLayout(int hgap, int vgap) {
            super(FlowLayout.LEFT, hgap, vgap);
        }

        @Override
        public Dimension preferredLayoutSize(java.awt.Container destino) {
            return tamano(destino, true);
        }

        @Override
        public Dimension minimumLayoutSize(java.awt.Container destino) {
            Dimension d = tamano(destino, false);
            d.width -= getHgap() + 1;
            return d;
        }

        @Override
        public void layoutContainer(java.awt.Container destino) {
            // Se compensa el espacio que FlowLayout deja antes del primer componente
            super.layoutContainer(destino);
            for (Component c : destino.getComponents()) {
                if (c.isVisible()) {
                    c.setLocation(c.getX() - getHgap(), c.getY() - getVgap());
                }
            }
            // Si el alto se calculó con un ancho provisional (antes de mostrarse), se vuelve a medir una vez con el ancho real
            if (destino instanceof javax.swing.JComponent && destino.getWidth() > 0) {
                javax.swing.JComponent jc = (javax.swing.JComponent) destino;
                Integer medido = (Integer) jc.getClientProperty("flujoAncho");
                if ((medido == null || medido != destino.getWidth())
                        && tamano(destino, true).height != destino.getHeight()) {
                    jc.putClientProperty("flujoAncho", destino.getWidth());
                    javax.swing.SwingUtilities.invokeLater(() -> {
                        jc.invalidate();
                        jc.revalidate();
                        jc.repaint();
                    });
                }
            }
        }

        private Dimension tamano(java.awt.Container destino, boolean preferido) {
            synchronized (destino.getTreeLock()) {
                int ancho = destino.getSize().width;
                java.awt.Container c = destino;
                while (ancho == 0 && c.getParent() != null) {
                    c = c.getParent();
                    ancho = c.getSize().width;
                }
                if (ancho == 0) {
                    ancho = Integer.MAX_VALUE;
                }
                Insets in = destino.getInsets();
                int maximo = ancho - (in.left + in.right + getHgap() * 2);
                int w = 0, h = 0, filaW = 0, filaH = 0;
                for (Component comp : destino.getComponents()) {
                    if (!comp.isVisible()) {
                        continue;
                    }
                    Dimension d = preferido ? comp.getPreferredSize() : comp.getMinimumSize();
                    if (filaW + d.width > maximo && filaW > 0) {
                        w = Math.max(w, filaW);
                        h += filaH + getVgap();
                        filaW = 0;
                        filaH = 0;
                    }
                    filaW += d.width + getHgap();
                    filaH = Math.max(filaH, d.height);
                }
                w = Math.max(w, filaW);
                h += filaH;
                return new Dimension(w + in.left + in.right, h + in.top + in.bottom);
            }
        }
    }

    /** Fila horizontal (botones, filtros...). Si no caben, bajan a otra línea. */
    public static JPanel fila(Component... comps) {
        JPanel p = new JPanel(new FlujoLayout(10, 8));
        p.setOpaque(false);
        for (Component c : comps) {
            if (c != null) {
                p.add(c);
            }
        }
        return p;
    }

    // ===================== Campos =====================

    public static class BordeRedondeado extends AbstractBorder {
        private final Color color;

        public BordeRedondeado(Color color) {
            this.color = color;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, w - 1, h - 1, 12, 12);
            g2.dispose();
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(1, 1, 1, 1);
        }
    }

    public static JTextField campo() {
        JTextField c = new JTextField();
        c.setFont(fuente(Font.PLAIN, 16));
        c.setForeground(GRIS_OSCURO);
        c.setCaretColor(AZUL_ELECTRICO);
        c.setBackground(Color.WHITE);
        c.setPreferredSize(new Dimension(120, 40 + Letra.EXTRA));
        bordeConFoco(c);
        return c;
    }

    public static JTextField campo(int ancho) {
        JTextField c = campo();
        c.setPreferredSize(new Dimension(ancho, 40 + Letra.EXTRA));
        return c;
    }

    private static void bordeConFoco(JComponent c) {
        c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE), new EmptyBorder(6, 12, 6, 12)));
        c.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (c.getClientProperty("bordeOriginal") != null) {
                    return;   // marcado en rojo por el validador
                }
                c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(AZUL_ELECTRICO), new EmptyBorder(6, 12, 6, 12)));
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (c.getClientProperty("bordeOriginal") != null) {
                    return;
                }
                c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE), new EmptyBorder(6, 12, 6, 12)));
            }
        });
    }

    public static JTextArea area() {
        JTextArea a = new JTextArea(3, 20);
        a.setFont(fuente(Font.PLAIN, 16));
        a.setForeground(GRIS_OSCURO);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(8, 10, 8, 10));
        return a;
    }

    /** Área de texto con scroll y alto fijo. */
    public static JScrollPane conScroll(JTextArea a, int alto) {
        JScrollPane s = new JScrollPane(a);
        s.setBorder(new BordeRedondeado(BORDE));
        s.setPreferredSize(new Dimension(120, alto + 2 * Letra.EXTRA));
        return s;
    }

    public static <T> JComboBox<T> combo() {
        JComboBox<T> c = new JComboBox<>();
        c.setFont(fuente(Font.PLAIN, 16));
        c.setPreferredSize(new Dimension(120, 40 + Letra.EXTRA));
        c.setBackground(Color.WHITE);
        return c;
    }

    /** Combo de códigos con texto (por ejemplo, estados): muestra el texto y guarda el código. */
    public static JComboBox<Modelo.ItemCombo> comboCatalogo(Map<String, String> catalogo, String textoTodos) {
        JComboBox<Modelo.ItemCombo> c = combo();
        if (textoTodos != null) {
            c.addItem(new Modelo.ItemCombo("", textoTodos));
        }
        for (Map.Entry<String, String> e : catalogo.entrySet()) {
            c.addItem(new Modelo.ItemCombo(e.getKey(), e.getValue()));
        }
        return c;
    }

    /** Valor (código) del elemento elegido en un combo de ItemCombo; "" si no hay. */
    public static String valor(JComboBox<Modelo.ItemCombo> c) {
        Object o = c.getSelectedItem();
        return o instanceof Modelo.ItemCombo ? ((Modelo.ItemCombo) o).getValor() : "";
    }

    public static int valorEntero(JComboBox<Modelo.ItemCombo> c) {
        String v = valor(c);
        return v.isEmpty() ? 0 : Integer.parseInt(v);
    }

    public static void seleccionar(JComboBox<Modelo.ItemCombo> c, String valor) {
        for (int i = 0; i < c.getItemCount(); i++) {
            if (c.getItemAt(i).getValor().equals(valor)) {
                c.setSelectedIndex(i);
                return;
            }
        }
    }

    /** Etiqueta arriba + componente abajo. */
    public static JPanel celda(String etiqueta, Component c) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(etiqueta(etiqueta, 14, true, GRIS_MEDIO), BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    /** Formulario en rejilla: se agregan campos con etiqueta y se acomodan en N columnas. */
    public static class Formulario extends JPanel {
        private final int columnas;
        private int col = 0, filaActual = 0;

        public Formulario(int columnas) {
            super(new GridBagLayout());
            this.columnas = columnas;
            setOpaque(false);
        }

        /** span = cuántas columnas ocupa el campo. */
        public Formulario agregar(String etiqueta, Component c, int span) {
            if (col + span > columnas) {
                col = 0;
                filaActual++;
            }
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = col;
            g.gridy = filaActual;
            g.gridwidth = span;
            g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.anchor = GridBagConstraints.NORTHWEST;
            g.insets = new Insets(0, 0, 14, 16);
            add(etiqueta == null ? c : celda(etiqueta, c), g);
            col += span;
            return this;
        }

        public Formulario agregar(String etiqueta, Component c) {
            return agregar(etiqueta, c, 1);
        }

        /** Salta a la siguiente fila. */
        public Formulario saltar() {
            if (col > 0) {
                col = 0;
                filaActual++;
            }
            return this;
        }
    }

    /** Dato de solo lectura: etiqueta gris + valor (el valor largo baja de línea). */
    public static JPanel dato(String etiqueta, String valor) {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.add(etiqueta(etiqueta, 13, true, GRIS_MEDIO), BorderLayout.NORTH);
        p.add(textoLargo(valor == null || valor.trim().isEmpty() ? "—" : valor.trim(), 16, GRIS_OSCURO), BorderLayout.CENTER);
        return p;
    }

    /** Texto de solo lectura que baja de línea según el ancho disponible. */
    public static JTextArea textoLargo(String texto, int tam, Color color) {
        JTextArea a = new JTextArea(texto) {
            @Override
            public Dimension getPreferredSize() {
                // Con ancho conocido calcula el alto real; si no, usa un ancho razonable
                if (getWidth() <= 0) {
                    setSize(new Dimension(260, Short.MAX_VALUE));
                }
                return super.getPreferredSize();
            }
        };
        a.setFont(fuente(Font.PLAIN, tam));
        a.setForeground(color);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setEditable(false);
        a.setFocusable(false);
        a.setOpaque(false);
        a.setBorder(null);
        ((javax.swing.text.DefaultCaret) a.getCaret()).setUpdatePolicy(javax.swing.text.DefaultCaret.NEVER_UPDATE);
        // Al cambiar el ancho, el alto necesario cambia: se vuelve a acomodar la pantalla
        a.addComponentListener(new java.awt.event.ComponentAdapter() {
            private int altoAnterior = -1;

            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int alto = a.getPreferredSize().height;
                if (alto != altoAnterior) {
                    altoAnterior = alto;
                    javax.swing.SwingUtilities.invokeLater(a::revalidate);
                }
            }
        });
        return a;
    }

    /** Rejilla de datos de solo lectura. pares = etiqueta, valor, etiqueta, valor... */
    public static JPanel datos(int columnas, String... pares) {
        JPanel p = new JPanel(new GridLayout(0, columnas, 20, 14));
        p.setOpaque(false);
        for (int i = 0; i < pares.length; i += 2) {
            p.add(dato(pares[i], pares[i + 1]));
        }
        return p;
    }

    public static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
    }

    // ===================== Tablas =====================

    public static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Tabla con el estilo del sistema. Las celdas con etiquetas conocidas (estados, prioridad...) salen en color. */
    public static JTable tabla(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setFont(fuente(Font.PLAIN, 15));
        t.setForeground(GRIS_OSCURO);
        t.setRowHeight(38 + Letra.EXTRA);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(238, 240, 243));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(219, 234, 254));
        t.setSelectionForeground(GRIS_OSCURO);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);

        JTableHeader h = t.getTableHeader();
        h.setPreferredSize(new Dimension(100, 40 + Letra.EXTRA));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, false, false, r, c);
                l.setBackground(AZUL_MARINO);
                l.setForeground(Color.WHITE);
                l.setFont(fuente(Font.BOLD, 15));
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                l.setOpaque(true);
                return l;
            }
        });
        DefaultTableCellRenderer celdas = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                l.setBorder(new EmptyBorder(0, 10, 0, 10));
                l.setHorizontalAlignment(v instanceof Number ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (!sel) {
                    l.setBackground(r % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                }
                l.setForeground(GRIS_OSCURO);
                l.setFont(fuente(Font.PLAIN, 15));
                Color color = v == null ? null : colorEtiqueta(v.toString());
                if (color != null) {
                    l.setText("●  " + v);
                    l.setForeground(color);
                    l.setFont(fuente(Font.BOLD, 14));
                }
                l.setToolTipText(v == null || v.toString().length() < 25 ? null : v.toString());
                return l;
            }
        };
        t.setDefaultRenderer(Object.class, celdas);
        t.setDefaultRenderer(Number.class, celdas);
        t.setDefaultRenderer(Integer.class, celdas);
        return t;
    }

    public static JScrollPane scrollTabla(JTable t, int alto) {
        JScrollPane s = new JScrollPane(t);
        s.setBorder(BorderFactory.createLineBorder(BORDE, 1));
        s.getViewport().setBackground(Color.WHITE);
        s.setPreferredSize(new Dimension(400, alto + 4 * Letra.EXTRA));
        return s;
    }

    /** Anchos preferidos de las columnas. */
    public static void anchos(JTable t, int... anchos) {
        for (int i = 0; i < anchos.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(anchos[i] + anchos[i] * Letra.EXTRA / 12);
        }
    }

    /** Campo de búsqueda que filtra lo que se ve en la tabla. */
    public static JPanel buscador(JTable t) {
        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter = new TableRowSorter<>(t.getModel());
        t.setRowSorter(sorter);
        JTextField txt = campo(240);
        txt.setToolTipText("Buscar en la tabla");
        txt.getDocument().addDocumentListener(new DocumentListener() {
            private void aplicar() {
                String s = txt.getText().trim();
                sorter.setRowFilter(s.isEmpty() ? null : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(s)));
            }

            @Override public void insertUpdate(DocumentEvent e) { aplicar(); }
            @Override public void removeUpdate(DocumentEvent e) { aplicar(); }
            @Override public void changedUpdate(DocumentEvent e) { aplicar(); }
        });
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.add(new JLabel(new Icono(Icono.Tipo.BUSCAR, 18, GRIS_MEDIO)), BorderLayout.WEST);
        p.add(txt, BorderLayout.CENTER);
        return p;
    }

    /** Valor de la columna "col" en la fila seleccionada (respeta filtros y orden). null si no hay selección. */
    public static Object seleccionado(JTable t, int col) {
        int f = t.getSelectedRow();
        if (f < 0) {
            return null;
        }
        return t.getModel().getValueAt(t.convertRowIndexToModel(f), col);
    }

    /** Cabecera de una tabla: título a la izquierda y componentes a la derecha. */
    public static JPanel cabecera(String titulo, Component... derecha) {
        JPanel p = new JPanel(new BorderLayout(10, 0));
        p.setOpaque(false);
        p.add(tituloSeccion(titulo), BorderLayout.WEST);
        JPanel d = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        d.setOpaque(false);
        for (Component c : derecha) {
            d.add(c);
        }
        p.add(d, BorderLayout.EAST);
        return p;
    }

    // ===================== Pestañas =====================

    /** Tira de pestañas (botones) con el contenido debajo. */
    public static class Pestanas extends JPanel {
        private final JPanel tira = new JPanel(new FlujoLayout(8, 8));
        private final JPanel cartas = new JPanel(new CardLayout());
        private final Map<String, Pestana> botones = new LinkedHashMap<>();
        private String actual;

        public Pestanas() {
            super(new BorderLayout(0, 16));
            setOpaque(false);
            tira.setOpaque(false);
            cartas.setOpaque(false);
            add(tira, BorderLayout.NORTH);
            add(cartas, BorderLayout.CENTER);
        }

        public void agregar(String nombre, Icono.Tipo tipo, JComponent contenido) {
            Pestana p = new Pestana(nombre, tipo);
            p.addActionListener(e -> mostrar(nombre));
            botones.put(nombre, p);
            tira.add(p);
            cartas.add(contenido, nombre);
            if (actual == null) {
                mostrar(nombre);
            }
        }

        /** Cambia el texto visible de una pestaña (por ejemplo, para agregar un contador). */
        public void rotular(String nombre, String texto) {
            Pestana p = botones.get(nombre);
            if (p != null) {
                p.setText(texto);
            }
        }

        public void mostrar(String nombre) {
            if (!botones.containsKey(nombre)) {
                return;
            }
            actual = nombre;
            for (Map.Entry<String, Pestana> e : botones.entrySet()) {
                e.getValue().setActiva(e.getKey().equals(nombre));
            }
            ((CardLayout) cartas.getLayout()).show(cartas, nombre);   // deja visible solo la pestaña elegida
            revalidate();
            repaint();
        }

        public String actual() {
            return actual;
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension t = tira.getPreferredSize();
            Dimension c = new Dimension(0, 0);
            for (Component comp : cartas.getComponents()) {
                if (comp.isVisible()) {
                    c = comp.getPreferredSize();
                }
            }
            return new Dimension(Math.max(t.width, c.width), t.height + 16 + c.height);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    }

    private static class Pestana extends JButton {
        private final Icono.Tipo tipo;
        private boolean activa = false;

        Pestana(String texto, Icono.Tipo tipo) {
            super(texto);
            this.tipo = tipo;
            setIconTextGap(8);
            setFont(fuente(Font.BOLD, 15));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(9, 16, 9, 16));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setActiva(false);
        }

        void setActiva(boolean a) {
            this.activa = a;
            Color fg = a ? Color.WHITE : GRIS_MEDIO;
            setForeground(fg);
            if (tipo != null) {
                setIcon(new Icono(tipo, 16, fg));
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            g2.setColor(activa ? AZUL_MARINO : Color.WHITE);
            g2.fillRoundRect(0, 0, w, h, 12, 12);
            if (!activa) {
                g2.setColor(BORDE);
                g2.drawRoundRect(0, 0, w, h, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ===================== Mensajes =====================

    public static void info(Component c, String msg) {
        Dialogo.exito(c, msg);
    }

    public static void aviso(Component c, String msg) {
        Dialogo.aviso(c, msg);
    }

    public static boolean confirmar(Component c, String msg) {
        return Dialogo.confirmar(c, msg);
    }

    /** Las reglas del negocio se muestran como aviso; los errores técnicos, como error. */
    public static void error(Component c, Exception ex) {
        if (ex instanceof ReglaNegocio) {
            aviso(c, ex.getMessage());
            return;
        }
        ex.printStackTrace();
        String msg = ex.getMessage();
        if (ex instanceof SQLException) {
            SQLException q = (SQLException) ex;
            if (q.getErrorCode() == 1062) {
                Dialogo.aviso(c, "Dato repetido", "Ya existe un registro con ese dato (por ejemplo, la misma identificación, "
                        + "el mismo correo o el mismo número de serie). Verifique y vuelva a intentarlo.");
                return;
            }
            if (q.getSQLState() != null && q.getSQLState().startsWith("08")) {
                Dialogo.error(c, "No se pudo conectar con la base de datos. Verifique que Docker esté encendido "
                        + "y que el contenedor servipc_db esté corriendo.");
                return;
            }
        }
        Dialogo.error(c, "Ocurrió un error inesperado. Si se repite, avise al administrador.\n\nDetalle técnico: " + msg);
    }

    // ===================== Formatos =====================

    public static String dinero(BigDecimal v) {
        return "L. " + String.format(Locale.US, "%,.2f", v == null ? BigDecimal.ZERO : v);
    }

    public static String fecha(LocalDateTime f) {
        return f == null ? "—" : f.format(F_FECHA);
    }

    public static String fechaHora(LocalDateTime f) {
        return f == null ? "—" : f.format(F_FECHA_HORA);
    }

    /** 23 -> "0023" (número de ticket). */
    public static String num(int id) {
        return String.format("%04d", id);
    }

    /** Monto con punto decimal para escribirlo en un campo (850 -> "850.00"). */
    public static String monto(BigDecimal v) {
        return v == null ? "" : v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    /** true si es una fecha AAAA-MM-DD válida (o está vacía). */
    public static boolean fechaValida(String s) {
        if (s == null || s.isEmpty()) {
            return true;
        }
        try {
            LocalDate.parse(s);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
