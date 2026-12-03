package Vista;

import Modelo.Catalogos;
import Modelo.FacturaDAO;
import Modelo.Fila;
import Modelo.Pagos;
import java.awt.Component;
import java.util.List;
import javax.swing.Box;
import javax.swing.JPanel;

/**
 * Factura que se entrega al cliente al retirar su equipo. Los precios incluyen el ISV (15 %).
 */
public final class HojaFactura {

    private HojaFactura() {
    }

    public static void mostrar(Component origen, int idFactura) {
        try {
            FacturaDAO dao = new FacturaDAO();
            Fila f = dao.cargar(idFactura);
            if (f == null || (Sesion.esTecnico() && (f.esNulo("id_tecnico") || f.entero("id_tecnico") != Sesion.getId()))) {
                UI.aviso(origen, "Factura no encontrada.");
                return;
            }
            Hoja.mostrar(origen, "Factura " + FacturaDAO.numero(idFactura), crear(f, dao.detalle(idFactura)), "Factura");
        } catch (Exception ex) {
            UI.error(origen, ex);
        }
    }

    static JPanel crear(Fila f, List<Fila> det) {
        String numF = FacturaDAO.numero(f.entero("id_factura"));
        String numT = UI.num(f.entero("id_ticket"));
        JPanel h = Hoja.nueva();
        Hoja.agregar(h, Hoja.encabezado("FACTURA", numF, UI.fechaHora(f.fecha("fecha"))), 16);
        Hoja.agregar(h, Hoja.seccion("DATOS DEL CLIENTE"), 8);
        Hoja.agregar(h, Hoja.dosColumnas(Hoja.campo("Nombre", f.str("cliente_nombre")),
                Hoja.campo("Identificación (DNI / RTN)", f.str("cliente_identificacion"))), 6);
        Hoja.agregar(h, Hoja.dosColumnas(Hoja.campo("Teléfono", f.str("telefono")),
                Hoja.campo("Equipo · Orden N.º " + numT, f.str("marca") + " " + f.str("modelo")
                        + (f.esNulo("numero_serie") ? "" : " (" + f.str("numero_serie") + ")"))), 14);
        Hoja.agregar(h, Hoja.seccion("DETALLE"), 0);
        Hoja.agregar(h, Hoja.filaTabla("Concepto", "Cant.", "Precio", "Importe", true), 0);
        for (Fila l : det) {
            Hoja.agregar(h, Hoja.filaTabla(l.str("concepto"), String.valueOf(l.entero("cantidad")),
                    UI.dinero(l.decimal("precio_unitario")), UI.dinero(l.decimal("total")), false), 0);
        }
        h.add(Box.createVerticalStrut(8));
        Hoja.agregar(h, Hoja.filaMonto("Subtotal (sin ISV)", UI.dinero(f.decimal("subtotal")), false), 0);
        Hoja.agregar(h, Hoja.filaMonto("ISV " + Math.round(Catalogos.TASA_ISV * 100) + " %", UI.dinero(f.decimal("isv")), false), 0);
        Hoja.agregar(h, Hoja.filaMonto("TOTAL", UI.dinero(f.decimal("total")), true), 10);
        String detalle = Pagos.detalle(f);
        Hoja.agregar(h, Hoja.parrafo("Los precios incluyen el ISV. Forma de pago: " + Catalogos.texto(Catalogos.FORMAS_PAGO, f.str("forma_pago"))
                + (detalle.isEmpty() ? "" : " (" + detalle + ")") + " · Atendió: " + Hoja.dato(f.str("emitio")) + ".",
                11, Hoja.GRIS_OSCURO, false), 12);
        Hoja.agregar(h, Hoja.nota("El cliente recibe el equipo en las condiciones indicadas en la orden de ingreso N.º " + numT
                + " y declara su conformidad con la entrega."), 14);
        h.add(Box.createVerticalGlue());
        h.add(Box.createVerticalStrut(30));
        Hoja.agregar(h, Hoja.firmas("Recibí conforme · Firma del cliente", f.str("cliente_nombre"),
                "Entregado por · Firma y sello de " + Hoja.EMPRESA, f.str("emitio")), 10);
        Hoja.agregar(h, Hoja.parrafo("Gracias por confiar en " + Hoja.EMPRESA + ". Conserve esta factura.", 10, Hoja.GRIS_MEDIO, false), 0);
        Hoja.cerrar(h);
        return h;
    }
}
