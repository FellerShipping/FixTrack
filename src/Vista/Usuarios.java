package Vista;

import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.UsuarioDAO;
import Util.Permisos;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Usuarios del sistema: listado, registro, edición, activación y restablecimiento de contraseña.
 * Reglas: debe quedar al menos un administrador activo; un técnico con tickets abiertos no se desactiva
 * ni cambia de rol; nadie cambia su propio rol ni su propio estado.
 */
public class Usuarios extends JPanel {

    private static final String P_LISTA = "Listado de usuarios", P_FORM = "Registrar usuario";

    private final UsuarioDAO dao = new UsuarioDAO();
    private final UI.Pestanas pestanas = new UI.Pestanas();
    private final DefaultTableModel modelo = UI.modelo("ID", "Nombre", "Usuario", "Correo", "Teléfono", "Rol", "Estado");
    private final JTable tabla = UI.tabla(modelo);
    private JComboBox<ItemCombo> fRol, fEstado;

    // Formulario
    private int editando = 0;
    private JLabel lblTitulo;
    private JTextField txtNombre, txtIdentidad, txtTelefono, txtCorreo, txtUsuario;
    private JPasswordField txtClave;
    private JPanel celdaClave;
    private JComboBox<ItemCombo> cmbRol, cmbEstado;

    public Usuarios() {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.USUARIOS, "Usuarios",
                Permisos.puede("usuarios", 'C') ? "Personal con acceso al sistema y su rol" : "Consulta del personal con acceso"), 22);
        pestanas.agregar(P_LISTA, Icono.Tipo.USUARIOS, listado());
        if (Permisos.puede("usuarios", 'C') || Permisos.puede("usuarios", 'E')) {
            pestanas.agregar(P_FORM, Icono.Tipo.NUEVO, formulario());
        }
        UI.apilar(pagina, pestanas, 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);
        cargar();
    }

    // ===================== Listado =====================

    private JPanel listado() {
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        UI.anchos(tabla, 190, 110, 210, 130, 120, 90);
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ver();
                }
            }
        });
        fRol = UI.comboCatalogo(Catalogos.ROLES, "Todos los roles");
        fEstado = UI.combo();
        fEstado.addItem(new ItemCombo("", "Activos e inactivos"));
        fEstado.addItem(new ItemCombo("Activo", "Solo activos"));
        fEstado.addItem(new ItemCombo("Inactivo", "Solo inactivos"));
        JPanel buscador = UI.buscador(tabla);
        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter = (TableRowSorter<javax.swing.table.TableModel>) tabla.getRowSorter();
        JTextField txtBuscar = (JTextField) buscador.getComponent(1);
        Runnable filtrar = () -> {
            java.util.List<RowFilter<Object, Object>> fs = new java.util.ArrayList<>();
            String rol = fRol.getSelectedIndex() > 0 ? fRol.getSelectedItem().toString() : "";
            if (!rol.isEmpty()) fs.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(rol) + "$", 5));
            if (!UI.valor(fEstado).isEmpty()) fs.add(RowFilter.regexFilter("^" + UI.valor(fEstado) + "$", 6));
            String s = txtBuscar.getText().trim();
            if (!s.isEmpty()) fs.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(s)));
            sorter.setRowFilter(fs.isEmpty() ? null : RowFilter.andFilter(fs));
        };
        fRol.addActionListener(e -> filtrar.run());
        fEstado.addActionListener(e -> filtrar.run());
        txtBuscar.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
        });

        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Rol", fRol).agregar("Estado", fEstado);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.cabecera("Usuarios", buscador), BorderLayout.CENTER);
        c.add(arriba, BorderLayout.NORTH);
        c.add(UI.scrollTabla(tabla, 380), BorderLayout.CENTER);
        c.add(UI.fila(
                UI.boton("Ver detalle", Icono.Tipo.VER, UI.SECUNDARIO, this::ver),
                Permisos.puede("usuarios", 'E') ? UI.boton("Editar", Icono.Tipo.EDITAR, UI.PRINCIPAL, this::editar) : null,
                Permisos.puede("usuarios", 'D') ? UI.boton("Activar / desactivar", Icono.Tipo.ACTIVAR, UI.PELIGRO, this::cambiarEstado) : null,
                Permisos.puede("usuarios", 'E') ? UI.boton("Restablecer contraseña", Icono.Tipo.EDITAR, UI.SECUNDARIO, this::restablecer) : null),
                BorderLayout.SOUTH);
        if (!Permisos.puede("usuarios", 'E')) {
            JPanel col = UI.columna();
            col.add(UI.nota("Modo consulta: su rol puede ver los usuarios, no modificarlos.", UI.AZUL_ELECTRICO));
            col.add(javax.swing.Box.createVerticalStrut(14));
            col.add(UI.seccion(null, c));
            return col;
        }
        return UI.seccion(null, c);
    }

    private void cargar() {
        modelo.setRowCount(0);
        try {
            for (Fila u : dao.listar()) {
                modelo.addRow(new Object[]{u.entero("id_usuario"), u.str("nombre"), u.str("usuario"), u.str("correo"),
                    u.texto("telefono", "—"), Catalogos.texto(Catalogos.ROLES, u.str("rol")),
                    "ACTIVO".equals(u.str("estado")) ? "Activo" : "Inactivo"});
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private int seleccionado() {
        Object v = UI.seleccionado(tabla, 0);
        if (v == null) {
            UI.aviso(this, "Seleccione un usuario de la tabla primero.");
            return -1;
        }
        return (Integer) v;
    }

    private void ver() {
        int id = seleccionado();
        if (id < 0) {
            return;
        }
        try {
            Fila u = dao.cargar(id);
            JPanel p = UI.datos(2, "Nombre", u.str("nombre"), "Usuario", u.str("usuario"),
                    "Correo", u.str("correo"), "Teléfono", u.str("telefono"),
                    "Identidad", u.str("identidad"), "Rol", Catalogos.texto(Catalogos.ROLES, u.str("rol")),
                    "Estado", "ACTIVO".equals(u.str("estado")) ? "Activo" : "Inactivo",
                    "Creado", UI.fechaHora(u.fecha("fecha_creacion")));
            p.setPreferredSize(new java.awt.Dimension(560 + 10 * Util.Letra.EXTRA, p.getPreferredSize().height + 20));
            JOptionPane.showMessageDialog(this, p, "Usuario " + u.str("usuario"), JOptionPane.PLAIN_MESSAGE);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void cambiarEstado() {
        int id = seleccionado();
        if (id < 0) {
            return;
        }
        int fila = tabla.convertRowIndexToModel(tabla.getSelectedRow());
        boolean activo = "Activo".equals(modelo.getValueAt(fila, 6));
        if (!UI.confirmar(this, (activo ? "¿Desactivar la cuenta de " : "¿Activar la cuenta de ") + modelo.getValueAt(fila, 1) + "?")) {
            return;
        }
        try {
            dao.cambiarEstado(id, !activo, Sesion.getId());
            UI.info(this, activo ? "Cuenta desactivada." : "Cuenta activada.");
            cargar();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void restablecer() {
        int id = seleccionado();
        if (id < 0) {
            return;
        }
        int fila = tabla.convertRowIndexToModel(tabla.getSelectedRow());
        String quien = modelo.getValueAt(fila, 1) + " (" + modelo.getValueAt(fila, 2) + ")";
        if (!UI.confirmar(this, "¿Restablecer la contraseña de " + quien + "?\nSe generará una contraseña temporal.")) {
            return;
        }
        try {
            String tmp = dao.restablecerClave(id);
            JTextField campo = UI.campo(260);
            campo.setText(tmp);
            campo.setEditable(false);
            JPanel p = new JPanel(new BorderLayout(0, 10));
            p.add(UI.etiqueta("<html>Contraseña temporal de " + quien + ".<br>Anótela y entréguela al empleado; no se volverá a mostrar.</html>",
                    15, false, UI.GRIS_OSCURO), BorderLayout.NORTH);
            p.add(campo, BorderLayout.CENTER);
            JOptionPane.showMessageDialog(this, p, "Contraseña restablecida", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Formulario =====================

    private JPanel formulario() {
        lblTitulo = UI.tituloSeccion("Nuevo usuario");
        txtNombre = UI.campo();
        txtIdentidad = UI.campo();
        txtTelefono = UI.campo();
        txtCorreo = UI.campo();
        txtUsuario = UI.campo();
        txtClave = new JPasswordField();
        txtClave.setFont(UI.fuente(java.awt.Font.PLAIN, 16));
        txtClave.setPreferredSize(txtNombre.getPreferredSize());
        txtClave.setBorder(txtNombre.getBorder());
        celdaClave = UI.celda("Contraseña inicial * (8+ caracteres, letras y números)", txtClave);
        cmbRol = UI.combo();
        try {
            for (Fila r : dao.roles()) {
                cmbRol.addItem(new ItemCombo(r.str("id_rol"), Catalogos.texto(Catalogos.ROLES, r.str("nombre"))));
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        cmbEstado = UI.combo();
        cmbEstado.addItem(new ItemCombo("ACTIVO", "Activo"));
        cmbEstado.addItem(new ItemCombo("INACTIVO", "Inactivo"));

        UI.Formulario f = new UI.Formulario(3);
        f.agregar("Nombre completo *", txtNombre, 2).agregar("Número de identidad *", txtIdentidad)
                .agregar("Correo electrónico *", txtCorreo, 2).agregar("Teléfono *", txtTelefono)
                .agregar("Nombre de usuario * (minúsculas)", txtUsuario).agregar(null, celdaClave).saltar()
                .agregar("Rol *", cmbRol).agregar("Estado *", cmbEstado);
        UI.Tarjeta t = new UI.Tarjeta();
        t.setLayout(new BorderLayout(0, 14));
        t.add(lblTitulo, BorderLayout.NORTH);
        t.add(f, BorderLayout.CENTER);
        t.add(UI.fila(UI.boton("Guardar usuario", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::guardar),
                UI.boton("Limpiar / nuevo", Icono.Tipo.NUEVO, UI.SECUNDARIO, this::limpiar)), BorderLayout.SOUTH);
        return t;
    }

    private void editar() {
        int id = seleccionado();
        if (id < 0 || txtNombre == null) {
            return;
        }
        try {
            Fila u = dao.cargar(id);
            editando = id;
            lblTitulo.setText("Editar usuario: " + u.str("usuario"));
            txtNombre.setText(u.str("nombre"));
            txtIdentidad.setText(u.texto("identidad", ""));
            txtTelefono.setText(u.texto("telefono", ""));
            txtCorreo.setText(u.str("correo"));
            txtUsuario.setText(u.str("usuario"));
            txtClave.setText("");
            celdaClave.setVisible(false);
            UI.seleccionar(cmbRol, u.str("id_rol"));
            UI.seleccionar(cmbEstado, u.str("estado"));
            boolean propio = id == Sesion.getId();   // nadie cambia su propio rol ni estado
            cmbRol.setEnabled(!propio);
            cmbEstado.setEnabled(!propio);
            pestanas.rotular(P_FORM, "Editar usuario");
            pestanas.mostrar(P_FORM);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void limpiar() {
        editando = 0;
        lblTitulo.setText("Nuevo usuario");
        for (JTextField c : new JTextField[]{txtNombre, txtIdentidad, txtTelefono, txtCorreo, txtUsuario, txtClave}) {
            c.setText("");
        }
        celdaClave.setVisible(true);
        cmbRol.setEnabled(true);
        cmbEstado.setEnabled(true);
        cmbRol.setSelectedIndex(0);
        cmbEstado.setSelectedIndex(0);
        pestanas.rotular(P_FORM, P_FORM);
    }

    private void guardar() {
        if (!Permisos.puede("usuarios", editando == 0 ? 'C' : 'E')) {
            UI.aviso(this, "Su rol no tiene permiso para esta acción.");
            return;
        }
        Fila v = new Fila();
        v.put("nombre", txtNombre.getText().trim());
        v.put("identidad", txtIdentidad.getText().trim());
        v.put("telefono", txtTelefono.getText().trim());
        v.put("correo", txtCorreo.getText().trim());
        v.put("usuario", txtUsuario.getText().trim());
        v.put("password", new String(txtClave.getPassword()));
        v.put("id_rol", UI.valorEntero(cmbRol));
        v.put("estado", UI.valor(cmbEstado));
        if (!UI.confirmar(this, "¿Desea guardar los datos del usuario?")) {
            return;
        }
        try {
            if (editando == 0) {
                dao.crear(v);
                UI.info(this, "Usuario registrado correctamente.");
            } else {
                dao.editar(editando, v, Sesion.getId());
                UI.info(this, "Usuario actualizado correctamente.");
            }
            limpiar();
            cargar();
            pestanas.mostrar(P_LISTA);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
