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
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

/**
 * Inventario de repuestos: existencias, solicitudes de los técnicos (el administrador las autoriza o rechaza
 * fila por fila), registro de repuestos, movimientos e historial. Se cambia de sección con el menú ☰.
 */
public class Inventario extends JPanel {

    private static final String S_EXIST = "Existencias", S_SOL = "Solicitudes de repuestos", S_NUEVA_SOL = "Nueva solicitud",
            S_REP = "Registrar repuesto", S_MOV = "Registrar movimiento", S_HIST = "Historial de movimientos";

    private final InventarioDAO dao = new InventarioDAO();
    private final boolean esAdmin = Sesion.esAdministrador();
    private final boolean esTecnico = Sesion.esTecnico();
    private final boolean verCostos = !esTecnico;   // el técnico consulta existencias, no costos
    private final boolean verMovs = esAdmin || Sesion.esGerente();
    private final Secciones secciones = new Secciones();

    // Existencias
    private DefaultTableModel mRep;
    private JTable tRep;
    private JComboBox<ItemCombo> fSituacion, fEstado;
    private final JLabel lblRep = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    // Solicitudes
    private DefaultTableModel mSol;
    private JTable tSol;
    private JComboBox<ItemCombo> fEstadoSol;
    private final JLabel lblSol = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);
    private List<Fila> solicitudes = new java.util.ArrayList<>();
    // Nueva solicitud (técnico)
    private JComboBox<ItemCombo> cmbTicketSol, cmbRepSol;
    // Movimientos
    private JComboBox<ItemCombo> cmbRepMov;
    private DefaultTableModel mMov;
    private JComboBox<ItemCombo> fTipoMov, fUsuarioMov;
    private JTextField fDesde, fHasta;
    private final JLabel lblMov = UI.etiqueta(" ", 14, false, UI.GRIS_MEDIO);

    public Inventario() {
        this(null);
    }

    public Inventario(String seccion) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        secciones.agregar(S_EXIST, Icono.Tipo.INVENTARIO, tabExistencias());
        secciones.agregar(S_SOL, Icono.Tipo.TICKETS, tabSolicitudes());
        if (esTecnico && Permisos.puede("inventario", 'S')) {
            secciones.agregarDesplazable(S_NUEVA_SOL, Icono.Tipo.NUEVO, formSolicitud());
        }
        if (Permisos.puede("inventario", 'C')) {
            secciones.agregarDesplazable(S_REP, Icono.Tipo.NUEVO, tabRepuesto());
        }
        if (Permisos.puede("inventario", 'E')) {
            secciones.agregarDesplazable(S_MOV, Icono.Tipo.ACTIVAR, tabMovimiento());
        }
        if (verMovs) {
            secciones.agregar(S_HIST, Icono.Tipo.BUSCAR, tabHistorial());
        }
        add(UI.pantalla(UI.encabezado(Icono.Tipo.INVENTARIO, "Inventario",
                esTecnico ? "Consulte existencias y solicite los repuestos que necesita"
                        : "Existencias, movimientos y solicitudes de repuestos"), secciones), BorderLayout.CENTER);
        cargarRepuestos();
        cargarSolicitudes();
        if (verMovs) {
            cargarMovimientos();
        }
        if (seccion != null) {
            secciones.mostrarSinPreguntar(seccion);
        }
    }

    private static Runnable filtroCombinado(JTable t, JPanel buscador, Runnable extra) {
        JTextField txt = (JTextField) buscador.getComponent(1);
        txt.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { extra.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { extra.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { }
        });
        return extra;
    }

    @SuppressWarnings("unchecked")
    private static TableRowSorter<javax.swing.table.TableModel> sorter(JTable t) {
        return (TableRowSorter<javax.swing.table.TableModel>) t.getRowSorter();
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

        mRep = verCostos ? UI.modelo("ID", "Código", "Nombre", "Costo ref.", "Existencia", "Mínimo", "Situación", "Estado", "Acciones")
                : UI.modelo("ID", "Código", "Nombre", "Existencia", "Mínimo", "Situación", "Estado", "Acciones");
        tRep = UI.tabla(mRep);
        tRep.removeColumn(tRep.getColumnModel().getColumn(0));
        JPanel buscador = UI.buscador(tRep);
        int colAcc = mRep.getColumnCount() - 1;
        Tablas.acciones(tRep, colAcc, this::accionRepuesto);
        Tablas.anchoAcciones(tRep, colAcc, esAdmin ? 190 : 10);
        if (!esAdmin) {
            tRep.removeColumn(tRep.getColumnModel().getColumn(tRep.convertColumnIndexToView(colAcc)));
        }
        filtroCombinado(tRep, buscador, () -> lblRep.setText(tRep.getRowCount() + " repuesto(s)"));
        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Situación", fSituacion).agregar("Estado", fEstado).agregar("Buscar", buscador);
        return UI.listado(filtros, UI.scrollTabla(tRep, 300), lblRep);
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
                String acciones = Tablas.unir(Permisos.puede("inventario", 'E') ? "Editar" : null,
                        Permisos.puede("inventario", 'D') ? (activo ? "Desactivar" : "Activar") : null);
                String sit = InventarioDAO.situacion(ex, min);
                if (verCostos) {
                    mRep.addRow(new Object[]{q.entero("id_repuesto"), q.str("codigo"), q.str("nombre"),
                        UI.dinero(q.decimal("costo_referencia")), ex, min, sit, activo ? "Activo" : "Inactivo", acciones});
                } else {
                    mRep.addRow(new Object[]{q.entero("id_repuesto"), q.str("codigo"), q.str("nombre"), ex, min, sit,
                        activo ? "Activo" : "Inactivo", acciones});
                }
            }
            lblRep.setText(tRep.getRowCount() + " repuesto(s)" + (alerta > 0 ? "  ·  " + alerta + " en o bajo el mínimo" : ""));
            if (UI.valor(fSituacion).isEmpty() && UI.valor(fEstado).isEmpty()) {
                secciones.rotular(S_EXIST, alerta > 0 ? S_EXIST + " (" + alerta + " bajo mínimo)" : S_EXIST);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accionRepuesto(int fila, String accion) {
        int id = (Integer) mRep.getValueAt(fila, 0);
        String nombre = String.valueOf(mRep.getValueAt(fila, 2));
        try {
            if ("Editar".equals(accion)) {
                editarRepuesto(id);
            } else {
                boolean activar = "Activar".equals(accion);
                if (activar ? UI.confirmar(this, "¿Activar el repuesto \"" + nombre + "\"?")
                        : Dialogo.confirmarPeligro(this, "Desactivar repuesto", "\"" + nombre
                        + "\" dejará de aparecer para solicitudes y movimientos.", "Desactivar")) {
                    dao.cambiarEstadoRepuesto(id, activar);
                    cargarRepuestos();
                    recargarCombos();
                }
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Repuesto: registrar y editar =====================

    /** Formulario de repuesto. La existencia inicial solo se pide al registrar. */
    private static class FormRepuesto {
        final JTextField nombre = Entrada.textoGeneral(UI.campo(), 100);
        final JTextField costo = Entrada.monto(UI.campo());
        final JTextField minimo = Entrada.entero(UI.campo(), 4);
        final JTextField inicial = Entrada.entero(UI.campo(), 5);
        final JPanel panel;
        final Cambios cambios;
        final boolean crear;

        FormRepuesto(boolean crear, String codigo) {
            this.crear = crear;
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Nombre del repuesto *", nombre, 2).agregar("Costo de referencia (L.) *", costo)
                    .agregar("Stock mínimo *", minimo);
            if (crear) {
                f.agregar("Existencia inicial (opcional)", inicial);
            }
            JPanel p = new JPanel(new BorderLayout(0, 12));
            p.setOpaque(false);
            p.add(UI.ayuda(codigo == null ? "El código se asigna solo (REP-001, REP-002...)."
                    : "Código " + codigo + " (no se puede cambiar)."), BorderLayout.NORTH);
            p.add(f, BorderLayout.CENTER);
            panel = p;
            cambios = Cambios.vigilar(nombre, costo, minimo, inicial);
        }

        boolean validar(java.awt.Component origen) {
            return new Validador()
                    .texto(nombre, "El nombre", 3, true)
                    .monto(costo, "El costo de referencia", true)
                    .entero(minimo, "El stock mínimo", 1, 9999, true)
                    .entero(inicial, "La existencia inicial", 1, 99999, false)
                    .ok(origen);
        }

        void limpiar() {
            for (JTextField t : new JTextField[]{nombre, costo, minimo, inicial}) {
                t.setText("");
            }
            cambios.marcarGuardado();
        }
    }

    private FormRepuesto formRep;

    private JComponent tabRepuesto() {
        formRep = new FormRepuesto(true, null);
        JPanel c = new JPanel(new BorderLayout(0, 16));
        c.setOpaque(false);
        c.add(formRep.panel, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Guardar repuesto", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            if (!formRep.validar(this)) {
                return;
            }
            try {
                String codigo = dao.crearRepuesto(formRep.nombre.getText(), formRep.costo.getText(), formRep.minimo.getText(),
                        formRep.inicial.getText(), Sesion.getId());
                UI.info(this, "Repuesto registrado con el código " + codigo + ".");
                formRep.limpiar();
                recargarCombos();
                cargarRepuestos();
                secciones.mostrar(S_EXIST);
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        }), UI.boton("Limpiar", Icono.Tipo.NUEVO, UI.SECUNDARIO, formRep::limpiar)), BorderLayout.SOUTH);
        return UI.seccion("Nuevo repuesto", c);
    }

    private void editarRepuesto(int id) throws Exception {
        Fila r = dao.repuesto(id);
        FormRepuesto f = new FormRepuesto(false, r.str("codigo"));
        f.nombre.setText(r.str("nombre"));
        f.costo.setText(UI.monto(r.decimal("costo_referencia")));
        f.minimo.setText(String.valueOf(r.entero("stock_minimo")));
        f.cambios.marcarGuardado();
        if (Dialogo.formulario(this, "Editar repuesto " + r.str("codigo"), f.panel, f.cambios, () -> {
            if (!f.validar(this)) {
                return false;
            }
            try {
                dao.editarRepuesto(id, f.nombre.getText(), f.costo.getText(), f.minimo.getText());
                return true;
            } catch (Exception ex) {
                UI.error(this, ex);
                return false;
            }
        })) {
            UI.info(this, "Repuesto actualizado correctamente.");
            cargarRepuestos();
            recargarCombos();
        }
    }

    // ===================== Movimientos =====================

    private JComponent tabMovimiento() {
        cmbRepMov = UI.combo();
        JComboBox<ItemCombo> tipo = UI.combo();
        tipo.addItem(new ItemCombo("", "Seleccione el tipo..."));
        tipo.addItem(new ItemCombo("ENTRADA", "Entrada — llegó mercadería"));
        tipo.addItem(new ItemCombo("SALIDA", "Salida — sale una pieza del almacén"));
        tipo.addItem(new ItemCombo("AJUSTE_POSITIVO", "Ajuste (+) — hay más de lo registrado"));
        tipo.addItem(new ItemCombo("AJUSTE_NEGATIVO", "Ajuste (−) — faltan o se dañaron"));
        JTextField cant = Entrada.entero(UI.campo(), 5);
        JTextField obs = Entrada.largo(UI.campo(), 250);
        recargarCombos();
        Cambios cambios = Cambios.vigilar(cmbRepMov, tipo, cant, obs);
        UI.Formulario f = new UI.Formulario(2);
        f.agregar("Repuesto *", cmbRepMov, 2).agregar("Tipo de movimiento *", tipo).agregar("Cantidad *", cant)
                .agregar("Observación (obligatoria para salidas y ajustes)", obs, 2);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(UI.ayuda("La existencia se calcula con todos los movimientos. No se permite dejar existencias negativas."), BorderLayout.NORTH);
        c.add(f, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Registrar movimiento", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            boolean conMotivo = !"ENTRADA".equals(UI.valor(tipo));
            if (!new Validador().eleccion(cmbRepMov, "Seleccione el repuesto.").eleccion(tipo, "Seleccione el tipo de movimiento.")
                    .entero(cant, "La cantidad", 1, 99999, true)
                    .regla(!conMotivo || obs.getText().trim().length() >= 5, obs, "Para una salida o un ajuste, escriba el motivo (mínimo 5 caracteres).")
                    .ok(this)) {
                return;
            }
            try {
                dao.registrarMovimiento(UI.valorEntero(cmbRepMov), UI.valor(tipo), cant.getText(), obs.getText(), Sesion.getId());
                UI.info(this, "Movimiento registrado correctamente.");
                cant.setText("");
                obs.setText("");
                tipo.setSelectedIndex(0);
                recargarCombos();
                cambios.marcarGuardado();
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
        for (JComboBox<ItemCombo> cmb : java.util.Arrays.asList(cmbRepMov, cmbRepSol)) {
            if (cmb == null) {
                continue;
            }
            cmb.removeAllItems();
            cmb.addItem(new ItemCombo("", "Seleccione el repuesto..."));
            try {
                for (ItemCombo i : dao.repuestosActivos()) {
                    cmb.addItem(i);
                }
            } catch (Exception ex) {
                UI.error(this, ex);
            }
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
        fDesde = Entrada.fecha(UI.campo());
        fHasta = Entrada.fecha(UI.campo());
        fTipoMov.addActionListener(e -> cargarMovimientos());
        fUsuarioMov.addActionListener(e -> cargarMovimientos());

        UI.Formulario filtros = new UI.Formulario(4);
        filtros.agregar("Tipo", fTipoMov).agregar("Registró", fUsuarioMov)
                .agregar("Desde (año-mes-día)", fDesde).agregar("Hasta (año-mes-día)", fHasta);
        mMov = UI.modelo("Fecha", "Repuesto", "Tipo", "Cantidad", "Registró", "Observación");
        JTable t = UI.tabla(mMov);
        UI.anchos(t, 130, 230, 100, 70, 150, 300);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.fila(UI.boton("Aplicar fechas", Icono.Tipo.BUSCAR, UI.PRINCIPAL, this::cargarMovimientos),
                UI.boton("Quitar filtros", Icono.Tipo.ACTIVAR, UI.SECUNDARIO, () -> {
                    fDesde.setText("");
                    fHasta.setText("");
                    fUsuarioMov.setSelectedIndex(0);
                    fTipoMov.setSelectedIndex(0);
                    cargarMovimientos();
                })), BorderLayout.CENTER);
        return UI.listado(arriba, UI.scrollTabla(t, 300), lblMov);
    }

    private void cargarMovimientos() {
        if (mMov == null) {
            return;
        }
        if (!new Validador().fecha(fDesde, "La fecha inicial").fecha(fHasta, "La fecha final")
                .regla(fDesde.getText().isEmpty() || fHasta.getText().isEmpty() || fDesde.getText().compareTo(fHasta.getText()) <= 0,
                        fHasta, "La fecha inicial no puede ser posterior a la final.").ok(this)) {
            return;
        }
        mMov.setRowCount(0);
        try {
            List<Fila> lista = dao.movimientos(UI.valor(fTipoMov), UI.valor(fUsuarioMov), fDesde.getText().trim(), fHasta.getText().trim());
            for (Fila m : lista) {
                mMov.addRow(new Object[]{UI.fechaHora(m.fecha("fecha")), m.str("codigo") + " — " + m.str("repuesto"),
                    Catalogos.texto(Catalogos.TIPOS_MOVIMIENTO, m.str("tipo")), m.entero("cantidad"), m.str("usuario"),
                    m.texto("observacion", "—")});
            }
            lblMov.setText(lista.size() + " movimiento(s) (se muestran hasta 500)");
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Solicitudes =====================

    private JComponent tabSolicitudes() {
        fEstadoSol = UI.comboCatalogo(Catalogos.ESTADOS_SOLICITUD, "Todas");
        fEstadoSol.addActionListener(e -> cargarSolicitudes());
        mSol = UI.modelo("N.º", "Fecha", "Ticket", "Repuesto", "Cant.", "Exist.", "Solicitó", "Estado", "Acciones");
        tSol = UI.tabla(mSol);
        UI.anchos(tSol, 45, 100, 75, 240, 50, 55, 150, 125);
        JPanel buscador = UI.buscador(tSol);
        Tablas.enlaceTicket(tSol, 2, id -> Shell.abrirTicket(id, "Solicitudes"));
        Tablas.acciones(tSol, 8, this::accionSolicitud);
        Tablas.anchoAcciones(tSol, 8, esAdmin ? 230 : 70);
        if (esTecnico) {
            tSol.removeColumn(tSol.getColumnModel().getColumn(tSol.convertColumnIndexToView(6)));   // el técnico solo ve las suyas
        }
        filtroCombinado(tSol, buscador, () -> lblSol.setText(tSol.getRowCount() + " solicitud(es)"));
        UI.Formulario filtros = new UI.Formulario(3);
        filtros.agregar("Estado", fEstadoSol).agregar("Buscar", buscador);
        JPanel pie = new JPanel(new BorderLayout());
        pie.setOpaque(false);
        pie.add(lblSol, BorderLayout.WEST);
        pie.add(UI.ayuda("Clic en el número de ticket para abrirlo · \"Ver\" muestra el equipo, el motivo y la resolución."), BorderLayout.CENTER);
        return UI.listado(filtros, UI.scrollTabla(tSol, 300), pie);
    }

    private void cargarSolicitudes() {
        mSol.setRowCount(0);
        int pend = 0;
        try {
            solicitudes = dao.solicitudes(esTecnico ? Sesion.getId() : 0, UI.valor(fEstadoSol));
            boolean resuelve = esAdmin && Permisos.puede("inventario", 'E');
            for (Fila s : solicitudes) {
                boolean pendiente = "PENDIENTE".equals(s.str("estado"));
                if (pendiente) {
                    pend++;
                }
                mSol.addRow(new Object[]{s.entero("id_solicitud"), UI.fecha(s.fecha("fecha_solicitud")),
                    "#" + UI.num(s.entero("id_ticket")), s.str("codigo") + " — " + s.str("repuesto"), s.entero("cantidad"),
                    s.entero("existencia"), s.str("solicitante"), Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado")),
                    Tablas.unir("Ver", resuelve && pendiente ? "Autorizar" : null, resuelve && pendiente ? "Rechazar" : null)});
            }
            lblSol.setText(tSol.getRowCount() + " solicitud(es)   ");
            if (UI.valor(fEstadoSol).isEmpty()) {
                secciones.rotular(S_SOL, pend > 0 && !esTecnico ? S_SOL + " (" + pend + " pendientes)" : S_SOL);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void accionSolicitud(int fila, String accion) {
        int id = (Integer) mSol.getValueAt(fila, 0);
        Fila s = solicitudes.stream().filter(x -> x.entero("id_solicitud") == id).findFirst().orElse(null);
        if (s == null) {
            return;
        }
        if ("Ver".equals(accion)) {
            JPanel p = UI.datos(2, "Ticket", "#" + UI.num(s.entero("id_ticket")) + " · " + s.str("cliente"),
                    "Equipo", s.str("marca") + " " + s.str("modelo"),
                    "Repuesto", s.str("codigo") + " — " + s.str("repuesto"), "Cantidad", String.valueOf(s.entero("cantidad")),
                    "Solicitó", s.str("solicitante") + " · " + UI.fechaHora(s.fecha("fecha_solicitud")),
                    "Motivo", s.str("motivo"),
                    "Estado", Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado")),
                    "Resolvió", s.esNulo("autorizador") ? "—" : s.str("autorizador") + " · " + UI.fechaHora(s.fecha("fecha_resolucion")),
                    "Observación de la resolución", s.str("observacion_resolucion"), "Existencia actual", String.valueOf(s.entero("existencia")));
            p.setPreferredSize(new java.awt.Dimension(620 + 10 * Util.Letra.EXTRA, p.getPreferredSize().height + 30));
            Dialogo.contenido(this, "Solicitud N.º " + id, p);
            return;
        }
        resolver(id, "Autorizar".equals(accion), s);
    }

    private void resolver(int id, boolean autorizar, Fila s) {
        String detalle = s.str("codigo") + " — " + s.str("repuesto") + " × " + s.entero("cantidad") + " para el ticket #" + UI.num(s.entero("id_ticket"));
        String obs = Dialogo.pedirTexto(this, autorizar ? "Autorizar solicitud N.º " + id : "Rechazar solicitud N.º " + id,
                detalle + (autorizar ? "\nObservación (opcional):" : "\nEscriba el motivo del rechazo:"), !autorizar, 250);
        if (obs == null) {
            return;
        }
        try {
            UI.info(this, dao.resolver(Sesion.getId(), id, autorizar, obs, null));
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

    private JComponent formSolicitud() {
        cmbTicketSol = UI.combo();
        cmbRepSol = UI.combo();
        cmbTicketSol.addItem(new ItemCombo("", "Seleccione el ticket..."));
        try {
            for (ItemCombo i : dao.ticketsParaSolicitar(Sesion.getId())) {
                cmbTicketSol.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        recargarCombos();
        JTextField cant = Entrada.entero(UI.campo(), 4);
        cant.setText("1");
        JTextField motivo = Entrada.largo(UI.campo(), 250);
        Cambios cambios = Cambios.vigilar(cmbTicketSol, cmbRepSol, cant, motivo);
        UI.Formulario f = new UI.Formulario(3);
        f.agregar("Ticket (en diagnóstico o reparación) *", cmbTicketSol, 3).agregar("Repuesto *", cmbRepSol, 2).agregar("Cantidad *", cant)
                .agregar("Motivo (opcional)", motivo, 3);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(f, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Enviar solicitud", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            if (!new Validador().eleccion(cmbTicketSol, "Seleccione el ticket.").eleccion(cmbRepSol, "Seleccione el repuesto.")
                    .entero(cant, "La cantidad", 1, 9999, true).ok(this)) {
                return;
            }
            try {
                UI.info(this, dao.solicitar(Sesion.getId(), UI.valorEntero(cmbTicketSol), UI.valorEntero(cmbRepSol), cant.getText(), motivo.getText()));
                cant.setText("1");
                motivo.setText("");
                cmbRepSol.setSelectedIndex(0);
                cambios.marcarGuardado();
                cargarSolicitudes();
                secciones.mostrar(S_SOL);
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        })), BorderLayout.SOUTH);
        return UI.seccion("Nueva solicitud de repuesto", c);
    }
}
