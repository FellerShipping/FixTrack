package Vista;

import java.awt.Component;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.lang.ref.WeakReference;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.text.JTextComponent;

/**
 * Detecta cambios sin guardar en un formulario: guarda una "foto" de los valores
 * y compara. Antes de cambiar de pantalla o de sección se pregunta si se quieren descartar.
 */
public class Cambios {

    private static final List<WeakReference<Cambios>> TODOS = new ArrayList<>();

    private final JComponent[] campos;
    private List<Object> foto;

    private Cambios(JComponent... campos) {
        this.campos = campos;
        marcarGuardado();
    }

    /** Empieza a vigilar los campos (llamar cuando ya tienen sus valores iniciales). */
    public static Cambios vigilar(JComponent... campos) {
        Cambios c = new Cambios(campos);
        if (campos.length > 0) {
            campos[0].putClientProperty("cambios", c);   // vive mientras viva el formulario
        }
        TODOS.add(new WeakReference<>(c));
        return c;
    }

    private List<Object> valores() {
        List<Object> v = new ArrayList<>();
        for (JComponent c : campos) {
            if (c instanceof JTextComponent) {
                v.add(((JTextComponent) c).getText().trim());
            } else if (c instanceof JComboBox) {
                v.add(((JComboBox<?>) c).getSelectedIndex());
            } else if (c instanceof AbstractButton) {
                v.add(((AbstractButton) c).isSelected());
            }
        }
        return v;
    }

    /** Los valores actuales pasan a ser los "guardados" (después de guardar o cargar datos). */
    public final void marcarGuardado() {
        foto = valores();
    }

    public boolean hayCambios() {
        return !valores().equals(foto);
    }

    /** ¿Algún formulario dentro de "raiz" tiene cambios sin guardar? */
    public static boolean hayCambiosEn(Component raiz) {
        if (raiz == null) {
            return false;
        }
        for (Iterator<WeakReference<Cambios>> it = TODOS.iterator(); it.hasNext(); ) {
            Cambios c = it.next().get();
            if (c == null) {
                it.remove();
                continue;
            }
            if (c.campos.length > 0 && c.campos[0].isDisplayable() && esDentro(c.campos[0], raiz) && c.hayCambios()) {
                return true;
            }
        }
        return false;
    }

    private static boolean esDentro(Component c, Component raiz) {
        for (Component p = c; p != null; p = p.getParent()) {
            if (p == raiz) {
                return true;
            }
        }
        return false;
    }

    /** Si hay cambios sin guardar dentro de raiz, pregunta. true = se puede salir. */
    public static boolean puedeSalir(Component raiz) {
        return !hayCambiosEn(raiz)
                || Dialogo.confirmar(raiz, "Hay datos escritos que no se han guardado.\n¿Desea salir y descartarlos?");
    }
}
