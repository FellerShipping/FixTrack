package Modelo;

import java.math.BigDecimal;
import java.util.List;

/**
 * Indicadores del taller por periodo (últimos N días, o todo el tiempo si dias = 0).
 */
public class ReporteDAO {

    public static class Resultado {
        public long tickets, entregados, solicitudes;
        public BigDecimal facturado = BigDecimal.ZERO;
        public List<Fila> porEstado, porTecnico, topRepuestos, porMes;
    }

    public Resultado consultar(int dias) throws Exception {
        boolean f = dias > 0;
        Object[] p = f ? new Object[]{dias} : new Object[0];
        String wT = f ? " WHERE t.fecha_ingreso >= DATE_SUB(NOW(), INTERVAL ? DAY)" : "";
        String aT = f ? " AND t.fecha_ingreso >= DATE_SUB(NOW(), INTERVAL ? DAY)" : "";
        String wF = f ? " WHERE f.fecha >= DATE_SUB(NOW(), INTERVAL ? DAY)" : "";
        String wS = f ? " WHERE s.fecha_solicitud >= DATE_SUB(NOW(), INTERVAL ? DAY)" : "";
        String aS = f ? " AND s.fecha_solicitud >= DATE_SUB(NOW(), INTERVAL ? DAY)" : "";

        Resultado r = new Resultado();
        r.tickets = BD.escalar("SELECT COUNT(*) FROM tickets t" + wT, p);
        r.entregados = BD.escalar("SELECT COUNT(*) FROM tickets t WHERE t.estado = 'ENTREGADO'" + aT, p);
        Fila fac = BD.fila("SELECT COALESCE(SUM(f.total), 0) AS total FROM facturas f" + wF, p);
        r.facturado = fac == null ? BigDecimal.ZERO : fac.decimal("total");
        r.solicitudes = BD.escalar("SELECT COUNT(*) FROM solicitudes_repuesto s" + wS, p);
        r.porEstado = BD.filas("SELECT t.estado AS nombre, COUNT(*) AS total FROM tickets t" + wT
                + " GROUP BY t.estado ORDER BY total DESC", p);
        r.porTecnico = BD.filas("SELECT COALESCE(u.nombre, 'Sin asignar') AS nombre, COUNT(*) AS total FROM tickets t "
                + "LEFT JOIN usuarios u ON u.id_usuario = t.id_tecnico" + wT + " GROUP BY t.id_tecnico, u.nombre ORDER BY total DESC", p);
        r.topRepuestos = BD.filas("SELECT r.nombre AS nombre, SUM(s.cantidad) AS total FROM solicitudes_repuesto s "
                + "JOIN repuestos r ON r.id_repuesto = s.id_repuesto WHERE s.estado = 'AUTORIZADA'" + aS
                + " GROUP BY r.id_repuesto, r.nombre ORDER BY total DESC LIMIT 5", p);
        r.porMes = BD.filas("SELECT DATE_FORMAT(f.fecha, '%Y-%m') AS nombre, SUM(f.total) AS total FROM facturas f" + wF
                + " GROUP BY DATE_FORMAT(f.fecha, '%Y-%m') ORDER BY nombre", p);
        return r;
    }
}
