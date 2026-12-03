package Vista;

import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.InventarioDAO;
import Modelo.ItemCombo;
import Util.Permisos;
import java.awt.BorderLayout;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Inventario de repuestos: existencias, solicitudes de los técnicos (el administrador las autoriza),
 * registro de repuestos, movimientos y su historial.
 */
public class Inventario extends JPanel {

    private static final String P_EXIST = "Existencias", P_SOL = "Solicitudes de repuestos",
            P_REP = "Registrar repuesto", P_MOV = "Registrar movimiento", P_HIST = "Historial de movimientos";

    private final InventarioDAO dao = new InventarioDAO();
    private final boolean esAdmin = Sesion.esAdministrador();
    private final boolean esTecnico = Sesion.esTecnico();
    private final boolean verCostos = !esTecnico;   // el técnico consulta existencias, no costos
    private final boolean verMovs = esAdmin || Sesion.esGerente();
    private final UI.Pestanas pestanas = new UI.Pestanas();

    // Existencias
    private DefaultTableModel mRep;
    private JTable tRep;
    private JComboBox<ItemCombo> fSituacion, fEstado;
    private JLabel lblRep;
    // Solicitudes
    private DefaultTableModel mSol;
    private JTable tSol;
    private JComboBox<ItemCombo> fEstadoSol;
    // Registrar / editar repuesto
    private int editando = 0;
    private JLabel lblTituloRep, lblCodigo;
    private JTextField txtNombre, txtCosto, txtMinimo, txtInicial;
    private JPanel celdaInicial;
    // Movimientos
    private JComboBox<ItemCombo> cmbRepMov, cmbTipoMov;
    private JTextField txtCantMov, txtObsMov;
    private DefaultTableModel mMov;
    private JComboBox<ItemCombo> fTipoMov, fUsuarioMov;
    private JTextField fDesde, fHasta;
    private JLabel lblMov;

    public Inventario() {
        this(null);
    }

    public Inventario(String pestana) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.INVENTARIO, "Inventario",
                esTecnico ? "Consulte existencias y solicite los repuestos que necesita"
                        : "Existencias, movimientos y solicitudes de repuestos"), 22);

        pestanas.agregar(P_EXIST, Icono.Tipo.INVENTARIO, tabExistencias());
        pestanas.agregar(P_SOL, Icono.Tipo.TICKETS, tabSolicitudes());
        if (Permisos.puede("inventario", 'C')) {
            pestanas.agregar(P_REP, Icono.Tipo.NUEVO, tabRepuesto());
        }
        if (Permisos.puede("inventario", 'E')) {
            pestanas.agregar(P_MOV, Icono.Tipo.ACTIVAR, tabMovimiento());
        }
        if (verMovs) {
            pestanas.agregar(P_HIST, Icono.Tipo.BUSCAR, tabHistorial());
        }
        UI.apilar(pagina, pestanas, 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);

        cargarRepuestos();
        cargarSolicitudes();
        if (verMovs) {
            cargarMovimientos();
        }
        if (pestana != null) {
            pestanas.mostrar(pestana);
        }
    }

    // ===================== Existencias =====================

    private JComponent tabExistencias() {
        fSituacion = UI.combo();
        fSituacion.addItem(new ItemCombo("", "Todas las situaciones"));
        fSituacion.addItem(new ItemCombo("ok", "Disponible"));
        fSituacion.addItem(new ItemCombo("bajo", "Stock bajo"));
        fSituacion.addItem(new ItemCombo("agotado", "Agotado"));
        fEstado = UI.combo();
        fEstado.addItem(new ItemCombo("", "Activos e inactivos"));
        fEstado.addItem(new ItemCombo("ACTIVO", "Solo activos"));
        fEstado.addItem(new ItemCombo("INACTIVO", "Solo inactivos"));
        fSituacion.addActionListener(e -> cargarRepuestos());
        fEstado.addActionListener(e -> cargarRepuestos());

        mRep = verCostos ? UI.modelo("ID", "Código", "Nombre", "Costo ref.", "Existencia", "Mínimo", "Situación", "Estado")
                : UI.modelo("ID", "Código", "Nombre", "Existencia", "Mínimo", "Situación", "Estado");
        tRep = UI.tabla(mRep);
        tRep.removeColumn(tRep.getColumnModel().getColumn(0));   // el ID queda oculto
        lblRep = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);

        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Situación", fSituacion).agregar("Estado", fEstado);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.cabecera("Repuestos", UI.buscador(tRep)), BorderLayout.CENTER);
        c.add(arriba, BorderLayout.NORTH);
        c.add(UI.scrollTabla(tRep, 400), BorderLayout.CENTER);
        JPanel abajo = new JPanel(new BorderLayout(0, 8));
        abajo.setOpaque(false);
        abajo.add(lblRep, BorderLayout.NORTH);
        abajo.add(UI.fila(
                Permisos.puede("inventario", 'E') ? UI.boton("Editar seleccionado", Icono.Tipo.EDITAR, UI.PRINCIPAL, this::editarSeleccionado) : null,
                Permisos.puede("inventario", 'D') ? UI.boton("Activar / desactivar", Icono.Tipo.ACTIVAR, UI.PELIGRO, this::cambiarEstado) : null),
                BorderLayout.CENTER);
        c.add(abajo, BorderLayout.SOUTH);
        return UI.seccion(null, c);
    }

    private void cargarRepuestos() {
        mRep.setRowCount(0);
        int alerta = 0;
        try {
            List<Fila> lista = dao.repuestos(UI.valor(fSituacion), UI.valor(fEstado));
            for (Fila q : lista) {
                int ex = q.entero("existencia"), min = q.entero("stock_minimo");
                boolean activo = "ACTIVO".equals(q.str("estado"));
                if (activo && ex <= min) {
                    alerta++;
                }
                String sit = InventarioDAO.situacion(ex, min);
                if (verCostos) {
                    mRep.addRow(new Object[]{q.entero("id_repuesto"), q.str("codigo"), q.str("nombre"),
                        UI.dinero(q.decimal("costo_referencia")), ex, min, sit, activo ? "Activo" : "Inactivo"});
                } else {
                    mRep.addRow(new Object[]{q.entero("id_repuesto"), q.str("codigo"), q.str("nombre"), ex, min, sit,
                        activo ? "Activo" : "Inactivo"});
                }
            }
            lblRep.setText(lista.size() + " repuesto(s)" + (alerta > 0 ? "  ·  " + alerta + " en o bajo el mínimo" : ""));
            if (UI.valor(fSituacion).isEmpty() && UI.valor(fEstado).isEmpty()) {
                pestanas.rotular(P_EXIST, alerta > 0 ? P_EXIST + " (" + alerta + " bajo mínimo)" : P_EXIST);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private int repuestoSeleccionado() {
        int f = tRep.getSelectedRow();
        if (f < 0) {
            UI.aviso(this, "Seleccione un repuesto de la tabla primero.");
            return -1;
        }
        return (Integer) mRep.getValueAt(tRep.convertRowIndexToModel(f), 0);
    }

    private void cambiarEstado() {
        int id = repuestoSeleccionado();
        if (id < 0) {
            return;
        }
        int fila = tRep.convertRowIndexToModel(tRep.getSelectedRow());
        boolean activo = "Activo".equals(mRep.getValueAt(fila, mRep.getColumnCount() - 1));
        String nombre = String.valueOf(mRep.getValueAt(fila, 2));
        if (!UI.confirmar(this, (activo ? "¿Desactivar" : "¿Activar") + " el repuesto \"" + nombre + "\"?")) {
            return;
        }
        try {
            dao.cambiarEstadoRepuesto(id, !activo);
            cargarRepuestos();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Registrar / editar repuesto =====================

    private JComponent tabRepuesto() {
        lblTituloRep = UI.tituloSeccion("Nuevo repuesto");
        lblCodigo = UI.etiqueta("El código se asigna solo (REP-001, REP-002...).", 14, false, UI.GRIS_MEDIO);
        txtNombre = UI.campo();
        txtCosto = UI.campo();
        txtMinimo = UI.campo();
        txtInicial = UI.campo();
        celdaInicial = UI.celda("Existencia inicial (opcional)", txtInicial);
        UI.Formulario f = new UI.Formulario(2);
        f.agregar("Nombre *", txtNombre, 2).agregar("Costo de referencia (L.) *", txtCosto).agregar("Stock mínimo *", txtMinimo)
                .agregar(null, celdaInicial);
        UI.Tarjeta t = new UI.Tarjeta();
        t.setLayout(new BorderLayout(0, 12));
        JPanel arriba = new JPanel(new BorderLayout(0, 4));
        arriba.setOpaque(false);
        arriba.add(lblTituloRep, BorderLayout.NORTH);
        arriba.add(lblCodigo, BorderLayout.CENTER);
        t.add(arriba, BorderLayout.NORTH);
        t.add(f, BorderLayout.CENTER);
        t.add(UI.fila(UI.boton("Guardar repuesto", Icono.Tipo.GUARDAR, UI.PRINCIPAL, this::guardarRepuesto),
                UI.boton("Limpiar / nuevo", Icono.Tipo.NUEVO, UI.SECUNDARIO, this::limpiarRepuesto)), BorderLayout.SOUTH);
        return t;
    }

    private void editarSeleccionado() {
        int id = repuestoSeleccionado();
        if (id < 0 || txtNombre == null) {
            return;
        }
        try {
            Fila r = dao.repuesto(id);
            editando = id;
            lblTituloRep.setText("Editar repuesto");
            lblCodigo.setText("Código: " + r.str("codigo") + "  (no se puede cambiar)  ·  existencia actual: " + r.entero("existencia"));
            txtNombre.setText(r.str("nombre"));
            txtCosto.setText(UI.monto(r.decimal("costo_referencia")));
            txtMinimo.setText(String.valueOf(r.entero("stock_minimo")));
            celdaInicial.setVisible(false);
            pestanas.mostrar(P_REP);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void limpiarRepuesto() {
        editando = 0;
        lblTituloRep.setText("Nuevo repuesto");
        lblCodigo.setText("El código se asigna solo (REP-001, REP-002...).");
        txtNombre.setText("");
        txtCosto.setText("");
        txtMinimo.setText("");
        txtInicial.setText("");
        celdaInicial.setVisible(true);
    }

    private void guardarRepuesto() {
        try {
            if (editando == 0) {
                String codigo = dao.crearRepuesto(txtNombre.getText(), txtCosto.getText(), txtMinimo.getText(),
                        txtInicial.getText(), Sesion.getId());
                UI.info(this, "Repuesto registrado con el código " + codigo + ".");
            } else {
                dao.editarRepuesto(editando, txtNombre.getText(), txtCosto.getText(), txtMinimo.getText());
                UI.info(this, "Repuesto actualizado correctamente.");
            }
            limpiarRepuesto();
            recargarCombos();
            cargarRepuestos();
            pestanas.mostrar(P_EXIST);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Movimientos =====================

    private JComponent tabMovimiento() {
        cmbRepMov = UI.combo();
        cmbTipoMov = UI.combo();
        cmbTipoMov.addItem(new ItemCombo("ENTRADA", "Entrada — llegó mercadería"));
        cmbTipoMov.addItem(new ItemCombo("SALIDA", "Salida — sale una pieza del almacén"));
        cmbTipoMov.addItem(new ItemCombo("AJUSTE_POSITIVO", "Ajuste (+) — hay más de lo registrado"));
        cmbTipoMov.addItem(new ItemCombo("AJUSTE_NEGATIVO", "Ajuste (−) — faltan o se dañaron"));
        txtCantMov = UI.campo();
        txtObsMov = UI.campo();
        recargarCombos();
        UI.Formulario f = new UI.Formulario(2);
        f.agregar("Repuesto *", cmbRepMov, 2).agregar("Tipo de movimiento *", cmbTipoMov).agregar("Cantidad *", txtCantMov)
                .agregar("Observación (obligatoria para salidas y ajustes)", txtObsMov, 2);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(UI.ayuda("La existencia se calcula con todos los movimientos. No se permite dejar existencias negativas."), BorderLayout.NORTH);
        c.add(f, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Registrar movimiento", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            try {
                dao.registrarMovimiento(UI.valorEntero(cmbRepMov), UI.valor(cmbTipoMov), txtCantMov.getText(),
                        txtObsMov.getText(), Sesion.getId());
                UI.info(this, "Movimiento registrado correctamente.");
                txtCantMov.setText("");
                txtObsMov.setText("");
                recargarCombos();
                cargarRepuestos();
                if (verMovs) {
                    cargarMovimientos();
                }
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        })), BorderLayout.SOUTH);
        return UI.seccion("Entrada, salida o ajuste de existencias", c);
    }

    private void recargarCombos() {
        if (cmbRepMov == null) {
            return;
        }
        cmbRepMov.removeAllItems();
        cmbRepMov.addItem(new ItemCombo("", "Seleccione el repuesto..."));
        try {
            for (ItemCombo i : dao.repuestosActivos()) {
                cmbRepMov.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private JComponent tabHistorial() {
        fTipoMov = UI.comboCatalogo(Catalogos.TIPOS_MOVIMIENTO, "Todos los tipos");
        fUsuarioMov = UI.combo();
        fUsuarioMov.addItem(new ItemCombo("", "Todos los usuarios"));
        try {
            for (ItemCombo i : dao.usuariosConMovimientos()) {
                fUsuarioMov.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        fDesde = UI.campo();
        fDesde.setToolTipText("AAAA-MM-DD");
        fHasta = UI.campo();
        fHasta.setToolTipText("AAAA-MM-DD");
        fTipoMov.addActionListener(e -> cargarMovimientos());
        fUsuarioMov.addActionListener(e -> cargarMovimientos());

        UI.Formulario filtros = new UI.Formulario(4);
        filtros.agregar("Tipo", fTipoMov).agregar("Registró", fUsuarioMov)
                .agregar("Desde (AAAA-MM-DD)", fDesde).agregar("Hasta (AAAA-MM-DD)", fHasta);
        mMov = UI.modelo("Fecha", "Repuesto", "Tipo", "Cantidad", "Registró", "Observación");
        JTable t = UI.tabla(mMov);
        UI.anchos(t, 130, 230, 100, 70, 150, 300);
        lblMov = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.fila(UI.boton("Aplicar fechas", Icono.Tipo.BUSCAR, UI.PRINCIPAL, this::cargarMovimientos),
                UI.boton("Quitar filtros", Icono.Tipo.ACTIVAR, UI.SECUNDARIO, () -> {
                    fDesde.setText("");
                    fHasta.setText("");
                    fUsuarioMov.setSelectedIndex(0);
                    fTipoMov.setSelectedIndex(0);
                })), BorderLayout.CENTER);
        c.add(arriba, BorderLayout.NORTH);
        c.add(UI.scrollTabla(t, 400), BorderLayout.CENTER);
        c.add(lblMov, BorderLayout.SOUTH);
        return UI.seccion("Últimos 500 movimientos", c);
    }

    private void cargarMovimientos() {
        if (mMov == null) {
            return;
        }
        String desde = fDesde.getText().trim(), hasta = fHasta.getText().trim();
        if (!UI.fechaValida(desde) || !UI.fechaValida(hasta)) {
            UI.aviso(this, "Escriba las fechas con el formato AAAA-MM-DD (por ejemplo 2026-11-30).");
            return;
        }
        if (!desde.isEmpty() && !hasta.isEmpty() && desde.compareTo(hasta) > 0) {
            UI.aviso(this, "La fecha inicial no puede ser posterior a la final.");
            return;
        }
        mMov.setRowCount(0);
        try {
            List<Fila> lista = dao.movimientos(UI.valor(fTipoMov), UI.valor(fUsuarioMov), desde, hasta);
            for (Fila m : lista) {
                mMov.addRow(new Object[]{UI.fechaHora(m.fecha("fecha")), m.str("codigo") + " — " + m.str("repuesto"),
                    Catalogos.texto(Catalogos.TIPOS_MOVIMIENTO, m.str("tipo")), m.entero("cantidad"), m.str("usuario"),
                    m.texto("observacion", "—")});
            }
            lblMov.setText(lista.size() + " movimiento(s)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Solicitudes =====================

    private JComponent tabSolicitudes() {
        JPanel col = UI.columna();
        if (esTecnico && Permisos.puede("inventario", 'S')) {
            col.add(formSolicitud());
            col.add(javax.swing.Box.createVerticalStrut(16));
        }
        fEstadoSol = UI.comboCatalogo(Catalogos.ESTADOS_SOLICITUD, "Todas");
        fEstadoSol.addActionListener(e -> cargarSolicitudes());
        mSol = esTecnico
                ? UI.modelo("N.º", "Fecha", "Ticket", "Equipo", "Repuesto", "Cant.", "Existencia", "Estado", "Resolvió", "Observación")
                : UI.modelo("N.º", "Fecha", "Ticket", "Equipo", "Repuesto", "Cant.", "Solicitó", "Existencia", "Estado", "Resolvió", "Observación");
        tSol = UI.tabla(mSol);
        UI.anchos(tSol, esTecnico ? new int[]{45, 125, 70, 160, 200, 45, 70, 100, 130, 180}
                : new int[]{45, 125, 70, 160, 200, 45, 130, 70, 100, 130, 180});
        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Estado", fEstadoSol);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.cabecera(esTecnico ? "Mis solicitudes" : "Solicitudes", UI.buscador(tSol)), BorderLayout.CENTER);
        c.add(arriba, BorderLayout.NORTH);
        c.add(UI.scrollTabla(tSol, 360), BorderLayout.CENTER);
        c.add(UI.fila(
                esAdmin && Permisos.puede("inventario", 'E') ? UI.boton("Autorizar", Icono.Tipo.GUARDAR, UI.EXITO, () -> resolver(true)) : null,
                esAdmin && Permisos.puede("inventario", 'E') ? UI.boton("Rechazar", Icono.Tipo.ELIMINAR, UI.PELIGRO, () -> resolver(false)) : null,
                Permisos.puede("tickets") ? UI.boton("Abrir ticket", Icono.Tipo.TICKETS, UI.SECUNDARIO, this::abrirTicket) : null),
                BorderLayout.SOUTH);
        col.add(UI.seccion(null, c));
        return col;
    }

    private JComponent formSolicitud() {
        JComboBox<ItemCombo> ticket = UI.combo();
        JComboBox<ItemCombo> rep = UI.combo();
        ticket.addItem(new ItemCombo("", "Seleccione el ticket..."));
        rep.addItem(new ItemCombo("", "Seleccione el repuesto..."));
        try {
            for (ItemCombo i : dao.ticketsParaSolicitar(Sesion.getId())) {
                ticket.addItem(i);
            }
            for (ItemCombo i : dao.repuestosActivos()) {
                rep.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        JTextField cant = UI.campo();
        cant.setText("1");
        JTextField motivo = UI.campo();
        UI.Formulario f = new UI.Formulario(3);
        f.agregar("Ticket (en diagnóstico o reparación) *", ticket, 3).agregar("Repuesto *", rep, 2).agregar("Cantidad *", cant)
                .agregar("Motivo (opcional)", motivo, 3);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(f, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Enviar solicitud", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            try {
                UI.info(this, dao.solicitar(Sesion.getId(), UI.valorEntero(ticket), UI.valorEntero(rep), cant.getText(), motivo.getText()));
                cant.setText("1");
                motivo.setText("");
                cargarSolicitudes();
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        })), BorderLayout.SOUTH);
        return UI.seccion("Nueva solicitud de repuesto", c);
    }

    private void cargarSolicitudes() {
        mSol.setRowCount(0);
        int pend = 0;
        try {
            for (Fila s : dao.solicitudes(esTecnico ? Sesion.getId() : 0, UI.valor(fEstadoSol))) {
                if ("PENDIENTE".equals(s.str("estado"))) {
                    pend++;
                }
                String obs = s.texto("observacion_resolucion", s.texto("motivo", "—"));
                String estado = Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado"));
                if (esTecnico) {
                    mSol.addRow(new Object[]{s.entero("id_solicitud"), UI.fechaHora(s.fecha("fecha_solicitud")),
                        "#" + UI.num(s.entero("id_ticket")), s.str("marca") + " " + s.str("modelo"),
                        s.str("codigo") + " — " + s.str("repuesto"), s.entero("cantidad"), s.entero("existencia"),
                        estado, s.texto("autorizador", "—"), obs});
                } else {
                    mSol.addRow(new Object[]{s.entero("id_solicitud"), UI.fechaHora(s.fecha("fecha_solicitud")),
                        "#" + UI.num(s.entero("id_ticket")), s.str("marca") + " " + s.str("modelo"),
                        s.str("codigo") + " — " + s.str("repuesto"), s.entero("cantidad"), s.str("solicitante"),
                        s.entero("existencia"), estado, s.texto("autorizador", "—"), obs});
                }
            }
            if (UI.valor(fEstadoSol).isEmpty()) {
                pestanas.rotular(P_SOL, pend > 0 && !esTecnico ? P_SOL + " (" + pend + " pendientes)" : P_SOL);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void resolver(boolean autorizar) {
        Object v = UI.seleccionado(tSol, 0);
        if (v == null) {
            UI.aviso(this, "Seleccione una solicitud de la tabla.");
            return;
        }
        String obs = JOptionPane.showInputDialog(this, autorizar ? "Observación (opcional):" : "Motivo del rechazo (obligatorio):",
                autorizar ? "Autorizar solicitud #" + v : "Rechazar solicitud #" + v, JOptionPane.QUESTION_MESSAGE);
        if (obs == null) {
            return;
        }
        try {
            UI.info(this, dao.resolver(Sesion.getId(), (Integer) v, autorizar, obs, null));
            cargarSolicitudes();
            cargarRepuestos();
            recargarCombos();
            if (verMovs) {
                cargarMovimientos();
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void abrirTicket() {
        Object v = UI.seleccionado(tSol, 2);
        if (v == null) {
            UI.aviso(this, "Seleccione una solicitud de la tabla.");
            return;
        }
        Shell.abrirTicket(Integer.parseInt(v.toString().replace("#", "")), "Solicitudes");
    }
}
