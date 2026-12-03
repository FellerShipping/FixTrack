package Modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Tickets y todo su flujo: recepción, asignación, diagnóstico, presupuesto,
 * respuesta del cliente, reparación, entrega y factura. Las reglas son las mismas de la versión web.
 */
public class TicketDAO {

    public static final String RE_MONTO = "^\\d{1,8}(\\.\\d{1,2})?$";

    // ===================== Listas para los formularios =====================

    /** Listado de tickets con filtros. tecnico: "" = todos, "0" = sin asignar, o el id. */
    public List<Fila> listar(String estado, String prioridad, String tecnico, boolean soloMios, int uid) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT v.id_ticket, v.estado, v.prioridad, v.fecha_ingreso, v.cliente, "
                + "v.marca, v.modelo, v.tipo_servicio, v.tecnico FROM v_tickets_detalle v "
                + "JOIN tickets t ON t.id_ticket = v.id_ticket WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (estado != null && !estado.isEmpty()) {
            sql.append(" AND v.estado = ?");
            p.add(estado);
        }
        if (prioridad != null && !prioridad.isEmpty()) {
            sql.append(" AND v.prioridad = ?");
            p.add(prioridad);
        }
        if (soloMios) {   // el técnico solo ve lo suyo
            sql.append(" AND t.id_tecnico = ?");
            p.add(uid);
        } else if ("0".equals(tecnico)) {
            sql.append(" AND t.id_tecnico IS NULL");
        } else if (tecnico != null && !tecnico.isEmpty()) {
            sql.append(" AND t.id_tecnico = ?");
            p.add(Integer.parseInt(tecnico));
        }
        sql.append(" ORDER BY v.fecha_ingreso DESC");
        return BD.filas(sql.toString(), p.toArray());
    }

    /** Clientes activos que tienen al menos un equipo activo. */
    public List<ItemCombo> clientesConEquipos() throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT c.id_cliente, c.nombre FROM clientes c WHERE c.estado = 'ACTIVO' AND EXISTS "
                + "(SELECT 1 FROM equipos e WHERE e.id_cliente = c.id_cliente AND e.estado = 'ACTIVO') ORDER BY c.nombre")) {
            l.add(new ItemCombo(f.str("id_cliente"), f.str("nombre")));
        }
        return l;
    }

    public List<ItemCombo> equiposActivosDeCliente(int idCliente) throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT e.id_equipo, e.tipo, e.marca, e.modelo, e.numero_serie FROM equipos e "
                + "JOIN clientes c ON c.id_cliente = e.id_cliente WHERE e.id_cliente = ? AND e.estado = 'ACTIVO' "
                + "AND c.estado = 'ACTIVO' ORDER BY e.marca, e.modelo", idCliente)) {
            String serie = f.str("numero_serie");
            l.add(new ItemCombo(f.str("id_equipo"), Catalogos.texto(Catalogos.TIPOS_EQUIPO, f.str("tipo")) + " · "
                    + f.str("marca") + " " + f.str("modelo") + (serie == null ? "" : " (" + serie + ")")));
        }
        return l;
    }

    public List<ItemCombo> tiposServicio() throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT id_tipo_servicio, nombre FROM tipos_servicio WHERE estado = 'ACTIVO' ORDER BY nombre")) {
            l.add(new ItemCombo(f.str("id_tipo_servicio"), f.str("nombre")));
        }
        return l;
    }

    /** Técnicos (soloActivos = true para asignar; false para el filtro del listado). */
    public List<ItemCombo> tecnicos(boolean soloActivos) throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT u.id_usuario, u.nombre FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                + "WHERE r.nombre = 'TECNICO'" + (soloActivos ? " AND u.estado = 'ACTIVO'" : "") + " ORDER BY u.nombre")) {
            l.add(new ItemCombo(f.str("id_usuario"), f.str("nombre")));
        }
        return l;
    }

    // ===================== Crear y eliminar =====================

    public int crear(int idEquipo, int idTipoServicio, int idReceptor, String falla, String obs, String prioridad) throws Exception {
        StringBuilder err = new StringBuilder();
        if (idEquipo <= 0) err.append("• Seleccione el equipo.\n");
        if (idTipoServicio <= 0) err.append("• Seleccione el tipo de servicio.\n");
        if (!Catalogos.PRIORIDADES.containsKey(prioridad)) err.append("• Seleccione una prioridad válida.\n");
        if (falla == null || falla.isEmpty() || falla.length() > 1000) err.append("• La falla reportada es obligatoria (máximo 1000 caracteres).\n");
        if (obs != null && obs.length() > 1000) err.append("• Las observaciones no pueden pasar de 1000 caracteres.\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
        if (BD.escalar("SELECT COUNT(*) FROM equipos e JOIN clientes c ON c.id_cliente = e.id_cliente "
                + "WHERE e.id_equipo = ? AND e.estado = 'ACTIVO' AND c.estado = 'ACTIVO'", idEquipo) == 0) {
            throw new ReglaNegocio("El equipo no existe o está inactivo (o su cliente está inactivo).");
        }
        if (BD.escalar("SELECT COUNT(*) FROM tipos_servicio WHERE id_tipo_servicio = ? AND estado = 'ACTIVO'", idTipoServicio) == 0) {
            throw new ReglaNegocio("El tipo de servicio no es válido.");
        }
        return BD.transaccion(cn -> {
            int id = BD.insertar(cn, "INSERT INTO tickets (id_equipo, id_tipo_servicio, id_receptor, falla_reportada, "
                    + "observaciones_ingreso, prioridad) VALUES (?,?,?,?,?,?)", idEquipo, idTipoServicio, idReceptor,
                    falla, obs, prioridad);
            historial(cn, id, idReceptor, "RECIBIDO", "Equipo recibido en mostrador");
            return id;
        });
    }

    /** Solo se elimina un ticket que sigue en estado Recibido. */
    public void eliminar(int id) throws Exception {
        Fila r = BD.fila("SELECT estado FROM tickets WHERE id_ticket = ?", id);
        if (r == null) {
            throw new ReglaNegocio("Ticket no encontrado.");
        }
        if (!"RECIBIDO".equals(r.str("estado"))) {
            throw new ReglaNegocio("Solo se puede eliminar un ticket que sigue en estado Recibido.");
        }
        BD.transaccion(cn -> {
            BD.ejecutar(cn, "DELETE FROM historial_estados WHERE id_ticket = ?", id);
            BD.ejecutar(cn, "DELETE FROM tickets WHERE id_ticket = ?", id);
            return null;
        });
    }

    // ===================== Detalle =====================

    public DetalleTicket cargarDetalle(int id) throws Exception {
        try (Connection cn = BD.abrir()) {
            return cargarDetalle(cn, id);
        }
    }

    private DetalleTicket cargarDetalle(Connection cn, int id) throws Exception {
        Fila t = BD.fila(cn, "SELECT t.*, c.nombre AS cliente, c.identificacion, c.telefono, c.correo, e.tipo AS tipo_equipo, "
                + "e.marca, e.modelo, e.numero_serie, ts.nombre AS servicio, ur.nombre AS receptor, ut.nombre AS tecnico "
                + "FROM tickets t JOIN equipos e ON e.id_equipo = t.id_equipo JOIN clientes c ON c.id_cliente = e.id_cliente "
                + "JOIN tipos_servicio ts ON ts.id_tipo_servicio = t.id_tipo_servicio "
                + "JOIN usuarios ur ON ur.id_usuario = t.id_receptor LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico "
                + "WHERE t.id_ticket = ?", id);
        if (t == null) {
            return null;
        }
        DetalleTicket d = new DetalleTicket();
        d.t = t;
        d.diag = BD.fila(cn, "SELECT d.*, u.nombre AS tecnico, ua.nombre AS aprobador FROM diagnosticos d "
                + "JOIN usuarios u ON u.id_usuario = d.id_tecnico LEFT JOIN usuarios ua ON ua.id_usuario = d.id_usuario_aprobacion "
                + "WHERE d.id_ticket = ?", id);
        d.rep = BD.fila(cn, "SELECT rp.*, u.nombre AS tecnico FROM reparaciones rp JOIN usuarios u ON u.id_usuario = rp.id_tecnico "
                + "WHERE rp.id_ticket = ?", id);
        d.repDocumentada = d.rep != null && !Catalogos.TXT_PENDIENTE.equals(d.rep.str("trabajo_realizado"));
        d.usos = BD.filas(cn, "SELECT r.codigo, r.nombre, rr.cantidad, rr.costo_unitario, (rr.cantidad * rr.costo_unitario) AS subtotal "
                + "FROM repuestos_reparacion rr JOIN repuestos r ON r.id_repuesto = rr.id_repuesto WHERE rr.id_ticket = ? "
                + "ORDER BY r.nombre", id);
        d.costo = BD.fila(cn, "SELECT * FROM v_costo_ticket WHERE id_ticket = ?", id);
        if (d.costo == null) {
            d.costo = new Fila();
        }
        d.solicitudes = BD.filas(cn, "SELECT s.id_solicitud, s.cantidad, s.motivo, s.estado, s.fecha_solicitud, s.fecha_resolucion, "
                + "s.observacion_resolucion, r.codigo, r.nombre AS repuesto, us.nombre AS solicitante, ua.nombre AS autorizador "
                + "FROM solicitudes_repuesto s JOIN repuestos r ON r.id_repuesto = s.id_repuesto "
                + "JOIN usuarios us ON us.id_usuario = s.id_solicitante LEFT JOIN usuarios ua ON ua.id_usuario = s.id_autorizador "
                + "WHERE s.id_ticket = ? ORDER BY s.fecha_solicitud DESC", id);
        for (Fila s : d.solicitudes) {
            if ("PENDIENTE".equals(s.str("estado"))) {
                d.pendSol++;
            }
        }
        d.factura = BD.fila(cn, "SELECT f.*, u.nombre AS emitio FROM facturas f JOIN usuarios u ON u.id_usuario = f.id_usuario "
                + "WHERE f.id_ticket = ?", id);
        d.historial = BD.filas(cn, "SELECT h.estado, h.fecha, h.observacion, u.nombre AS usuario FROM historial_estados h "
                + "JOIN usuarios u ON u.id_usuario = h.id_usuario WHERE h.id_ticket = ? ORDER BY h.fecha, h.id_historial", id);

        d.presuRevision = d.diag == null ? BigDecimal.ZERO : d.diag.decimal("costo_revision");
        d.presuMano = d.diag == null ? BigDecimal.ZERO : d.diag.decimal("mano_obra_estimada");
        d.presuRepuestos = d.costo.decimal("costo_repuestos");
        d.presuTotal = d.presuRevision.add(d.presuMano).add(d.presuRepuestos);

        // Líneas de la factura: revisión + mano de obra aprobada + repuestos
        if (d.costo.decimal("costo_revision").signum() > 0) {
            d.lineas.add(new DetalleTicket.Linea("Revisión y diagnóstico", 1, d.costo.decimal("costo_revision")));
        }
        if (d.costo.decimal("mano_obra").signum() > 0) {
            d.lineas.add(new DetalleTicket.Linea("Mano de obra", 1, d.costo.decimal("mano_obra")));
        }
        for (Fila u : d.usos) {
            d.lineas.add(new DetalleTicket.Linea(u.str("nombre"), u.entero("cantidad"), u.decimal("costo_unitario")));
        }
        BigDecimal total = BigDecimal.ZERO;
        for (DetalleTicket.Linea l : d.lineas) {
            total = total.add(l.importe());
        }
        d.totalFactura = total.setScale(2, RoundingMode.HALF_UP);
        return d;
    }

    /** Datos para la orden (hoja) de ingreso. */
    public Ticket paraHojaIngreso(int id) throws Exception {
        DetalleTicket d = cargarDetalle(id);
        if (d == null) {
            return null;
        }
        Fila f = d.t;
        Ticket t = new Ticket();
        t.id = f.entero("id_ticket");
        t.cliente = f.str("cliente");
        t.identificacion = f.str("identificacion");
        t.telefono = f.str("telefono");
        t.correo = f.str("correo");
        t.tipoEquipo = f.str("tipo_equipo");
        t.serie = f.str("numero_serie");
        t.equipoDescripcion = f.str("marca") + " " + f.str("modelo");
        t.equipo = t.equipoDescripcion;
        t.tipoServicio = f.str("servicio");
        t.receptor = f.str("receptor");
        t.falla = f.str("falla_reportada");
        t.observaciones = f.str("observaciones_ingreso");
        t.prioridad = f.str("prioridad");
        t.estado = f.str("estado");
        t.fechaIngreso = f.fecha("fecha_ingreso").format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        return t;
    }

    // ===================== Permisos sobre un ticket =====================

    /** Administrador gestiona todos; el técnico solo los que tiene asignados. */
    public static boolean puedeGestionar(DetalleTicket d, String rol, int uid) {
        if (d == null) {
            return false;
        }
        if ("ADMINISTRADOR".equals(rol)) {
            return Util.Permisos.puede("tickets", 'E');
        }
        if ("TECNICO".equals(rol)) {
            Integer tec = d.idTecnico();
            return Util.Permisos.puede("tickets", 'G') && tec != null && tec == uid;
        }
        return false;
    }

    /** Recarga el ticket y comprueba que el usuario puede verlo. */
    private DetalleTicket exigir(Connection cn, int id, String rol, int uid) throws Exception {
        DetalleTicket d = cargarDetalle(cn, id);
        if (d == null || ("TECNICO".equals(rol) && (d.idTecnico() == null || d.idTecnico() != uid))) {
            throw new ReglaNegocio("Ticket no encontrado o sin acceso.");
        }
        return d;
    }

    // ===================== Acciones del flujo =====================

    /** El administrador asigna (o cambia) el técnico. Si el ticket estaba Recibido pasa a En diagnóstico. */
    public void asignar(int id, int idTecnico, String rol, int uid) throws Exception {
        BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!"ADMINISTRADOR".equals(rol) || !puedeGestionar(d, rol, uid)) {
                throw new ReglaNegocio("Acción no permitida.");
            }
            if ("ENTREGADO".equals(d.estado())) {
                throw new ReglaNegocio("Un ticket entregado no se puede modificar.");
            }
            if (BD.escalar(cn, "SELECT COUNT(*) FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                    + "WHERE u.id_usuario = ? AND r.nombre = 'TECNICO' AND u.estado = 'ACTIVO'", idTecnico) == 0) {
                throw new ReglaNegocio("Seleccione un técnico válido.");
            }
            BD.ejecutar(cn, "UPDATE tickets SET id_tecnico = ? WHERE id_ticket = ?", idTecnico, id);
            if ("RECIBIDO".equals(d.estado())) {
                BD.ejecutar(cn, "UPDATE tickets SET estado = 'EN_DIAGNOSTICO' WHERE id_ticket = ?", id);
                historial(cn, id, uid, "EN_DIAGNOSTICO", "Técnico asignado");
            }
            return null;
        });
    }

    /** Estados a los que se puede pasar desde la pestaña Resumen (la entrega y la aprobación van aparte). */
    public static List<String> opcionesEstado(DetalleTicket d, boolean puedeGest) {
        List<String> op = new ArrayList<>();
        if (!puedeGest || d.idTecnico() == null) {
            return op;
        }
        for (String s : Catalogos.SIGUIENTES.getOrDefault(d.estado(), new ArrayList<>())) {
            if ("ENTREGADO".equals(s)) continue;                         // la entrega va en su pestaña
            if (d.enDiagnostico() && "EN_REPARACION".equals(s)) continue; // pasa sola cuando el cliente aprueba
            op.add(s);
        }
        return op;
    }

    public void cambiarEstado(int id, String nuevo, String obs, String rol, int uid) throws Exception {
        BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!puedeGestionar(d, rol, uid)) {
                throw new ReglaNegocio("Acción no permitida.");
            }
            String o = BD.nulo(obs);
            if (d.idTecnico() == null) throw new ReglaNegocio("Asigne un técnico antes de cambiar el estado.");
            if ("ENTREGADO".equals(nuevo)) throw new ReglaNegocio("La entrega se registra en la pestaña Entrega y factura.");
            if (!Catalogos.SIGUIENTES.getOrDefault(d.estado(), new ArrayList<>()).contains(nuevo))
                throw new ReglaNegocio("Ese cambio de estado no está permitido.");
            if (o != null && o.length() > 250) throw new ReglaNegocio("La observación no puede pasar de 250 caracteres.");
            if (d.enDiagnostico()) {
                if (d.diag == null) throw new ReglaNegocio("Registre el diagnóstico antes de continuar.");
                if ("EN_REPARACION".equals(nuevo) && !"APROBADO".equals(d.diag.str("aprobacion")))
                    throw new ReglaNegocio("La reparación inicia cuando el cliente aprueba el presupuesto.");
            } else if ("EN_REPARACION".equals(d.estado())) {
                if (!d.repDocumentada) throw new ReglaNegocio("Registre el trabajo realizado (pestaña Reparación) antes de cerrar la reparación.");
                if (d.pendSol > 0) throw new ReglaNegocio("Hay " + d.pendSol + " solicitud(es) de repuestos pendiente(s). Resuélvalas antes de cerrar.");
            }
            boolean cierra = "REPARADO".equals(nuevo) || "NO_REPARADO".equals(nuevo);
            BD.ejecutar(cn, "UPDATE tickets SET estado = ?" + (cierra ? ", fecha_finalizacion = NOW()" : "")
                    + " WHERE id_ticket = ?", nuevo, id);
            if ("NO_REPARADO".equals(nuevo) && d.enDiagnostico()) {   // no se llegó a reparar: los repuestos vuelven
                int n = devolverRepuestos(cn, id, uid);
                if (n > 0) {
                    o = recortar(((o == null ? "" : o) + " Se devolvieron " + n + " repuesto(s) al inventario.").trim(), 250);
                }
            }
            historial(cn, id, uid, nuevo, o);
            return null;
        });
    }

    public void guardarDiagnostico(int id, String descripcion, String repuestos, String costoRevision,
                                   String manoObra, String rol, int uid) throws Exception {
        BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            boolean puedeDiag = puedeGestionar(d, rol, uid) && d.idTecnico() != null && d.enDiagnostico()
                    && (d.diag == null || d.pendienteRespuesta());
            if (!puedeDiag) {
                throw new ReglaNegocio("El diagnóstico solo se edita con técnico asignado, en estado En diagnóstico "
                        + "y antes de que el cliente responda.");
            }
            StringBuilder err = new StringBuilder();
            String desc = descripcion == null ? "" : descripcion.trim();
            String req = BD.nulo(repuestos);
            if (desc.isEmpty() || desc.length() > 2000) err.append("• La descripción del diagnóstico es obligatoria (máximo 2000 caracteres).\n");
            if (req != null && req.length() > 1000) err.append("• Los repuestos requeridos no pueden pasar de 1000 caracteres.\n");
            if (!costoRevision.trim().matches(RE_MONTO)) err.append("• El costo de revisión debe ser un monto válido (ej. 150.00, con punto decimal).\n");
            if (!manoObra.trim().matches(RE_MONTO)) err.append("• La mano de obra debe ser un monto válido (ej. 250.00, con punto decimal; use 0 si no aplica).\n");
            if (err.length() > 0) {
                throw new ReglaNegocio(err.toString().trim());
            }
            BD.ejecutar(cn, "INSERT INTO diagnosticos (id_ticket, id_tecnico, descripcion, repuestos_requeridos, costo_revision, "
                    + "mano_obra_estimada) VALUES (?,?,?,?,?,?) ON DUPLICATE KEY UPDATE descripcion = VALUES(descripcion), "
                    + "repuestos_requeridos = VALUES(repuestos_requeridos), costo_revision = VALUES(costo_revision), "
                    + "mano_obra_estimada = VALUES(mano_obra_estimada), fecha_presupuesto = NULL",
                    id, d.idTecnico(), desc, req, new BigDecimal(costoRevision.trim()), new BigDecimal(manoObra.trim()));
            return null;
        });
    }

    /** Admin o recepción generan la hoja de presupuesto: fija el costo estimado del ticket. */
    public void generarPresupuesto(int id, String rol, int uid) throws Exception {
        BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!Util.Permisos.puede("tickets", 'P')) throw new ReglaNegocio("Acción no permitida.");
            if (!(d.enDiagnostico() && d.pendienteRespuesta())) throw new ReglaNegocio("No se puede generar el presupuesto en este momento.");
            if (d.pendSol > 0) throw new ReglaNegocio("Hay " + d.pendSol + " solicitud(es) de repuestos pendiente(s): el total puede cambiar. Resuélvalas primero.");
            BD.ejecutar(cn, "UPDATE diagnosticos SET fecha_presupuesto = NOW() WHERE id_ticket = ?", id);
            BD.ejecutar(cn, "UPDATE tickets SET costo_estimado = ? WHERE id_ticket = ?", d.presuTotal.setScale(2, RoundingMode.HALF_UP), id);
            return null;
        });
    }

    /** Registra si el cliente aprobó o no el presupuesto. */
    public String registrarRespuesta(int id, boolean aprobar, String medio, String obs, String rol, int uid) throws Exception {
        return BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!Util.Permisos.puede("tickets", 'P')) throw new ReglaNegocio("Acción no permitida.");
            String o = BD.nulo(obs);
            boolean puedeResp = d.enDiagnostico() && d.pendienteRespuesta() && d.hojaPresupuesto()
                    && !d.presupuestoCambio() && d.pendSol == 0;
            if (!puedeResp) throw new ReglaNegocio("No se puede registrar la respuesta ahora: el presupuesto debe estar generado, sin cambios y sin solicitudes de repuestos pendientes.");
            if (!Catalogos.MEDIOS.contains(medio)) throw new ReglaNegocio("Seleccione el medio por el que respondió el cliente.");
            if (o != null && o.length() > 200) throw new ReglaNegocio("La observación no puede pasar de 200 caracteres.");

            BD.ejecutar(cn, "UPDATE diagnosticos SET aprobacion = ?, fecha_aprobacion = NOW(), medio_aprobacion = ?, "
                    + "observacion_aprobacion = ?, id_usuario_aprobacion = ? WHERE id_ticket = ?",
                    aprobar ? "APROBADO" : "RECHAZADO", medio, o, uid, id);
            if (aprobar) {
                BD.ejecutar(cn, "INSERT INTO reparaciones (id_ticket, id_tecnico, trabajo_realizado, mano_obra) VALUES (?,?,?,?) "
                        + "ON DUPLICATE KEY UPDATE mano_obra = VALUES(mano_obra), fecha_inicio = NOW()",
                        id, d.idTecnico(), Catalogos.TXT_PENDIENTE, d.presuMano);
                BD.ejecutar(cn, "UPDATE tickets SET estado = 'EN_REPARACION' WHERE id_ticket = ?", id);
                historial(cn, id, uid, "EN_REPARACION", recortar("Presupuesto aprobado por el cliente (" + medio + ")"
                        + (o != null ? ": " + o : ""), 250));
                return "Presupuesto aprobado. El ticket pasó a En reparación y ya está disponible para el técnico.";
            }
            int n = devolverRepuestos(cn, id, uid);
            BD.ejecutar(cn, "UPDATE tickets SET estado = 'NO_REPARADO', fecha_finalizacion = NOW() WHERE id_ticket = ?", id);
            historial(cn, id, uid, "NO_REPARADO", recortar("Cliente no aprobó el presupuesto (" + medio + ")"
                    + (n > 0 ? ". Se devolvieron " + n + " repuesto(s) al inventario" : "") + (o != null ? ": " + o : ""), 250));
            return "Respuesta registrada: el cliente no aprobó. El ticket pasó a No reparado"
                    + (n > 0 ? " y se devolvieron " + n + " repuesto(s) al inventario." : ".");
        });
    }

    /** resultado: "" = solo guardar el avance, "REPARADO" o "NO_REPARADO" = guardar y cerrar. */
    public void guardarReparacion(int id, String trabajo, String resultado, String rol, int uid) throws Exception {
        BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!(puedeGestionar(d, rol, uid) && "EN_REPARACION".equals(d.estado()))) {
                throw new ReglaNegocio("El trabajo realizado solo se registra mientras el ticket está En reparación.");
            }
            String tr = trabajo == null ? "" : trabajo.trim();
            StringBuilder err = new StringBuilder();
            if (tr.isEmpty() || tr.length() > 2000) err.append("• El trabajo realizado es obligatorio (máximo 2000 caracteres).\n");
            if (Catalogos.TXT_PENDIENTE.equals(tr)) err.append("• Describa el trabajo realizado con sus propias palabras.\n");
            if (!resultado.isEmpty() && !"REPARADO".equals(resultado) && !"NO_REPARADO".equals(resultado)) err.append("• Opción de cierre no válida.\n");
            if (!resultado.isEmpty() && d.pendSol > 0) err.append("• Hay " + d.pendSol + " solicitud(es) de repuestos pendiente(s). Resuélvalas antes de cerrar la reparación o guarde solo el avance.\n");
            if (err.length() > 0) {
                throw new ReglaNegocio(err.toString().trim());
            }
            BD.ejecutar(cn, "INSERT INTO reparaciones (id_ticket, id_tecnico, trabajo_realizado) VALUES (?,?,?) "
                    + "ON DUPLICATE KEY UPDATE trabajo_realizado = VALUES(trabajo_realizado)", id, d.idTecnico(), tr);
            if (!resultado.isEmpty()) {
                BD.ejecutar(cn, "UPDATE tickets SET estado = ?, fecha_finalizacion = NOW() WHERE id_ticket = ?", resultado, id);
                historial(cn, id, uid, resultado, "REPARADO".equals(resultado) ? "Reparación finalizada" : "No es posible reparar el equipo");
            }
            return null;
        });
    }

    /**
     * Entrega el equipo: cobra, genera la factura con su detalle y cierra el ticket.
     * datosPago: monto_recibido | tarjeta_tipo, tarjeta_marca, tarjeta_ultimos4, autorizacion | banco, referencia
     * @return id de la factura
     */
    public int entregar(int id, String forma, Map<String, String> datosPago, String rol, int uid) throws Exception {
        return BD.transaccion(cn -> {
            DetalleTicket d = exigir(cn, id, rol, uid);
            if (!Util.Permisos.puede("tickets", 'X')) throw new ReglaNegocio("Acción no permitida.");
            boolean puedeEntrega = ("REPARADO".equals(d.estado()) || "NO_REPARADO".equals(d.estado())) && d.factura == null;
            if (!puedeEntrega) throw new ReglaNegocio("Este ticket no se puede entregar ahora (debe estar Reparado o No reparado y sin factura).");
            if (d.totalFactura.signum() <= 0) throw new ReglaNegocio("El total a cobrar es L. 0.00. Revise los costos del ticket.");

            Fila pg = Pagos.validar(cn, forma, d.totalFactura, datosPago);
            BigDecimal base = d.totalFactura.divide(BigDecimal.valueOf(1 + Catalogos.TASA_ISV), 2, RoundingMode.HALF_UP);
            BigDecimal isv = d.totalFactura.subtract(base);
            int idf = BD.insertar(cn, "INSERT INTO facturas (id_ticket, id_usuario, cliente_nombre, cliente_identificacion, forma_pago, "
                    + "subtotal, isv, total, monto_recibido, cambio, tarjeta_tipo, tarjeta_marca, tarjeta_ultimos4, autorizacion, "
                    + "banco, referencia) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    id, uid, d.t.str("cliente"), BD.nulo(d.t.str("identificacion")), forma, base, isv, d.totalFactura,
                    pg.get("monto_recibido"), pg.get("cambio"), pg.get("tarjeta_tipo"), pg.get("tarjeta_marca"),
                    pg.get("tarjeta_ultimos4"), pg.get("autorizacion"), pg.get("banco"), pg.get("referencia"));
            for (DetalleTicket.Linea l : d.lineas) {
                BD.ejecutar(cn, "INSERT INTO factura_detalle (id_factura, concepto, cantidad, precio_unitario, total) VALUES (?,?,?,?,?)",
                        idf, l.concepto, l.cantidad, l.precio.setScale(2, RoundingMode.HALF_UP),
                        l.importe().setScale(2, RoundingMode.HALF_UP));
            }
            BD.ejecutar(cn, "UPDATE tickets SET estado = 'ENTREGADO', fecha_entrega = NOW() WHERE id_ticket = ?", id);
            String det = "TARJETA".equals(forma) ? " " + pg.str("tarjeta_marca") + " •••• " + pg.str("tarjeta_ultimos4")
                    : ("TRANSFERENCIA".equals(forma) ? " " + pg.str("banco") + " ref. " + pg.str("referencia") : "");
            historial(cn, id, uid, "ENTREGADO", recortar("Equipo entregado al cliente. Factura " + FacturaDAO.numero(idf)
                    + " (" + Catalogos.FORMAS_PAGO.get(forma) + det + ")", 250));
            return idf;
        });
    }

    // ===================== Ayudas =====================

    /** Devuelve al inventario los repuestos de un ticket que no se repara (queda la salida y la entrada en el historial). */
    static int devolverRepuestos(Connection cn, int ticket, int usuario) throws Exception {
        List<Fila> usos = BD.filas(cn, "SELECT id_uso, id_repuesto, cantidad FROM repuestos_reparacion WHERE id_ticket = ? FOR UPDATE", ticket);
        for (Fila u : usos) {
            int uso = u.entero("id_uso");
            BD.ejecutar(cn, "UPDATE movimientos_inventario SET id_uso = NULL WHERE id_uso = ?", uso);
            BD.ejecutar(cn, "DELETE FROM repuestos_reparacion WHERE id_uso = ?", uso);
            BD.ejecutar(cn, "INSERT INTO movimientos_inventario (id_repuesto, id_usuario, tipo, cantidad, observacion) "
                    + "VALUES (?,?,'ENTRADA',?,?)", u.entero("id_repuesto"), usuario, u.entero("cantidad"),
                    "Devolución al inventario: el equipo no se repara (ticket #" + ticket + ")");
        }
        return usos.size();
    }

    static void historial(Connection cn, int ticket, int usuario, String estado, String obs) throws Exception {
        BD.ejecutar(cn, "INSERT INTO historial_estados (id_ticket, id_usuario, estado, observacion) VALUES (?,?,?,?)",
                ticket, usuario, estado, obs);
    }

    static String recortar(String s, int max) {
        return s.length() > max ? s.substring(0, max) : s;
    }
}
