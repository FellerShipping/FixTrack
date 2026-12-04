package Vista;

import Modelo.BD;
import Modelo.Cliente;
import Modelo.ClienteDAO;
import Modelo.ItemCombo;
import Util.Permisos;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Clientes: listado a pantalla completa (con acciones en cada fila) y una sección aparte para registrar.
 * La edición se hace en una ventana para no perder el listado.
 */
public class Clientes_CRUD extends JPanel {

    private static final String S_LISTA = "Listado de clientes", S_NUEVO = "Nuevo cliente";

    private final ClienteDAO dao = new ClienteDAO();
    private final Secciones secciones = new Secciones();
    private final DefaultTableModel modelo = UI.modelo("ID", "Nombre", "Identificación", "Teléfono", "Correo", "Estado", "Acciones");
    private final JTable tabla = UI.tabla(modelo);
    private final JLabel lblTotal = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    private JComboBox<ItemCombo> fEstado;
    private FormCliente formNuevo;

    public Clientes_CRUD(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        boolean crea = Permisos.puede("clientes", 'C');
        secciones.agregar(S_LISTA, Icono.Tipo.CLIENTES, listado());
        if (crea) {
            secciones.agregarDesplazable(S_NUEVO, Icono.Tipo.NUEVO, nuevo());
            secciones.agregarADerecha(UI.boton("Nuevo cliente", Icono.Tipo.NUEVO, UI.PRINCIPAL, () -> secciones.mostrar(S_NUEVO)));
        }
        add(UI.pantalla(UI.encabezado(Icono.Tipo.CLIENTES, "Clientes",
                crea ? "Registre y administre los datos de contacto de sus clientes" : "Consulta de clientes (solo lectura)"),
                secciones), BorderLayout.CENTER);
        cargar();
    }

    // ===================== Listado =====================

    private JComponent listado() {
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        UI.anchos(tabla, 230, 160, 160, 230, 90);
        JPanel buscador = UI.buscador(tabla);
        fEstado = UI.combo();
        fEstado.addItem(new ItemCombo("", "Activos e inactivos"));
        fEstado.addItem(new ItemCombo("Activo", "Solo activos"));
        fEstado.addItem(new ItemCombo("Inactivo", "Solo inactivos"));
        filtroCombinado(buscador);
        Tablas.acciones(tabla, 6, this::accion);
        Tablas.anchoAcciones(tabla, 6, 190);

        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Estado", fEstado).agregar("Buscar", buscador);
        return UI.listado(filtros, UI.scrollTabla(tabla, 300), lblTotal);
    }

    /** El buscador y el filtro de estado trabajan juntos. */
    private void filtroCombinado(JPanel buscador) {
        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter = (TableRowSorter<javax.swing.table.TableModel>) tabla.getRowSorter();
        JTextField txt = (JTextField) buscador.getComponent(1);
        Runnable f = () -> {
            java.util.List<RowFilter<Object, Object>> fs = new java.util.ArrayList<>();
            if (!UI.valor(fEstado).isEmpty()) fs.add(RowFilter.regexFilter("^" + UI.valor(fEstado) + "$", 5));
            String s = txt.getText().trim();
            if (!s.isEmpty()) fs.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(s), 1, 2, 3, 4));
            sorter.setRowFilter(fs.isEmpty() ? null : RowFilter.andFilter(fs));
            lblTotal.setText(tabla.getRowCount() + " cliente(s)");
        };
        fEstado.addActionListener(e -> f.run());
        txt.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { f.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { f.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { }
        });
    }

    private void cargar() {
        modelo.setRowCount(0);
        boolean edita = Permisos.puede("clientes", 'E'), desactiva = Permisos.puede("clientes", 'D');
        try {
            for (Cliente c : dao.listar()) {
                modelo.addRow(new Object[]{c.id, c.nombre, c.identificacion == null ? "—" : c.identificacion, c.telefono,
                    c.correo == null ? "—" : c.correo, c.activo ? "Activo" : "Inactivo",
                    Tablas.unir(edita ? "Editar" : null, desactiva ? (c.activo ? "Desactivar" : "Activar") : null)});
            }
            lblTotal.setText(tabla.getRowCount() + " cliente(s)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accion(int fila, String accion) {
        int id = (Integer) modelo.getValueAt(fila, 0);
        String nombre = String.valueOf(modelo.getValueAt(fila, 1));
        try {
            if ("Editar".equals(accion)) {
                editar(id);
            } else {
                boolean activar = "Activar".equals(accion);
                if (activar ? UI.confirmar(this, "¿Activar de nuevo a \"" + nombre + "\"?")
                        : Dialogo.confirmarPeligro(this, "Desactivar cliente", "\"" + nombre + "\" quedará como Inactivo. "
                        + "No se borra: conserva sus equipos y tickets.", "Desactivar")) {
                    dao.cambiarEstado(id, activar);
                    cargar();
                }
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void editar(int id) throws Exception {
        Cliente c = dao.buscarPorId(id);
        if (c == null) {
            UI.aviso(this, "El cliente ya no existe.");
            return;
        }
        FormCliente f = new FormCliente();
        f.cargar(c);
        if (Dialogo.formulario(this, "Editar cliente", f.panel, f.cambios, () -> {
            Cliente nuevo = f.leer(this);
            if (nuevo == null) {
                return false;
            }
            nuevo.id = c.id;
            nuevo.activo = c.activo;
            try {
                dao.actualizar(nuevo);
                return true;
            } catch (Exception ex) {
                UI.error(this, ex);
                return false;
            }
        })) {
            UI.info(this, "Cliente actualizado correctamente.");
            cargar();
        }
    }

    // ===================== Nuevo =====================

    private JComponent nuevo() {
        formNuevo = new FormCliente();
        JPanel cont = new JPanel(new BorderLayout(0, 16));
        cont.setOpaque(false);
        cont.add(formNuevo.panel, BorderLayout.CENTER);
        cont.add(UI.fila(UI.boton("Guardar cliente", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::guardarNuevo),
                UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, () -> {
                    if (!formNuevo.cambios.hayCambios() || UI.confirmar(this, "¿Borrar lo escrito en el formulario?")) {
                        formNuevo.limpiar();
                    }
                })), BorderLayout.SOUTH);
        return UI.seccion("Datos del cliente", cont);
    }

    private void guardarNuevo() {
        Cliente c = formNuevo.leer(this);
        if (c == null) {
            return;
        }
        try {
            dao.insertar(c);
            UI.info(this, "Cliente \"" + c.nombre + "\" registrado correctamente.");
            formNuevo.limpiar();
            cargar();
            secciones.mostrar(S_LISTA);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    /** Formulario de cliente (se usa para registrar y para editar). */
    static class FormCliente {
        final JTextField nombre = Entrada.textoGeneral(UI.campo(), 120);
        final JTextField ident = Entrada.identidad(UI.campo(), true);
        final JTextField tel = Entrada.telefono(UI.campo());
        final JTextField correo = Entrada.correo(UI.campo());
        final JTextField direccion = Entrada.largo(UI.campo(), 250);
        final JPanel panel;
        final Cambios cambios;

        FormCliente() {
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Nombre completo o razón social *", nombre, 2)
                    .agregar("Teléfono * — (+504) 9999-9999", tel).agregar("Identidad o RTN (opcional)", ident)
                    .agregar("Correo electrónico (opcional)", correo).agregar("Dirección (opcional)", direccion);
            panel = f;
            cambios = Cambios.vigilar(nombre, ident, tel, correo, direccion);
        }

        void cargar(Cliente c) {
            nombre.setText(c.nombre);
            ident.setText(c.identificacion == null ? "" : c.identificacion);
            tel.setText(c.telefono == null ? "" : c.telefono);
            correo.setText(c.correo == null ? "" : c.correo);
            direccion.setText(c.direccion == null ? "" : c.direccion);
            cambios.marcarGuardado();
        }

        void limpiar() {
            for (JTextField t : new JTextField[]{nombre, ident, tel, correo, direccion}) {
                t.setText("");
            }
            cambios.marcarGuardado();
        }

        /** Valida y devuelve el cliente, o null (ya mostró los errores). */
        Cliente leer(java.awt.Component origen) {
            Validador v = new Validador()
                    .texto(nombre, "El nombre", 3, true)
                    .telefono(tel, true)
                    .identidad(ident, "La identidad", true, false)
                    .correo(correo, false);
            if (!v.ok(origen)) {
                return null;
            }
            Cliente c = new Cliente();
            c.nombre = nombre.getText().trim();
            c.identificacion = BD.nulo(ident.getText());
            c.telefono = tel.getText().trim();
            c.correo = BD.nulo(correo.getText());
            c.direccion = BD.nulo(direccion.getText());
            c.activo = true;
            return c;
        }
    }
}
