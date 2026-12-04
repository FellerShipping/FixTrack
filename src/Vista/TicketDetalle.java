package Vista;

import Modelo.Catalogos;
import Modelo.DetalleTicket;
import Modelo.Fila;
import Modelo.InventarioDAO;
import Modelo.ItemCombo;
import Modelo.TicketDAO;
import Util.Permisos;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

/**
 * Gestión completa de un ticket: resumen y estado, diagnóstico y presupuesto, solicitudes de repuestos,
 * reparación, costos, entrega con factura e historial. Lo que cada rol puede hacer sigue las reglas de la web.
 */
public class TicketDetalle extends JPanel {

    private static final String P_RESUMEN = "Resumen y estado", P_DIAG = "Diagnóstico y presupuesto",
            P_SOL = "Solicitudes de repuestos", P_NUEVA_SOL = "Solicitar repuesto", P_REP = "Reparación", P_COSTOS = "Repuestos y costos",
            P_ENTREGA = "Entrega y factura", P_HIST = "Historial";

    private final TicketDAO dao = new TicketDAO();
    private final int id;
    private final String rol = Sesion.getRol();
    private final int uid = Sesion.getId();
    private DetalleTicket d;
    private Secciones pestanas;

    // Qué se puede hacer ahora (se calcula al cargar)
    private boolean puedeGest, puedeDiag, puedePresu, puedeResp, puedeRep, puedeEntrega, puedeSolicitar,
            puedeResolverSol, verEntrega;

    /** pestana: nombre de la pestaña a mostrar ("Solicitudes", "Entrega"...) o null para el resumen. */
    public TicketDetalle(int id, String pestana) {
        this(id, pestana, cargar(id));
    }

    private static DetalleTicket cargar(int id) {
        try {
            return new TicketDAO().cargarDetalle(id);
        } catch (Exception ex) {
            UI.error(null, ex);
            return null;
        }
    }

    /** También sirve para probar la pantalla con datos de ejemplo. */
    TicketDetalle(int id, String pestana, DetalleTicket detalle) {
        this.id = id;
        this.d = detalle;
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        if (d == null || (Sesion.esTecnico() && (d.idTecnico() == null || d.idTecnico() != uid))) {
            UI.apilar(pagina, UI.nota("Ticket no encontrado o sin acceso.", UI.ROJO), 14);
            UI.apilar(pagina, UI.fila(UI.boton("Volver al listado", Icono.Tipo.VOLVER, UI.SECUNDARIO,
                    () -> Shell.irA("tickets"))), 0);
            add(UI.conScroll(pagina), BorderLayout.CENTER);
            return;
        }
        calcularPermisos();

        JPanel arriba = new JPanel(new BorderLayout(0, 10));
        arriba.setOpaque(false);
        arriba.add(encabezado(), BorderLayout.NORTH);
        if (!puedeGest && !Permisos.puede("tickets", 'P') && !Permisos.puede("tickets", 'X')) {
            arriba.add(UI.nota("Modo consulta: su rol puede ver este ticket, no modificarlo.", UI.AZUL_ELECTRICO), BorderLayout.CENTER);
        }
        pestanas = new Secciones();
        pestanas.agregarDesplazable(P_RESUMEN, Icono.Tipo.TICKETS, tabResumen());
        pestanas.agregarDesplazable(P_DIAG, Icono.Tipo.EDITAR, tabDiagnostico());
        pestanas.agregarDesplazable(P_SOL, Icono.Tipo.INVENTARIO, tabSolicitudes());
        if (d.pendSol > 0) {
            pestanas.rotular(P_SOL, P_SOL + " (" + d.pendSol + " pendiente" + (d.pendSol > 1 ? "s" : "") + ")");
        }
        if (puedeSolicitar) {
            pestanas.agregarDesplazable(P_NUEVA_SOL, Icono.Tipo.NUEVO, formSolicitud());
        }
        pestanas.agregarDesplazable(P_REP, Icono.Tipo.EQUIPOS, tabReparacion());
        pestanas.agregarDesplazable(P_COSTOS, Icono.Tipo.REPORTES, tabCostos());
        if (verEntrega) {
            pestanas.agregarDesplazable(P_ENTREGA, Icono.Tipo.FACTURA, tabEntrega());
        }
        pestanas.agregarDesplazable(P_HIST, Icono.Tipo.BUSCAR, tabHistorial());
        if (pestana != null) {
            for (String p : new String[]{P_RESUMEN, P_DIAG, P_SOL, P_NUEVA_SOL, P_REP, P_COSTOS, P_ENTREGA, P_HIST}) {
                if (p.startsWith(pestana) && pestanas.tiene(p)) {
                    pestanas.mostrarSinPreguntar(p);
                    break;
                }
            }
        }
        add(UI.pantalla(arriba, pestanas), BorderLayout.CENTER);
    }


    private void calcularPermisos() {
        boolean esAdmin = Sesion.esAdministrador(), esTecnico = Sesion.esTecnico();
        puedeGest = TicketDAO.puedeGestionar(d, rol, uid);
        puedeDiag = puedeGest && d.idTecnico() != null && d.enDiagnostico() && (d.diag == null || d.pendienteRespuesta());
        puedePresu = Permisos.puede("tickets", 'P') && d.enDiagnostico() && d.pendienteRespuesta();
        puedeResp = puedePresu && d.hojaPresupuesto() && !d.presupuestoCambio() && d.pendSol == 0;
        puedeRep = puedeGest && "EN_REPARACION".equals(d.estado());
        puedeEntrega = Permisos.puede("tickets", 'X') && ("REPARADO".equals(d.estado()) || "NO_REPARADO".equals(d.estado()))
                && d.factura == null;
        puedeSolicitar = esTecnico && Permisos.puede("inventario", 'S') && d.idTecnico() != null && d.idTecnico() == uid && d.abierto();
        puedeResolverSol = esAdmin && Permisos.puede("inventario", 'E');
        verEntrega = Permisos.puede("tickets", 'X') || Permisos.puede("facturacion");
    }

    /** Vuelve a cargar la pantalla mostrando la pestaña indicada. */
    private void recargar(String pestana) {
        Shell.abrir(new TicketDetalle(id, pestana));
    }

    // ===================== Encabezado =====================

    private JPanel encabezado() {
        JPanel p = new UI.Bloque(new BorderLayout(0, 10));
        JPanel titulo = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 0, 0));
        titulo.setOpaque(false);
        titulo.add(UI.etiqueta("Ticket N.º " + UI.num(id) + "   ", 29, true, UI.GRIS_OSCURO));
        String est = Catalogos.texto(Catalogos.ESTADOS, d.estado());
        titulo.add(UI.etiqueta("●  " + est, 17, true, UI.colorEtiqueta(est)));
        JPanel textos = new JPanel(new BorderLayout(0, 2));
        textos.setOpaque(false);
        textos.add(titulo, BorderLayout.NORTH);
        textos.add(UI.etiqueta(d.t.str("cliente") + "  ·  " + d.t.str("marca") + " " + d.t.str("modelo"), 16, false, UI.GRIS_MEDIO),
                BorderLayout.CENTER);
        p.add(textos, BorderLayout.NORTH);
        JPanel botones = UI.fila(
                UI.boton("Volver al listado", Icono.Tipo.VOLVER, UI.SECUNDARIO, () -> Shell.irA("tickets")),
                UI.boton("Hoja de ingreso", Icono.Tipo.IMPRIMIR, UI.SECUNDARIO, () -> Tickets_CRUD.mostrarHojaIngreso(this, id)),
                d.hojaPresupuesto() ? UI.boton("Hoja de presupuesto", Icono.Tipo.IMPRIMIR, UI.SECUNDARIO, this::verPresupuesto) : null,
                d.factura != null && Permisos.puede("facturacion")
                        ? UI.boton("Factura " + Modelo.FacturaDAO.numero(d.factura.entero("id_factura")), Icono.Tipo.FACTURA,
                                UI.SECUNDARIO, () -> HojaFactura.mostrar(this, d.factura.entero("id_factura"))) : null);
        p.add(botones, BorderLayout.CENTER);
        return p;
    }

    // ===================== Resumen y estado =====================

    private JComponent tabResumen() {
        JPanel col = columna();
        Fila t = d.t;
        String costoEst = t.esNulo("costo_estimado") ? "Pendiente de presupuesto" : UI.dinero(t.decimal("costo_estimado"));
        col.add(UI.seccion("Datos del ticket", UI.datos(3,
                "Cliente", t.str("cliente"), "Identificación", t.str("identificacion"), "Teléfono", t.str("telefono"),
                "Equipo", Catalogos.texto(Catalogos.TIPOS_EQUIPO, t.str("tipo_equipo")) + " · " + t.str("marca") + " " + t.str("modelo"),
                "Número de serie", t.str("numero_serie"), "Servicio", t.str("servicio"),
                "Prioridad", Catalogos.texto(Catalogos.PRIORIDADES, t.str("prioridad")),
                "Ingreso", UI.fechaHora(t.fecha("fecha_ingreso")), "Recibió", t.str("receptor"),
                "Técnico", t.texto("tecnico", "Sin asignar"), "Costo estimado", costoEst,
                "Finalización", UI.fechaHora(t.fecha("fecha_finalizacion")))));
        col.add(espacio());
        col.add(UI.seccion("Falla reportada y estado de ingreso", UI.datos(2,
                "Falla reportada", t.str("falla_reportada"), "Estado físico y accesorios", t.str("observaciones_ingreso"))));

        // Asignar técnico (solo administrador)
        if (Sesion.esAdministrador() && puedeGest && !"ENTREGADO".equals(d.estado())) {
            JComboBox<ItemCombo> cmb = UI.combo();
            try {
                for (ItemCombo i : dao.tecnicos(true)) {
                    cmb.addItem(i);
                }
            } catch (Exception ex) {
                UI.error(this, ex);
            }
            if (d.idTecnico() != null) {
                UI.seleccionar(cmb, String.valueOf(d.idTecnico()));
            }
            JPanel c = new JPanel(new BorderLayout(0, 10));
            c.setOpaque(false);
            c.add(UI.ayuda("RECIBIDO".equals(d.estado()) ? "Al asignar el técnico, el ticket pasa a En diagnóstico."
                    : "Puede cambiar el técnico asignado."), BorderLayout.NORTH);
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Técnico", cmb);
            c.add(f, BorderLayout.CENTER);
            c.add(UI.fila(UI.boton(d.idTecnico() == null ? "Asignar técnico" : "Cambiar técnico", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
                try {
                    dao.asignar(id, UI.valorEntero(cmb), rol, uid);
                    UI.info(this, "Técnico asignado correctamente.");
                    recargar(P_RESUMEN);
                } catch (Exception ex) {
                    UI.error(this, ex);
                }
            })), BorderLayout.SOUTH);
            col.add(espacio());
            col.add(UI.seccion("Asignar técnico", c));
        }

        // Cambio de estado
        List<String> opciones = TicketDAO.opcionesEstado(d, puedeGest);
        if (!opciones.isEmpty()) {
            JComboBox<ItemCombo> cmb = UI.combo();
            for (String o : opciones) {
                cmb.addItem(new ItemCombo(o, Catalogos.texto(Catalogos.ESTADOS, o)));
            }
            JTextField obs = Entrada.largo(UI.campo(), 250);
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Nuevo estado", cmb).agregar("Observación (opcional)", obs);
            JPanel c = new JPanel(new BorderLayout(0, 10));
            c.setOpaque(false);
            c.add(UI.ayuda(d.enDiagnostico()
                    ? "La reparación inicia sola cuando el cliente aprueba el presupuesto. Si el equipo no se puede reparar, márquelo como No reparado (los repuestos vuelven al inventario)."
                    : "Para cerrar la reparación, primero registre el trabajo realizado en la sección Reparación (menú ☰)."), BorderLayout.NORTH);
            c.add(f, BorderLayout.CENTER);
            c.add(UI.fila(UI.boton("Actualizar estado", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
                String nuevo = UI.valor(cmb);
                if (!UI.confirmar(this, "¿Cambiar el estado a " + Catalogos.texto(Catalogos.ESTADOS, nuevo) + "?")) {
                    return;
                }
                try {
                    dao.cambiarEstado(id, nuevo, obs.getText(), rol, uid);
                    UI.info(this, "Estado actualizado a: " + Catalogos.texto(Catalogos.ESTADOS, nuevo) + ".");
                    recargar(P_RESUMEN);
                } catch (Exception ex) {
                    UI.error(this, ex);
                }
            })), BorderLayout.SOUTH);
            col.add(espacio());
            col.add(UI.seccion("Estado del ticket", c));
        } else if (puedeGest && d.idTecnico() == null) {
            col.add(espacio());
            col.add(UI.nota("Asigne un técnico para poder avanzar el ticket.", UI.AMBAR));
        }
        return col;
    }

    // ===================== Diagnóstico y presupuesto =====================

    private JComponent tabDiagnostico() {
        JPanel col = columna();
        // ---- Diagnóstico ----
        if (puedeDiag) {
            JTextArea desc = Entrada.largo(UI.area(), 2000);
            JTextArea req = Entrada.largo(UI.area(), 1000);
            JTextField rev = Entrada.monto(UI.campo());
            JTextField mano = Entrada.monto(UI.campo());
            desc.setText(d.diag == null ? "" : d.diag.texto("descripcion", ""));
            req.setText(d.diag == null ? "" : d.diag.texto("repuestos_requeridos", ""));
            rev.setText(d.diag == null ? "150.00" : UI.monto(d.diag.decimal("costo_revision")));
            mano.setText(d.diag == null ? "0.00" : UI.monto(d.diag.decimal("mano_obra_estimada")));
            UI.Formulario f = new UI.Formulario(2);
            f.agregar("Descripción del diagnóstico *", UI.conScroll(desc, 100), 2)
                    .agregar("Repuestos requeridos (texto libre)", UI.conScroll(req, 70), 2)
                    .agregar("Costo de revisión (L.) *", rev).agregar("Mano de obra estimada (L.) *", mano);
            JPanel c = new JPanel(new BorderLayout(0, 10));
            c.setOpaque(false);
            c.add(UI.ayuda("Los repuestos se piden en la sección \"Solicitar repuesto\" (menú ☰); su costo se suma al presupuesto cuando el administrador los autoriza."),
                    BorderLayout.NORTH);
            c.add(f, BorderLayout.CENTER);
            Cambios cambiosDiag = Cambios.vigilar(desc, req, rev, mano);
            c.add(UI.fila(UI.boton("Guardar diagnóstico", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
                if (!new Validador().texto(desc, "La descripción del diagnóstico", 10, true)
                        .monto(rev, "El costo de revisión", false).monto(mano, "La mano de obra", false).ok(this)) {
                    return;
                }
                try {
                    cambiosDiag.marcarGuardado();
                    dao.guardarDiagnostico(id, desc.getText(), req.getText(), rev.getText(), mano.getText(), rol, uid);
                    UI.info(this, "Diagnóstico guardado. Si ya se había generado la hoja de presupuesto, debe generarse de nuevo.");
                    recargar(P_DIAG);
                } catch (Exception ex) {
                    UI.error(this, ex);
                }
            })), BorderLayout.SOUTH);
            col.add(UI.seccion("Diagnóstico", c));
        } else if (d.diag != null) {
            col.add(UI.seccion("Diagnóstico", UI.datos(2,
                    "Descripción", d.diag.str("descripcion"), "Repuestos requeridos", d.diag.str("repuestos_requeridos"),
                    "Técnico", d.diag.str("tecnico"), "Fecha", UI.fechaHora(d.diag.fecha("fecha_diagnostico")),
                    "Costo de revisión", UI.dinero(d.diag.decimal("costo_revision")),
                    "Mano de obra estimada", UI.dinero(d.diag.decimal("mano_obra_estimada")))));
        } else {
            col.add(UI.mensaje(d.idTecnico() == null ? "El ticket aún no tiene técnico asignado."
                    : "El técnico todavía no registra el diagnóstico."));
        }

        // ---- Presupuesto ----
        if (d.diag != null) {
            col.add(espacio());
            JPanel c = new JPanel(new BorderLayout(0, 12));
            c.setOpaque(false);
            String aprob = Catalogos.texto(Catalogos.APROBACION, d.diag.str("aprobacion"));
            String respuesta = aprob;
            if (!d.diag.esNulo("fecha_aprobacion")) {
                respuesta += " · " + UI.fechaHora(d.diag.fecha("fecha_aprobacion")) + " · " + d.diag.texto("medio_aprobacion", "")
                        + (d.diag.esNulo("aprobador") ? "" : " · registró " + d.diag.str("aprobador"));
            }
            c.add(UI.datos(3,
                    "Revisión y diagnóstico", UI.dinero(d.presuRevision), "Mano de obra", UI.dinero(d.presuMano),
                    "Repuestos autorizados", UI.dinero(d.presuRepuestos), "TOTAL DEL PRESUPUESTO", UI.dinero(d.presuTotal),
                    "Hoja de presupuesto", d.hojaPresupuesto() ? "Generada el " + UI.fechaHora(d.diag.fecha("fecha_presupuesto")) : "No generada",
                    "Respuesta del cliente", respuesta), BorderLayout.NORTH);
            JPanel avisos = new JPanel(new GridLayout(0, 1, 0, 8));
            avisos.setOpaque(false);
            if (d.presupuestoCambio() && d.pendienteRespuesta()) {
                avisos.add(UI.nota("El total cambió después de generar la hoja (se autorizaron repuestos o se editó el diagnóstico). Genere la hoja de nuevo antes de registrar la respuesta.", UI.AMBAR));
            }
            boolean bloqueado = d.pendSol > 0 && d.pendienteRespuesta();
            if (bloqueado) {
                avisos.add(UI.nota("No se puede enviar el presupuesto: hay " + d.pendSol + " solicitud(es) de repuestos sin autorizar ni rechazar. "
                        + "Resuélvalas primero para que el precio enviado al cliente sea el correcto.", UI.ROJO));
            }
            c.add(avisos, BorderLayout.CENTER);
            UI.Boton generar = puedePresu ? UI.boton(d.hojaPresupuesto() ? "Generar de nuevo la hoja de presupuesto" : "Generar hoja de presupuesto",
                    Icono.Tipo.IMPRIMIR, UI.PRINCIPAL, this::generarPresupuesto) : null;
            if (generar != null && bloqueado) {
                generar.setEnabled(false);
                generar.setToolTipText("Resuelva primero las solicitudes de repuestos pendientes.");
            }
            JPanel botones = UI.fila(generar,
                    bloqueado ? UI.boton("Ver solicitudes pendientes", Icono.Tipo.INVENTARIO, UI.SECUNDARIO,
                            () -> pestanas.mostrar(P_SOL)) : null,
                    d.hojaPresupuesto() ? UI.boton("Ver hoja de presupuesto", Icono.Tipo.VER, UI.SECUNDARIO, this::verPresupuesto) : null);
            c.add(botones, BorderLayout.SOUTH);
            col.add(UI.seccion("Presupuesto para el cliente", c));
        }

        // ---- Respuesta del cliente ----
        if (puedeResp) {
            col.add(espacio());
            JRadioButton si = new JRadioButton("El cliente APRUEBA la reparación");
            JRadioButton no = new JRadioButton("El cliente NO aprueba (solo paga la revisión)");
            for (JRadioButton r : new JRadioButton[]{si, no}) {
                r.setOpaque(false);
                r.setFont(UI.fuente(Font.PLAIN, 16));
            }
            ButtonGroup g = new ButtonGroup();
            g.add(si);
            g.add(no);
            JComboBox<ItemCombo> medio = UI.combo();
            medio.addItem(new ItemCombo("", "Seleccione el medio..."));
            for (String m : Catalogos.MEDIOS) {
                medio.addItem(new ItemCombo(m, m));
            }
            JTextField obs = Entrada.largo(UI.campo(), 250);
            UI.Formulario f = new UI.Formulario(2);
            JPanel radios = new JPanel(new GridLayout(2, 1));
            radios.setOpaque(false);
            radios.add(si);
            radios.add(no);
            f.agregar("Respuesta *", radios, 2).agregar("Medio por el que respondió *", medio).agregar("Observación (opcional)", obs);
            JPanel c = new JPanel(new BorderLayout(0, 10));
            c.setOpaque(false);
            c.add(f, BorderLayout.CENTER);
            c.add(UI.fila(UI.boton("Registrar respuesta", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
                if (!si.isSelected() && !no.isSelected()) {
                    UI.aviso(this, "Seleccione la respuesta del cliente.");
                    return;
                }
                if (!UI.confirmar(this, si.isSelected() ? "¿Registrar que el cliente APROBÓ el presupuesto? El ticket pasará a En reparación."
                        : "¿Registrar que el cliente NO aprobó? El ticket pasará a No reparado y los repuestos volverán al inventario.")) {
                    return;
                }
                try {
                    String msg = dao.registrarRespuesta(id, si.isSelected(), UI.valor(medio), obs.getText(), rol, uid);
                    UI.info(this, msg);
                    recargar(P_RESUMEN);
                } catch (Exception ex) {
                    UI.error(this, ex);
                }
            })), BorderLayout.SOUTH);
            col.add(UI.seccion("Registrar la respuesta del cliente", c));
        }
        return col;
    }

    private void generarPresupuesto() {
        try {
            dao.generarPresupuesto(id, rol, uid);
            UI.info(this, "Presupuesto generado. Imprímalo o guárdelo como PDF para enviarlo al cliente por WhatsApp o correo.");
            HojaPresupuesto.mostrar(this, id);
            recargar(P_DIAG);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void verPresupuesto() {
        HojaPresupuesto.mostrar(this, id);
    }

    // ===================== Solicitudes de repuestos =====================

    private JComponent tabSolicitudes() {
        DefaultTableModel m = UI.modelo("N.º", "Fecha", "Repuesto", "Cant.", "Solicitó", "Estado", "Resolvió", "Acciones");
        boolean resuelve = puedeResolverSol && d.abierto();
        for (Fila s : d.solicitudes) {
            boolean pendiente = "PENDIENTE".equals(s.str("estado"));
            m.addRow(new Object[]{s.entero("id_solicitud"), UI.fecha(s.fecha("fecha_solicitud")),
                s.str("codigo") + " — " + s.str("repuesto"), s.entero("cantidad"), s.str("solicitante"),
                Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado")), s.texto("autorizador", "—"),
                Tablas.unir("Ver", resuelve && pendiente ? "Autorizar" : null, resuelve && pendiente ? "Rechazar" : null)});
        }
        JTable t = UI.tabla(m);
        UI.anchos(t, 45, 100, 240, 55, 150, 125, 140);
        Tablas.acciones(t, 7, (fila, accion) -> accionSolicitud((Integer) m.getValueAt(fila, 0), accion));
        Tablas.anchoAcciones(t, 7, resuelve ? 230 : 70);
        JPanel c = new JPanel(new BorderLayout(0, 10));
        c.setOpaque(false);
        if (d.solicitudes.isEmpty()) {
            c.add(UI.ayuda("Este ticket no tiene solicitudes de repuestos."
                    + (puedeSolicitar ? " Use \"" + P_NUEVA_SOL + "\" en el menú ☰ para pedir uno." : "")), BorderLayout.NORTH);
        } else {
            if (d.pendSol > 0 && d.enDiagnostico()) {
                c.add(UI.nota("Mientras haya solicitudes pendientes no se puede generar el presupuesto: "
                        + "el precio que se envía al cliente debe incluir los repuestos autorizados.", UI.AMBAR), BorderLayout.NORTH);
            }
            c.add(UI.scrollTabla(t, Math.min(320, 44 * d.solicitudes.size() + 40)), BorderLayout.CENTER);
        }
        return UI.seccion("Solicitudes de repuestos de este ticket", c);
    }

    private void accionSolicitud(int idSol, String accion) {
        Fila s = d.solicitudes.stream().filter(x -> x.entero("id_solicitud") == idSol).findFirst().orElse(null);
        if (s == null) {
            return;
        }
        if ("Ver".equals(accion)) {
            JPanel p = UI.datos(2, "Repuesto", s.str("codigo") + " — " + s.str("repuesto"), "Cantidad", String.valueOf(s.entero("cantidad")),
                    "Solicitó", s.str("solicitante") + " · " + UI.fechaHora(s.fecha("fecha_solicitud")), "Motivo", s.str("motivo"),
                    "Estado", Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado")),
                    "Resolvió", s.esNulo("autorizador") ? "—" : s.str("autorizador") + " · " + UI.fechaHora(s.fecha("fecha_resolucion")),
                    "Observación de la resolución", s.str("observacion_resolucion"), "", "");
            p.setPreferredSize(new java.awt.Dimension(600 + 10 * Util.Letra.EXTRA, p.getPreferredSize().height + 30));
            Dialogo.contenido(this, "Solicitud N.º " + idSol, p);
            return;
        }
        boolean autorizar = "Autorizar".equals(accion);
        String obs = Dialogo.pedirTexto(this, (autorizar ? "Autorizar" : "Rechazar") + " solicitud N.º " + idSol,
                s.str("codigo") + " — " + s.str("repuesto") + " × " + s.entero("cantidad")
                        + (autorizar ? "\nObservación (opcional):" : "\nEscriba el motivo del rechazo:"), !autorizar, 250);
        if (obs == null) {
            return;
        }
        try {
            UI.info(this, new InventarioDAO().resolver(uid, idSol, autorizar, obs, id));
            recargar(P_SOL);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    /** El técnico pide un repuesto para este ticket (sección aparte de la tabla). */
    private JComponent formSolicitud() {
        InventarioDAO inv = new InventarioDAO();
        JComboBox<ItemCombo> rep = UI.combo();
        rep.addItem(new ItemCombo("", "Seleccione el repuesto..."));
        try {
            for (ItemCombo i : inv.repuestosActivos()) {
                rep.addItem(i);
            }
        } catch (Exception ex) {
            UI.error(this, ex);
        }
        JTextField cant = Entrada.entero(UI.campo(), 4);
        cant.setText("1");
        JTextField motivo = Entrada.largo(UI.campo(), 250);
        Cambios cambios = Cambios.vigilar(rep, cant, motivo);
        UI.Formulario f = new UI.Formulario(3);
        f.agregar("Repuesto *", rep, 2).agregar("Cantidad *", cant).agregar("Motivo (opcional)", motivo, 3);
        JPanel c = new JPanel(new BorderLayout(0, 10));
        c.setOpaque(false);
        c.add(f, BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Enviar solicitud", Icono.Tipo.GUARDAR, UI.PRINCIPAL, () -> {
            if (!new Validador().eleccion(rep, "Seleccione el repuesto.").entero(cant, "La cantidad", 1, 9999, true).ok(this)) {
                return;
            }
            try {
                UI.info(this, inv.solicitar(uid, id, UI.valorEntero(rep), cant.getText(), motivo.getText()));
                cambios.marcarGuardado();
                recargar(P_SOL);
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        })), BorderLayout.SOUTH);
        return UI.seccion("Solicitar un repuesto para este ticket", c);
    }

    // ===================== Reparación =====================

    private JComponent tabReparacion() {
        JPanel col = columna();
        if (puedeRep) {
            JTextArea trabajo = Entrada.largo(UI.area(), 2000);
            trabajo.setText(d.repDocumentada ? d.rep.texto("trabajo_realizado", "") : "");
            Cambios.vigilar(trabajo);
            JPanel c = new JPanel(new BorderLayout(0, 10));
            c.setOpaque(false);
            c.add(UI.ayuda("Describa el trabajo realizado. Puede guardar el avance y cerrar la reparación después."), BorderLayout.NORTH);
            c.add(UI.celda("Trabajo realizado *", UI.conScroll(trabajo, 140)), BorderLayout.CENTER);
            c.add(UI.fila(
                    UI.boton("Guardar avance", Icono.Tipo.GUARDAR, UI.SECUNDARIO, () -> guardarReparacion(trabajo, "")),
                    UI.boton("Guardar y marcar Reparado", Icono.Tipo.GUARDAR, UI.EXITO, () -> guardarReparacion(trabajo, "REPARADO")),
                    UI.boton("Guardar y marcar No reparado", Icono.Tipo.ELIMINAR, UI.PELIGRO, () -> guardarReparacion(trabajo, "NO_REPARADO"))),
                    BorderLayout.SOUTH);
            col.add(UI.seccion("Registrar la reparación", c));
        } else if (d.rep != null) {
            col.add(UI.seccion("Reparación", UI.datos(2,
                    "Trabajo realizado", d.repDocumentada ? d.rep.str("trabajo_realizado") : "Pendiente de registrar",
                    "Técnico", d.rep.str("tecnico"), "Inicio", UI.fechaHora(d.rep.fecha("fecha_inicio")),
                    "Mano de obra aprobada", UI.dinero(d.rep.decimal("mano_obra")))));
        } else {
            col.add(UI.mensaje("La reparación empieza cuando el cliente aprueba el presupuesto."));
        }
        return col;
    }

    private void guardarReparacion(JTextArea trabajo, String resultado) {
        if (!new Validador().texto(trabajo, "El trabajo realizado", 10, true).ok(this)) {
            return;
        }
        if (!resultado.isEmpty() && !UI.confirmar(this, "¿Guardar el trabajo y marcar el ticket como "
                + Catalogos.texto(Catalogos.ESTADOS, resultado) + "?")) {
            return;
        }
        try {
            dao.guardarReparacion(id, trabajo.getText(), resultado, rol, uid);
            UI.info(this, resultado.isEmpty() ? "Trabajo realizado guardado correctamente."
                    : "Trabajo guardado y ticket marcado como " + Catalogos.texto(Catalogos.ESTADOS, resultado) + ".");
            recargar(resultado.isEmpty() ? P_REP : P_RESUMEN);
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    // ===================== Costos =====================

    private JComponent tabCostos() {
        JPanel col = columna();
        BigDecimal mano = d.rep != null ? d.costo.decimal("mano_obra") : d.presuMano;
        col.add(UI.seccion("Costo del ticket", UI.datos(4,
                "Revisión y diagnóstico", UI.dinero(d.costo.decimal("costo_revision")),
                d.rep != null ? "Mano de obra aprobada" : "Mano de obra estimada", UI.dinero(mano),
                "Repuestos", UI.dinero(d.costo.decimal("costo_repuestos")),
                "TOTAL", UI.dinero(d.costo.decimal("costo_revision").add(mano).add(d.costo.decimal("costo_repuestos"))))));
        col.add(espacio());
        if (d.usos.isEmpty()) {
            col.add(UI.mensaje("No se han entregado repuestos para este ticket."));
        } else {
            DefaultTableModel m = UI.modelo("Código", "Repuesto", "Cantidad", "Precio unitario", "Subtotal");
            for (Fila u : d.usos) {
                m.addRow(new Object[]{u.str("codigo"), u.str("nombre"), u.entero("cantidad"),
                    UI.dinero(u.decimal("costo_unitario")), UI.dinero(u.decimal("subtotal"))});
            }
            JTable t = UI.tabla(m);
            col.add(UI.seccion("Repuestos entregados", UI.scrollTabla(t, Math.min(300, 44 * d.usos.size() + 40))));
        }
        return col;
    }

    // ===================== Entrega y factura =====================

    private JComponent tabEntrega() {
        JPanel col = columna();
        if (d.factura != null) {
            Fila f = d.factura;
            JPanel c = new JPanel(new BorderLayout(0, 12));
            c.setOpaque(false);
            c.add(UI.datos(3, "Factura", Modelo.FacturaDAO.numero(f.entero("id_factura")),
                    "Fecha", UI.fechaHora(f.fecha("fecha")), "Total", UI.dinero(f.decimal("total")),
                    "Forma de pago", Catalogos.texto(Catalogos.FORMAS_PAGO, f.str("forma_pago")),
                    "Detalle del cobro", Modelo.Pagos.detalle(f), "Emitió", f.str("emitio")), BorderLayout.CENTER);
            if (Permisos.puede("facturacion")) {
                c.add(UI.fila(UI.boton("Ver / imprimir factura", Icono.Tipo.IMPRIMIR, UI.PRINCIPAL,
                        () -> HojaFactura.mostrar(this, f.entero("id_factura")))), BorderLayout.SOUTH);
            }
            col.add(UI.seccion("Equipo entregado", c));
            return col;
        }
        if (!puedeEntrega) {
            col.add(UI.mensaje(Permisos.puede("tickets", 'X')
                    ? "El equipo se entrega cuando el ticket está Reparado o No reparado."
                    : "Este ticket todavía no tiene factura."));
            return col;
        }

        // Detalle a cobrar
        DefaultTableModel m = UI.modelo("Concepto", "Cantidad", "Precio", "Importe");
        for (DetalleTicket.Linea l : d.lineas) {
            m.addRow(new Object[]{l.concepto, l.cantidad, UI.dinero(l.precio), UI.dinero(l.importe())});
        }
        JTable t = UI.tabla(m);
        JPanel det = new JPanel(new BorderLayout(0, 8));
        det.setOpaque(false);
        det.add(UI.scrollTabla(t, Math.min(260, 44 * d.lineas.size() + 40)), BorderLayout.CENTER);
        JLabel total = UI.etiqueta("TOTAL A COBRAR: " + UI.dinero(d.totalFactura) + "   (incluye ISV)", 19, true, UI.AZUL_MARINO);
        det.add(total, BorderLayout.SOUTH);
        col.add(UI.seccion("Detalle a cobrar", det));
        col.add(espacio());

        // Forma de pago
        JComboBox<ItemCombo> forma = UI.comboCatalogo(Catalogos.FORMAS_PAGO, "Seleccione la forma de pago...");
        UI.Cartas datosPago = new UI.Cartas();

        // Efectivo
        JTextField recibido = Entrada.monto(UI.campo());
        JLabel cambio = UI.etiqueta("Cambio: —", 17, true, UI.VERDE);
        recibido.getDocument().addDocumentListener(new DocumentListener() {
            private void calcular() {
                String s = recibido.getText().trim();
                if (!s.matches(TicketDAO.RE_MONTO)) {
                    cambio.setText("Cambio: —");
                    cambio.setForeground(UI.GRIS_MEDIO);
                    return;
                }
                BigDecimal dif = new BigDecimal(s).setScale(2, RoundingMode.HALF_UP).subtract(d.totalFactura);
                cambio.setText(dif.signum() < 0 ? "Faltan " + UI.dinero(dif.negate()) : "Cambio: " + UI.dinero(dif));
                cambio.setForeground(dif.signum() < 0 ? UI.ROJO : UI.VERDE);
            }

            @Override public void insertUpdate(DocumentEvent e) { calcular(); }
            @Override public void removeUpdate(DocumentEvent e) { calcular(); }
            @Override public void changedUpdate(DocumentEvent e) { calcular(); }
        });
        UI.Formulario fe = new UI.Formulario(2);
        fe.agregar("Monto recibido (L.) *", recibido).agregar(" ", cambio);

        // Tarjeta
        JComboBox<ItemCombo> tipoT = UI.combo();
        tipoT.addItem(new ItemCombo("", "Seleccione..."));
        tipoT.addItem(new ItemCombo("DEBITO", "Débito"));
        tipoT.addItem(new ItemCombo("CREDITO", "Crédito"));
        JComboBox<ItemCombo> marca = UI.combo();
        marca.addItem(new ItemCombo("", "Seleccione..."));
        for (String s : Catalogos.MARCAS_TARJETA) {
            marca.addItem(new ItemCombo(s, s));
        }
        JTextField u4 = Entrada.digitos(UI.campo(), 4);
        JTextField aut = Entrada.codigo(UI.campo(), 12);
        UI.Formulario ft = new UI.Formulario(2);
        ft.agregar("Tipo de tarjeta *", tipoT).agregar("Marca *", marca)
                .agregar("Últimos 4 dígitos *", u4).agregar("N.º de autorización del voucher *", aut);
        JPanel pt = new JPanel(new BorderLayout(0, 8));
        pt.setOpaque(false);
        pt.add(ft, BorderLayout.CENTER);
        pt.add(UI.ayuda("Nunca se guarda el número completo de la tarjeta ni su código de seguridad."), BorderLayout.SOUTH);

        // Transferencia
        JComboBox<ItemCombo> banco = UI.combo();
        banco.addItem(new ItemCombo("", "Seleccione el banco..."));
        for (String s : Catalogos.BANCOS) {
            banco.addItem(new ItemCombo(s, s));
        }
        JTextField ref = Entrada.codigo(UI.campo(), 20);
        UI.Formulario ftr = new UI.Formulario(2);
        ftr.agregar("Banco *", banco).agregar("Referencia o comprobante *", ref);

        JPanel vacio = new JPanel();
        vacio.setOpaque(false);
        datosPago.add(vacio, "");
        datosPago.add(fe, "EFECTIVO");
        datosPago.add(pt, "TARJETA");
        datosPago.add(ftr, "TRANSFERENCIA");
        forma.addActionListener(e -> datosPago.mostrar(UI.valor(forma)));

        UI.Formulario ff = new UI.Formulario(2);
        ff.agregar("Forma de pago *", forma);
        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        c.add(ff, BorderLayout.NORTH);
        c.add(datosPago, BorderLayout.CENTER);
        Cambios.vigilar(forma, recibido, tipoT, marca, u4, aut, banco, ref);
        c.add(UI.fila(UI.boton("Entregar equipo y emitir factura", Icono.Tipo.FACTURA, UI.EXITO, () -> {
            String fp = UI.valor(forma);
            Validador v = new Validador().eleccion(forma, "Seleccione la forma de pago.");
            if ("EFECTIVO".equals(fp)) {
                v.monto(recibido, "El monto recibido", true);
                if (recibido.getText().matches(TicketDAO.RE_MONTO)) {
                    v.regla(new BigDecimal(recibido.getText()).compareTo(d.totalFactura) >= 0, recibido,
                            "El monto recibido no alcanza para el total (" + UI.dinero(d.totalFactura) + ").");
                }
            } else if ("TARJETA".equals(fp)) {
                v.eleccion(tipoT, "Seleccione el tipo de tarjeta.").eleccion(marca, "Seleccione la marca de la tarjeta.")
                        .regla(u4.getText().matches("\\d{4}"), u4, "Escriba los últimos 4 dígitos de la tarjeta.")
                        .regla(aut.getText().trim().length() >= 4, aut, "Escriba el número de autorización del voucher (mínimo 4 caracteres).");
            } else if ("TRANSFERENCIA".equals(fp)) {
                v.eleccion(banco, "Seleccione el banco.")
                        .regla(ref.getText().trim().length() >= 4, ref, "Escriba la referencia de la transferencia (mínimo 4 caracteres).");
            }
            if (!v.ok(this)) {
                return;
            }
            Map<String, String> datos = new HashMap<>();
            datos.put("monto_recibido", recibido.getText());
            datos.put("tarjeta_tipo", UI.valor(tipoT));
            datos.put("tarjeta_marca", UI.valor(marca));
            datos.put("tarjeta_ultimos4", u4.getText());
            datos.put("autorizacion", aut.getText());
            datos.put("banco", UI.valor(banco));
            datos.put("referencia", ref.getText());
            if (!UI.confirmar(this, "¿Registrar la entrega y emitir la factura por " + UI.dinero(d.totalFactura) + "?")) {
                return;
            }
            try {
                int idf = dao.entregar(id, UI.valor(forma), datos, rol, uid);
                UI.info(this, "Equipo entregado y ticket cerrado. Se abrirá la factura " + Modelo.FacturaDAO.numero(idf) + ".");
                HojaFactura.mostrar(this, idf);
                recargar(P_ENTREGA);
            } catch (Exception ex) {
                UI.error(this, ex);
            }
        })), BorderLayout.SOUTH);
        col.add(UI.seccion("Cobro y entrega", c));
        return col;
    }

    // ===================== Historial =====================

    private JComponent tabHistorial() {
        DefaultTableModel m = UI.modelo("Fecha", "Estado", "Usuario", "Observación");
        for (Fila h : d.historial) {
            m.addRow(new Object[]{UI.fechaHora(h.fecha("fecha")), Catalogos.texto(Catalogos.ESTADOS, h.str("estado")),
                h.str("usuario"), h.texto("observacion", "—")});
        }
        JTable t = UI.tabla(m);
        UI.anchos(t, 140, 130, 160, 420);
        return UI.seccion("Recorrido de estados", UI.scrollTabla(t, Math.min(400, 44 * Math.max(1, d.historial.size()) + 40)));
    }

    // ===================== Ayudas =====================

    private static JPanel columna() {
        JPanel p = UI.columna();
        return p;
    }

    private static java.awt.Component espacio() {
        return javax.swing.Box.createVerticalStrut(16);
    }

    @SuppressWarnings("unused")
    private static Color color(String estado) {
        return UI.colorEtiqueta(Catalogos.texto(Catalogos.ESTADOS, estado));
    }
}
