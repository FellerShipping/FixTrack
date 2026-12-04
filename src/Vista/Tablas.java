package Vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;

/**
 * Ayudas para tablas: columna de ticket como enlace (un clic abre el ticket)
 * y columna de acciones con botones en cada fila.
 */
public final class Tablas {

    private Tablas() {
    }

    /** Busca la columna visible que corresponde a una columna del modelo. */
    private static int vista(JTable t, int colModelo) {
        return t.convertColumnIndexToView(colModelo);
    }

    /**
     * La columna (del modelo) muestra "#0023": se pinta como enlace y un clic abre ese ticket.
     */
    public static void enlaceTicket(JTable t, int colModelo, IntConsumer abrir) {
        TableColumn col = t.getColumnModel().getColumn(vista(t, colModelo));
        col.setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) tb.getDefaultRenderer(Object.class).getTableCellRendererComponent(tb, v, sel, false, r, c);
                l.setText("<html><u>" + (v == null ? "" : v) + "</u></html>");
                l.setForeground(UI.AZUL_ELECTRICO);
                l.setFont(UI.fuente(Font.BOLD, 15));
                l.setToolTipText("Abrir el ticket");
                return l;
            }
        });
        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = t.rowAtPoint(e.getPoint()), c = t.columnAtPoint(e.getPoint());
                if (fila < 0 || c != vista(t, colModelo)) {
                    return;
                }
                Object v = t.getModel().getValueAt(t.convertRowIndexToModel(fila), colModelo);
                String d = v == null ? "" : v.toString().replaceAll("\\D", "");
                if (!d.isEmpty()) {
                    abrir.accept(Integer.parseInt(d));
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                cursor(t, e);
            }
        };
        t.addMouseListener(m);
        t.addMouseMotionListener(m);
        registrarColumnaClic(t, colModelo);
    }

    /**
     * Columna de acciones: el valor de la celda es "Editar|Desactivar" (las acciones de esa fila).
     * Al pulsar una, se llama accion(filaDelModelo, nombreDeLaAccion).
     */
    public static void acciones(JTable t, int colModelo, BiConsumer<Integer, String> accion) {
        TableColumn col = t.getColumnModel().getColumn(vista(t, colModelo));
        Botonera r = new Botonera();
        col.setCellRenderer(r);
        if (t.getRowSorter() instanceof TableRowSorter) {
            ((TableRowSorter<?>) t.getRowSorter()).setSortable(colModelo, false);
        }
        MouseAdapter m = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                String a = accionEn(t, colModelo, r, e.getPoint());
                if (a != null) {
                    int fila = t.convertRowIndexToModel(t.rowAtPoint(e.getPoint()));
                    accion.accept(fila, a);
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                cursor(t, e);
            }
        };
        t.addMouseListener(m);
        t.addMouseMotionListener(m);
        registrarColumnaClic(t, colModelo);
    }

    /** Columnas que reaccionan al clic (para poner la mano como cursor). */
    private static void registrarColumnaClic(JTable t, int colModelo) {
        Object o = t.getClientProperty("columnasClic");
        java.util.Set<Integer> s = o instanceof java.util.Set ? cast(o) : new java.util.HashSet<>();
        s.add(colModelo);
        t.putClientProperty("columnasClic", s);
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<Integer> cast(Object o) {
        return (java.util.Set<Integer>) o;
    }

    private static void cursor(JTable t, MouseEvent e) {
        int c = t.columnAtPoint(e.getPoint());
        Object o = t.getClientProperty("columnasClic");
        boolean mano = c >= 0 && t.rowAtPoint(e.getPoint()) >= 0 && o instanceof java.util.Set
                && cast(o).contains(t.convertColumnIndexToModel(c));
        t.setCursor(mano ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
    }

    /** Qué acción está bajo el punto (o null). */
    private static String accionEn(JTable t, int colModelo, Botonera r, Point p) {
        int fila = t.rowAtPoint(p), c = t.columnAtPoint(p);
        if (fila < 0 || c != vista(t, colModelo)) {
            return null;
        }
        Rectangle celda = t.getCellRect(fila, c, false);
        Component comp = r.getTableCellRendererComponent(t, t.getValueAt(fila, c), false, false, fila, c);
        comp.setBounds(0, 0, celda.width, celda.height);
        comp.doLayout();
        Component hijo = ((JPanel) comp).getComponentAt(p.x - celda.x, p.y - celda.y);
        return hijo instanceof JLabel && hijo.isVisible() ? (String) ((JLabel) hijo).getClientProperty("accion") : null;
    }

    /** Pinta los botones de la fila. */
    private static class Botonera extends JPanel implements TableCellRenderer {
        Botonera() {
            super(new FlowLayout(FlowLayout.LEFT, 6, 0));
        }

        @Override
        public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean f, int r, int c) {
            removeAll();
            setBackground(sel ? tb.getSelectionBackground() : (r % 2 == 0 ? Color.WHITE : new Color(249, 250, 251)));
            String s = v == null ? "" : v.toString();
            int alto = tb.getRowHeight();
            for (String a : s.split("\\|")) {
                if (a.isEmpty()) {
                    continue;
                }
                JLabel l = new JLabel(a);
                l.putClientProperty("accion", a);
                Color color = colorAccion(a);
                l.setForeground(color);
                l.setFont(UI.fuente(Font.BOLD, 13));
                l.setOpaque(true);
                l.setBackground(new Color(color.getRed(), color.getGreen(), color.getBlue(), 28));
                l.setBorder(new EmptyBorder(3, 9, 3, 9));
                add(l);
            }
            ((FlowLayout) getLayout()).setVgap(Math.max(0, (alto - (24 + Util.Letra.EXTRA)) / 2));
            return this;
        }
    }

    static Color colorAccion(String a) {
        String s = a.toLowerCase();
        if (s.startsWith("desactivar") || s.startsWith("rechazar") || s.startsWith("eliminar")) {
            return UI.ROJO;
        }
        if (s.startsWith("autorizar") || s.startsWith("activar")) {
            return UI.VERDE;
        }
        return UI.AZUL_ELECTRICO;
    }

    /** Une las acciones visibles de una fila en el texto de la celda. */
    public static String unir(String... acciones) {
        StringBuilder sb = new StringBuilder();
        for (String a : acciones) {
            if (a != null && !a.isEmpty()) {
                sb.append(sb.length() > 0 ? "|" : "").append(a);
            }
        }
        return sb.toString();
    }

    /** Ancho de la columna de acciones según cuántos botones caben. */
    public static void anchoAcciones(JTable t, int colModelo, int ancho) {
        TableColumn col = t.getColumnModel().getColumn(vista(t, colModelo));
        int a = ancho + ancho * Util.Letra.EXTRA / 10;
        col.setPreferredWidth(a);
        col.setMinWidth(a);
    }
}
