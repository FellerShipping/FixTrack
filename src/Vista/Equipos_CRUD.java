package Vista;

import Modelo.ClienteDAO;
import Modelo.Equipo;
import Modelo.EquipoDAO;
import Modelo.ItemCombo;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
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
 * @author GRUPO #1
 * RF02: Registro de equipos asociados a un cliente. Conectado a la base de
 * datos (tabla equipos). "Dar de baja" marca el equipo como inactivo.
 */
public class Equipos_CRUD extends JPanel {

    // ---- Paleta corporativa ----
    private static final Color AZUL_MARINO = Color.decode("#0F2D5B");
    private static final Color AZUL_ELECTRICO = Color.decode("#007BFF");
    private static final Color GRIS_MEDIO = Color.decode("#6B7280");
    private static final Color GRIS_CLARO = Color.decode("#F3F4F6");
    private static final Color GRIS_OSCURO = Color.decode("#1F2937");
    private static final Color BORDE = new Color(224, 227, 232);
    private static final Color ROJO = new Color(220, 38, 38);
    private static final Color VERDE = new Color(22, 163, 74);

    private DefaultTableModel modeloTabla;
    private JTable tabla;
    private TableRowSorter<DefaultTableModel> filtro;
    private CambiarEscena cambiarEscena;

    // Campos del formulario
    private JTextField txtBuscar;
    private JTextField txtId;
    private JComboBox<String> cmbEstado;
    private JComboBox<ItemCombo> cmbCliente;
    private JComboBox<ItemCombo> cmbTipo;
    private JTextField txtMarca;
    private JTextField txtModelo;
    private JTextField txtSerie;

    private final EquipoDAO dao = new EquipoDAO();

    public Equipos_CRUD(CambiarEscena cambiarEscena) {
        this.cambiarEscena = cambiarEscena;
        initComponents();
        cargarClientes();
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
        boolean puedeEscribir = Util.Permisos.puede("equipos", 'C') || Util.Permisos.puede("equipos", 'E');
        JPanel formulario = puedeEscribir ? construirFormulario()
                : UI.nota("Modo consulta: su rol puede ver los equipos, no modificarlos.", UI.AZUL_ELECTRICO);
        JPanel listado = construirListado();

        encabezado.setAlignmentX(LEFT_ALIGNMENT);
        formulario.setAlignmentX(LEFT_ALIGNMENT);
        listado.setAlignmentX(LEFT_ALIGNMENT);
        formulario.setMaximumSize(new Dimension(Integer.MAX_VALUE, formulario.getPreferredSize().height));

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
        recuadro.add(new JLabel(new Icono(Icono.Tipo.EQUIPOS, 28, Color.WHITE), SwingConstants.CENTER));
        p.add(recuadro, BorderLayout.WEST);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Gestión de Equipos");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 31 + Util.Letra.EXTRA));
        titulo.setForeground(GRIS_OSCURO);
        JLabel sub = new JLabel(Util.Permisos.puede("equipos", 'C') ? "Registra los equipos de cada cliente: marca, modelo y número de serie" : "Consulta de equipos");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 16 + Util.Letra.EXTRA));
        sub.setForeground(GRIS_MEDIO);
        textos.add(titulo);
        textos.add(sub);
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    // ---------- Formulario ----------

    private JPanel construirFormulario() {
        Tarjeta tarjeta = new Tarjeta();
        tarjeta.setLayout(new BorderLayout(0, 18));
        tarjeta.setBorder(new EmptyBorder(22, 26, 22, 26));

        JLabel lblSec = new JLabel("Datos del equipo");
        lblSec.setFont(new Font("SansSerif", Font.BOLD, 19 + Util.Letra.EXTRA));
        lblSec.setForeground(GRIS_OSCURO);
        tarjeta.add(lblSec, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.weightx = 0.5;
        g.insets = new Insets(0, 0, 14, 18);
        g.anchor = GridBagConstraints.NORTHWEST;

        txtId = campo();
        txtId.setEditable(false);
        txtId.setText("0");

        cmbEstado = new JComboBox<>(new String[]{"Activo", "Inactivo"});
        cmbEstado.setFont(new Font("SansSerif", Font.PLAIN, 17 + Util.Letra.EXTRA));
        cmbEstado.setPreferredSize(new Dimension(100, 42 + Util.Letra.EXTRA));

        cmbCliente = new JComboBox<>();
        cmbCliente.setFont(new Font("SansSerif", Font.PLAIN, 17 + Util.Letra.EXTRA));
        cmbCliente.setPreferredSize(new Dimension(100, 42 + Util.Letra.EXTRA));

        // Valores = los que acepta la base de datos; texto = lo que ve el usuario
        cmbTipo = new JComboBox<>(new ItemCombo[]{
            new ItemCombo("LAPTOP", "Laptop"),
            new ItemCombo("ESCRITORIO", "Escritorio"),
            new ItemCombo("IMPRESORA", "Impresora"),
            new ItemCombo("RED", "Red"),
            new ItemCombo("OTRO", "Otro")
        });
        cmbTipo.setFont(new Font("SansSerif", Font.PLAIN, 17 + Util.Letra.EXTRA));
        cmbTipo.setPreferredSize(new Dimension(100, 42 + Util.Letra.EXTRA));

        txtMarca = campo();
        txtModelo = campo();
        txtSerie = campo();

        agregarCampo(form, g, 0, 0, "Código", txtId);
        agregarCampo(form, g, 1, 0, "Estado", cmbEstado);
        agregarCampo(form, g, 0, 1, "Cliente", cmbCliente);
        agregarCampo(form, g, 1, 1, "Tipo de equipo", cmbTipo);
        agregarCampo(form, g, 0, 2, "Marca", txtMarca);
        agregarCampo(form, g, 1, 2, "Modelo", txtModelo);
        agregarCampo(form, g, 0, 3, "Número de serie", txtSerie);
        tarjeta.add(form, BorderLayout.CENTER);

        // Botones con su acción
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        botones.setOpaque(false);

        BotonRedondeado btnGuardar = new BotonRedondeado("Guardar", Icono.Tipo.GUARDAR, 0);
        btnGuardar.addActionListener(e -> guardar());
        BotonRedondeado btnNuevo = new BotonRedondeado("Nuevo", Icono.Tipo.NUEVO, 1);
        btnNuevo.addActionListener(e -> limpiarFormulario());
        BotonRedondeado btnCargar = new BotonRedondeado("Cargar seleccionado", Icono.Tipo.EDITAR, 1);
        btnCargar.addActionListener(e -> cargarSeleccionado());
        BotonRedondeado btnBaja = new BotonRedondeado("Activar / desactivar", Icono.Tipo.ACTIVAR, 2);
        btnBaja.addActionListener(e -> darDeBaja());
        btnBaja.setVisible(Util.Permisos.puede("equipos", 'D'));

        botones.add(btnGuardar);
        botones.add(btnNuevo);
        botones.add(btnCargar);
        botones.add(btnBaja);
        tarjeta.add(botones, BorderLayout.SOUTH);

        return tarjeta;
    }

    private void agregarCampo(JPanel form, GridBagConstraints g, int col, int fila, String texto, Component c) {
        JPanel celda = new JPanel(new BorderLayout(0, 6));
        celda.setOpaque(false);
        JLabel l = new JLabel(texto);
        l.setFont(new Font("SansSerif", Font.BOLD, 15 + Util.Letra.EXTRA));
        l.setForeground(GRIS_MEDIO);
        celda.add(l, BorderLayout.NORTH);
        celda.add(c, BorderLayout.CENTER);
        g.gridx = col;
        g.gridy = fila;
        form.add(celda, g);
    }

    private JTextField campo() {
        JTextField c = new JTextField();
        c.setFont(new Font("SansSerif", Font.PLAIN, 17 + Util.Letra.EXTRA));
        c.setForeground(GRIS_OSCURO);
        c.setCaretColor(AZUL_ELECTRICO);
        c.setBackground(Color.WHITE);
        c.setPreferredSize(new Dimension(100, 42 + Util.Letra.EXTRA));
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
        JLabel lbl = new JLabel("Listado de equipos");
        lbl.setFont(new Font("SansSerif", Font.BOLD, 19 + Util.Letra.EXTRA));
        lbl.setForeground(GRIS_OSCURO);
        cabecera.add(lbl, BorderLayout.WEST);

        JPanel buscador = new JPanel(new BorderLayout(8, 0));
        buscador.setOpaque(false);
        buscador.add(new JLabel(new Icono(Icono.Tipo.BUSCAR, 18, GRIS_MEDIO)), BorderLayout.WEST);
        txtBuscar = campo();
        txtBuscar.setPreferredSize(new Dimension(260, 38 + Util.Letra.EXTRA));
        buscador.add(txtBuscar, BorderLayout.CENTER);
        cabecera.add(buscador, BorderLayout.EAST);
        tarjeta.add(cabecera, BorderLayout.NORTH);

        modeloTabla = new DefaultTableModel(
                new Object[]{"ID", "Cliente", "Tipo", "Marca", "Modelo", "Serie", "Estado"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tabla = new JTable(modeloTabla);
        estilizarTabla(tabla);

        // Doble clic en una fila = cargarla en el formulario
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
        t.setFont(new Font("SansSerif", Font.PLAIN, 16 + Util.Letra.EXTRA));
        t.setForeground(GRIS_OSCURO);
        t.setRowHeight(42 + Util.Letra.EXTRA);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(new Color(238, 240, 243));
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(new Color(219, 234, 254));
        t.setSelectionForeground(GRIS_OSCURO);
        t.setFillsViewportHeight(true);

        JTableHeader h = t.getTableHeader();
        h.setPreferredSize(new Dimension(100, 44 + Util.Letra.EXTRA));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, false, false, r, c);
                l.setBackground(AZUL_MARINO);
                l.setForeground(Color.WHITE);
                l.setFont(new Font("SansSerif", Font.BOLD, 16 + Util.Letra.EXTRA));
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                l.setOpaque(true);
                return l;
            }
        });

        // Celdas: filas alternadas y la columna Estado (índice 6) en color
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, false, r, c);
                l.setBorder(new EmptyBorder(0, 12, 0, 12));
                if (!sel) {
                    l.setBackground(r % 2 == 0 ? Color.WHITE : new Color(249, 250, 251));
                }
                l.setForeground(GRIS_OSCURO);
                l.setFont(new Font("SansSerif", Font.PLAIN, 16 + Util.Letra.EXTRA));
                if (c == 6 && v != null) {
                    boolean activo = v.toString().equals("Activo");
                    l.setText("●  " + v);
                    l.setForeground(activo ? VERDE : GRIS_MEDIO);
                    l.setFont(new Font("SansSerif", Font.BOLD, 15 + Util.Letra.EXTRA));
                }
                return l;
            }
        });
    }

    // ================= Lógica (base de datos) =================

    /** Llena el desplegable de clientes con los clientes activos de la base de datos. */
    private void cargarClientes() {
        if (cmbCliente == null) {   // modo consulta
            return;
        }
        cmbCliente.removeAllItems();
        try {
            for (ItemCombo item : new ClienteDAO().listarActivosParaCombo()) {
                cmbCliente.addItem(item);
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    /** Vuelve a leer los equipos de la base de datos y llena la tabla. */
    private void cargarTabla() {
        modeloTabla.setRowCount(0);
        try {
            for (Equipo e : dao.listar()) {
                modeloTabla.addRow(new Object[]{
                    e.id,
                    e.clienteNombre,
                    nombreTipo(e.tipo),
                    e.marca,
                    e.modelo,
                    e.serie == null ? "" : e.serie,
                    e.activo ? "Activo" : "Inactivo"
                });
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    /** Texto bonito para el tipo guardado en la BD. */
    private String nombreTipo(String codigo) {
        if (codigo == null) {
            return "";
        }
        switch (codigo) {
            case "LAPTOP":     return "Laptop";
            case "ESCRITORIO": return "Escritorio";
            case "IMPRESORA":  return "Impresora";
            case "RED":        return "Red";
            case "OTRO":       return "Otro";
            default:           return codigo;
        }
    }

    private void guardar() {
        ItemCombo cliente = (ItemCombo) cmbCliente.getSelectedItem();
        ItemCombo tipo = (ItemCombo) cmbTipo.getSelectedItem();
        String marca = txtMarca.getText().trim();
        String modelo = txtModelo.getText().trim();
        String serie = txtSerie.getText().trim();

        if (cliente == null) {
            aviso("No hay clientes activos. Primero registra un cliente en el módulo de Clientes.");
            return;
        }
        boolean nuevo = "0".equals(txtId.getText().trim());
        if (!Util.Permisos.puede("equipos", nuevo ? 'C' : 'E')) {
            aviso("Su rol no tiene permiso para " + (nuevo ? "registrar" : "editar") + " equipos.");
            return;
        }

        Equipo e = new Equipo();
        e.id = Integer.parseInt(txtId.getText().trim());
        e.idCliente = Integer.parseInt(cliente.getValor());
        e.tipo = tipo.getValor();
        e.marca = marca;
        e.modelo = modelo;
        e.serie = serie.isEmpty() ? null : serie;
        e.activo = "Activo".equals(cmbEstado.getSelectedItem());

        try {
            if (e.id == 0) {
                dao.insertar(e);
                JOptionPane.showMessageDialog(this, "Equipo registrado correctamente.");
            } else {
                dao.actualizar(e);
                JOptionPane.showMessageDialog(this, "Equipo actualizado correctamente.");
            }
            limpiarFormulario();
            cargarTabla();
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void limpiarFormulario() {
        if (txtId == null) {   // modo consulta: no hay formulario
            return;
        }
        txtId.setText("0");
        cmbEstado.setSelectedIndex(0);
        cmbCliente.setEnabled(true);
        if (cmbCliente.getItemCount() > 0) {
            cmbCliente.setSelectedIndex(0);
        }
        cmbTipo.setSelectedIndex(0);
        txtMarca.setText("");
        txtModelo.setText("");
        txtSerie.setText("");
        tabla.clearSelection();
        txtMarca.requestFocus();
    }

    /** Devuelve el id del equipo seleccionado en la tabla, o -1 si no hay selección. */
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
        if (txtId == null) {   // modo consulta: no hay formulario
            return;
        }
        int id = idSeleccionado();
        if (id < 0) {
            aviso("Selecciona un equipo de la tabla primero.");
            return;
        }
        try {
            Equipo e = dao.buscarPorId(id);
            if (e == null) {
                aviso("El equipo ya no existe en la base de datos.");
                cargarTabla();
                return;
            }
            txtId.setText(String.valueOf(e.id));
            cmbEstado.setSelectedItem(e.activo ? "Activo" : "Inactivo");
            seleccionarCliente(e);
            cmbCliente.setEnabled(false);   // al editar no se cambia el dueño del equipo
            seleccionarPorValor(cmbTipo, e.tipo);
            txtMarca.setText(e.marca);
            txtModelo.setText(e.modelo);
            txtSerie.setText(e.serie == null ? "" : e.serie);
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    /** Selecciona el cliente del equipo; si está inactivo (no está en el desplegable) lo agrega. */
    private void seleccionarCliente(Equipo e) {
        String valor = String.valueOf(e.idCliente);
        if (!seleccionarPorValor(cmbCliente, valor)) {
            ItemCombo extra = new ItemCombo(valor, e.clienteNombre + " (inactivo)");
            cmbCliente.addItem(extra);
            cmbCliente.setSelectedItem(extra);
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

    private void darDeBaja() {
        int id = idSeleccionado();
        if (id < 0) {
            aviso("Selecciona un equipo de la tabla primero.");
            return;
        }
        int fila = tabla.convertRowIndexToModel(tabla.getSelectedRow());
        String descripcion = modeloTabla.getValueAt(fila, 3) + " " + modeloTabla.getValueAt(fila, 4);
        boolean activo = "Activo".equals(modeloTabla.getValueAt(fila, 6));
        int r = JOptionPane.showConfirmDialog(this,
                activo ? "¿Desactivar el equipo \"" + descripcion + "\"?\nQuedará como Inactivo (no se borra)."
                        : "¿Activar de nuevo el equipo \"" + descripcion + "\"?",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.cambiarEstado(id, !activo);
            limpiarFormulario();
            cargarTabla();
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void aviso(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Aviso", JOptionPane.WARNING_MESSAGE);
    }

    private void mostrarError(Exception ex) {
        UI.error(this, ex);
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
            setFont(new Font("SansSerif", Font.BOLD, 16 + Util.Letra.EXTRA));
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
}