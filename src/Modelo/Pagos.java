package Modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.util.Map;

/**
 * Validación de cada forma de cobro (igual que la versión web).
 * Nunca se guarda el número completo de la tarjeta ni su código de seguridad.
 */
public final class Pagos {

    private Pagos() {
    }

    /** Devuelve los datos del pago ya limpios, o lanza ReglaNegocio con todos los errores. */
    public static Fila validar(Connection cn, String forma, BigDecimal total, Map<String, String> datos) throws Exception {
        StringBuilder err = new StringBuilder();
        Fila d = new Fila();
        if ("EFECTIVO".equals(forma)) {
            String rec = datos.getOrDefault("monto_recibido", "").trim();
            if (!rec.matches(TicketDAO.RE_MONTO)) {
                err.append("• Indique el monto recibido en efectivo (ej. 1500.00, con punto decimal).\n");
            } else {
                BigDecimal recibido = new BigDecimal(rec).setScale(2, RoundingMode.HALF_UP);
                BigDecimal tot = total.setScale(2, RoundingMode.HALF_UP);
                if (recibido.compareTo(tot) < 0) {
                    err.append("• El monto recibido (" + dinero(recibido) + ") es menor que el total a cobrar ("
                            + dinero(tot) + "). Faltan " + dinero(tot.subtract(recibido)) + ".\n");
                } else {
                    d.put("monto_recibido", recibido);
                    d.put("cambio", recibido.subtract(tot));
                }
            }
        } else if ("TARJETA".equals(forma)) {
            String tipo = datos.getOrDefault("tarjeta_tipo", "");
            String marca = datos.getOrDefault("tarjeta_marca", "");
            String u4 = datos.getOrDefault("tarjeta_ultimos4", "").trim();
            String aut = datos.getOrDefault("autorizacion", "").trim().toUpperCase();
            if (!"DEBITO".equals(tipo) && !"CREDITO".equals(tipo)) err.append("• Seleccione si la tarjeta es de débito o de crédito.\n");
            if (!Catalogos.MARCAS_TARJETA.contains(marca)) err.append("• Seleccione la marca de la tarjeta.\n");
            if (!u4.matches("\\d{4}")) err.append("• Escriba los últimos 4 dígitos de la tarjeta (solo 4 números).\n");
            if (!aut.matches("[A-Z0-9]{4,12}")) err.append("• Escriba el número de autorización del voucher (4 a 12 letras o números).\n");
            d.put("tarjeta_tipo", tipo);
            d.put("tarjeta_marca", marca);
            d.put("tarjeta_ultimos4", u4);
            d.put("autorizacion", aut);
        } else if ("TRANSFERENCIA".equals(forma)) {
            String banco = datos.getOrDefault("banco", "");
            String ref = datos.getOrDefault("referencia", "").trim().toUpperCase();
            if (!Catalogos.BANCOS.contains(banco)) err.append("• Seleccione el banco de la transferencia.\n");
            if (!ref.matches("[A-Z0-9-]{6,20}")) err.append("• Escriba la referencia o número de comprobante (6 a 20 letras, números o guiones).\n");
            if (err.length() == 0 && BD.escalar(cn, "SELECT COUNT(*) FROM facturas WHERE banco = ? AND referencia = ?", banco, ref) > 0) {
                err.append("• Esa referencia ya fue registrada en otra factura con ese banco. Verifique el comprobante.\n");
            }
            d.put("banco", banco);
            d.put("referencia", ref);
        } else {
            err.append("• Seleccione la forma de pago.\n");
        }
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
        return d;
    }

    /** Texto corto con el detalle del cobro, para la factura. */
    public static String detalle(Fila f) {
        String forma = f.str("forma_pago");
        if ("EFECTIVO".equals(forma)) {
            return f.esNulo("monto_recibido") ? "" : "Recibido " + dinero(f.decimal("monto_recibido")) + " · Cambio " + dinero(f.decimal("cambio"));
        }
        if ("TARJETA".equals(forma)) {
            return f.esNulo("tarjeta_ultimos4") ? "" : ("CREDITO".equals(f.str("tarjeta_tipo")) ? "Crédito" : "Débito") + " "
                    + f.str("tarjeta_marca") + " •••• " + f.str("tarjeta_ultimos4") + " · Autorización " + f.str("autorizacion");
        }
        if ("TRANSFERENCIA".equals(forma)) {
            return f.esNulo("referencia") ? "" : f.str("banco") + " · Referencia " + f.str("referencia");
        }
        return "";
    }

    public static String dinero(BigDecimal v) {
        return "L. " + String.format(java.util.Locale.US, "%,.2f", v == null ? BigDecimal.ZERO : v);
    }
}
