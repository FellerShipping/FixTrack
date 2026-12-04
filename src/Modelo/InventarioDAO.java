package Modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Inventario de repuestos: catálogo, existencias (vista v_stock), movimientos
 * y solicitudes de repuestos de los técnicos.
 */
public class InventarioDAO {

    private static final String RE_ENTERO = "^[1-9]\\d{0,5}$";

    // ===================== Repuestos =====================

    /** situacion: "" | ok | bajo | agotado ; estado: "" | ACTIVO | INACTIVO */
    public List<Fila> repuestos(String situacion, String estado) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT s.id_repuesto, s.codigo, s.nombre, s.stock_minimo, s.existencia, "
                + "r.costo_referencia, r.estado FROM v_stock s JOIN repuestos r ON r.id_repuesto = s.id_repuesto WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if ("ok".equals(situacion)) sql.append(" AND s.existencia > s.stock_minimo");
        if ("bajo".equals(situacion)) sql.append(" AND s.existencia > 0 AND s.existencia <= s.stock_minimo");
        if ("agotado".equals(situacion)) sql.append(" AND s.existencia <= 0");
        if (estado != null && !estado.isEmpty()) {
            sql.append(" AND r.estado = ?");
            p.add(estado);
        }
        sql.append(" ORDER BY s.nombre");
        return BD.filas(sql.toString(), p.toArray());
    }

    /** Repuestos activos con su existencia, para los desplegables. */
    public List<ItemCombo> repuestosActivos() throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT s.id_repuesto, s.codigo, s.nombre, s.existencia FROM v_stock s "
                + "JOIN repuestos r ON r.id_repuesto = s.id_repuesto WHERE r.estado = 'ACTIVO' ORDER BY s.nombre")) {
            l.add(new ItemCombo(f.str("id_repuesto"), f.str("codigo") + " — " + f.str("nombre")
                    + "  (existencia: " + f.entero("existencia") + ")"));
        }
        return l;
    }

    public Fila repuesto(int id) throws Exception {
        return BD.fila("SELECT r.id_repuesto, r.codigo, r.nombre, r.costo_referencia, r.stock_minimo, r.estado, s.existencia "
                + "FROM repuestos r JOIN v_stock s ON s.id_repuesto = r.id_repuesto WHERE r.id_repuesto = ?", id);
    }

    /** "Disponible", "Stock bajo" o "Agotado". */
    public static String situacion(int existencia, int minimo) {
        if (existencia <= 0) return "Agotado";
        if (existencia <= minimo) return "Stock bajo";
        return "Disponible";
    }

    private void validarRepuesto(String nombre, String costo, String minimo, String inicial, boolean crear) throws ReglaNegocio {
        StringBuilder err = new StringBuilder();
        if (nombre.length() > 100 || !nombre.matches(Util.Formatos.RE_TEXTO_GENERAL) || !Util.Formatos.textoRazonable(nombre, 3))
            err.append("• El nombre es obligatorio (al menos 3 letras, sin repetir la misma tecla; máximo 100 caracteres).\n");
        if (!costo.matches(TicketDAO.RE_MONTO) || new BigDecimal(costo).signum() <= 0)
            err.append("• El costo de referencia debe ser un monto mayor que 0 (ej. 850.00, con punto decimal).\n");
        if (!minimo.matches(RE_ENTERO)) err.append("• El stock mínimo debe ser un número entero de 1 o más.\n");
        if (crear && !inicial.isEmpty() && !inicial.matches(RE_ENTERO)) err.append("• La existencia inicial debe ser un entero mayor que 0 (o déjela vacía).\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
    }

    /** Crea el repuesto con código automático REP-001, REP-002... y una entrada inicial opcional. @return el código */
    public String crearRepuesto(String nombre, String costo, String minimo, String inicial, int uid) throws Exception {
        String n = nombre.trim(), c = costo.trim(), m = minimo.trim(), i = inicial.trim();
        validarRepuesto(n, c, m, i, true);
        return BD.transaccion(cn -> {
            long sig = BD.escalar(cn, "SELECT COALESCE(MAX(CAST(SUBSTRING(codigo, 5) AS UNSIGNED)), 0) + 1 FROM repuestos "
                    + "WHERE codigo REGEXP '^REP-[0-9]+$'");
            String codigo = "REP-" + String.format("%03d", sig);
            int id = BD.insertar(cn, "INSERT INTO repuestos (codigo, nombre, costo_referencia, stock_minimo) VALUES (?,?,?,?)",
                    codigo, n, new BigDecimal(c).setScale(2, RoundingMode.HALF_UP), Integer.parseInt(m));
            if (!i.isEmpty()) {
                BD.ejecutar(cn, "INSERT INTO movimientos_inventario (id_repuesto, id_usuario, tipo, cantidad, observacion) "
                        + "VALUES (?, ?, 'ENTRADA', ?, 'Existencia inicial al registrar el repuesto')", id, uid, Integer.parseInt(i));
            }
            return codigo;
        });
    }

    /** El código nunca cambia. */
    public void editarRepuesto(int id, String nombre, String costo, String minimo) throws Exception {
        String n = nombre.trim(), c = costo.trim(), m = minimo.trim();
        validarRepuesto(n, c, m, "", false);
        BD.ejecutar("UPDATE repuestos SET nombre = ?, costo_referencia = ?, stock_minimo = ? WHERE id_repuesto = ?",
                n, new BigDecimal(c).setScale(2, RoundingMode.HALF_UP), Integer.parseInt(m), id);
    }

    public void cambiarEstadoRepuesto(int id, boolean activar) throws Exception {
        if (!activar) {
            long pend = BD.escalar("SELECT COUNT(*) FROM solicitudes_repuesto WHERE id_repuesto = ? AND estado = 'PENDIENTE'", id);
            if (pend > 0) {
                throw new ReglaNegocio("No se puede desactivar: el repuesto tiene " + pend + " solicitud(es) pendiente(s).");
            }
        }
        BD.ejecutar("UPDATE repuestos SET estado = ? WHERE id_repuesto = ?", activar ? "ACTIVO" : "INACTIVO", id);
    }

    // ===================== Movimientos =====================

    public void registrarMovimiento(int idRepuesto, String tipo, String cantidad, String observacion, int uid) throws Exception {
        String obs = observacion == null ? "" : observacion.trim();
        StringBuilder err = new StringBuilder();
        if (idRepuesto <= 0) err.append("• Seleccione el repuesto.\n");
        if (!Catalogos.TIPOS_MOVIMIENTO.containsKey(tipo)) err.append("• Seleccione un tipo de movimiento válido.\n");
        if (!cantidad.trim().matches(RE_ENTERO)) err.append("• La cantidad debe ser un entero mayor que 0.\n");
        if (obs.length() > 250) err.append("• La observación no puede pasar de 250 caracteres.\n");
        if (!"ENTRADA".equals(tipo) && obs.length() < 5) err.append("• Para una salida o un ajuste, indique el motivo (mínimo 5 caracteres).\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
        int cant = Integer.parseInt(cantidad.trim());
        BD.transaccion(cn -> {
            Fila lock = BD.fila(cn, "SELECT estado FROM repuestos WHERE id_repuesto = ? FOR UPDATE", idRepuesto);   // evita que dos usuarios resten a la vez
            if (lock == null || !"ACTIVO".equals(lock.str("estado"))) {
                throw new ReglaNegocio("El repuesto no existe o está inactivo.");
            }
            long ex = existencia(cn, idRepuesto);
            if (("SALIDA".equals(tipo) || "AJUSTE_NEGATIVO".equals(tipo)) && ex < cant) {
                throw new ReglaNegocio("No hay existencia suficiente para ese movimiento (hay " + ex + ").");
            }
            BD.ejecutar(cn, "INSERT INTO movimientos_inventario (id_repuesto, id_usuario, tipo, cantidad, observacion) VALUES (?,?,?,?,?)",
                    idRepuesto, uid, tipo, cant, BD.nulo(obs));
            return null;
        });
    }

    /** Historial con filtros. desde / hasta en formato AAAA-MM-DD (o vacío). */
    public List<Fila> movimientos(String tipo, String idUsuario, String desde, String hasta) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT m.fecha, r.codigo, r.nombre AS repuesto, m.tipo, m.cantidad, "
                + "u.nombre AS usuario, m.observacion FROM movimientos_inventario m "
                + "JOIN repuestos r ON r.id_repuesto = m.id_repuesto JOIN usuarios u ON u.id_usuario = m.id_usuario WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (tipo != null && !tipo.isEmpty()) { sql.append(" AND m.tipo = ?"); p.add(tipo); }
        if (idUsuario != null && !idUsuario.isEmpty()) { sql.append(" AND m.id_usuario = ?"); p.add(Integer.parseInt(idUsuario)); }
        if (desde != null && !desde.isEmpty()) { sql.append(" AND DATE(m.fecha) >= ?"); p.add(desde); }
        if (hasta != null && !hasta.isEmpty()) { sql.append(" AND DATE(m.fecha) <= ?"); p.add(hasta); }
        sql.append(" ORDER BY m.fecha DESC, m.id_movimiento DESC LIMIT 500");
        return BD.filas(sql.toString(), p.toArray());
    }

    public List<ItemCombo> usuariosConMovimientos() throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT DISTINCT u.id_usuario, u.nombre FROM movimientos_inventario m "
                + "JOIN usuarios u ON u.id_usuario = m.id_usuario ORDER BY u.nombre")) {
            l.add(new ItemCombo(f.str("id_usuario"), f.str("nombre")));
        }
        return l;
    }

    private static long existencia(Connection cn, int idRepuesto) throws Exception {
        return BD.escalar(cn, "SELECT existencia FROM v_stock WHERE id_repuesto = ?", idRepuesto);
    }

    // ===================== Solicitudes de repuestos =====================

    /** Listado. Si soloDe > 0, solo las del técnico con ese id. estado: "" o PENDIENTE / AUTORIZADA / RECHAZADA. */
    public List<Fila> solicitudes(int soloDe, String estado) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT s.id_solicitud, s.id_ticket, s.cantidad, s.motivo, s.estado, s.fecha_solicitud, "
                + "s.fecha_resolucion, s.observacion_resolucion, r.codigo, r.nombre AS repuesto, vs.existencia, "
                + "us.nombre AS solicitante, ua.nombre AS autorizador, c.nombre AS cliente, e.marca, e.modelo "
                + "FROM solicitudes_repuesto s JOIN repuestos r ON r.id_repuesto = s.id_repuesto "
                + "JOIN v_stock vs ON vs.id_repuesto = s.id_repuesto "
                + "JOIN usuarios us ON us.id_usuario = s.id_solicitante LEFT JOIN usuarios ua ON ua.id_usuario = s.id_autorizador "
                + "JOIN tickets t ON t.id_ticket = s.id_ticket JOIN equipos e ON e.id_equipo = t.id_equipo "
                + "JOIN clientes c ON c.id_cliente = e.id_cliente WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (soloDe > 0) { sql.append(" AND s.id_solicitante = ?"); p.add(soloDe); }
        if (estado != null && !estado.isEmpty()) { sql.append(" AND s.estado = ?"); p.add(estado); }
        sql.append(" ORDER BY FIELD(s.estado, 'PENDIENTE', 'AUTORIZADA', 'RECHAZADA'), s.fecha_solicitud DESC");
        return BD.filas(sql.toString(), p.toArray());
    }

    /** Tickets del técnico en los que puede pedir repuestos. */
    public List<ItemCombo> ticketsParaSolicitar(int uid) throws Exception {
        List<ItemCombo> l = new ArrayList<>();
        for (Fila f : BD.filas("SELECT t.id_ticket, c.nombre AS cliente, e.marca, e.modelo FROM tickets t "
                + "JOIN equipos e ON e.id_equipo = t.id_equipo JOIN clientes c ON c.id_cliente = e.id_cliente "
                + "WHERE t.id_tecnico = ? AND t.estado IN ('EN_DIAGNOSTICO','EN_REPARACION') ORDER BY t.id_ticket", uid)) {
            l.add(new ItemCombo(f.str("id_ticket"), "#" + String.format("%04d", f.entero("id_ticket")) + " — "
                    + f.str("cliente") + " · " + f.str("marca") + " " + f.str("modelo")));
        }
        return l;
    }

    /** El técnico pide un repuesto para uno de sus tickets. */
    public String solicitar(int uid, int idTicket, int idRepuesto, String cantidad, String motivo) throws Exception {
        String mot = BD.nulo(motivo);
        if (idTicket <= 0) throw new ReglaNegocio("Seleccione el ticket.");
        if (idRepuesto <= 0) throw new ReglaNegocio("Seleccione el repuesto.");
        if (cantidad == null || !cantidad.trim().matches("^[1-9]\\d{0,3}$")) throw new ReglaNegocio("La cantidad debe ser un entero mayor que 0.");
        if (mot != null && mot.length() > 250) throw new ReglaNegocio("El motivo no puede pasar de 250 caracteres.");
        int cant = Integer.parseInt(cantidad.trim());
        if (BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_ticket = ? AND id_tecnico = ? AND estado IN ('EN_DIAGNOSTICO','EN_REPARACION')",
                idTicket, uid) == 0) {
            throw new ReglaNegocio("Ese ticket no está asignado a usted o ya no está en diagnóstico/reparación.");
        }
        Fila rp = BD.fila("SELECT s.existencia FROM v_stock s JOIN repuestos r ON r.id_repuesto = s.id_repuesto "
                + "WHERE s.id_repuesto = ? AND r.estado = 'ACTIVO'", idRepuesto);
        if (rp == null) throw new ReglaNegocio("El repuesto no existe o está inactivo.");
        if (rp.entero("existencia") < cant) throw new ReglaNegocio("Existencia insuficiente: solo hay " + rp.entero("existencia") + " unidad(es) disponible(s).");
        BD.ejecutar("INSERT INTO solicitudes_repuesto (id_ticket, id_repuesto, id_solicitante, cantidad, motivo) VALUES (?,?,?,?,?)",
                idTicket, idRepuesto, uid, cant, mot);
        return "Solicitud enviada. Queda pendiente de autorización del administrador.";
    }

    /**
     * El administrador autoriza (y el repuesto sale del inventario) o rechaza una solicitud pendiente.
     * Si ticket != null, la solicitud debe ser de ese ticket.
     */
    public String resolver(int uid, int idSolicitud, boolean autorizar, String observacion, Integer ticket) throws Exception {
        String obs = BD.nulo(observacion);
        if (obs != null && obs.length() > 250) throw new ReglaNegocio("La observación no puede pasar de 250 caracteres.");
        return BD.transaccion(cn -> {
            Fila s = BD.fila(cn, "SELECT * FROM solicitudes_repuesto WHERE id_solicitud = ? FOR UPDATE", idSolicitud);
            if (s == null || !"PENDIENTE".equals(s.str("estado")) || (ticket != null && s.entero("id_ticket") != ticket)) {
                throw new ReglaNegocio("La solicitud no existe o ya fue resuelta.");
            }
            if (!autorizar) {
                if (obs == null || obs.length() < 3) {
                    throw new ReglaNegocio("Para rechazar, escriba el motivo en la observación.");
                }
                BD.ejecutar(cn, "UPDATE solicitudes_repuesto SET estado = 'RECHAZADA', id_autorizador = ?, fecha_resolucion = NOW(), "
                        + "observacion_resolucion = ? WHERE id_solicitud = ?", uid, obs, idSolicitud);
                return "Solicitud rechazada.";
            }
            int idr = s.entero("id_repuesto");
            int cant = s.entero("cantidad");
            int idt = s.entero("id_ticket");
            BD.filas(cn, "SELECT id_repuesto FROM repuestos WHERE id_repuesto = ? FOR UPDATE", idr);   // bloquea el repuesto
            long ex = existencia(cn, idr);
            if (ex < cant) {
                throw new ReglaNegocio("Existencia insuficiente: hay " + ex + " y se solicitan " + cant
                        + ". Registre una entrada en Inventario o rechace la solicitud.");
            }
            Fila tk = BD.fila(cn, "SELECT id_tecnico, estado FROM tickets WHERE id_ticket = ?", idt);
            if (tk == null || !("EN_DIAGNOSTICO".equals(tk.str("estado")) || "EN_REPARACION".equals(tk.str("estado")))) {
                throw new ReglaNegocio("El ticket ya no está en diagnóstico ni en reparación.");
            }
            // La reparación debe existir (repuestos_reparacion depende de ella); si aún no, se abre en proceso
            int tec = tk.esNulo("id_tecnico") ? s.entero("id_solicitante") : tk.entero("id_tecnico");
            BD.ejecutar(cn, "INSERT IGNORE INTO reparaciones (id_ticket, id_tecnico, trabajo_realizado, mano_obra) VALUES (?, ?, ?, 0)",
                    idt, tec, Catalogos.TXT_PENDIENTE);
            BigDecimal costo = BD.decimal(cn, "SELECT costo_referencia FROM repuestos WHERE id_repuesto = ?", idr);   // precio de este momento
            Fila uso = BD.fila(cn, "SELECT id_uso FROM repuestos_reparacion WHERE id_ticket = ? AND id_repuesto = ?", idt, idr);
            Integer idUso;
            String obsMov;
            if (uso == null) {
                idUso = BD.insertar(cn, "INSERT INTO repuestos_reparacion (id_ticket, id_repuesto, cantidad, costo_unitario) VALUES (?,?,?,?)",
                        idt, idr, cant, costo);
                obsMov = "Consumo en el ticket #" + idt + " (solicitud #" + idSolicitud + ")";
            } else {   // ya se había entregado este repuesto en el ticket: se suman unidades
                BD.ejecutar(cn, "UPDATE repuestos_reparacion SET cantidad = cantidad + ? WHERE id_ticket = ? AND id_repuesto = ?", cant, idt, idr);
                idUso = null;   // uq_movimiento_uso solo permite una salida por uso
                obsMov = "Consumo adicional en el ticket #" + idt + " (solicitud #" + idSolicitud + ")";
            }
            int idMov = BD.insertar(cn, "INSERT INTO movimientos_inventario (id_repuesto, id_usuario, id_uso, tipo, cantidad, observacion) "
                    + "VALUES (?,?,?,'SALIDA',?,?)", idr, uid, idUso, cant, obsMov);
            BD.ejecutar(cn, "UPDATE solicitudes_repuesto SET estado = 'AUTORIZADA', id_autorizador = ?, fecha_resolucion = NOW(), "
                    + "observacion_resolucion = ?, id_movimiento = ? WHERE id_solicitud = ?", uid, obs, idMov, idSolicitud);
            return "Solicitud autorizada. Salida registrada: la existencia pasó de " + ex + " a " + (ex - cant) + ".";
        });
    }
}
