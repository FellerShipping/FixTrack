package Modelo;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Types;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a tickets, diagnósticos, reparaciones e historial de estados.
 */
public class TicketDAO {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** Todos los tickets, del más nuevo al más antiguo (usa la vista v_tickets_detalle). */
    public List<Ticket> listar() throws Exception {
        String sql = "SELECT "
        + "t.id_ticket, "
        + "c.nombre_completo AS cliente, "
        + "c.identificacion, "
        + "c.telefono, "
        + "c.correo, "
        + "e.tipo AS tipo_equipo, "
        + "e.numero_serie, "
        + "e.marca, "
        + "e.modelo, "
        + "ts.nombre AS tipo_servicio, "
        + "ur.nombre_completo AS receptor, "
        + "t.falla_reportada, "
        + "t.estado, "
        + "t.id_tecnico, "
        + "ut.nombre_completo AS tecnico, "
        + "t.fecha_ingreso, "
        + "t.costo_estimado, "
        + "vc.costo_total "
        + "FROM tickets t "
        + "INNER JOIN equipos e ON e.id_equipo = t.id_equipo "
        + "INNER JOIN clientes c ON c.id_cliente = e.id_cliente "
        + "INNER JOIN tipos_servicio ts ON ts.id_tipo_servicio = t.id_tipo_servicio "
        + "INNER JOIN usuarios ur ON ur.id_usuario = t.id_receptor "
        + "LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico "
        + "INNER JOIN v_costo_ticket vc ON vc.id_ticket = t.id_ticket "
        + "ORDER BY t.id_ticket DESC";
        List<Ticket> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Ticket t = new Ticket();

t.id = rs.getInt("id_ticket");
t.cliente = rs.getString("cliente");
t.identificacion = rs.getString("identificacion");
t.telefono = rs.getString("telefono");
t.correo = rs.getString("correo");

t.tipoEquipo = rs.getString("tipo_equipo");
t.serie = rs.getString("numero_serie");

String marca = rs.getString("marca");
String modelo = rs.getString("modelo");

t.equipoDescripcion = marca + " " + modelo;
t.equipo = t.equipoDescripcion;

t.tipoServicio = rs.getString("tipo_servicio");
t.receptor = rs.getString("receptor");

t.falla = rs.getString("falla_reportada");
t.estado = rs.getString("estado");

int idTecnico = rs.getInt("id_tecnico");
t.idTecnico = rs.wasNull() ? null : idTecnico;

t.tecnico = rs.getString("tecnico");

t.fechaIngreso = rs.getTimestamp("fecha_ingreso")
        .toLocalDateTime().format(FECHA);

t.costoEstimado = rs.getBigDecimal("costo_estimado");
t.costoTotal = rs.getBigDecimal("costo_total");

lista.add(t);
            }
        }
        return lista;
    }

    /** Un ticket con su diagnóstico y reparación (si existen). */
    public Ticket buscarPorId(int id) throws Exception {

        String sql = "SELECT "
                + "t.id_ticket, "
                + "c.nombre_completo AS cliente, "
                + "c.identificacion, "
                + "c.telefono, "
                + "c.correo, "
                + "e.tipo AS tipo_equipo, "
                + "e.numero_serie, "
                + "e.marca, "
                + "e.modelo, "
                + "ts.nombre AS tipo_servicio, "
                + "t.falla_reportada, "
                + "t.observaciones_ingreso, "
                + "t.prioridad, "
                + "t.estado, "
                + "t.id_tecnico, "
                + "ut.nombre_completo AS tecnico, "
                + "t.fecha_ingreso, "
                + "ur.nombre_completo AS receptor, "
                + "t.costo_estimado, "
                + "vc.costo_total, "
                + "d.descripcion AS diagnostico, "
                + "d.costo_revision, "
                + "rp.trabajo_realizado, "
                + "rp.mano_obra "
                + "FROM tickets t "
                + "INNER JOIN equipos e ON e.id_equipo = t.id_equipo "
                + "INNER JOIN clientes c ON c.id_cliente = e.id_cliente "
                + "INNER JOIN tipos_servicio ts ON ts.id_tipo_servicio = t.id_tipo_servicio "
                + "INNER JOIN usuarios ur ON ur.id_usuario = t.id_receptor "
                + "LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico "
                + "LEFT JOIN diagnosticos d ON d.id_ticket = t.id_ticket "
                + "LEFT JOIN reparaciones rp ON rp.id_ticket = t.id_ticket "
                + "INNER JOIN v_costo_ticket vc ON vc.id_ticket = t.id_ticket "
                + "WHERE t.id_ticket = ?";

        try (Connection cn = BD.abrir();
            PreparedStatement ps = cn.prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                Ticket t = new Ticket();

                // Identificación del ticket
                t.id = rs.getInt("id_ticket");

                // Datos del cliente
                t.cliente = rs.getString("cliente");
                t.identificacion = rs.getString("identificacion");
                t.telefono = rs.getString("telefono");
                t.correo = rs.getString("correo");

                // Datos del equipo
                t.tipoEquipo = rs.getString("tipo_equipo");
                t.serie = rs.getString("numero_serie");

                String marca = rs.getString("marca");
                String modelo = rs.getString("modelo");

                t.equipoDescripcion = marca + " " + modelo;
                t.equipo = t.equipoDescripcion;

                // Servicio solicitado
                t.tipoServicio = rs.getString("tipo_servicio");

                // Información de recepción
                t.falla = rs.getString("falla_reportada");
                t.observaciones = rs.getString("observaciones_ingreso");
                t.prioridad = rs.getString("prioridad");
                t.estado = rs.getString("estado");

                // Técnico asignado
                int idTecnico = rs.getInt("id_tecnico");
                t.idTecnico = rs.wasNull() ? null : idTecnico;

                t.tecnico = rs.getString("tecnico");

                // Fecha y persona que recibió el equipo
                t.fechaIngreso = rs.getTimestamp("fecha_ingreso")
                        .toLocalDateTime()
                        .format(FECHA);

                t.receptor = rs.getString("receptor");

                // Costos
                t.costoEstimado = rs.getBigDecimal("costo_estimado");
                t.costoTotal = rs.getBigDecimal("costo_total");

                // Diagnóstico
                t.diagnostico = rs.getString("diagnostico");
                t.costoRevision = rs.getBigDecimal("costo_revision");

                // Reparación
                t.trabajoRealizado = rs.getString("trabajo_realizado");
                t.manoObra = rs.getBigDecimal("mano_obra");

                return t;
            }
        }
    }

    /** Equipos activos de un cliente, para el desplegable "Equipo recibido". */
    public List<ItemCombo> equiposActivosDeCliente(int idCliente) throws Exception {
        String sql = "SELECT id_equipo, marca, modelo, numero_serie FROM equipos "
                + "WHERE id_cliente = ? AND activo = TRUE ORDER BY id_equipo";
        List<ItemCombo> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String serie = rs.getString("numero_serie");
                    String texto = rs.getString("marca") + " " + rs.getString("modelo")
                            + " (" + (serie == null ? "sin serie" : serie) + ")";
                    lista.add(new ItemCombo(String.valueOf(rs.getInt("id_equipo")), texto));
                }
            }
        }
        return lista;
    }

    public List<ItemCombo> tiposServicio() throws Exception {
        String sql = "SELECT id_tipo_servicio, nombre FROM tipos_servicio WHERE activo = TRUE ORDER BY id_tipo_servicio";
        List<ItemCombo> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCombo(String.valueOf(rs.getInt(1)), rs.getString(2)));
            }
        }
        return lista;
    }

    /** Usuarios activos con rol TECNICO. */
    public List<ItemCombo> tecnicos() throws Exception {
        String sql = "SELECT u.id_usuario, u.nombre_completo FROM usuarios u "
                + "JOIN roles r ON r.id_rol = u.id_rol "
                + "WHERE r.nombre = 'TECNICO' AND u.activo = TRUE ORDER BY u.nombre_completo";
        List<ItemCombo> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCombo(String.valueOf(rs.getInt(1)), rs.getString(2)));
            }
        }
        return lista;
    }

    /** Busca el id del usuario por su nombre de usuario (el que se escribe en el login). -1 si no existe. */
    public int idUsuarioPorLogin(String usuario) throws Exception {
        String sql = "SELECT id_usuario FROM usuarios WHERE usuario = ?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, usuario);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : -1;
            }
        }
    }

    // ===================== Escrituras =====================

    /**
     * Crea un ticket en estado RECIBIDO y anota el primer registro del historial.
     * Las dos operaciones van en una transacción: o se guardan las dos o ninguna.
     * @return el número del ticket creado
     */
    public int crear(int idEquipo, int idTipoServicio, int idReceptor,
                     String falla, String observaciones, String prioridad) throws Exception {
        try (Connection cn = BD.abrir()) {
            cn.setAutoCommit(false);
            try {
                int idTicket;
                String sql = "INSERT INTO tickets (id_equipo, id_tipo_servicio, id_receptor, "
                        + "falla_reportada, observaciones_ingreso, prioridad, estado) "
                        + "VALUES (?,?,?,?,?,?, 'RECIBIDO')";
                try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, idEquipo);
                    ps.setInt(2, idTipoServicio);
                    ps.setInt(3, idReceptor);
                    ps.setString(4, falla);
                    ps.setString(5, observaciones);
                    ps.setString(6, prioridad);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        k.next();
                        idTicket = k.getInt(1);
                    }
                }
                insertarHistorial(cn, idTicket, idReceptor, "RECIBIDO", "Equipo recibido en mostrador");
                cn.commit();
                return idTicket;
            } catch (Exception e) {
                cn.rollback();
                throw e;
            }
        }
    }

    /**
     * Guarda el seguimiento de un ticket: técnico, estado, costo estimado,
     * diagnóstico y reparación. Todo en una sola transacción.
     * Reglas: un ticket ENTREGADO no se modifica, y solo se entrega un equipo
     * que esté REPARADO o NO_REPARADO.
     */
    public void guardarSeguimiento(Ticket t, int idUsuario) throws Exception {
        try (Connection cn = BD.abrir()) {
            cn.setAutoCommit(false);
            try {
                // 1) Estado actual en la BD (bloquea la fila mientras dura la transacción)
                String estadoActual;
                try (PreparedStatement ps = cn.prepareStatement(
                        "SELECT estado FROM tickets WHERE id_ticket = ? FOR UPDATE")) {
                    ps.setInt(1, t.id);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new IllegalStateException("El ticket ya no existe en la base de datos.");
                        }
                        estadoActual = rs.getString(1);
                    }
                }
                if ("ENTREGADO".equals(estadoActual)) {
                    throw new IllegalStateException("El ticket #" + t.id
                            + " ya fue entregado y no se puede modificar.");
                }
                if ("ENTREGADO".equals(t.estado)
                        && !"REPARADO".equals(estadoActual) && !"NO_REPARADO".equals(estadoActual)) {
                    throw new IllegalStateException(
                            "Solo se puede entregar un equipo que esté Reparado o No Reparado.");
                }

                boolean hayDiagnostico = t.diagnostico != null && !t.diagnostico.isBlank();
                boolean hayReparacion = t.trabajoRealizado != null && !t.trabajoRealizado.isBlank();
                if ((hayDiagnostico || hayReparacion) && t.idTecnico == null) {
                    throw new IllegalStateException(
                            "Asigna un técnico para poder registrar el diagnóstico o la reparación.");
                }

                // 2) Actualizar el ticket (las fechas dependen del nuevo estado)
                String fechas;
                switch (t.estado) {
                    case "REPARADO":
                    case "NO_REPARADO":
                        fechas = "fecha_finalizacion = COALESCE(fecha_finalizacion, NOW()), fecha_entrega = NULL";
                        break;
                    case "ENTREGADO":
                        fechas = "fecha_finalizacion = COALESCE(fecha_finalizacion, NOW()), "
                                + "fecha_entrega = COALESCE(fecha_entrega, NOW())";
                        break;
                    default:
                        fechas = "fecha_finalizacion = NULL, fecha_entrega = NULL";
                }
                String sqlTicket = "UPDATE tickets SET id_tecnico = ?, estado = ?, costo_estimado = ?, "
                        + fechas + " WHERE id_ticket = ?";
                try (PreparedStatement ps = cn.prepareStatement(sqlTicket)) {
                    if (t.idTecnico == null) {
                        ps.setNull(1, Types.INTEGER);
                    } else {
                        ps.setInt(1, t.idTecnico);
                    }
                    ps.setString(2, t.estado);
                    ps.setBigDecimal(3, t.costoEstimado);   // null = sin costo estimado
                    ps.setInt(4, t.id);
                    ps.executeUpdate();
                }

                // 3) Historial: solo si el estado cambió
                if (!t.estado.equals(estadoActual)) {
                    insertarHistorial(cn, t.id, idUsuario, t.estado, "Cambio de estado desde el sistema");
                }

                // 4) Diagnóstico (si se escribió): crea o actualiza
                if (hayDiagnostico) {
                    String sql = "INSERT INTO diagnosticos (id_ticket, id_tecnico, descripcion, costo_revision) "
                            + "VALUES (?,?,?,?) "
                            + "ON DUPLICATE KEY UPDATE id_tecnico = VALUES(id_tecnico), "
                            + "descripcion = VALUES(descripcion), costo_revision = VALUES(costo_revision)";
                    try (PreparedStatement ps = cn.prepareStatement(sql)) {
                        ps.setInt(1, t.id);
                        ps.setInt(2, t.idTecnico);
                        ps.setString(3, t.diagnostico.trim());
                        ps.setBigDecimal(4, t.costoRevision == null ? BigDecimal.ZERO : t.costoRevision);
                        ps.executeUpdate();
                    }
                }

                // 5) Reparación (si se escribió): crea o actualiza
                if (hayReparacion) {
                    String sql = "INSERT INTO reparaciones (id_ticket, id_tecnico, trabajo_realizado, mano_obra) "
                            + "VALUES (?,?,?,?) "
                            + "ON DUPLICATE KEY UPDATE id_tecnico = VALUES(id_tecnico), "
                            + "trabajo_realizado = VALUES(trabajo_realizado), mano_obra = VALUES(mano_obra)";
                    try (PreparedStatement ps = cn.prepareStatement(sql)) {
                        ps.setInt(1, t.id);
                        ps.setInt(2, t.idTecnico);
                        ps.setString(3, t.trabajoRealizado.trim());
                        ps.setBigDecimal(4, t.manoObra == null ? BigDecimal.ZERO : t.manoObra);
                        ps.executeUpdate();
                    }
                }

                cn.commit();
            } catch (Exception e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private void insertarHistorial(Connection cn, int idTicket, int idUsuario,
                                   String estado, String observacion) throws Exception {
        String sql = "INSERT INTO historial_estados (id_ticket, id_usuario, estado, observacion) VALUES (?,?,?,?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, idTicket);
            ps.setInt(2, idUsuario);
            ps.setString(3, estado);
            ps.setString(4, observacion);
            ps.executeUpdate();
        }
    }
}