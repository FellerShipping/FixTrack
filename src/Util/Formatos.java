package Util;

/**
 * Formatos de Honduras usados en todo el sistema.
 *  Teléfono:  (+504) 9999-9999   (8 dígitos; empieza en 2, 3, 7, 8 o 9)
 *  Identidad: 0801-1990-01234    (DNI, 13 dígitos; los 2 primeros son el departamento 01-18)
 *  RTN:       0801-1990-012345   (14 dígitos, para empresas)
 */
public final class Formatos {

    public static final String RE_TELEFONO = "\\(\\+504\\) [2389]\\d{3}-\\d{4}";
    public static final String RE_DNI = "\\d{4}-\\d{4}-\\d{5}";
    public static final String RE_RTN = "\\d{4}-\\d{4}-\\d{6}";
    /** Letras (con tildes), espacios y . ' - */
    public static final String RE_NOMBRE_PERSONA = "[\\p{L} .'-]+";
    /** Nombres de empresas, marcas, modelos o repuestos: letras, números y signos comunes. */
    public static final String RE_TEXTO_GENERAL = "[\\p{L}\\p{N} .,'&()/#+\"-]+";

    private Formatos() {
    }

    public static String digitos(String s) {
        return s == null ? "" : s.replaceAll("\\D", "");
    }

    /** Cualquier forma de escribirlo -> (+504) 9999-9999, o null si no son 8 dígitos válidos. */
    public static String telefono(String s) {
        String d = digitos(s);
        if (d.length() == 11 && d.startsWith("504")) {
            d = d.substring(3);
        }
        if (d.length() != 8 || "2389".indexOf(d.charAt(0)) < 0) {
            return null;
        }
        return "(+504) " + d.substring(0, 4) + "-" + d.substring(4);
    }

    /** Lo que se ve mientras se escribe el teléfono (parcial). */
    public static String telefonoParcial(String d) {
        if (d.isEmpty()) {
            return "";
        }
        return "(+504) " + (d.length() <= 4 ? d : d.substring(0, 4) + "-" + d.substring(4));
    }

    /** 13 dígitos -> 0801-1990-01234 ; con rtn = true también acepta 14 -> 0801-1990-012345. Si no, null. */
    public static String identidad(String s, boolean rtn) {
        String d = digitos(s);
        if (d.length() == 13 || (rtn && d.length() == 14)) {
            int depto = Integer.parseInt(d.substring(0, 2));
            if (depto < 1 || depto > 18) {
                return null;
            }
            return d.substring(0, 4) + "-" + d.substring(4, 8) + "-" + d.substring(8);
        }
        return null;
    }

    /** Lo que se ve mientras se escribe la identidad (parcial). */
    public static String identidadParcial(String d) {
        if (d.length() <= 4) {
            return d;
        }
        if (d.length() <= 8) {
            return d.substring(0, 4) + "-" + d.substring(4);
        }
        return d.substring(0, 4) + "-" + d.substring(4, 8) + "-" + d.substring(8);
    }

    /** true si el texto tiene al menos "minimo" letras y no es una tecla repetida (aaaa, jjjj). */
    public static boolean textoRazonable(String s, int minimo) {
        if (s == null) {
            return false;
        }
        String t = s.trim();
        long letras = t.chars().filter(Character::isLetter).count();
        return letras >= minimo && !t.matches(".*(.)\\1{3,}.*");
    }

    public static boolean correo(String s) {
        return s != null && s.length() <= 120 && s.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }
}
