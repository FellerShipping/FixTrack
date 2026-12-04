package Modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Todo lo que se sabe de un ticket: datos, diagnóstico, reparación, repuestos, costos,
 * solicitudes, factura e historial. Se usa en la pantalla de detalle.
 */
public class DetalleTicket {

    /** Una línea de la factura: concepto, cantidad y precio unitario. */
    public static class Linea {
        public final String concepto;
        public final int cantidad;
        public final BigDecimal precio;

        public Linea(String concepto, int cantidad, BigDecimal precio) {
            this.concepto = concepto;
            this.cantidad = cantidad;
            this.precio = precio;
        }

        public BigDecimal importe() {
            return precio.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    public Fila t;                 // ticket + cliente + equipo + servicio + receptor + técnico
    public Fila diag;              // null si aún no hay diagnóstico
    public Fila rep;               // null si aún no hay reparación
    public boolean repDocumentada; // el técnico ya escribió el trabajo realizado
    public List<Fila> usos = new ArrayList<>();
    public Fila costo;             // v_costo_ticket
    public List<Fila> solicitudes = new ArrayList<>();
    public int pendSol;
    public Fila factura;           // null si no se ha facturado
    public List<Fila> historial = new ArrayList<>();
    public List<Linea> lineas = new ArrayList<>();
    public BigDecimal totalFactura = BigDecimal.ZERO;

    public BigDecimal presuRevision = BigDecimal.ZERO;
    public BigDecimal presuMano = BigDecimal.ZERO;
    public BigDecimal presuRepuestos = BigDecimal.ZERO;
    public BigDecimal presuTotal = BigDecimal.ZERO;

    public int id() {
        return t.entero("id_ticket");
    }

    public String estado() {
        return t.str("estado");
    }

    public Integer idTecnico() {
        return t.enteroONulo("id_tecnico");
    }

    public boolean enDiagnostico() {
        return "EN_DIAGNOSTICO".equals(estado());
    }

    public boolean abierto() {
        return "EN_DIAGNOSTICO".equals(estado()) || "EN_REPARACION".equals(estado());
    }

    /** El cliente todavía no responde al presupuesto. */
    public boolean pendienteRespuesta() {
        return diag != null && "PENDIENTE".equals(diag.str("aprobacion"));
    }

    /** Ya se generó la hoja de presupuesto. */
    public boolean hojaPresupuesto() {
        return diag != null && !diag.esNulo("fecha_presupuesto");
    }

    /** Los repuestos cambiaron después de generar la hoja: hay que generarla de nuevo. */
    public boolean presupuestoCambio() {
        BigDecimal estimado = t.esNulo("costo_estimado") ? BigDecimal.ZERO : t.decimal("costo_estimado");
        return hojaPresupuesto() && presuTotal.subtract(estimado).abs().compareTo(new BigDecimal("0.004")) > 0;
    }
}
