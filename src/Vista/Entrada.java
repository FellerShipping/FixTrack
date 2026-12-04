package Vista;

import Util.Formatos;
import javax.swing.JTextField;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/**
 * Filtros de escritura para los campos: impiden escribir lo que no corresponde
 * (letras en un monto, más dígitos de la cuenta, etc.) y dan formato mientras se escribe.
 */
public final class Entrada {

    private Entrada() {
    }

    /** Filtro que recibe el texto completo resultante y devuelve el texto final (o null para rechazar el cambio). */
    private interface Regla {
        String aplicar(String nuevo);
    }

    private static void instalar(JTextField c, Regla r) {
        ((AbstractDocument) c.getDocument()).setDocumentFilter(new DocumentFilter() {
            private void cambiar(FilterBypass fb, String resultado) throws BadLocationException {
                String fin = r.aplicar(resultado);
                if (fin == null) {
                    java.awt.Toolkit.getDefaultToolkit().beep();
                    return;
                }
                String actual = fb.getDocument().getText(0, fb.getDocument().getLength());
                if (!fin.equals(actual)) {
                    fb.replace(0, fb.getDocument().getLength(), fin, null);
                }
            }

            private String actual(FilterBypass fb) throws BadLocationException {
                return fb.getDocument().getText(0, fb.getDocument().getLength());
            }

            @Override
            public void insertString(FilterBypass fb, int off, String txt, AttributeSet a) throws BadLocationException {
                String t = actual(fb);
                cambiar(fb, t.substring(0, off) + txt + t.substring(off));
            }

            @Override
            public void replace(FilterBypass fb, int off, int len, String txt, AttributeSet a) throws BadLocationException {
                String t = actual(fb);
                cambiar(fb, t.substring(0, off) + (txt == null ? "" : txt) + t.substring(off + len));
            }

            @Override
            public void remove(FilterBypass fb, int off, int len) throws BadLocationException {
                String t = actual(fb);
                // Al borrar un guion o el prefijo, se borra también el dígito anterior
                String quitado = t.substring(off, off + len);
                if (len == 1 && !Character.isLetterOrDigit(quitado.charAt(0)) && off > 0 && r instanceof Mascara) {
                    off--;
                    len++;
                }
                cambiar(fb, t.substring(0, off) + t.substring(off + len));
            }
        });
    }

    /** Las máscaras arman el texto a partir de los dígitos. */
    private interface Mascara extends Regla {
    }

    /** Teléfono: solo números; se muestra como (+504) 9999-9999. */
    public static JTextField telefono(JTextField c) {
        instalar(c, (Mascara) nuevo -> {
            String d = Formatos.digitos(nuevo);
            if (nuevo.startsWith("(+504)") || nuevo.startsWith("(+50")) {
                d = d.length() >= 3 ? d.substring(3) : "";
            } else if (d.length() > 8 && d.startsWith("504")) {
                d = d.substring(3);
            }
            if (d.length() > 8) {
                return null;
            }
            return Formatos.telefonoParcial(d);
        });
        c.setToolTipText("Escriba los 8 dígitos; el formato (+504) 9999-9999 se pone solo");
        return c;
    }

    /** Identidad 0801-1990-01234 (y con rtn = true también RTN de 14 dígitos). */
    public static JTextField identidad(JTextField c, boolean rtn) {
        int max = rtn ? 14 : 13;
        instalar(c, (Mascara) nuevo -> {
            String d = Formatos.digitos(nuevo);
            return d.length() > max ? null : Formatos.identidadParcial(d);
        });
        c.setToolTipText(rtn ? "13 dígitos (identidad) o 14 (RTN); los guiones se ponen solos"
                : "13 dígitos; los guiones se ponen solos (0801-1990-01234)");
        return c;
    }

    /** Fecha AAAA-MM-DD: solo números, los guiones se ponen solos. */
    public static JTextField fecha(JTextField c) {
        instalar(c, (Mascara) nuevo -> {
            String d = Formatos.digitos(nuevo);
            if (d.length() > 8) {
                return null;
            }
            if (d.length() <= 4) {
                return d;
            }
            if (d.length() <= 6) {
                return d.substring(0, 4) + "-" + d.substring(4);
            }
            return d.substring(0, 4) + "-" + d.substring(4, 6) + "-" + d.substring(6);
        });
        c.setToolTipText("Año-mes-día, por ejemplo 2026-11-30 (solo números)");
        return c;
    }

    /** Monto en lempiras: hasta 8 enteros y 2 decimales con punto. */
    public static JTextField monto(JTextField c) {
        instalar(c, nuevo -> nuevo.isEmpty() || nuevo.matches("\\d{1,8}(\\.\\d{0,2})?") ? nuevo : null);
        c.setToolTipText("Solo números, con punto decimal (ej. 1500.00)");
        return c;
    }

    /** Número entero de hasta "digitos" cifras. */
    public static JTextField entero(JTextField c, int digitos) {
        instalar(c, nuevo -> nuevo.isEmpty() || nuevo.matches("\\d{1," + digitos + "}") ? nuevo : null);
        c.setToolTipText("Solo números enteros");
        return c;
    }

    /** Solo dígitos, exactamente hasta n (ej. últimos 4 de la tarjeta). */
    public static JTextField digitos(JTextField c, int n) {
        return entero(c, n);
    }

    /** Texto con caracteres permitidos (expresión de un carácter, ej. "[\\p{L} ]") y largo máximo. */
    public static JTextField texto(JTextField c, String caracteres, int max) {
        instalar(c, nuevo -> nuevo.length() <= max && (nuevo.isEmpty() || nuevo.matches(caracteres)) ? nuevo : null);
        return c;
    }

    /** Nombre de persona: solo letras, espacios y . ' - */
    public static JTextField nombrePersona(JTextField c, int max) {
        return texto(c, Formatos.RE_NOMBRE_PERSONA, max);
    }

    /** Texto general (empresa, marca, modelo, repuesto...). */
    public static JTextField textoGeneral(JTextField c, int max) {
        return texto(c, Formatos.RE_TEXTO_GENERAL, max);
    }

    /** Pasa a mayúsculas y deja solo letras, números y guiones (series, referencias). */
    public static JTextField codigo(JTextField c, int max) {
        instalar(c, nuevo -> {
            String m = nuevo.toUpperCase();
            return m.length() <= max && (m.isEmpty() || m.matches("[A-Z0-9-]+")) ? m : null;
        });
        return c;
    }

    /** Correo: sin espacios y en minúsculas. */
    public static JTextField correo(JTextField c) {
        instalar(c, nuevo -> {
            String m = nuevo.toLowerCase().replace(" ", "");
            return m.length() <= 120 ? m : null;
        });
        return c;
    }

    /** Usuario: minúsculas, números, punto y guion bajo. */
    public static JTextField usuario(JTextField c) {
        instalar(c, nuevo -> {
            String m = nuevo.toLowerCase();
            return m.length() <= 50 && (m.isEmpty() || m.matches("[a-z0-9._]+")) ? m : null;
        });
        return c;
    }

    /** Solo limita el largo. */
    public static JTextField largo(JTextField c, int max) {
        instalar(c, nuevo -> nuevo.length() <= max ? nuevo : null);
        return c;
    }

    /** Limita el largo de un área de texto. */
    public static javax.swing.JTextArea largo(javax.swing.JTextArea a, int max) {
        ((AbstractDocument) a.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int off, String txt, AttributeSet at) throws BadLocationException {
                if (fb.getDocument().getLength() + txt.length() <= max) {
                    super.insertString(fb, off, txt, at);
                }
            }

            @Override
            public void replace(FilterBypass fb, int off, int len, String txt, AttributeSet at) throws BadLocationException {
                if (fb.getDocument().getLength() - len + (txt == null ? 0 : txt.length()) <= max) {
                    super.replace(fb, off, len, txt, at);
                }
            }
        });
        return a;
    }
}
