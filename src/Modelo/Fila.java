package Modelo;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;

/**
 * Una fila de resultado de una consulta: nombre de columna -> valor.
 * Trae métodos para leer cada valor con el tipo correcto.
 */
public class Fila extends LinkedHashMap<String, Object> {

    /** Texto o null. */
    public String str(String columna) {
        Object v = get(columna);
        return v == null ? null : v.toString();
    }

    /** Texto; si está vacío o es null devuelve el valor de reemplazo. */
    public String texto(String columna, String siVacio) {
        String s = str(columna);
        return (s == null || s.trim().isEmpty()) ? siVacio : s;
    }

    public int entero(String columna) {
        Object v = get(columna);
        if (v == null) {
            return 0;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        if (v instanceof Boolean) {
            return ((Boolean) v) ? 1 : 0;
        }
        return Integer.parseInt(v.toString());
    }

    /** Entero o null (para columnas que pueden ser NULL, como id_tecnico). */
    public Integer enteroONulo(String columna) {
        return get(columna) == null ? null : entero(columna);
    }

    public BigDecimal decimal(String columna) {
        Object v = get(columna);
        if (v == null) {
            return BigDecimal.ZERO;
        }
        if (v instanceof BigDecimal) {
            return (BigDecimal) v;
        }
        return new BigDecimal(v.toString());
    }

    public boolean esNulo(String columna) {
        return get(columna) == null;
    }

    public LocalDateTime fecha(String columna) {
        Object v = get(columna);
        if (v == null) {
            return null;
        }
        if (v instanceof LocalDateTime) {
            return (LocalDateTime) v;
        }
        if (v instanceof Timestamp) {
            return ((Timestamp) v).toLocalDateTime();
        }
        if (v instanceof java.sql.Date) {
            return ((java.sql.Date) v).toLocalDate().atStartOfDay();
        }
        return LocalDateTime.parse(v.toString().replace(' ', 'T'));
    }
}
