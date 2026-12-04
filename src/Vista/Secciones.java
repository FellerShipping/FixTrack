package Vista;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.border.EmptyBorder;

/**
 * Secciones de una pantalla con un botón de menú (☰): muestra la sección actual y,
 * al pulsarlo, despliega la lista para elegir otra. Ocupa menos espacio que una fila de pestañas.
 * Si la sección actual tiene datos sin guardar, pide confirmación antes de cambiar.
 */
public class Secciones extends JPanel {

    private final JPanel cartas = new JPanel(new CardLayout());
    private final Map<String, JComponent> contenidos = new LinkedHashMap<>();
    private final Map<String, Icono.Tipo> iconos = new LinkedHashMap<>();
    private final Map<String, String> rotulos = new LinkedHashMap<>();
    private final UI.Boton boton = new UI.Boton("", Icono.Tipo.MENU, UI.MARINO);
    private final JPanel derecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private String actual;
    private Runnable alCambiar;

    public Secciones() {
        super(new BorderLayout(0, 14));
        setOpaque(false);
        cartas.setOpaque(false);
        derecha.setOpaque(false);
        boton.setFont(UI.fuente(Font.BOLD, 16));
        boton.setToolTipText("Elegir sección");
        boton.addActionListener(e -> desplegar());
        JPanel barra = new JPanel(new BorderLayout(10, 0));
        barra.setOpaque(false);
        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        izq.setOpaque(false);
        izq.add(boton);
        barra.add(izq, BorderLayout.WEST);
        barra.add(derecha, BorderLayout.EAST);
        add(barra, BorderLayout.NORTH);
        add(cartas, BorderLayout.CENTER);
    }

    /** Agrega una sección. El contenido ocupa todo el espacio disponible. */
    public void agregar(String nombre, Icono.Tipo icono, JComponent contenido) {
        contenidos.put(nombre, contenido);
        iconos.put(nombre, icono);
        rotulos.put(nombre, nombre);
        cartas.add(contenido, nombre);
        if (actual == null) {
            mostrarSinPreguntar(nombre);
        }
        boton.setVisible(contenidos.size() > 1 || boton.isVisible());
    }

    /** Agrega una sección con scroll (para formularios largos). */
    public void agregarDesplazable(String nombre, Icono.Tipo icono, JComponent contenido) {
        JPanel col = UI.columna();
        col.add(contenido);
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(col, BorderLayout.NORTH);
        javax.swing.JScrollPane s = UI.conScroll(p);
        agregar(nombre, icono, s);
    }

    /** Botones a la derecha de la barra (por ejemplo, "+ Nuevo cliente"). */
    public void agregarADerecha(Component c) {
        derecha.add(c);
    }

    /** Texto visible de una sección (por ejemplo, con un contador). */
    public void rotular(String nombre, String texto) {
        if (rotulos.containsKey(nombre)) {
            rotulos.put(nombre, texto);
            if (nombre.equals(actual)) {
                actualizarBoton();
            }
        }
    }

    /** Se ejecuta cada vez que cambia la sección visible. */
    public void alCambiar(Runnable r) {
        this.alCambiar = r;
    }

    public String actual() {
        return actual;
    }

    public boolean tiene(String nombre) {
        return contenidos.containsKey(nombre);
    }

    /** Cambia de sección preguntando si hay cambios sin guardar en la actual. */
    public boolean mostrar(String nombre) {
        if (!contenidos.containsKey(nombre) || nombre.equals(actual)) {
            return true;
        }
        if (actual != null && !Cambios.puedeSalir(contenidos.get(actual))) {
            return false;
        }
        mostrarSinPreguntar(nombre);
        return true;
    }

    public void mostrarSinPreguntar(String nombre) {
        actual = nombre;
        ((CardLayout) cartas.getLayout()).show(cartas, nombre);
        actualizarBoton();
        revalidate();
        repaint();
        if (alCambiar != null) {
            alCambiar.run();
        }
    }

    private void actualizarBoton() {
        boton.setText(rotulos.get(actual) + "   ▾");
    }

    private void desplegar() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBorder(new EmptyBorder(6, 0, 6, 0));
        for (String nombre : contenidos.keySet()) {
            boolean es = nombre.equals(actual);
            JMenuItem item = new JMenuItem(rotulos.get(nombre),
                    new Icono(iconos.get(nombre) == null ? Icono.Tipo.MENU : iconos.get(nombre), 18, es ? UI.AZUL_ELECTRICO : UI.GRIS_OSCURO));
            item.setFont(UI.fuente(es ? Font.BOLD : Font.PLAIN, 16));
            item.setForeground(es ? UI.AZUL_ELECTRICO : UI.GRIS_OSCURO);
            item.setBorder(new EmptyBorder(9, 14, 9, 30));
            item.setIconTextGap(12);
            item.addActionListener(e -> mostrar(nombre));
            menu.add(item);
        }
        menu.setPreferredSize(new Dimension(Math.max(boton.getWidth(), menu.getPreferredSize().width), menu.getPreferredSize().height));
        menu.show(boton, 0, boton.getHeight() + 4);
    }
}
