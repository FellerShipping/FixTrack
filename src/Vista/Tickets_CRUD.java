package Vista;

import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.Ticket;
import Modelo.TicketDAO;
import Util.Permisos;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/**
 * Tickets de soporte: listado con filtros y registro de un ticket nuevo.
 * La gestión completa de cada ticket se hace en TicketDetalle.
 */
public class Tickets_CRUD extends JPanel {

    private final TicketDAO dao = new TicketDAO();
    private final boolean esTecnico = Sesion.esTecnico();

    private UI.Pestanas pestanas;
    private DefaultTableModel modelo;
    private JTable tabla;
    private JLabel lblTotal;
    private JComboBox<ItemCombo> fEstado, fPrioridad, fTecnico;

    // Formulario de ticket nuevo
    private JComboBox<ItemCombo> cmbCliente, cmbEquipo, cmbServicio, cmbPrioridad;
    private JTextArea txtFalla, txtObs;
    private boolean cargando = false;

    public Tickets_CRUD(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.TICKETS, "Tickets de soporte",
                esTecnico ? "Tickets asignados a usted" : "Ingreso de equipos y seguimiento de cada servicio"), 22);

        pestanas = new UI.Pestanas();
        pestanas.agregar("Listado de tickets", Icono.Tipo.TICKETS, construirListado());
        if (Permisos.puede("tickets", 'C')) {
            pestanas.agregar("Nuevo ticket", Icono.Tipo.NUEVO, construirNuevo());
        }
        UI.apilar(pagina, pestanas, 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);
        cargarTabla();
    }

    // ===================== Listado =====================

    private JPanel construirListado() {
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

        UI.Formulario filtros = new UI.Formulario(esTecnico ? 2 : 3);
        filtros.agregar("Estado", fEstado).agregar("Prioridad", fPrioridad);
        if (!esTecnico) {
            filtros.agregar("Técnico", fTecnico);
        }

        modelo = UI.modelo("Ticket", "Ingreso", "Cliente", "Equipo", "Servicio", "Prioridad", "Estado", "Técnico");
        tabla = UI.tabla(modelo);
        UI.anchos(tabla, 70, 130, 180, 150, 160, 80, 120, 150);
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    abrirSeleccionado();
                }
            }
        });
        lblTotal = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);

        boolean gestiona = Permisos.puede("tickets", 'E') || Permisos.puede("tickets", 'G')
                || Permisos.puede("tickets", 'P') || Permisos.puede("tickets", 'X');
        JPanel botones = UI.fila(
                UI.boton(gestiona ? "Gestionar ticket" : "Ver detalle", Icono.Tipo.EDITAR, UI.PRINCIPAL, this::abrirSeleccionado),
                UI.boton("Hoja de ingreso", Icono.Tipo.IMPRIMIR, UI.SECUNDARIO, this::hojaSeleccionado),
                Permisos.puede("tickets", 'D') ? UI.boton("Eliminar", Icono.Tipo.ELIMINAR, UI.PELIGRO, this::eliminarSeleccionado) : null,
                UI.boton("Quitar filtros", Icono.Tipo.ACTIVAR, UI.SECUNDARIO, () -> {
                    fEstado.setSelectedIndex(0);
                    fPrioridad.setSelectedIndex(0);
                    fTecnico.setSelectedIndex(0);
                }));

        JPanel cont = new JPanel(new BorderLayout(0, 12));
        cont.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.cabecera("Tickets", UI.buscador(tabla)), BorderLayout.CENTER);
        cont.add(arriba, BorderLayout.NORTH);
        cont.add(UI.scrollTabla(tabla, 420), BorderLayout.CENTER);
        JPanel abajo = new JPanel(new BorderLayout(0, 8));
        abajo.setOpaque(false);
        abajo.add(lblTotal, BorderLayout.NORTH);
        abajo.add(botones, BorderLayout.CENTER);
        cont.add(abajo, BorderLayout.SOUTH);
        return UI.seccion(null, cont);
    }

    private void cargarTabla() {
        modelo.setRowCount(0);
        try {
            java.util.List<Fila> lista = dao.listar(UI.valor(fEstado), UI.valor(fPrioridad), UI.valor(fTecnico),
                    esTecnico, Sesion.getId());
            for (Fila q : lista) {
                modelo.addRow(new Object[]{"#" + UI.num(q.entero("id_ticket")), UI.fechaHora(q.fecha("fecha_ingreso")),
                    q.str("cliente"), q.str("marca") + " " + q.str("modelo"), q.str("tipo_servicio"),
                    Catalogos.texto(Catalogos.PRIORIDADES, q.str("prioridad")),
                    Catalogos.texto(Catalogos.ESTADOS, q.str("estado")), q.texto("tecnico", "Sin asignar")});
            }
            lblTotal.setText(lista.size() + " ticket(s)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private int idSeleccionado() {
        Object v = UI.seleccionado(tabla, 0);
        if (v == null) {
            UI.aviso(this, "Seleccione un ticket de la tabla primero.");
            return -1;
        }
        return Integer.parseInt(v.toString().replace("#", ""));
    }

    private void abrirSeleccionado() {
        int id = idSeleccionado();
        if (id > 0) {
            Shell.abrirTicket(id, null);
        }
    }

    private void hojaSeleccionado() {
        int id = idSeleccionado();
        if (id > 0) {
            mostrarHojaIngreso(this, id);
        }
    }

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

    private void eliminarSeleccionado() {
        int id = idSeleccionado();
        if (id < 0 || !UI.confirmar(this, "¿Eliminar el ticket #" + UI.num(id) + "? Esta acción no se puede deshacer.")) {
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

    // ===================== Nuevo ticket =====================

    private JPanel construirNuevo() {
        cmbCliente = UI.combo();
        cmbEquipo = UI.combo();
        cmbServicio = UI.combo();
        cmbPrioridad = UI.comboCatalogo(Catalogos.PRIORIDADES, null);
        UI.seleccionar(cmbPrioridad, "MEDIA");
        txtFalla = UI.area();
        txtObs = UI.area();
        cmbCliente.addActionListener(e -> {
            if (!cargando) {
                cargarEquipos();
            }
        });

        UI.Formulario f = new UI.Formulario(2);
        f.agregar("Cliente *", cmbCliente).agregar("Equipo recibido *", cmbEquipo)
                .agregar("Tipo de servicio *", cmbServicio).agregar("Prioridad *", cmbPrioridad)
                .agregar("Falla reportada por el cliente *", UI.conScroll(txtFalla, 90))
                .agregar("Estado físico y accesorios recibidos (opcional)", UI.conScroll(txtObs, 90));

        JPanel cont = new JPanel(new BorderLayout(0, 14));
        cont.setOpaque(false);
        cont.add(UI.ayuda("Solo aparecen los clientes activos que tienen al menos un equipo activo. "
                + "Si el equipo no está registrado, regístrelo primero en Equipos."), BorderLayout.NORTH);
        cont.add(f, BorderLayout.CENTER);
        cont.add(UI.fila(UI.boton("Crear ticket e imprimir hoja de ingreso", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::crear),
                UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, this::limpiar)), BorderLayout.SOUTH);
        cargarCombosNuevo();
        return UI.seccion("Registrar ingreso de un equipo", cont);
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
    }

    private void cargarEquipos() {
        cmbEquipo.removeAllItems();
        int idc = UI.valorEntero(cmbCliente);
        if (idc <= 0) {
            cmbEquipo.addItem(new ItemCombo("", "Primero seleccione el cliente"));
            return;
        }
        try {
            for (ItemCombo i : dao.equiposActivosDeCliente(idc)) {
                cmbEquipo.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void crear() {
        if (!UI.confirmar(this, "¿Desea registrar el ingreso del equipo?")) {
            return;
        }
        try {
            int id = dao.crear(UI.valorEntero(cmbEquipo), UI.valorEntero(cmbServicio), Sesion.getId(),
                    txtFalla.getText().trim(), Modelo.BD.nulo(txtObs.getText()), UI.valor(cmbPrioridad));
            UI.info(this, "Ticket #" + UI.num(id) + " creado. Se abrirá la hoja de ingreso para imprimirla.");
            limpiar();
            cargarTabla();
            pestanas.mostrar("Listado de tickets");
            mostrarHojaIngreso(this, id);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void limpiar() {
        cmbCliente.setSelectedIndex(0);
        cmbServicio.setSelectedIndex(0);
        UI.seleccionar(cmbPrioridad, "MEDIA");
        txtFalla.setText("");
        txtObs.setText("");
    }
}
