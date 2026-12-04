package Vista;

import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.UsuarioDAO;
import Util.Permisos;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Usuarios del sistema (solo el administrador los gestiona).
 * Acciones en cada fila. Nadie puede desactivarse a sí mismo ni dejar el sistema sin administrador activo.
 * Registrar y editar van por separado: editar abre una ventana y no reemplaza el formulario de alta.
 */
public class Usuarios extends JPanel {

    private static final String S_LISTA = "Listado de usuarios", S_NUEVO = "Nuevo usuario";

    private final UsuarioDAO dao = new UsuarioDAO();
    private final Secciones secciones = new Secciones();
    private final DefaultTableModel modelo = UI.modelo("ID", "Nombre", "Usuario", "Correo", "Teléfono", "Rol", "Estado", "Acciones");
    private final JTable tabla = UI.tabla(modelo);
    private final JLabel lblTotal = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    private JComboBox<ItemCombo> fRol, fEstado;
    private FormUsuario formNuevo;

    public Usuarios() {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        boolean crea = Permisos.puede("usuarios", 'C');
        secciones.agregar(S_LISTA, Icono.Tipo.USUARIOS, listado());
        if (crea) {
            secciones.agregarDesplazable(S_NUEVO, Icono.Tipo.NUEVO, nuevo());
            secciones.agregarADerecha(UI.boton("Nuevo usuario", Icono.Tipo.NUEVO, UI.PRINCIPAL, () -> secciones.mostrar(S_NUEVO)));
        }
        add(UI.pantalla(UI.encabezado(Icono.Tipo.USUARIOS, "Usuarios",
                crea ? "Personal con acceso al sistema y su rol" : "Consulta del personal (solo lectura)"), secciones),
                BorderLayout.CENTER);
        cargar();
    }

    // ===================== Listado =====================

    private JComponent listado() {
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        UI.anchos(tabla, 190, 110, 210, 150, 110, 80);
        JPanel buscador = UI.buscador(tabla);
        fRol = UI.comboCatalogo(Catalogos.ROLES, "Todos los roles");
        fEstado = UI.combo();
        fEstado.addItem(new ItemCombo("", "Activos e inactivos"));
        fEstado.addItem(new ItemCombo("Activo", "Solo activos"));
        fEstado.addItem(new ItemCombo("Inactivo", "Solo inactivos"));
        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter = (TableRowSorter<javax.swing.table.TableModel>) tabla.getRowSorter();
        JTextField txt = (JTextField) buscador.getComponent(1);
        Runnable filtrar = () -> {
            java.util.List<RowFilter<Object, Object>> fs = new java.util.ArrayList<>();
            if (fRol.getSelectedIndex() > 0) fs.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(fRol.getSelectedItem().toString()) + "$", 5));
            if (!UI.valor(fEstado).isEmpty()) fs.add(RowFilter.regexFilter("^" + UI.valor(fEstado) + "$", 6));
            String s = txt.getText().trim();
            if (!s.isEmpty()) fs.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(s), 1, 2, 3, 4, 5));
            sorter.setRowFilter(fs.isEmpty() ? null : RowFilter.andFilter(fs));
            lblTotal.setText(tabla.getRowCount() + " usuario(s)");
        };
        fRol.addActionListener(e -> filtrar.run());
        fEstado.addActionListener(e -> filtrar.run());
        txt.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrar.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { }
        });
        Tablas.acciones(tabla, 7, this::accion);
        Tablas.anchoAcciones(tabla, 7, Permisos.puede("usuarios", 'E') ? 330 : 80);
        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Rol", fRol).agregar("Estado", fEstado).agregar("Buscar", buscador);
        return UI.listado(filtros, UI.scrollTabla(tabla, 300), lblTotal);
    }

    private void cargar() {
        modelo.setRowCount(0);
        boolean edita = Permisos.puede("usuarios", 'E'), desactiva = Permisos.puede("usuarios", 'D');
        try {
            List<Fila> lista = dao.listar();
            long adminsActivos = lista.stream().filter(u -> "ADMINISTRADOR".equals(u.str("rol")) && "ACTIVO".equals(u.str("estado"))).count();
            for (Fila u : lista) {
                int id = u.entero("id_usuario");
                boolean activo = "ACTIVO".equals(u.str("estado"));
                boolean propio = id == Sesion.getId();
                boolean ultimoAdmin = activo && "ADMINISTRADOR".equals(u.str("rol")) && adminsActivos <= 1;
                // Nadie se desactiva a sí mismo y no se puede desactivar al último administrador
                String estadoAccion = !desactiva ? null : (activo ? (propio || ultimoAdmin ? null : "Desactivar") : "Activar");
                modelo.addRow(new Object[]{id, u.str("nombre"), u.str("usuario"), u.str("correo"), u.texto("telefono", "—"),
                    Catalogos.texto(Catalogos.ROLES, u.str("rol")), activo ? "Activo" : "Inactivo",
                    Tablas.unir("Ver", edita ? "Editar" : null, edita ? "Contraseña" : null, estadoAccion)});
            }
            lblTotal.setText(tabla.getRowCount() + " usuario(s)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accion(int fila, String accion) {
        int id = (Integer) modelo.getValueAt(fila, 0);
        String quien = modelo.getValueAt(fila, 1) + " (" + modelo.getValueAt(fila, 2) + ")";
        try {
            switch (accion) {
                case "Ver":
                    ver(id);
                    break;
                case "Editar":
                    editar(id);
                    break;
                case "Contraseña":
                    restablecer(id, quien);
                    break;
                default:
                    boolean activar = "Activar".equals(accion);
                    if (activar ? UI.confirmar(this, "¿Activar la cuenta de " + quien + "?")
                            : Dialogo.confirmarPeligro(this, "Desactivar cuenta", quien + " ya no podrá iniciar sesión.", "Desactivar")) {
                        dao.cambiarEstado(id, activar, Sesion.getId());
                        UI.info(this, activar ? "Cuenta activada." : "Cuenta desactivada.");
                        cargar();
                    }
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void ver(int id) throws Exception {
        Fila u = dao.cargar(id);
        JPanel p = UI.datos(2, "Nombre", u.str("nombre"), "Usuario", u.str("usuario"),
                "Correo", u.str("correo"), "Teléfono", u.str("telefono"),
                "Identidad", u.str("identidad"), "Rol", Catalogos.texto(Catalogos.ROLES, u.str("rol")),
                "Estado", "ACTIVO".equals(u.str("estado")) ? "Activo" : "Inactivo",
                "Creado", UI.fechaHora(u.fecha("fecha_creacion")));
        p.setPreferredSize(new java.awt.Dimension(560 + 10 * Util.Letra.EXTRA, p.getPreferredSize().height + 20));
        Dialogo.contenido(this, "Usuario " + u.str("usuario"), p);
    }

    private void restablecer(int id, String quien) throws Exception {
        if (!UI.confirmar(this, "¿Restablecer la contraseña de " + quien + "?\nSe generará una contraseña temporal.")) {
            return;
        }
        String tmp = dao.restablecerClave(id);
        JTextField campo = UI.campo(260);
        campo.setText(tmp);
        campo.setEditable(false);
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.add(UI.ayuda("Anótela y entréguela al empleado; no se volverá a mostrar."), BorderLayout.NORTH);
        p.add(campo, BorderLayout.CENTER);
        Dialogo.contenido(this, "Contraseña temporal de " + quien, p);
    }

    private void editar(int id) throws Exception {
        Fila u = dao.cargar(id);
        FormUsuario f = new FormUsuario(false);
        f.cargar(u, id == Sesion.getId());
        if (Dialogo.formulario(this, "Editar usuario " + u.str("usuario"), f.panel, f.cambios, () -> {
            Fila v = f.leer(this);
            if (v == null) {
                return false;
            }
            try {
                dao.editar(id, v, Sesion.getId());
                return true;
            } catch (Exception ex) {
                UI.error(this, ex);
                return false;
            }
        })) {
            UI.info(this, "Usuario actualizado correctamente.");
            cargar();
        }
    }

    // ===================== Nuevo =====================

    private JComponent nuevo() {
        formNuevo = new FormUsuario(true);
        JPanel cont = new JPanel(new BorderLayout(0, 16));
        cont.setOpaque(false);
        cont.add(formNuevo.panel, BorderLayout.CENTER);
        cont.add(UI.fila(UI.boton("Guardar usuario", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            Fila v = formNuevo.leer(this);
            if (v == null) {
                return;
            }
            try {
                dao.crear(v);
                UI.info(this, "Usuario \"" + v.str("usuario") + "\" registrado correctamente.");
                formNuevo.limpiar();
                cargar();
                secciones.mostrar(S_LISTA);
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        }), UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, () -> {
            if (!formNuevo.cambios.hayCambios() || UI.confirmar(this, "¿Borrar lo escrito en el formulario?")) {
                formNuevo.limpiar();
            }
        })), BorderLayout.SOUTH);
        return UI.seccion("Datos del usuario", cont);
    }

    /** Formulario de usuario. La contraseña solo se pide al crear. */
    class FormUsuario {
        final JTextField nombre = Entrada.nombrePersona(UI.campo(), 100);
        final JTextField identidad = Entrada.identidad(UI.campo(), false);
        final JTextField telefono = Entrada.telefono(UI.campo());
        final JTextField correo = Entrada.correo(UI.campo());
        final JTextField usuario = Entrada.usuario(UI.campo());
        final JPasswordField clave = new JPasswordField();
        final JComboBox<ItemCombo> rol = UI.combo();
        final JComboBox<ItemCombo> estado = UI.combo();
        final boolean crear;
        final JPanel panel;
        final Cambios cambios;

        FormUsuario(boolean crear) {
            this.crear = crear;
            JTextField ref = UI.campo();
            clave.setFont(ref.getFont());
            clave.setPreferredSize(ref.getPreferredSize());
            clave.setBorder(ref.getBorder());
            rol.addItem(new ItemCombo("", "Seleccione el rol..."));
            try {
                for (Fila r : dao.roles()) {
                    rol.addItem(new ItemCombo(r.str("id_rol"), Catalogos.texto(Catalogos.ROLES, r.str("nombre"))));
                }
            } catch (Exception ex) {
                UI.error(null, ex);
            }
            estado.addItem(new ItemCombo("ACTIVO", "Activo"));
            estado.addItem(new ItemCombo("INACTIVO", "Inactivo"));
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Nombre y apellido *", nombre, 2).agregar("Número de identidad * — 0801-1990-01234", identidad)
                    .agregar("Teléfono * — (+504) 9999-9999", telefono).agregar("Correo electrónico *", correo)
                    .agregar("Nombre de usuario * (minúsculas)", usuario);
            if (crear) {
                f.agregar("Contraseña inicial * (8+ caracteres, letras y números)", clave);
            }
            f.saltar().agregar("Rol *", rol).agregar("Estado *", estado);
            panel = f;
            cambios = Cambios.vigilar(nombre, identidad, telefono, correo, usuario, clave, rol, estado);
        }

        void cargar(Fila u, boolean propio) {
            nombre.setText(u.str("nombre"));
            identidad.setText(u.texto("identidad", ""));
            telefono.setText(u.texto("telefono", ""));
            correo.setText(u.str("correo"));
            usuario.setText(u.str("usuario"));
            UI.seleccionar(rol, u.str("id_rol"));
            UI.seleccionar(estado, u.str("estado"));
            rol.setEnabled(!propio);      // nadie cambia su propio rol ni su propio estado
            estado.setEnabled(!propio);
            cambios.marcarGuardado();
        }

        void limpiar() {
            for (JTextField c : new JTextField[]{nombre, identidad, telefono, correo, usuario, clave}) {
                c.setText("");
            }
            rol.setSelectedIndex(0);
            estado.setSelectedIndex(0);
            cambios.marcarGuardado();
        }

        Fila leer(java.awt.Component origen) {
            String n = nombre.getText().trim();
            String p = new String(clave.getPassword());
            Validador v = new Validador()
                    .texto(nombre, "El nombre", 5, true)
                    .regla(n.isEmpty() || n.contains(" "), nombre, "Escriba nombre y apellido.")
                    .identidad(identidad, "La identidad", false, true)
                    .telefono(telefono, true)
                    .correo(correo, true)
                    .regla(usuario.getText().trim().length() >= 3, usuario, "El nombre de usuario debe tener al menos 3 caracteres.")
                    .eleccion(rol, "Seleccione el rol.");
            if (crear) {
                v.regla(p.length() >= 8 && p.matches(".*[A-Za-z].*") && p.matches(".*\\d.*"), clave,
                        "La contraseña inicial debe tener al menos 8 caracteres, con letras y números.");
            }
            if (!v.ok(origen)) {
                return null;
            }
            Fila f = new Fila();
            f.put("nombre", n);
            f.put("identidad", identidad.getText().trim());
            f.put("telefono", telefono.getText().trim());
            f.put("correo", correo.getText().trim());
            f.put("usuario", usuario.getText().trim());
            f.put("password", p);
            f.put("id_rol", UI.valorEntero(rol));
            f.put("estado", UI.valor(estado));
            return f;
        }
    }
}
