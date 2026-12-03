package Modelo;

import java.util.ArrayList;
import java.util.List;

/**
 * Datos del inicio (dashboard). Cada rol ve sus propios indicadores, igual que en la web.
 */
public class DashboardDAO {

    /** Un indicador: título, valor y "tono" (normal, peligro, aviso, naranja). */
    public static class Kpi {
        public final String titulo;
        public final long valor;
        public final String tono;

        Kpi(String titulo, long valor, String tono) {
            this.titulo = titulo;
            this.valor = valor;
            this.tono = tono;
        }
    }

    public static class Datos {
        public String subtitulo;
        public List<Kpi> kpis = new ArrayList<>();
        public List<Fila> urgentes = new ArrayList<>();
        public List<Fila> porEstado = new ArrayList<>();
        public String tituloSolicitudes;   // null = no se muestra el panel
        public List<Fila> solicitudes = new ArrayList<>();
    }

    public Datos cargar(String rol, int uid) throws Exception {
        Datos d = new Datos();
        String ab = Catalogos.ABIERTOS;
        String cond;
        List<Object> p = new ArrayList<>();
        String wT = "";

        if ("TECNICO".equals(rol)) {
            d.subtitulo = "Resumen de tu trabajo asignado";
            d.kpis.add(new Kpi("Mis tickets abiertos", BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_tecnico = ? AND estado IN (" + ab + ")", uid), ""));
            d.kpis.add(new Kpi("En diagnóstico", BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_tecnico = ? AND estado = 'EN_DIAGNOSTICO'", uid), ""));
            d.kpis.add(new Kpi("En reparación", BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_tecnico = ? AND estado = 'EN_REPARACION'", uid), ""));
            d.kpis.add(new Kpi("Finalizados", BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_tecnico = ? AND estado IN ('REPARADO','ENTREGADO','NO_REPARADO')", uid), ""));
            d.kpis.add(new Kpi("Repuestos autorizados", BD.escalar("SELECT COUNT(*) FROM solicitudes_repuesto s JOIN tickets t ON t.id_ticket = s.id_ticket "
                    + "WHERE s.id_solicitante = ? AND s.estado = 'AUTORIZADA' AND t.estado = 'EN_DIAGNOSTICO'", uid), "naranja"));
            cond = "t.id_tecnico = ? AND t.estado IN (" + ab + ")";
            p.add(uid);
            wT = " WHERE id_tecnico = ?";
        } else if ("RECEPCIONISTA".equals(rol)) {
            d.subtitulo = "Atención en recepción: equipos por asignar y listos para entregar";
            d.kpis.add(new Kpi("Ingresados hoy", BD.escalar("SELECT COUNT(*) FROM tickets WHERE DATE(fecha_ingreso) = CURDATE()"), ""));
            d.kpis.add(new Kpi("Por asignar técnico", BD.escalar("SELECT COUNT(*) FROM tickets WHERE estado = 'RECIBIDO' AND id_tecnico IS NULL"), ""));
            d.kpis.add(new Kpi("Listos para entregar", BD.escalar("SELECT COUNT(*) FROM tickets WHERE estado = 'REPARADO'"), ""));
            d.kpis.add(new Kpi("Clientes activos", BD.escalar("SELECT COUNT(*) FROM clientes WHERE estado = 'ACTIVO'"), ""));
            cond = "t.estado IN ('RECIBIDO','REPARADO','NO_REPARADO')";
        } else {   // Administrador y Gerente: visión global
            d.subtitulo = "Resumen general del taller";
            d.kpis.add(new Kpi("Clientes activos", BD.escalar("SELECT COUNT(*) FROM clientes WHERE estado = 'ACTIVO'"), ""));
            d.kpis.add(new Kpi("Equipos activos", BD.escalar("SELECT COUNT(*) FROM equipos WHERE estado = 'ACTIVO'"), ""));
            d.kpis.add(new Kpi("Tickets abiertos", BD.escalar("SELECT COUNT(*) FROM tickets WHERE estado IN (" + ab + ")"), ""));
            d.kpis.add(new Kpi("Repuestos bajo el mínimo", BD.escalar("SELECT COUNT(*) FROM v_stock v JOIN repuestos r ON r.id_repuesto = v.id_repuesto "
                    + "WHERE r.estado = 'ACTIVO' AND v.existencia <= v.stock_minimo"), "peligro"));
            if ("ADMINISTRADOR".equals(rol)) {
                d.kpis.add(new Kpi("Solicitudes de repuestos", BD.escalar("SELECT COUNT(*) FROM solicitudes_repuesto WHERE estado = 'PENDIENTE'"), "aviso"));
            }
            cond = "t.estado IN (" + ab + ")";
        }

        // Urgentes: prioridad (ALTA primero) y luego el ingreso más antiguo
        d.urgentes = BD.filas("SELECT t.id_ticket, c.nombre AS cliente, CONCAT(e.marca, ' ', e.modelo) AS equipo, t.prioridad, t.estado, "
                + "t.fecha_ingreso, DATEDIFF(NOW(), t.fecha_ingreso) AS dias, ut.nombre AS tecnico "
                + "FROM tickets t JOIN equipos e ON e.id_equipo = t.id_equipo JOIN clientes c ON c.id_cliente = e.id_cliente "
                + "LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico WHERE " + cond
                + " ORDER BY FIELD(t.prioridad, 'ALTA', 'MEDIA', 'BAJA'), t.fecha_ingreso ASC LIMIT 5", p.toArray());
        d.porEstado = BD.filas("SELECT estado, COUNT(*) AS n FROM tickets" + wT + " GROUP BY estado "
                + "ORDER BY FIELD(estado, 'RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION','REPARADO','NO_REPARADO','ENTREGADO')", p.toArray());

        String baseSol = "SELECT s.id_solicitud, s.id_ticket, s.cantidad, s.estado, r.codigo, r.nombre AS repuesto, us.nombre AS tecnico "
                + "FROM solicitudes_repuesto s JOIN repuestos r ON r.id_repuesto = s.id_repuesto "
                + "JOIN usuarios us ON us.id_usuario = s.id_solicitante JOIN tickets t ON t.id_ticket = s.id_ticket";
        if ("ADMINISTRADOR".equals(rol)) {
            d.tituloSolicitudes = "Solicitudes de repuestos pendientes";
            d.solicitudes = BD.filas(baseSol + " WHERE s.estado = 'PENDIENTE' ORDER BY s.fecha_solicitud ASC LIMIT 8");
        } else if ("TECNICO".equals(rol)) {
            d.tituloSolicitudes = "Repuestos autorizados: ya puede iniciar la reparación";
            d.solicitudes = BD.filas(baseSol + " WHERE s.id_solicitante = ? AND s.estado = 'AUTORIZADA' AND t.estado = 'EN_DIAGNOSTICO' "
                    + "ORDER BY s.fecha_resolucion DESC LIMIT 8", uid);
        }
        return d;
    }
}
