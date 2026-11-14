package Vista;

import Modelo.ClienteDAO;
import Modelo.ItemCombo;
import Modelo.Ticket;
import Modelo.TicketDAO;
import soportetecnico_g7.CambiarEscena;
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
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableRowSorter;

/**
 * @author GRUPO #1
 * RF03-RF06: Gestión de tickets de soporte. Conectado a la base de datos
 * (tickets, historial_estados, diagnosticos y reparaciones).
 */
public class Tickets_CRUD extends JPanel {

    // ---- Paleta corporativa ----
    private static final Color AZUL_MARINO = Color.decode("#0F2D5B");
    private static final Color AZUL_ELECTRICO = Color.decode("#007BFF");
    private static final Color GRIS_MEDIO = Color.decode("#6B7280");
    private static final Color GRIS_CLARO = Color.decode("#F3F4F6");
    private static final Color GRIS_OSCURO = Color.decode("#1F2937");
    private static final Color BORDE = new Color(224, 227, 232);
    private static final Color ROJO = new Color(220, 38, 38);

    private DefaultTableModel modeloTabla;
    private JTable tabla;
    private TableRowSorter<DefaultTableModel> filtro;
    private CambiarEscena cambiarEscena;
    private JTextField txtBuscar;

    // Pestañas del formulario
    private JPanel tarjetasForm;
    private Pestana pestNuevo;
    private Pestana pestDiag;

    // Pestaña "Nuevo ticket"
    private JComboBox<ItemCombo> cmbCliente;
    private JComboBox<ItemCombo> cmbEquipo;
    private JComboBox<ItemCombo> cmbServicio;
    private JComboBox<ItemCombo> cmbPrioridad;
    private JTextArea areaFalla;
    private JTextArea areaObservaciones;

    // Pestaña "Diagnóstico, estado y costo"
    private JTextField txtTicketSel;
    private JComboBox<ItemCombo> cmbTecnico;
    private JComboBox<ItemCombo> cmbEstado;
    private JTextField txtCostoEstimado;
    private JTextField txtCostoRevision;
    private JTextField txtManoObra;
    private JTextArea areaDiagnostico;
    private JTextArea areaReparacion;

    /** Número del ticket cargado en la pestaña de diagnóstico (0 = ninguno). */
    private int idTicketCargado = 0;
    /** Evita que los desplegables disparen eventos mientras se están llenando. */
    private boolean cargandoCombos = false;

    private final TicketDAO dao = new TicketDAO();

    public Tickets_CRUD(CambiarEscena cambiarEscena) {
        this.cambiarEscena = cambiarEscena;
        initComponents();
        cargarCombos();
        cargarTabla();
    }

    private void initComponents() {
        setLayout(new BorderLayout());
        setBackground(GRIS_CLARO);

        JPanel pagina = new JPanel();
        pagina.setLayout(new BoxLayout(pagina, BoxLayout.Y_AXIS));
        pagina.setBackground(GRIS_CLARO);
        pagina.setBorder(new EmptyBorder(30, 36, 30, 36));

        JPanel encabezado = construirEncabezado();
        JPanel formulario = construirFormulario();
        JPanel listado = construirListado();

        encabezado.setAlignmentX(LEFT_ALIGNMENT);
        formulario.setAlignmentX(LEFT_ALIGNMENT);
        listado.setAlignmentX(LEFT_ALIGNMENT);

        listado.setPreferredSize(new Dimension(100, 420));
        listado.setMinimumSize(new Dimension(100, 420));
        listado.setMaximumSize(new Dimension(Integer.MAX_VALUE, 420));

        pagina.add(encabezado);
        pagina.add(Box.createVerticalStrut(22));
        pagina.add(formulario);
        pagina.add(Box.createVerticalStrut(22));
        pagina.add(listado);

        JScrollPane scroll = new JScrollPane(pagina);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getViewport().setBackground(GRIS_CLARO);
        add(scroll, BorderLayout.CENTER);
    }

    // ---------- Encabezado ----------

    private JPanel construirEncabezado() {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);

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
        recuadro.setPreferredSize(new Dimension(52, 52));
        recuadro.add(new JLabel(new Icono(Icono.Tipo.TICKETS, 28, Color.WHITE), SwingConstants.CENTER));
        p.add(recuadro, BorderLayout.WEST);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Tickets de Soporte");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 26));
        titulo.setForeground(GRIS_OSCURO);
        JLabel sub = new JLabel("Registra fallas, diagnósticos y da seguimiento al estado de cada servicio");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
        sub.setForeground(GRIS_MEDIO);
        textos.add(titulo);
        textos.add(sub);
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    // ---------- Formulario con pestañas ----------

    private JPanel construirFormulario() {
        Tarjeta tarjeta = new Tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 18));
        tarjeta.setBorder(new EmptyBorder(22, 26, 22, 26));

        // Fila de pestañas
        JPanel pestanas = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        pestanas.setOpaque(false);
        pestNuevo = new Pestana("Nuevo ticket", Icono.Tipo.NUEVO);
        pestDiag = new Pestana("Diagnóstico, estado y costo", Icono.Tipo.EDITAR);
        pestanas.add(pestNuevo);
        pestanas.add(pestDiag);
        tarjeta.add(pestanas, BorderLayout.NORTH);

        // Contenido de cada pestaña (CardLayout: solo se ve una a la vez)
        tarjetasForm = new JPanel(new CardLayout());
        tarjetasForm.setOpaque(false);
        tarjetasForm.add(construirPanelNuevo(), "nuevo");
        tarjetasForm.add(construirPanelDiagnostico(), "diag");
        tarjeta.add(tarjetasForm, BorderLayout.CENTER);

        pestNuevo.addActionListener(e -> mostrarPestana("nuevo"));
        pestDiag.addActionListener(e -> mostrarPestana("diag"));
        mostrarPestana("nuevo");

        return tarjeta;
    }

    private void mostrarPestana(String nombre) {
        ((CardLayout) tarjetasForm.getLayout()).show(tarjetasForm, nombre);
        pestNuevo.setActiva(nombre.equals("nuevo"));
        pestDiag.setActiva(nombre.equals("diag"));
    }

    private JPanel construirPanelNuevo() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = nuevasReglas();

        cmbCliente = nuevoCombo();
        cmbEquipo = nuevoCombo();
        cmbServicio = nuevoCombo();
        cmbPrioridad = nuevoCombo();
        cmbPrioridad.addItem(new ItemCombo("BAJA", "Baja"));
        cmbPrioridad.addItem(new ItemCombo("MEDIA", "Media"));
        cmbPrioridad.addItem(new ItemCombo("ALTA", "Alta"));
        cmbPrioridad.setSelectedIndex(1);   // Media por defecto

        // Al cambiar de cliente se recargan sus equipos
        cmbCliente.addActionListener(e -> cargarEquiposDelCliente());

        areaFalla = nuevaArea();
        areaObservaciones = nuevaArea();

        agregarCampo(form, g, 0, 0, 1, "Cliente", cmbCliente);
        agregarCampo(form, g, 1, 0, 1, "Equipo recibido", cmbEquipo);
        agregarCampo(form, g, 0, 1, 1, "Tipo de servicio", cmbServicio);
        agregarCampo(form, g, 1, 1, 1, "Prioridad", cmbPrioridad);
        agregarCampo(form, g, 0, 2, 1, "Falla reportada", conScroll(areaFalla));
        agregarCampo(form, g, 1, 2, 1, "Observaciones de ingreso (opcional)", conScroll(areaObservaciones));
        panel.add(form, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        botones.setOpaque(false);
        BotonRedondeado btnCrear = new BotonRedondeado("Crear ticket", Icono.Tipo.GUARDAR, 0);
        btnCrear.addActionListener(e -> crearTicket());
        BotonRedondeado btnLimpiar = new BotonRedondeado("Limpiar", Icono.Tipo.NUEVO, 1);
        btnLimpiar.addActionListener(e -> limpiarNuevo());
        botones.add(btnCrear);
        botones.add(btnLimpiar);
        BotonRedondeado btnOrden = new BotonRedondeado(
    "Ver orden de ingreso", Icono.Tipo.TICKETS, 1
        );

        btnOrden.addActionListener(e -> {
            int id = idSeleccionado();

            if (id < 0) {
                aviso("Selecciona un ticket de la tabla primero.");
                return;
            }

            try {
                Ticket ticket = dao.buscarPorId(id);

                if (ticket == null) {
                    aviso("No se encontró el ticket en la base de datos.");
                    return;
                }

                OrdenIngreso orden = new OrdenIngreso(
                    SwingUtilities.getWindowAncestor(this),
                    ticket
                );

                orden.setVisible(true);

            } catch (Exception ex) {
                mostrarError(ex);
            }
        });

        botones.add(btnOrden);
        panel.add(botones, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel construirPanelDiagnostico() {
        JPanel panel = new JPanel(new BorderLayout(0, 18));
        panel.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = nuevasReglas();

        txtTicketSel = campo();
        txtTicketSel.setEditable(false);
        txtTicketSel.setText("Ninguno seleccionado");

        cmbTecnico = nuevoCombo();
        cmbEstado = nuevoCombo();
        cmbEstado.addItem(new ItemCombo("RECIBIDO", "Recibido"));
        cmbEstado.addItem(new ItemCombo("EN_DIAGNOSTICO", "En Diagnóstico"));
        cmbEstado.addItem(new ItemCombo("EN_REPARACION", "En Reparación"));
        cmbEstado.addItem(new ItemCombo("REPARADO", "Reparado"));
        cmbEstado.addItem(new ItemCombo("NO_REPARADO", "No Reparado"));
        cmbEstado.addItem(new ItemCombo("ENTREGADO", "Entregado"));

        txtCostoEstimado = campo();
        txtCostoRevision = campo();
        txtManoObra = campo();
        areaDiagnostico = nuevaArea();
        areaReparacion = nuevaArea();

        agregarCampo(form, g, 0, 0, 1, "Ticket seleccionado", txtTicketSel);
        agregarCampo(form, g, 1, 0, 1, "Técnico asignado", cmbTecnico);
        agregarCampo(form, g, 0, 1, 1, "Estado del servicio", cmbEstado);
        agregarCampo(form, g, 1, 1, 1, "Costo estimado (L.)", txtCostoEstimado);
        agregarCampo(form, g, 0, 2, 1, "Costo de revisión (L.)", txtCostoRevision);
        agregarCampo(form, g, 1, 2, 1, "Mano de obra (L.)", txtManoObra);
        agregarCampo(form, g, 0, 3, 1, "Diagnóstico técnico", conScroll(areaDiagnostico));
        agregarCampo(form, g, 1, 3, 1, "Reparación realizada", conScroll(areaReparacion));
        panel.add(form, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        botones.setOpaque(false);
        BotonRedondeado btnGuardar = new BotonRedondeado("Guardar cambios", Icono.Tipo.GUARDAR, 0);
        btnGuardar.addActionListener(e -> guardarCambios());
        BotonRedondeado btnCargar = new BotonRedondeado("Cargar seleccionado", Icono.Tipo.EDITAR, 1);
        btnCargar.addActionListener(e -> cargarSeleccionado());
        BotonRedondeado btnLimpiar = new BotonRedondeado("Limpiar", Icono.Tipo.NUEVO, 1);
        btnLimpiar.addActionListener(e -> limpiarSeguimiento());
        botones.add(btnGuardar);
        botones.add(btnCargar);
        botones.add(btnLimpiar);
        panel.add(botones, BorderLayout.SOUTH);
        return panel;
    }

    private GridBagConstraints nuevasReglas() {
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 0.5;
        g.insets = new Insets(0, 0, 14, 18);
        g.anchor = GridBagConstraints.NORTHWEST;
        return g;
    }

    /** ancho = cuántas columnas ocupa el campo (1 o 2). */
    private void agregarCampo(JPanel form, GridBagConstraints g, int col, int fila, int ancho, String texto, Component c) {
        JPanel celda = new JPanel(new BorderLayout(0, 6));
        celda.setOpaque(false);
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(GRIS_MEDIO);
        celda.add(l, BorderLayout.NORTH);
        celda.add(c, BorderLayout.CENTER);
        g.gridx = col;
        g.gridy = fila;
        g.gridwidth = ancho;
        form.add(celda, g);
        g.gridwidth = 1;
    }

    private JComboBox<ItemCombo> nuevoCombo() {
        JComboBox<ItemCombo> c = new JComboBox<>();
        c.setFont(new Font("SansSerif", Font.PLAIN, 14));
        c.setPreferredSize(new Dimension(100, 42));
        return c;
    }

    private JTextArea nuevaArea() {
        JTextArea a = new JTextArea(3, 20);
        a.setFont(new Font("SansSerif", Font.PLAIN, 14));
        a.setForeground(GRIS_OSCURO);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(8, 10, 8, 10));
        return a;
    }

    private JScrollPane conScroll(JTextArea a) {
        JScrollPane sp = new JScrollPane(a);
        sp.setBorder(new BordeRedondeado(BORDE));
        sp.setPreferredSize(new Dimension(100, 86));
        return sp;
    }

    private JTextField campo() {
        JTextField c = new JTextField();
        c.setFont(new Font("SansSerif", Font.PLAIN, 14));
        c.setForeground(GRIS_OSCURO);
        c.setCaretColor(AZUL_ELECTRICO);
        c.setBackground(Color.WHITE);
        c.setPreferredSize(new Dimension(100, 42));
        c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE), new EmptyBorder(6, 12, 6, 12)));
        c.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(AZUL_ELECTRICO), new EmptyBorder(6, 12, 6, 12)));
            }
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                c.setBorder(BorderFactory.createCompoundBorder(new BordeRedondeado(BORDE), new EmptyBorder(6, 12, 6, 12)));
            }
        });
        return c;
    }

    // ---------- Listado ----------

    private JPanel construirListado() {
        Tarjeta tarjeta = new Tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 14));
        tarjeta.setBorder(new EmptyBorder(20, 26, 20, 26));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        JLabel lbl = new JLabel("Listado de tickets");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 16));
        lbl.setForeground(GRIS_OSCURO);
        cabecera.add(lbl, BorderLayout.WEST);

        JPanel buscador = new JPanel(new BorderLayout(8, 0));
        buscador.setOpaque(false);
        buscador.add(new JLabel(new Icono(Icono.Tipo.BUSCAR, 18, GRIS_MEDIO)), BorderLayout.WEST);
        txtBuscar = campo();
        txtBuscar.setPreferredSize(new Dimension(260, 38));
        buscador.add(txtBuscar, BorderLayout.CENTER);
        cabecera.add(buscador, BorderLayout.EAST);
        tarjeta.add(cabecera, BorderLayout.NORTH);

        modeloTabla = new DefaultTableModel(new Object[]{
            "Ticket", "Cliente", "Equipo", "Falla", "Estado", "Técnico", "Ingreso", "Costo (L.)"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabla = new JTable(modeloTabla);
        estilizarTabla(tabla);

        // Doble clic en una fila = cargarla en la pestaña de diagnóstico
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    cargarSeleccionado();
                }
            }
        });

        // El buscador filtra lo que se ve en la tabla
        filtro = new TableRowSorter<>(modeloTabla);
        tabla.setRowSorter(filtro);
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            private void aplicar() {
                String t = txtBuscar.getText().trim();
                filtro.setRowFilter(t.isEmpty() ? null
                        : RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(t)));
            }
            @Override public void insertUpdate(DocumentEvent e) { aplicar(); }
            @Override public void removeUpdate(DocumentEvent e) { aplicar(); }
            @Override public void changedUpdate(DocumentEvent e) { aplicar(); }
        });

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE, 1));
        scroll.getViewport().setBackground(Color.WHITE);
        tarjeta.add(scroll, BorderLayout.CENTER);
        return tarjeta;
    }

    private void estilizarTabla(JTable t) {
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.setForeground(GRIS_OSCURO);
        t.setRowHeight(38);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(238, 240, 243));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(219, 234, 254));
        t.setSelectionForeground(GRIS_OSCURO);
        t.setFillsViewportHeight(true);

        JTableHeader h = t.getTableHeader();
        h.setPreferredSize(new Dimension(100, 40));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, false, false, r, c);
                l.setBackground(AZUL_MARINO);
                l.setForeground(Color.WHITE);
                l.setFont(new Font("SansSerif", Font.BOLD, 13));
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setOpaque(true);
                return l;
            }
        });

        // Celdas: filas alternadas y columna Estado (índice 4) con color de semáforo
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!sel) {
                    l.setBackground(r % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                }
                l.setForeground(GRIS_OSCURO);
                l.setFont(new Font("SansSerif", Font.PLAIN, 13));
                if (c == 4 && v != null) {
                    l.setText("●  " + v);
                    l.setForeground(colorPorEstado(v.toString()));
                    l.setFont(new Font("SansSerif", Font.BOLD, 12));
                }
                return l;
            }
        });

        // Columnas angostas para ID y costo
        t.getColumnModel().getColumn(0).setMaxWidth(80);
        t.getColumnModel().getColumn(7).setMaxWidth(110);
    }

    /** Recibe el texto que se muestra en la tabla (no el código de la BD). */
    private static Color colorPorEstado(String estado) {
        switch (estado) {
            case "Recibido":       return new Color(217, 119, 6);
            case "En Diagnóstico": return new Color(234, 88, 12);
            case "En Reparación":  return AZUL_ELECTRICO;
            case "Reparado":       return new Color(22, 163, 74);
            case "No Reparado":    return ROJO;
            default:               return GRIS_MEDIO;   // Entregado
        }
    }

    // ================= Lógica (base de datos) =================

    /** Llena los desplegables que dependen de la base de datos. */
    private void cargarCombos() {
        cargandoCombos = true;
        try {
            cmbCliente.removeAllItems();
            for (ItemCombo i : new ClienteDAO().listarActivosParaCombo()) {
                cmbCliente.addItem(i);
            }
            cmbServicio.removeAllItems();
            for (ItemCombo i : dao.tiposServicio()) {
                cmbServicio.addItem(i);
            }
            cmbTecnico.removeAllItems();
            cmbTecnico.addItem(new ItemCombo("", "Sin asignar"));
            for (ItemCombo i : dao.tecnicos()) {
                cmbTecnico.addItem(i);
            }
        } catch (Exception ex) {
            mostrarError(ex);
        } finally {
            cargandoCombos = false;
        }
        cargarEquiposDelCliente();
    }

    /** Llena "Equipo recibido" con los equipos activos del cliente elegido. */
    private void cargarEquiposDelCliente() {
        if (cargandoCombos) {
            return;
        }
        cmbEquipo.removeAllItems();
        ItemCombo cliente = (ItemCombo) cmbCliente.getSelectedItem();
        if (cliente == null) {
            return;
        }
        try {
            for (ItemCombo i : dao.equiposActivosDeCliente(Integer.parseInt(cliente.getValor()))) {
                cmbEquipo.addItem(i);
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    /** Vuelve a leer los tickets de la base de datos y llena la tabla. */
    private void cargarTabla() {
        modeloTabla.setRowCount(0);
        try {
            for (Ticket t : dao.listar()) {
                // Costo real (revisión + mano de obra + repuestos) si ya hay trabajo registrado;
                // si no, el costo estimado.
                BigDecimal costo = (t.costoTotal != null && t.costoTotal.signum() > 0)
                        ? t.costoTotal
                        : (t.costoEstimado != null ? t.costoEstimado : BigDecimal.ZERO);
                modeloTabla.addRow(new Object[]{
                    t.id,
                    t.cliente,
                    t.equipo,
                    t.falla,
                    etiquetaEstado(t.estado),
                    t.tecnico == null ? "Sin asignar" : t.tecnico,
                    t.fechaIngreso,
                    formatoMonto(costo)
                });
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private String etiquetaEstado(String codigo) {
        if (codigo == null) {
            return "";
        }
        switch (codigo) {
            case "RECIBIDO":       return "Recibido";
            case "EN_DIAGNOSTICO": return "En Diagnóstico";
            case "EN_REPARACION":  return "En Reparación";
            case "REPARADO":       return "Reparado";
            case "NO_REPARADO":    return "No Reparado";
            case "ENTREGADO":      return "Entregado";
            default:               return codigo;
        }
    }

    private String formatoMonto(BigDecimal v) {
        return v == null ? "" : String.format(Locale.US, "%.2f", v);
    }

    // ----- Pestaña "Nuevo ticket" -----

    private void crearTicket() {
        ItemCombo cliente = (ItemCombo) cmbCliente.getSelectedItem();
        ItemCombo equipo = (ItemCombo) cmbEquipo.getSelectedItem();
        ItemCombo servicio = (ItemCombo) cmbServicio.getSelectedItem();
        ItemCombo prioridad = (ItemCombo) cmbPrioridad.getSelectedItem();
        String falla = areaFalla.getText().trim();
        String obs = areaObservaciones.getText().trim();

        if (cliente == null) {
            aviso("No hay clientes activos. Primero registra un cliente.");
            return;
        }
        if (equipo == null) {
            aviso("Este cliente no tiene equipos activos. Primero registra su equipo en el módulo de Equipos.");
            return;
        }
        if (servicio == null) {
            aviso("No hay tipos de servicio disponibles en la base de datos.");
            return;
        }
        if (falla.isEmpty()) {
            aviso("Describe la falla reportada.");
            areaFalla.requestFocus();
            return;
        }

        try {
            // El receptor es el usuario que inició sesión
            int idReceptor = dao.idUsuarioPorLogin(Sesion.getUsuario());
            if (idReceptor < 0) {
                aviso("No se encontró en la base de datos al usuario de la sesión.");
                return;
            }
            int idTicket = dao.crear(
                    Integer.parseInt(equipo.getValor()),
                    Integer.parseInt(servicio.getValor()),
                    idReceptor,
                    falla,
                    obs.isEmpty() ? null : obs,
                    prioridad.getValor());
            JOptionPane.showMessageDialog(this, "Ticket #" + idTicket + " creado correctamente.");
            limpiarNuevo();
            cargarTabla();
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void limpiarNuevo() {
        if (cmbCliente.getItemCount() > 0) {
            cmbCliente.setSelectedIndex(0);   // esto también recarga sus equipos
        }
        if (cmbServicio.getItemCount() > 0) {
            cmbServicio.setSelectedIndex(0);
        }
        cmbPrioridad.setSelectedIndex(1);
        areaFalla.setText("");
        areaObservaciones.setText("");
    }

    // ----- Pestaña "Diagnóstico, estado y costo" -----

    /** Devuelve el número del ticket seleccionado en la tabla, o -1 si no hay selección. */
    private int idSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return -1;
        }
        // convertRowIndexToModel es necesario porque la tabla puede estar filtrada por el buscador
        int filaModelo = tabla.convertRowIndexToModel(fila);
        return (Integer) modeloTabla.getValueAt(filaModelo, 0);
    }

    private void cargarSeleccionado() {
        int id = idSeleccionado();
        if (id < 0) {
            aviso("Selecciona un ticket de la tabla primero.");
            return;
        }
        try {
            Ticket t = dao.buscarPorId(id);
            if (t == null) {
                aviso("El ticket ya no existe en la base de datos.");
                cargarTabla();
                return;
            }
            idTicketCargado = t.id;
            txtTicketSel.setText("#" + t.id + " · " + t.cliente + " · ingresó " + t.fechaIngreso);
            seleccionarPorValor(cmbEstado, t.estado);
            seleccionarTecnico(t);
            txtCostoEstimado.setText(t.costoEstimado == null ? "" : formatoMonto(t.costoEstimado));
            txtCostoRevision.setText(t.costoRevision == null ? "" : formatoMonto(t.costoRevision));
            txtManoObra.setText(t.manoObra == null ? "" : formatoMonto(t.manoObra));
            areaDiagnostico.setText(t.diagnostico == null ? "" : t.diagnostico);
            areaReparacion.setText(t.trabajoRealizado == null ? "" : t.trabajoRealizado);
            mostrarPestana("diag");
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    /** Selecciona el técnico del ticket; si ya no es un técnico activo, lo agrega para no perderlo. */
    private void seleccionarTecnico(Ticket t) {
        if (t.idTecnico == null) {
            cmbTecnico.setSelectedIndex(0);   // Sin asignar
            return;
        }
        String valor = String.valueOf(t.idTecnico);
        if (!seleccionarPorValor(cmbTecnico, valor)) {
            ItemCombo extra = new ItemCombo(valor, (t.tecnico == null ? "Técnico " + valor : t.tecnico));
            cmbTecnico.addItem(extra);
            cmbTecnico.setSelectedItem(extra);
        }
    }

    private boolean seleccionarPorValor(JComboBox<ItemCombo> combo, String valor) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getValor().equals(valor)) {
                combo.setSelectedIndex(i);
                return true;
            }
        }
        return false;
    }

    private void guardarCambios() {
        if (idTicketCargado <= 0) {
            aviso("Primero carga un ticket: selecciónalo en la tabla y pulsa \"Cargar seleccionado\".");
            return;
        }

        ItemCombo estado = (ItemCombo) cmbEstado.getSelectedItem();
        ItemCombo tecnico = (ItemCombo) cmbTecnico.getSelectedItem();

        BigDecimal estimado;
        BigDecimal revision;
        BigDecimal manoObra;
        try {
            estimado = leerMonto(txtCostoEstimado, "costo estimado");
            revision = leerMonto(txtCostoRevision, "costo de revisión");
            manoObra = leerMonto(txtManoObra, "mano de obra");
        } catch (IllegalArgumentException ex) {
            aviso(ex.getMessage());
            return;
        }

        String diagnostico = areaDiagnostico.getText().trim();
        String trabajo = areaReparacion.getText().trim();

        if (diagnostico.isEmpty() && revision != null && revision.signum() > 0) {
            aviso("Escribe el diagnóstico técnico para poder guardar el costo de revisión.");
            areaDiagnostico.requestFocus();
            return;
        }
        if (trabajo.isEmpty() && manoObra != null && manoObra.signum() > 0) {
            aviso("Describe la reparación realizada para poder guardar la mano de obra.");
            areaReparacion.requestFocus();
            return;
        }

        Ticket t = new Ticket();
        t.id = idTicketCargado;
        t.estado = estado.getValor();
        t.idTecnico = tecnico.getValor().isEmpty() ? null : Integer.valueOf(tecnico.getValor());
        t.costoEstimado = estimado;
        t.diagnostico = diagnostico.isEmpty() ? null : diagnostico;
        t.costoRevision = revision;
        t.trabajoRealizado = trabajo.isEmpty() ? null : trabajo;
        t.manoObra = manoObra;

        try {
            int idUsuario = dao.idUsuarioPorLogin(Sesion.getUsuario());
            if (idUsuario < 0) {
                aviso("No se encontró en la base de datos al usuario de la sesión.");
                return;
            }
            dao.guardarSeguimiento(t, idUsuario);
            JOptionPane.showMessageDialog(this, "Ticket #" + t.id + " actualizado correctamente.");
            limpiarSeguimiento();
            cargarTabla();
        } catch (IllegalStateException ex) {
            // Reglas del negocio (ticket entregado, falta técnico, etc.): solo se avisa
            aviso(ex.getMessage());
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void limpiarSeguimiento() {
        idTicketCargado = 0;
        txtTicketSel.setText("Ninguno seleccionado");
        cmbEstado.setSelectedIndex(0);
        cmbTecnico.setSelectedIndex(0);
        txtCostoEstimado.setText("");
        txtCostoRevision.setText("");
        txtManoObra.setText("");
        areaDiagnostico.setText("");
        areaReparacion.setText("");
        tabla.clearSelection();
    }

    /**
     * Lee un monto del campo. Vacío = null. Lanza IllegalArgumentException con un
     * mensaje claro si no es un número válido (usar punto decimal: 1200.50).
     */
    private BigDecimal leerMonto(JTextField campo, String nombre) {
        String texto = campo.getText().trim();
        if (texto.isEmpty()) {
            return null;
        }
        BigDecimal valor;
        try {
            valor = new BigDecimal(texto);
        } catch (NumberFormatException e) {
            campo.requestFocus();
            throw new IllegalArgumentException("El " + nombre
                    + " debe ser un número, con punto decimal y sin comas (ejemplo: 1200.50).");
        }
        if (valor.signum() < 0) {
            campo.requestFocus();
            throw new IllegalArgumentException("El " + nombre + " no puede ser negativo.");
        }
        if (valor.compareTo(new BigDecimal("99999999.99")) > 0) {
            campo.requestFocus();
            throw new IllegalArgumentException("El " + nombre + " es demasiado grande.");
        }
        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private void aviso(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    private void mostrarError(Exception ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ================= Componentes visuales =================

    private static class Tarjeta extends JPanel {
        Tarjeta() {
            setOpaque(false);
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
    }

    private static class BordeRedondeado extends AbstractBorder {
        private final Color color;

        BordeRedondeado(Color color) {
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

    /** Botón redondeado con icono. estilo: 0 = principal, 1 = secundario, 2 = peligro. */
    private static class BotonRedondeado extends JButton {
        private final int estilo;
        private boolean encima = false;

        BotonRedondeado(String texto, Icono.Tipo tipo, int estilo) {
            super(texto);
            this.estilo = estilo;
            Color fg = estilo == 0 ? Color.WHITE : (estilo == 2 ? ROJO : GRIS_OSCURO);
            setForeground(fg);
            setIcon(new Icono(tipo, 17, fg));
            setIconTextGap(8);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(11, 18, 11, 18));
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
            if (estilo == 0) {
                g2.setColor(encima ? new Color(0, 98, 204) : AZUL_ELECTRICO);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else if (estilo == 1) {
                g2.setColor(encima ? GRIS_CLARO : Color.WHITE);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.setColor(BORDE);
                g2.drawRoundRect(0, 0, w, h, 12, 12);
            } else {
                g2.setColor(encima ? new Color(254, 242, 242) : Color.WHITE);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.setColor(ROJO);
                g2.drawRoundRect(0, 0, w, h, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Botón tipo pestaña: azul marino cuando está activa, blanco con borde cuando no. */
    private static class Pestana extends JButton {
        private final Icono.Tipo tipo;
        private boolean activa = false;

        Pestana(String texto, Icono.Tipo tipo) {
            super(texto);
            this.tipo = tipo;
            setIconTextGap(8);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(10, 18, 10, 18));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setActiva(false);
        }

        void setActiva(boolean a) {
            this.activa = a;
            Color fg = a ? Color.WHITE : GRIS_MEDIO;
            setForeground(fg);
            setIcon(new Icono(tipo, 16, fg));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth() - 1, h = getHeight() - 1;
            if (activa) {
                g2.setColor(AZUL_MARINO);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
            } else {
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, w, h, 12, 12);
                g2.setColor(BORDE);
                g2.drawRoundRect(0, 0, w, h, 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}