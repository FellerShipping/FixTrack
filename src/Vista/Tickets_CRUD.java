package Vista;

import Modelo.BD;
import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.Ticket;
import Modelo.TicketDAO;
import Util.Permisos;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Tickets de soporte: listado con filtros (a pantalla completa) y registro de un ticket nuevo.
 * Cada ticket se abre con un clic en su número; la gestión completa está en TicketDetalle.
 */
public class Tickets_CRUD extends JPanel {

    private static final String S_LISTA = "Listado de tickets", S_NUEVO = "Nuevo ticket";

    private final TicketDAO dao = new TicketDAO();
    private final boolean esTecnico = Sesion.esTecnico();
    private final Secciones secciones = new Secciones();
    private final DefaultTableModel modelo = UI.modelo("Ticket", "Ingreso", "Cliente", "Equipo", "Servicio", "Prioridad", "Estado", "Técnico", "Acciones");
    private final JTable tabla = UI.tabla(modelo);
    private final JLabel lblTotal = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    private JComboBox<ItemCombo> fEstado, fPrioridad, fTecnico;

    // Ticket nuevo
    private JComboBox<ItemCombo> cmbCliente, cmbEquipo, cmbServicio, cmbPrioridad;
    private JTextArea txtFalla, txtObs;
    private Cambios cambiosNuevo;
    private boolean cargando = false;

    public Tickets_CRUD(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        secciones.agregar(S_LISTA, Icono.Tipo.TICKETS, listado());
        if (Permisos.puede("tickets", 'C')) {
            secciones.agregarDesplazable(S_NUEVO, Icono.Tipo.NUEVO, nuevo());
            secciones.agregarADerecha(UI.boton("Nuevo ticket", Icono.Tipo.NUEVO, UI.PRINCIPAL, () -> secciones.mostrar(S_NUEVO)));
            secciones.alCambiar(() -> {
                if (S_NUEVO.equals(secciones.actual()) && !cambiosNuevo.hayCambios()) {
                    cargarCombosNuevo();   // clientes o equipos registrados mientras tanto
                }
            });
        }
        add(UI.pantalla(UI.encabezado(Icono.Tipo.TICKETS, "Tickets de soporte",
                esTecnico ? "Tickets asignados a usted" : "Ingreso de equipos y seguimiento de cada servicio"), secciones),
                BorderLayout.CENTER);
        cargarTabla();
    }

    // ===================== Listado =====================

    private JComponent listado() {
        fEstado = UI.comboCatalogo(Catalogos.ESTADOS, "Todos los estados");
        fPrioridad = UI.comboCatalogo(Catalogos.PRIORIDADES, "Todas las prioridades");
        fTecnico = UI.combo();
        fTecnico.addItem(new ItemCombo("", "Todos los técnicos"));
        fTecnico.addItem(new ItemCombo("0", "Sin asignar"));
        try {
            for (ItemCombo i : dao.tecnicos(false)) {
                fTecnico.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        fEstado.addActionListener(e -> cargarTabla());
        fPrioridad.addActionListener(e -> cargarTabla());
        fTecnico.addActionListener(e -> cargarTabla());

        UI.anchos(tabla, 75, 130, 170, 150, 140, 100, 125, 140);
        JPanel buscador = UI.buscador(tabla);
        Tablas.enlaceTicket(tabla, 0, id -> Shell.abrirTicket(id, null));
        Tablas.acciones(tabla, 8, this::accion);
        Tablas.anchoAcciones(tabla, 8, Permisos.puede("tickets", 'D') ? 170 : 90);

        UI.Formulario filtros = new UI.Formulario(esTecnico ? 3 : 4);
        filtros.agregar("Estado", fEstado).agregar("Prioridad", fPrioridad);
        if (!esTecnico) {
            filtros.agregar("Técnico", fTecnico);
        }
        filtros.agregar("Buscar", buscador);
        JPanel pie = new JPanel(new BorderLayout(14, 0));
        pie.setOpaque(false);
        pie.add(lblTotal, BorderLayout.WEST);
        pie.add(UI.fila(UI.boton("Quitar filtros", Icono.Tipo.ACTIVAR, UI.SECUNDARIO, () -> {
            cargando = true;
            fEstado.setSelectedIndex(0);
            fPrioridad.setSelectedIndex(0);
            fTecnico.setSelectedIndex(0);
            cargando = false;
            cargarTabla();
        })), BorderLayout.EAST);
        return UI.listado(filtros, UI.scrollTabla(tabla, 300), pie);
    }

    private void cargarTabla() {
        if (cargando) {
            return;
        }
        modelo.setRowCount(0);
        boolean elimina = Permisos.puede("tickets", 'D');
        try {
            java.util.List<Fila> lista = dao.listar(UI.valor(fEstado), UI.valor(fPrioridad), UI.valor(fTecnico), esTecnico, Sesion.getId());
            for (Fila q : lista) {
                boolean recibido = "RECIBIDO".equals(q.str("estado"));
                modelo.addRow(new Object[]{"#" + UI.num(q.entero("id_ticket")), UI.fechaHora(q.fecha("fecha_ingreso")),
                    q.str("cliente"), q.str("marca") + " " + q.str("modelo"), q.str("tipo_servicio"),
                    Catalogos.texto(Catalogos.PRIORIDADES, q.str("prioridad")),
                    Catalogos.texto(Catalogos.ESTADOS, q.str("estado")), q.texto("tecnico", "Sin asignar"),
                    Tablas.unir("Abrir", elimina && recibido ? "Eliminar" : null)});
            }
            lblTotal.setText(lista.size() + " ticket(s)  ·  clic en el número para abrirlo");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accion(int fila, String accion) {
        int id = Integer.parseInt(modelo.getValueAt(fila, 0).toString().replaceAll("\\D", ""));
        if ("Abrir".equals(accion)) {
            Shell.abrirTicket(id, null);
            return;
        }
        if (!Dialogo.confirmarPeligro(this, "Eliminar ticket", "Se eliminará el ticket #" + UI.num(id)
                + ". Esta acción no se puede deshacer.", "Eliminar")) {
            return;
        }
        try {
            dao.eliminar(id);
            UI.info(this, "Ticket eliminado.");
            cargarTabla();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    /** Abre la hoja de ingreso (se usa desde el detalle del ticket). */
    static void mostrarHojaIngreso(java.awt.Component origen, int id) {
        try {
            Ticket t = new TicketDAO().paraHojaIngreso(id);
            if (t == null) {
                UI.aviso(origen, "Ticket no encontrado.");
                return;
            }
            new OrdenIngreso(SwingUtilities.getWindowAncestor(origen), t).setVisible(true);
        } catch (Exception ex) {
            UI.error(origen, ex);
        }
    }

    // ===================== Nuevo ticket =====================

    private JComponent nuevo() {
        cmbCliente = UI.combo();
        cmbEquipo = UI.combo();
        cmbServicio = UI.combo();
        cmbPrioridad = UI.comboCatalogo(Catalogos.PRIORIDADES, "Seleccione la prioridad...");
        txtFalla = Entrada.largo(UI.area(), 1000);
        txtObs = Entrada.largo(UI.area(), 1000);
        cmbCliente.addActionListener(e -> {
            if (!cargando) {
                cargarEquipos();
            }
        });
        cargarCombosNuevo();
        cambiosNuevo = Cambios.vigilar(cmbCliente, cmbEquipo, cmbServicio, cmbPrioridad, txtFalla, txtObs);

        UI.Formulario f = new UI.Formulario(2);
        f.agregar("Cliente *", cmbCliente).agregar("Equipo del cliente *", cmbEquipo)
                .agregar("Tipo de servicio *", cmbServicio).agregar("Prioridad *", cmbPrioridad)
                .agregar("Falla reportada por el cliente *", UI.conScroll(txtFalla, 90))
                .agregar("Estado físico y accesorios recibidos (opcional)", UI.conScroll(txtObs, 90));
        JPanel cont = new JPanel(new BorderLayout(0, 14));
        cont.setOpaque(false);
        cont.add(UI.ayuda("Primero elija el cliente; luego elija cuál de sus equipos está recibiendo. "
                + "Si el equipo no está registrado, regístrelo primero en Equipos."), BorderLayout.NORTH);
        cont.add(f, BorderLayout.CENTER);
        cont.add(UI.fila(UI.boton("Crear ticket e imprimir hoja de ingreso", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::crear),
                UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, () -> {
                    if (!cambiosNuevo.hayCambios() || UI.confirmar(this, "¿Borrar lo escrito en el formulario?")) {
                        limpiar();
                    }
                })), BorderLayout.SOUTH);
        return UI.seccion("Registrar el ingreso de un equipo", cont);
    }

    private void cargarCombosNuevo() {
        cargando = true;
        try {
            cmbCliente.removeAllItems();
            cmbCliente.addItem(new ItemCombo("", "Seleccione el cliente..."));
            for (ItemCombo i : dao.clientesConEquipos()) {
                cmbCliente.addItem(i);
            }
            cmbServicio.removeAllItems();
            cmbServicio.addItem(new ItemCombo("", "Seleccione el servicio..."));
            for (ItemCombo i : dao.tiposServicio()) {
                cmbServicio.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        } finally {
            cargando = false;
        }
        cargarEquipos();
        if (cambiosNuevo != null) {
            cambiosNuevo.marcarGuardado();
        }
    }

    /** Los equipos activos del cliente elegido; siempre hay que escoger uno (nunca se elige solo). */
    private void cargarEquipos() {
        cmbEquipo.removeAllItems();
        int idc = UI.valorEntero(cmbCliente);
        if (idc <= 0) {
            cmbEquipo.addItem(new ItemCombo("", "Primero seleccione el cliente"));
            cmbEquipo.setEnabled(false);
            return;
        }
        cmbEquipo.setEnabled(true);
        try {
            java.util.List<ItemCombo> equipos = dao.equiposActivosDeCliente(idc);
            cmbEquipo.addItem(new ItemCombo("", equipos.size() == 1 ? "Seleccione el equipo (1 registrado)..."
                    : "Seleccione el equipo (" + equipos.size() + " registrados)..."));
            for (ItemCombo i : equipos) {
                cmbEquipo.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void crear() {
        if (!new Validador()
                .eleccion(cmbCliente, "Seleccione el cliente.")
                .eleccion(cmbEquipo, "Seleccione cuál equipo del cliente se está recibiendo.")
                .eleccion(cmbServicio, "Seleccione el tipo de servicio.")
                .eleccion(cmbPrioridad, "Seleccione la prioridad.")
                .texto(txtFalla, "La falla reportada", 5, true)
                .ok(this)) {
            return;
        }
        if (!UI.confirmar(this, "¿Registrar el ingreso de " + cmbEquipo.getSelectedItem() + "\nde " + cmbCliente.getSelectedItem() + "?")) {
            return;
        }
        try {
            int id = dao.crear(UI.valorEntero(cmbEquipo), UI.valorEntero(cmbServicio), Sesion.getId(),
                    txtFalla.getText().trim(), BD.nulo(txtObs.getText()), UI.valor(cmbPrioridad));
            UI.info(this, "Ticket #" + UI.num(id) + " creado. Se abrirá la hoja de ingreso para imprimirla.");
            limpiar();
            cargarTabla();
            secciones.mostrar(S_LISTA);
            mostrarHojaIngreso(this, id);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void limpiar() {
        cmbCliente.setSelectedIndex(0);
        cmbServicio.setSelectedIndex(0);
        cmbPrioridad.setSelectedIndex(0);
        txtFalla.setText("");
        txtObs.setText("");
        cambiosNuevo.marcarGuardado();
    }
}
