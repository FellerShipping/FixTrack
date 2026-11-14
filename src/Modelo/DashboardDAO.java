package Modelo;

import Util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Consultas del dashboard (menú principal).
 */
public class DashboardDAO {

    /** Datos de un ticket para mostrar en la lista del menú. */
    public static class TicketResumen {
        public int id;
        public String cliente;
        public String fecha;
        public String tecnico;
        public String estado; // valor de la BD: RECIBIDO, EN_DIAGNOSTICO, EN_REPARACION
    }

    // =====================================================================
    // ÚNICA LÍNEA QUE DEBES AJUSTAR: cómo se obtiene la conexión.
    // Copia aquí exactamente lo que hace tu UsuarioDAO para conectarse.
    // =====================================================================
    private Connection abrirConexion() throws Exception {
        return Conexion.abrir();   // <-- AJUSTAR (ver Paso 2)
    }

    private int contar(String sql) throws Exception {
        try (Connection cn = abrirConexion();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    public int clientesActivos() throws Exception {
        return contar("SELECT COUNT(*) FROM clientes WHERE activo = TRUE");
    }

    public int equiposRegistrados() throws Exception {
        return contar("SELECT COUNT(*) FROM equipos WHERE activo = TRUE");
    }

    public int ticketsAbiertos() throws Exception {
        return contar("SELECT COUNT(*) FROM tickets "
                + "WHERE estado IN ('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION')");
    }

    /** Tickets abiertos: primero los de prioridad ALTA, y dentro de cada prioridad los más antiguos. */
    public List<TicketResumen> ticketsQueRequierenAtencion(int limite) throws Exception {
        String sql = "SELECT id_ticket, cliente, fecha_ingreso, tecnico, estado "
                + "FROM v_tickets_detalle "
                + "WHERE estado IN ('RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION') "
                + "ORDER BY FIELD(prioridad,'ALTA','MEDIA','BAJA'), fecha_ingreso "
                + "LIMIT ?";
        List<TicketResumen> lista = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        try (Connection cn = abrirConexion();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    TicketResumen t = new TicketResumen();
                    t.id = rs.getInt("id_ticket");
                    t.cliente = rs.getString("cliente");
                    t.fecha = rs.getTimestamp("fecha_ingreso").toLocalDateTime().format(fmt);
                    String tec = rs.getString("tecnico");
                    t.tecnico = (tec == null) ? "sin técnico asignado" : tec;
                    t.estado = rs.getString("estado");
                    lista.add(t);
                }
            }
        }
        return lista;
    }
}