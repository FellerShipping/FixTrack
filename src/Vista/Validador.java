package Vista;

import Util.Formatos;
import java.awt.Component;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/**
 * Revisa un formulario antes de guardar: junta todos los errores, marca en rojo los campos
 * con problema y muestra un solo mensaje claro. El borde rojo se quita al corregir el campo.
 */
public class Validador {

    private final List<String> errores = new ArrayList<>();
    private final List<JComponent> marcados = new ArrayList<>();

    private void error(JComponent c, String mensaje) {
        errores.add("• " + mensaje);
        if (c != null) {
            marcados.add(c);
        }
    }

    private static String txt(JTextComponent c) {
        return c.getText().trim();
    }

    public Validador requerido(JTextComponent c, String nombre) {
        if (txt(c).isEmpty()) {
            error(c, nombre + " es obligatorio.");
        }
        return this;
    }

    /** Texto con un mínimo de letras (evita "...." o "aaaa"). */
    public Validador texto(JTextComponent c, String nombre, int minLetras, boolean obligatorio) {
        String t = txt(c);
        if (t.isEmpty()) {
            if (obligatorio) {
                error(c, nombre + " es obligatorio.");
            }
        } else if (!Formatos.textoRazonable(t, minLetras)) {
            error(c, nombre + " no es válido: escriba al menos " + minLetras + " letras, sin repetir la misma tecla.");
        }
        return this;
    }

    public Validador telefono(JTextField c, boolean obligatorio) {
        String t = txt(c);
        if (t.isEmpty()) {
            if (obligatorio) {
                error(c, "El teléfono es obligatorio: (+504) y 8 dígitos.");
            }
        } else if (!t.matches(Formatos.RE_TELEFONO)) {
            error(c, "El teléfono debe tener 8 dígitos y empezar con 2, 3, 7, 8 o 9: (+504) 9999-9999.");
        }
        return this;
    }

    public Validador identidad(JTextField c, String nombre, boolean rtn, boolean obligatorio) {
        String t = txt(c);
        if (t.isEmpty()) {
            if (obligatorio) {
                error(c, nombre + " es obligatoria.");
            }
        } else if (Formatos.identidad(t, rtn) == null || !(t.matches(Formatos.RE_DNI) || (rtn && t.matches(Formatos.RE_RTN)))) {
            error(c, nombre + (rtn ? " debe tener 13 dígitos (0801-1990-01234) o 14 si es RTN (0801-1990-012345)"
                    : " debe tener 13 dígitos (0801-1990-01234)") + "; los dos primeros son el departamento (01 a 18).");
        }
        return this;
    }

    public Validador correo(JTextField c, boolean obligatorio) {
        String t = txt(c);
        if (t.isEmpty()) {
            if (obligatorio) {
                error(c, "El correo es obligatorio.");
            }
        } else if (!Formatos.correo(t)) {
            error(c, "El correo no es válido (ejemplo: nombre@correo.com).");
        }
        return this;
    }

    /** Monto con punto decimal. mayorQueCero = no acepta 0. */
    public Validador monto(JTextField c, String nombre, boolean mayorQueCero) {
        String t = txt(c);
        if (!t.matches("\\d{1,8}(\\.\\d{1,2})?")) {
            error(c, nombre + " debe ser un monto válido (ej. 150.00).");
        } else if (mayorQueCero && new BigDecimal(t).signum() <= 0) {
            error(c, nombre + " debe ser mayor que 0.");
        }
        return this;
    }

    public Validador entero(JTextField c, String nombre, int min, int max, boolean obligatorio) {
        String t = txt(c);
        if (t.isEmpty()) {
            if (obligatorio) {
                error(c, nombre + " es obligatorio.");
            }
            return this;
        }
        long v = t.matches("\\d{1,9}") ? Long.parseLong(t) : -1;
        if (v < min || v > max) {
            error(c, nombre + " debe ser un número entre " + min + " y " + max + ".");
        }
        return this;
    }

    /** Fecha AAAA-MM-DD opcional. */
    public Validador fecha(JTextField c, String nombre) {
        String t = txt(c);
        if (!t.isEmpty()) {
            try {
                LocalDate f = LocalDate.parse(t);
                if (f.isAfter(LocalDate.now().plusYears(1)) || f.getYear() < 2000) {
                    error(c, nombre + " está fuera de rango.");
                }
            } catch (Exception e) {
                error(c, nombre + " no es una fecha válida (año-mes-día, ej. 2026-11-30).");
            }
        }
        return this;
    }

    /** Combo de ItemCombo con algo elegido (valor no vacío). */
    public Validador eleccion(JComboBox<Modelo.ItemCombo> c, String mensaje) {
        if (UI.valor(c).isEmpty()) {
            error(c, mensaje);
        }
        return this;
    }

    /** Regla libre: si no se cumple, agrega el mensaje (y marca el campo, si se indica). */
    public Validador regla(boolean cumple, JComponent c, String mensaje) {
        if (!cumple) {
            error(c, mensaje);
        }
        return this;
    }

    public boolean hayErrores() {
        return !errores.isEmpty();
    }

    /** Si hay errores, marca los campos, muestra el mensaje y devuelve false. */
    public boolean ok(Component origen) {
        if (errores.isEmpty()) {
            return true;
        }
        for (JComponent c : marcados) {
            marcar(c);
        }
        Dialogo.aviso(origen, "Revise los campos marcados", String.join("\n", errores));
        if (!marcados.isEmpty()) {
            SwingUtilities.invokeLater(marcados.get(0)::requestFocusInWindow);
        }
        return false;
    }

    /** Pone el borde rojo; se quita solo cuando el usuario cambia el campo. */
    static void marcar(JComponent c) {
        JComponent destino = c;
        if (c.getParent() != null && c.getParent().getParent() instanceof JScrollPane) {
            destino = (JComponent) c.getParent().getParent();   // área de texto: se marca el recuadro
        }
        final JComponent d = destino;
        if (d.getClientProperty("bordeOriginal") == null) {
            Border original = d.getBorder();
            d.putClientProperty("bordeOriginal", original == null ? BorderFactory.createEmptyBorder() : original);
        }
        d.setBorder(BorderFactory.createCompoundBorder(new UI.BordeRedondeado(UI.ROJO),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        if (d instanceof JScrollPane || d instanceof JComboBox) {
            d.setBorder(BorderFactory.createLineBorder(UI.ROJO, 2));
        }
        Runnable quitar = () -> {
            Object o = d.getClientProperty("bordeOriginal");
            if (o instanceof Border) {
                d.setBorder((Border) o);
                d.putClientProperty("bordeOriginal", null);
            }
        };
        if (c instanceof JTextComponent) {
            ((JTextComponent) c).getDocument().addDocumentListener(new DocumentListener() {
                private void quitarUnaVez() {
                    quitar.run();
                    ((JTextComponent) c).getDocument().removeDocumentListener(this);
                }

                @Override public void insertUpdate(DocumentEvent e) { quitarUnaVez(); }
                @Override public void removeUpdate(DocumentEvent e) { quitarUnaVez(); }
                @Override public void changedUpdate(DocumentEvent e) { }
            });
        } else if (c instanceof JComboBox) {
            ((JComboBox<?>) c).addActionListener(e -> quitar.run());
        }
    }
}
