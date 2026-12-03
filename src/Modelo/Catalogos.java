package Modelo;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Valores fijos del sistema: código que se guarda en la base -> texto que se muestra.
 */
public final class Catalogos {

    private Catalogos() {
    }

    public static final Map<String, String> ESTADOS = mapa(
            "RECIBIDO", "Recibido",
            "EN_DIAGNOSTICO", "En diagnóstico",
            "EN_REPARACION", "En reparación",
            "REPARADO", "Reparado",
            "NO_REPARADO", "No reparado",
            "ENTREGADO", "Entregado");

    /** Estados a los que puede pasar un ticket desde cada estado. */
    public static final Map<String, List<String>> SIGUIENTES = new LinkedHashMap<>();

    static {
        SIGUIENTES.put("RECIBIDO", Arrays.asList("EN_DIAGNOSTICO"));
        SIGUIENTES.put("EN_DIAGNOSTICO", Arrays.asList("EN_REPARACION", "NO_REPARADO"));
        SIGUIENTES.put("EN_REPARACION", Arrays.asList("REPARADO", "NO_REPARADO"));
        SIGUIENTES.put("REPARADO", Arrays.asList("ENTREGADO"));
        SIGUIENTES.put("NO_REPARADO", Arrays.asList("ENTREGADO"));
        SIGUIENTES.put("ENTREGADO", Arrays.asList());
    }

    public static final Map<String, String> PRIORIDADES = mapa("BAJA", "Baja", "MEDIA", "Media", "ALTA", "Alta");

    public static final Map<String, String> TIPOS_EQUIPO = mapa(
            "LAPTOP", "Laptop", "ESCRITORIO", "Escritorio", "IMPRESORA", "Impresora", "RED", "Red", "OTRO", "Otro");

    public static final Map<String, String> ESTADOS_SOLICITUD = mapa(
            "PENDIENTE", "Pendiente", "AUTORIZADA", "Autorizada", "RECHAZADA", "Rechazada");

    public static final Map<String, String> APROBACION = mapa(
            "PENDIENTE", "Pendiente de respuesta", "APROBADO", "Aprobado", "RECHAZADO", "Rechazado");

    public static final List<String> MEDIOS = Arrays.asList(
            "WhatsApp", "Correo electrónico", "Llamada telefónica", "En persona");

    public static final Map<String, String> FORMAS_PAGO = mapa(
            "EFECTIVO", "Efectivo", "TARJETA", "Tarjeta", "TRANSFERENCIA", "Transferencia");

    public static final List<String> BANCOS = Arrays.asList(
            "Banco Atlántida", "BAC Honduras", "Banpaís", "Davivienda", "Ficohsa", "Banco de Occidente",
            "LAFISE", "Promerica", "Banrural", "Bancafé", "Banco Popular", "Otro banco");

    public static final List<String> MARCAS_TARJETA = Arrays.asList("Visa", "Mastercard", "American Express", "Otra");

    public static final Map<String, String> TIPOS_MOVIMIENTO = mapa(
            "ENTRADA", "Entrada", "SALIDA", "Salida", "AJUSTE_POSITIVO", "Ajuste (+)", "AJUSTE_NEGATIVO", "Ajuste (−)");

    public static final Map<String, String> ROLES = mapa(
            "ADMINISTRADOR", "Administrador", "GERENTE", "Gerente", "TECNICO", "Técnico", "RECEPCIONISTA", "Recepcionista");

    /** Texto de reparación que se guarda cuando la reparación se abre sola (aún sin documentar). */
    public static final String TXT_PENDIENTE = "Reparación en proceso (pendiente de registrar el trabajo realizado)";

    /** Los precios ya incluyen el ISV; la factura lo desglosa. */
    public static final double TASA_ISV = 0.15;

    /** Estados de un ticket abierto (todavía en el taller y sin cerrar). */
    public static final String ABIERTOS = "'RECIBIDO','EN_DIAGNOSTICO','EN_REPARACION'";

    public static String texto(Map<String, String> catalogo, String codigo) {
        if (codigo == null) {
            return "";
        }
        return catalogo.getOrDefault(codigo, codigo);
    }

    private static Map<String, String> mapa(String... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put(kv[i], kv[i + 1]);
        }
        return m;
    }
}
