package Vista;

import Modelo.BD;
import Modelo.Catalogos;
import Modelo.Fila;
import java.awt.Component;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.Box;
import javax.swing.JPanel;

/**
 * Hoja de presupuesto para el cliente: diagnóstico, detalle de costos y espacio para su decisión.
 */
public final class HojaPresupuesto {

    private HojaPresupuesto() {
    }

    public static void mostrar(Component origen, int idTicket) {
        try {
            Fila t = BD.fila("SELECT t.id_ticket, t.id_tecnico, t.falla_reportada, c.nombre AS cliente, c.identificacion, "
                    + "c.telefono, c.correo, e.tipo, e.marca, e.modelo, e.numero_serie, d.descripcion, d.costo_revision, "
                    + "d.mano_obra_estimada, d.fecha_presupuesto, d.aprobacion, d.fecha_aprobacion, d.medio_aprobacion, "
                    + "ut.nombre AS tecnico FROM tickets t JOIN equipos e ON e.id_equipo = t.id_equipo "
                    + "JOIN clientes c ON c.id_cliente = e.id_cliente JOIN diagnosticos d ON d.id_ticket = t.id_ticket "
                    + "LEFT JOIN usuarios ut ON ut.id_usuario = t.id_tecnico WHERE t.id_ticket = ?", idTicket);
            if (t == null || (Sesion.esTecnico() && (t.esNulo("id_tecnico") || t.entero("id_tecnico") != Sesion.getId()))) {
                UI.aviso(origen, "Ticket no encontrado o sin presupuesto.");
                return;
            }
            if (t.esNulo("fecha_presupuesto")) {
                UI.aviso(origen, "Aún no se ha generado la hoja de presupuesto de este ticket.");
                return;
            }
            List<Fila> usos = BD.filas("SELECT r.nombre, rr.cantidad, rr.costo_unitario, (rr.cantidad * rr.costo_unitario) AS subtotal "
                    + "FROM repuestos_reparacion rr JOIN repuestos r ON r.id_repuesto = rr.id_repuesto WHERE rr.id_ticket = ? "
                    + "ORDER BY r.nombre", idTicket);
            Hoja.mostrar(origen, "Presupuesto — orden N.º " + UI.num(idTicket), crear(t, usos), "Presupuesto de reparación");
        } catch (Exception ex) {
            UI.error(origen, ex);
        }
    }

    static JPanel crear(Fila t, List<Fila> usos) {
        BigDecimal rev = t.decimal("costo_revision");
        BigDecimal mano = t.decimal("mano_obra_estimada");
        BigDecimal rep = BigDecimal.ZERO;
        for (Fila u : usos) {
            rep = rep.add(u.decimal("subtotal"));
        }
        BigDecimal total = rev.add(mano).add(rep);
        String num = UI.num(t.entero("id_ticket"));

        JPanel h = Hoja.nueva();
        Hoja.agregar(h, Hoja.encabezado("PRESUPUESTO DE REPARACIÓN", "Orden N.º " + num, UI.fecha(t.fecha("fecha_presupuesto"))), 16);
        Hoja.agregar(h, Hoja.seccion("CLIENTE Y EQUIPO"), 8);
        Hoja.agregar(h, Hoja.dosColumnas(Hoja.campo("Cliente", t.str("cliente")),
                Hoja.campo("Equipo", Catalogos.texto(Catalogos.TIPOS_EQUIPO, t.str("tipo")) + " · " + t.str("marca") + " " + t.str("modelo"))), 6);
        Hoja.agregar(h, Hoja.dosColumnas(Hoja.campo("Teléfono", t.str("telefono")), Hoja.campo("Número de serie", t.str("numero_serie"))), 14);
        Hoja.agregar(h, Hoja.seccion("FALLA REPORTADA"), 8);
        Hoja.agregar(h, Hoja.cuadroTexto(t.str("falla_reportada"), 40), 14);
        Hoja.agregar(h, Hoja.seccion("DIAGNÓSTICO TÉCNICO"), 8);
        Hoja.agregar(h, Hoja.cuadroTexto(t.str("descripcion"), 52), 4);
        Hoja.agregar(h, Hoja.parrafo("Diagnóstico realizado por " + Hoja.dato(t.str("tecnico")) + ".", 10, Hoja.GRIS_MEDIO, false), 14);
        Hoja.agregar(h, Hoja.seccion("DETALLE DEL PRESUPUESTO"), 8);
        Hoja.agregar(h, Hoja.filaMonto("Revisión y diagnóstico", UI.dinero(rev), false), 0);
        Hoja.agregar(h, Hoja.filaMonto("Mano de obra de la reparación", UI.dinero(mano), false), 0);
        for (Fila u : usos) {
            Hoja.agregar(h, Hoja.filaMonto("Repuesto: " + u.str("nombre") + " (" + u.entero("cantidad") + " × "
                    + UI.dinero(u.decimal("costo_unitario")) + ")", UI.dinero(u.decimal("subtotal")), false), 0);
        }
        Hoja.agregar(h, Hoja.filaMonto("TOTAL A PAGAR SI APRUEBA", UI.dinero(total), true), 12);
        Hoja.agregar(h, Hoja.nota("Este documento es un presupuesto, no una factura. No se realizará ningún trabajo hasta recibir su "
                + "aprobación. Si no aprueba la reparación, debe retirar su equipo y pagar únicamente el costo de revisión y "
                + "diagnóstico (" + UI.dinero(rev) + ")."), 14);
        Hoja.agregar(h, Hoja.seccion("DECISIÓN DEL CLIENTE"), 8);
        Hoja.agregar(h, Hoja.parrafo("Puede responder por WhatsApp o correo, o firmando esta hoja:", 11, Hoja.GRIS_OSCURO, false), 6);
        Hoja.agregar(h, Hoja.parrafo("☐  APRUEBO el presupuesto y autorizo la reparación por " + UI.dinero(total) + ".", 12, Hoja.GRIS_OSCURO, true), 4);
        Hoja.agregar(h, Hoja.parrafo("☐  NO APRUEBO. Retiraré mi equipo y pagaré solo la revisión (" + UI.dinero(rev) + ").", 12, Hoja.GRIS_OSCURO, true), 6);
        if (!"PENDIENTE".equals(t.str("aprobacion"))) {
            Hoja.agregar(h, Hoja.parrafo("Respuesta registrada en el sistema: " + Catalogos.texto(Catalogos.APROBACION, t.str("aprobacion"))
                    + " el " + UI.fechaHora(t.fecha("fecha_aprobacion")) + " (" + Hoja.dato(t.str("medio_aprobacion")) + ").",
                    11, Hoja.AZUL_ELECTRICO, true), 6);
        }
        h.add(Box.createVerticalGlue());
        h.add(Box.createVerticalStrut(30));
        Hoja.agregar(h, Hoja.firmas("Firma del cliente", t.str("cliente"), "Fecha de respuesta", " "), 10);
        Hoja.agregar(h, Hoja.parrafo("Conserve este documento. Para consultar el estado de su equipo, indique el N.º de orden " + num + ".",
                10, Hoja.GRIS_MEDIO, false), 0);
        Hoja.cerrar(h);
        return h;
    }
}
