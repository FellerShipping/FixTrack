package Vista;

import Modelo.Catalogos;
import Modelo.ClienteDAO;
import Modelo.Equipo;
import Modelo.EquipoDAO;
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
 * Equipos de los clientes: listado a pantalla completa con acciones por fila y sección aparte para registrar.
 * Al editar no se cambia el dueño del equipo. El número de serie es obligatorio y único.
 */
public class Equipos_CRUD extends JPanel {

    private static final String S_LISTA = "Listado de equipos", S_NUEVO = "Nuevo equipo";

    private final EquipoDAO dao = new EquipoDAO();
    private final Secciones secciones = new Secciones();
    private final DefaultTableModel modelo = UI.modelo("ID", "Cliente", "Tipo", "Marca", "Modelo", "Serie", "Estado", "Acciones");
    private final JTable tabla = UI.tabla(modelo);
    private final JLabel lblTotal = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    private JComboBox<ItemCombo> fTipo, fEstado;
    private FormEquipo formNuevo;

    public Equipos_CRUD(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        boolean crea = Permisos.puede("equipos", 'C');
        secciones.agregar(S_LISTA, Icono.Tipo.EQUIPOS, listado());
        if (crea) {
            secciones.agregarDesplazable(S_NUEVO, Icono.Tipo.NUEVO, nuevo());
            secciones.agregarADerecha(UI.boton("Nuevo equipo", Icono.Tipo.NUEVO, UI.PRINCIPAL, () -> secciones.mostrar(S_NUEVO)));
            secciones.alCambiar(() -> {
                if (S_NUEVO.equals(secciones.actual()) && !formNuevo.cambios.hayCambios()) {
                    formNuevo.cargarClientes(null);   // por si se registraron clientes nuevos
                }
            });
        }
        add(UI.pantalla(UI.encabezado(Icono.Tipo.EQUIPOS, "Equipos",
                crea ? "Equipos de cada cliente: marca, modelo y número de serie" : "Consulta de equipos (solo lectura)"),
                secciones), BorderLayout.CENTER);
        cargar();
    }

    // ===================== Listado =====================

    private JComponent listado() {
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));
        UI.anchos(tabla, 220, 100, 110, 150, 130, 90);
        JPanel buscador = UI.buscador(tabla);
        fTipo = UI.comboCatalogo(Catalogos.TIPOS_EQUIPO, "Todos los tipos");
        fEstado = UI.combo();
        fEstado.addItem(new ItemCombo("", "Activos e inactivos"));
        fEstado.addItem(new ItemCombo("Activo", "Solo activos"));
        fEstado.addItem(new ItemCombo("Inactivo", "Solo inactivos"));
        filtroCombinado(buscador);
        Tablas.acciones(tabla, 7, this::accion);
        Tablas.anchoAcciones(tabla, 7, 190);
        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Tipo", fTipo).agregar("Estado", fEstado).agregar("Buscar", buscador);
        return UI.listado(filtros, UI.scrollTabla(tabla, 300), lblTotal);
    }

    private void filtroCombinado(JPanel buscador) {
        @SuppressWarnings("unchecked")
        TableRowSorter<javax.swing.table.TableModel> sorter = (TableRowSorter<javax.swing.table.TableModel>) tabla.getRowSorter();
        JTextField txt = (JTextField) buscador.getComponent(1);
        Runnable f = () -> {
            java.util.List<RowFilter<Object, Object>> fs = new java.util.ArrayList<>();
            if (fTipo.getSelectedIndex() > 0) fs.add(RowFilter.regexFilter("^" + fTipo.getSelectedItem() + "$", 2));
            if (!UI.valor(fEstado).isEmpty()) fs.add(RowFilter.regexFilter("^" + UI.valor(fEstado) + "$", 6));
            String s = txt.getText().trim();
            if (!s.isEmpty()) fs.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(s), 1, 2, 3, 4, 5));
            sorter.setRowFilter(fs.isEmpty() ? null : RowFilter.andFilter(fs));
            lblTotal.setText(tabla.getRowCount() + " equipo(s)");
        };
        fTipo.addActionListener(e -> f.run());
        fEstado.addActionListener(e -> f.run());
        txt.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { f.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { f.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { }
        });
    }

    private void cargar() {
        modelo.setRowCount(0);
        boolean edita = Permisos.puede("equipos", 'E'), desactiva = Permisos.puede("equipos", 'D');
        try {
            for (Equipo e : dao.listar()) {
                modelo.addRow(new Object[]{e.id, e.clienteNombre, Catalogos.texto(Catalogos.TIPOS_EQUIPO, e.tipo), e.marca, e.modelo,
                    e.serie == null ? "—" : e.serie, e.activo ? "Activo" : "Inactivo",
                    Tablas.unir(edita ? "Editar" : null, desactiva ? (e.activo ? "Desactivar" : "Activar") : null)});
            }
            lblTotal.setText(tabla.getRowCount() + " equipo(s)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accion(int fila, String accion) {
        int id = (Integer) modelo.getValueAt(fila, 0);
        String desc = modelo.getValueAt(fila, 3) + " " + modelo.getValueAt(fila, 4);
        try {
            if ("Editar".equals(accion)) {
                editar(id);
            } else {
                boolean activar = "Activar".equals(accion);
                if (activar ? UI.confirmar(this, "¿Activar de nuevo el equipo \"" + desc + "\"?")
                        : Dialogo.confirmarPeligro(this, "Desactivar equipo", "\"" + desc + "\" quedará como Inactivo. "
                        + "No se borra: conserva sus tickets.", "Desactivar")) {
                    dao.cambiarEstado(id, activar);
                    cargar();
                }
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void editar(int id) throws Exception {
        Equipo e = dao.buscarPorId(id);
        if (e == null) {
            UI.aviso(this, "El equipo ya no existe.");
            return;
        }
        FormEquipo f = new FormEquipo();
        f.cargar(e);
        if (Dialogo.formulario(this, "Editar equipo", f.panel, f.cambios, () -> {
            Equipo nuevo = f.leer(this);
            if (nuevo == null) {
                return false;
            }
            nuevo.id = e.id;
            nuevo.idCliente = e.idCliente;
            nuevo.activo = e.activo;
            try {
                dao.actualizar(nuevo);
                return true;
            } catch (Exception ex) {
                UI.error(this, ex);
                return false;
            }
        })) {
            UI.info(this, "Equipo actualizado correctamente.");
            cargar();
        }
    }

    // ===================== Nuevo =====================

    private JComponent nuevo() {
        formNuevo = new FormEquipo();
        JPanel cont = new JPanel(new BorderLayout(0, 16));
        cont.setOpaque(false);
        cont.add(formNuevo.panel, BorderLayout.CENTER);
        cont.add(UI.fila(UI.boton("Guardar equipo", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::guardarNuevo),
                UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, () -> {
                    if (!formNuevo.cambios.hayCambios() || UI.confirmar(this, "¿Borrar lo escrito en el formulario?")) {
                        formNuevo.limpiar();
                    }
                })), BorderLayout.SOUTH);
        return UI.seccion("Datos del equipo", cont);
    }

    private void guardarNuevo() {
        Equipo e = formNuevo.leer(this);
        if (e == null) {
            return;
        }
        try {
            dao.insertar(e);
            UI.info(this, "Equipo " + e.marca + " " + e.modelo + " registrado correctamente.");
            formNuevo.limpiar();
            cargar();
            secciones.mostrar(S_LISTA);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    /** Formulario de equipo (registrar y editar). Al editar, el cliente queda fijo. */
    static class FormEquipo {
        final JComboBox<ItemCombo> cliente = UI.combo();
        final JComboBox<ItemCombo> tipo = UI.comboCatalogo(Catalogos.TIPOS_EQUIPO, "Seleccione el tipo...");
        final JTextField marca = Entrada.textoGeneral(UI.campo(), 60);
        final JTextField modeloEq = Entrada.textoGeneral(UI.campo(), 80);
        final JTextField serie = Entrada.codigo(UI.campo(), 40);
        final JPanel panel;
        final Cambios cambios;

        FormEquipo() {
            cargarClientes(null);
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Cliente (dueño del equipo) *", cliente, 2).agregar("Tipo de equipo *", tipo)
                    .agregar("Número de serie * (mayúsculas, números y guiones)", serie)
                    .agregar("Marca *", marca).agregar("Modelo *", modeloEq);
            panel = f;
            cambios = Cambios.vigilar(cliente, tipo, marca, modeloEq, serie);
        }

        /** Clientes activos; si se edita un equipo de un cliente inactivo, se agrega ese cliente. */
        final void cargarClientes(Equipo e) {
            cliente.removeAllItems();
            cliente.addItem(new ItemCombo("", "Seleccione el cliente..."));
            try {
                for (ItemCombo i : new ClienteDAO().listarActivosParaCombo()) {
                    cliente.addItem(i);
                }
            } catch (Exception ex) {
                UI.error(null, ex);
            }
            if (e != null) {
                UI.seleccionar(cliente, String.valueOf(e.idCliente));
                if (UI.valorEntero(cliente) != e.idCliente) {
                    ItemCombo i = new ItemCombo(String.valueOf(e.idCliente), e.clienteNombre);
                    cliente.addItem(i);
                    cliente.setSelectedItem(i);
                }
            }
        }

        void cargar(Equipo e) {
            cargarClientes(e);
            cliente.setEnabled(false);   // al editar no se cambia el dueño
            UI.seleccionar(tipo, e.tipo);
            marca.setText(e.marca);
            modeloEq.setText(e.modelo);
            serie.setText(e.serie == null ? "" : e.serie);
            cambios.marcarGuardado();
        }

        void limpiar() {
            cliente.setSelectedIndex(0);
            tipo.setSelectedIndex(0);
            marca.setText("");
            modeloEq.setText("");
            serie.setText("");
            cambios.marcarGuardado();
        }

        Equipo leer(java.awt.Component origen) {
            Validador v = new Validador()
                    .eleccion(cliente, "Seleccione el cliente dueño del equipo.")
                    .eleccion(tipo, "Seleccione el tipo de equipo.")
                    .texto(marca, "La marca", 2, true)
                    .requerido(modeloEq, "El modelo")
                    .regla(serie.getText().trim().length() >= 3, serie, "El número de serie es obligatorio (al menos 3 caracteres).");
            if (!v.ok(origen)) {
                return null;
            }
            Equipo e = new Equipo();
            e.idCliente = UI.valorEntero(cliente);
            e.tipo = UI.valor(tipo);
            e.marca = marca.getText().trim();
            e.modelo = modeloEq.getText().trim();
            e.serie = serie.getText().trim();
            e.activo = true;
            return e;
        }
    }
}
