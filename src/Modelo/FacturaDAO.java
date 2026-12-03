package Modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Historial de facturas.
 */
public class FacturaDAO {

    public static String numero(int idFactura) {
        return "FAC-" + String.format("%06d", idFactura);
    }

    /** Filtros opcionales: forma de pago, fechas AAAA-MM-DD y montos. El técnico solo ve las de sus tickets. */
    public List<Fila> listar(String forma, String desde, String hasta, String min, String max, int soloTecnico) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT f.id_factura, f.id_ticket, f.cliente_nombre, f.fecha, f.total, f.forma_pago "
                + "FROM facturas f JOIN tickets t ON t.id_ticket = f.id_ticket WHERE 1 = 1");
        List<Object> p = new ArrayList<>();
        if (!forma.isEmpty()) { sql.append(" AND f.forma_pago = ?"); p.add(forma); }
        if (!desde.isEmpty()) { sql.append(" AND DATE(f.fecha) >= ?"); p.add(desde); }
        if (!hasta.isEmpty()) { sql.append(" AND DATE(f.fecha) <= ?"); p.add(hasta); }
        if (!min.isEmpty()) { sql.append(" AND f.total >= ?"); p.add(new BigDecimal(min)); }
        if (!max.isEmpty()) { sql.append(" AND f.total <= ?"); p.add(new BigDecimal(max)); }
        if (soloTecnico > 0) { sql.append(" AND t.id_tecnico = ?"); p.add(soloTecnico); }
        sql.append(" ORDER BY f.fecha DESC, f.id_factura DESC");
        return BD.filas(sql.toString(), p.toArray());
    }

    public Fila cargar(int id) throws Exception {
        return BD.fila("SELECT f.*, t.id_tecnico, e.marca, e.modelo, e.numero_serie, c.telefono, u.nombre AS emitio "
                + "FROM facturas f JOIN tickets t ON t.id_ticket = f.id_ticket JOIN equipos e ON e.id_equipo = t.id_equipo "
                + "JOIN clientes c ON c.id_cliente = e.id_cliente JOIN usuarios u ON u.id_usuario = f.id_usuario "
                + "WHERE f.id_factura = ?", id);
    }

    public List<Fila> detalle(int id) throws Exception {
        return BD.filas("SELECT concepto, cantidad, precio_unitario, total FROM factura_detalle WHERE id_factura = ? "
                + "ORDER BY id_detalle", id);
    }
}
