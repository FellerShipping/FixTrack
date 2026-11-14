package Vista;

import Modelo.Cliente;
import Modelo.ClienteDAO;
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
import java.sql.SQLException;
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
 * RF01: Gestión de clientes. Conectado a la base de datos (tabla clientes).
 * "Dar de baja" marca al cliente como inactivo; no se borra nada.
 */
public class Clientes_CRUD extends JPanel {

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
    private JTextField txtNombre;
    private JTextField txtTelefono;
    private JTextField txtCorreo;
    private JTextField txtIdentificacion;
    private JTextField txtDireccion;

    private final ClienteDAO dao = new ClienteDAO();

    public Clientes_CRUD(CambiarEscena cambiarEscena) {
        this.cambiarEscena = cambiarEscena;
        initComponents();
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
        recuadro.add(new JLabel(new Icono(Icono.Tipo.CLIENTES, 28, Color.WHITE), SwingConstants.CENTER));
        p.add(recuadro, BorderLayout.WEST);

        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        JLabel titulo = new JLabel("Gestión de Clientes");
        titulo.setFont(new Font("SansSerif", Font.BOLD, 26));
        titulo.setForeground(GRIS_OSCURO);
        JLabel sub = new JLabel("Registra y administra los datos de contacto de tus clientes");
        sub.setFont(new Font("SansSerif", Font.PLAIN, 13));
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

        JLabel lblSec = new JLabel("Datos del cliente");
        lblSec.setFont(new Font("SansSerif", Font.BOLD, 16));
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
        cmbEstado.setFont(new Font("SansSerif", Font.PLAIN, 14));
        cmbEstado.setPreferredSize(new Dimension(100, 42));
        txtNombre = campo();
        txtTelefono = campo();
        txtCorreo = campo();
        txtIdentificacion = campo();
        txtDireccion = campo();

        agregarCampo(form, g, 0, 0, "Código", txtId);
        agregarCampo(form, g, 1, 0, "Estado", cmbEstado);
        agregarCampo(form, g, 0, 1, "Nombre completo", txtNombre);
        agregarCampo(form, g, 1, 1, "Teléfono", txtTelefono);
        agregarCampo(form, g, 0, 2, "Correo electrónico", txtCorreo);
        agregarCampo(form, g, 1, 2, "Identificación (DNI / RTN)", txtIdentificacion);
        g.gridwidth = 2;
        agregarCampo(form, g, 0, 3, "Dirección", txtDireccion);
        g.gridwidth = 1;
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
        BotonRedondeado btnBaja = new BotonRedondeado("Dar de baja", Icono.Tipo.ELIMINAR, 2);
        btnBaja.addActionListener(e -> darDeBaja());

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
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(GRIS_MEDIO);
        celda.add(l, BorderLayout.NORTH);
        celda.add(c, BorderLayout.CENTER);
        g.gridx = col;
        g.gridy = fila;
        form.add(celda, g);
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
        JLabel lbl = new JLabel("Listado de clientes");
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

        modeloTabla = new DefaultTableModel(
                new Object[]{"ID", "Nombre", "Teléfono", "Correo", "Estado"}, 0) {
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
                    boolean activo = v.toString().equals("Activo");
                    l.setText("●  " + v);
                    l.setForeground(activo ? VERDE : GRIS_MEDIO);
                    l.setFont(new Font("SansSerif", Font.BOLD, 12));
                }
                return l;
            }
        });
    }

    // ================= Lógica (base de datos) =================

    /** Vuelve a leer los clientes de la base de datos y llena la tabla. */
    private void cargarTabla() {
        modeloTabla.setRowCount(0);
        try {
            for (Cliente c : dao.listar()) {
                modeloTabla.addRow(new Object[]{
                    c.id,
                    c.nombre,
                    c.telefono,
                    c.correo == null ? "" : c.correo,
                    c.activo ? "Activo" : "Inactivo"
                });
            }
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void guardar() {
        String nombre = txtNombre.getText().trim();
        String telefono = txtTelefono.getText().trim();
        String correo = txtCorreo.getText().trim();
        String identificacion = txtIdentificacion.getText().trim();
        String direccion = txtDireccion.getText().trim();

        if (nombre.isEmpty()) {
            aviso("El nombre completo es obligatorio.");
            txtNombre.requestFocus();
            return;
        }
        if (telefono.isEmpty()) {
            aviso("El teléfono es obligatorio.");
            txtTelefono.requestFocus();
            return;
        }
        if (!correo.isEmpty() && !correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            aviso("El correo electrónico no tiene un formato válido.");
            txtCorreo.requestFocus();
            return;
        }

        Cliente c = new Cliente();
        c.id = Integer.parseInt(txtId.getText().trim());
        c.nombre = nombre;
        c.telefono = telefono;
        // Los campos opcionales vacíos se guardan como NULL (la identificación es UNIQUE)
        c.correo = correo.isEmpty() ? null : correo;
        c.identificacion = identificacion.isEmpty() ? null : identificacion;
        c.direccion = direccion.isEmpty() ? null : direccion;
        c.activo = "Activo".equals(cmbEstado.getSelectedItem());

        try {
            if (c.id == 0) {
                dao.insertar(c);
                JOptionPane.showMessageDialog(this, "Cliente registrado correctamente.");
            } else {
                dao.actualizar(c);
                JOptionPane.showMessageDialog(this, "Cliente actualizado correctamente.");
            }
            limpiarFormulario();
            cargarTabla();
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void limpiarFormulario() {
        txtId.setText("0");
        cmbEstado.setSelectedIndex(0);
        txtNombre.setText("");
        txtTelefono.setText("");
        txtCorreo.setText("");
        txtIdentificacion.setText("");
        txtDireccion.setText("");
        tabla.clearSelection();
        txtNombre.requestFocus();
    }

    /** Devuelve el id del cliente seleccionado en la tabla, o -1 si no hay selección. */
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
            aviso("Selecciona un cliente de la tabla primero.");
            return;
        }
        try {
            Cliente c = dao.buscarPorId(id);
            if (c == null) {
                aviso("El cliente ya no existe en la base de datos.");
                cargarTabla();
                return;
            }
            txtId.setText(String.valueOf(c.id));
            cmbEstado.setSelectedItem(c.activo ? "Activo" : "Inactivo");
            txtNombre.setText(c.nombre);
            txtTelefono.setText(c.telefono);
            txtCorreo.setText(c.correo == null ? "" : c.correo);
            txtIdentificacion.setText(c.identificacion == null ? "" : c.identificacion);
            txtDireccion.setText(c.direccion == null ? "" : c.direccion);
        } catch (Exception ex) {
            mostrarError(ex);
        }
    }

    private void darDeBaja() {
        int id = idSeleccionado();
        if (id < 0) {
            aviso("Selecciona un cliente de la tabla primero.");
            return;
        }
        int fila = tabla.convertRowIndexToModel(tabla.getSelectedRow());
        String nombre = String.valueOf(modeloTabla.getValueAt(fila, 1));
        int r = JOptionPane.showConfirmDialog(this,
                "¿Dar de baja a \"" + nombre + "\"?\nQuedará como Inactivo (no se borra).",
                "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            dao.cambiarEstado(id, false);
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
        ex.printStackTrace();
        String mensaje = ex.getMessage();
        // 1062 = valor duplicado en una columna UNIQUE (aquí solo puede ser la identificación)
        if (ex instanceof SQLException && ((SQLException) ex).getErrorCode() == 1062) {
            mensaje = "Ya existe un cliente con esa identificación.";
        }
        JOptionPane.showMessageDialog(this, mensaje, "Error", JOptionPane.ERROR_MESSAGE);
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
}