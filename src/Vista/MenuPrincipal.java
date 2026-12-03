package Vista;

import Modelo.Catalogos;
import Modelo.DashboardDAO;
import Modelo.Fila;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

/**
 * Inicio (dashboard): indicadores según el rol, tickets urgentes, tickets por estado
 * y panel de solicitudes de repuestos (igual que la versión web).
 */
public class MenuPrincipal extends JPanel {

    private JLabel lblRol;

    public MenuPrincipal(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, encabezado(), 24);

        DashboardDAO.Datos d;
        try {
            d = new DashboardDAO().cargar(Sesion.getRol(), Sesion.getId());
        } catch (Exception ex) {
            ex.printStackTrace();
            UI.apilar(pagina, UI.nota("No se pudo leer la base de datos: " + ex.getMessage(), UI.ROJO), 0);
            add(UI.conScroll(pagina), BorderLayout.CENTER);
            return;
        }

        lblRol.setText(Catalogos.texto(Catalogos.ROLES, Sesion.getRol()) + "  ·  " + d.subtitulo);

        // ---- Indicadores ----
        JPanel[] kpis = new JPanel[d.kpis.size()];
        for (int i = 0; i < kpis.length; i++) {
            DashboardDAO.Kpi k = d.kpis.get(i);
            Color c = "peligro".equals(k.tono) ? UI.ROJO : "aviso".equals(k.tono) ? UI.AMBAR
                    : "naranja".equals(k.tono) ? UI.NARANJA : (i % 2 == 0 ? UI.AZUL_ELECTRICO : UI.AZUL_MARINO);
            kpis[i] = UI.kpi(k.titulo, String.valueOf(k.valor), c);
        }
        UI.apilar(pagina, UI.filaKpis(kpis), 22);

        // ---- Urgentes + por estado ----
        JPanel dos = new UI.Bloque(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 0.66;
        g.insets = new Insets(0, 0, 0, 16);
        dos.add(urgentes(d.urgentes), g);
        g.gridx = 1;
        g.weightx = 0.34;
        g.insets = new Insets(0, 0, 0, 0);
        dos.add(porEstado(d.porEstado), g);
        UI.apilar(pagina, dos, 22);

        // ---- Solicitudes de repuestos ----
        if (d.tituloSolicitudes != null) {
            UI.apilar(pagina, solicitudes(d.tituloSolicitudes, d.solicitudes), 0);
        }
        add(UI.conScroll(pagina), BorderLayout.CENTER);
    }

    private JPanel encabezado() {
        JPanel p = new UI.Bloque(new BorderLayout(15, 0));
        String nombre = Sesion.getNombre() == null || Sesion.getNombre().isEmpty() ? Sesion.getUsuario() : Sesion.getNombre();
        p.add(avatar(nombre), BorderLayout.WEST);
        JPanel textos = new JPanel();
        textos.setLayout(new BoxLayout(textos, BoxLayout.Y_AXIS));
        textos.setOpaque(false);
        textos.add(UI.etiqueta("Bienvenido(a), " + nombre, 29, true, UI.GRIS_OSCURO));
        lblRol = UI.etiqueta("Rol: " + Sesion.getRol(), 16, false, UI.GRIS_MEDIO);
        textos.add(lblRol);
        p.add(textos, BorderLayout.CENTER);
        return p;
    }

    private JPanel avatar(String nombre) {
        String inicial = nombre.isEmpty() ? "?" : nombre.substring(0, 1).toUpperCase();
        JPanel c = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UI.AZUL_ELECTRICO);
                int d = Math.min(getWidth(), getHeight());
                g2.fillOval(0, 0, d, d);
                g2.setColor(Color.WHITE);
                g2.setFont(UI.fuente(Font.BOLD, 23));
                java.awt.FontMetrics fm = g2.getFontMetrics();
                g2.drawString(inicial, (d - fm.stringWidth(inicial)) / 2, (d - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        int d = 54 + Util.Letra.EXTRA;
        c.setPreferredSize(new Dimension(d, d));
        c.setOpaque(false);
        JPanel envoltura = new JPanel(new BorderLayout());
        envoltura.setOpaque(false);
        envoltura.add(c, BorderLayout.NORTH);
        return envoltura;
    }

    private JPanel urgentes(List<Fila> filas) {
        if (filas.isEmpty()) {
            return UI.seccion("Tickets urgentes", UI.ayuda("No hay tickets pendientes."));
        }
        DefaultTableModel m = UI.modelo("Ticket", "Cliente", "Equipo", "Prioridad", "Ingreso", "Técnico", "Estado");
        for (Fila f : filas) {
            m.addRow(new Object[]{"#" + UI.num(f.entero("id_ticket")), f.str("cliente"), f.str("equipo"),
                Catalogos.texto(Catalogos.PRIORIDADES, f.str("prioridad")),
                UI.fecha(f.fecha("fecha_ingreso")) + "  (hace " + f.entero("dias") + " días)",
                f.texto("tecnico", "Sin asignar"), Catalogos.texto(Catalogos.ESTADOS, f.str("estado"))});
        }
        JTable t = UI.tabla(m);
        UI.anchos(t, 70, 170, 150, 80, 190, 140, 120);
        abrirAlDobleClic(t, null);
        JPanel cont = new JPanel(new BorderLayout(0, 8));
        cont.setOpaque(false);
        cont.add(UI.ayuda("Ordenados por prioridad (alta primero) y por el ingreso más antiguo. Doble clic para abrir el ticket."),
                BorderLayout.NORTH);
        cont.add(UI.scrollTabla(t, 44 * filas.size() + 40), BorderLayout.CENTER);
        return UI.seccion("Tickets urgentes", cont);
    }

    /** Barras horizontales con la cantidad de tickets en cada estado. */
    private JPanel porEstado(List<Fila> filas) {
        int total = 0;
        for (Fila f : filas) {
            total += f.entero("n");
        }
        final int tot = Math.max(1, total);
        JPanel barras = new JPanel();
        barras.setLayout(new BoxLayout(barras, BoxLayout.Y_AXIS));
        barras.setOpaque(false);
        if (filas.isEmpty()) {
            barras.add(UI.ayuda("Sin tickets."));
        }
        for (Fila f : filas) {
            String texto = Catalogos.texto(Catalogos.ESTADOS, f.str("estado"));
            int n = f.entero("n");
            Color color = UI.colorEtiqueta(texto) == null ? UI.GRIS_MEDIO : UI.colorEtiqueta(texto);
            JLabel l = UI.etiqueta(texto + " (" + n + ")", 14, false, UI.GRIS_OSCURO);
            l.setAlignmentX(LEFT_ALIGNMENT);
            barras.add(l);
            JPanel barra = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(238, 240, 243));
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                    g2.setColor(color);
                    g2.fillRoundRect(0, 0, Math.max(6, getWidth() * n / tot), getHeight(), 8, 8);
                    g2.dispose();
                }
            };
            barra.setOpaque(false);
            barra.setPreferredSize(new Dimension(100, 10));
            barra.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
            barra.setAlignmentX(LEFT_ALIGNMENT);
            barras.add(Box.createVerticalStrut(4));
            barras.add(barra);
            barras.add(Box.createVerticalStrut(12));
        }
        return UI.seccion("Tickets por estado", barras);
    }

    private JPanel solicitudes(String titulo, List<Fila> filas) {
        JPanel cont = new JPanel(new BorderLayout(0, 10));
        cont.setOpaque(false);
        if (filas.isEmpty()) {
            cont.add(UI.ayuda("No hay solicitudes para mostrar."), BorderLayout.CENTER);
        } else {
            DefaultTableModel m = UI.modelo("Ticket", "Repuesto", "Cantidad", "Técnico", "Estado");
            for (Fila s : filas) {
                m.addRow(new Object[]{"#" + UI.num(s.entero("id_ticket")), s.str("codigo") + " — " + s.str("repuesto"),
                    s.entero("cantidad"), s.str("tecnico"), Catalogos.texto(Catalogos.ESTADOS_SOLICITUD, s.str("estado"))});
            }
            JTable t = UI.tabla(m);
            UI.anchos(t, 80, 300, 80, 170, 120);
            abrirAlDobleClic(t, "Solicitudes");
            cont.add(UI.ayuda("Doble clic para abrir el ticket en la pestaña de solicitudes."), BorderLayout.NORTH);
            cont.add(UI.scrollTabla(t, 44 * filas.size() + 40), BorderLayout.CENTER);
        }
        if (Util.Permisos.puede("inventario")) {
            cont.add(UI.fila(UI.boton("Ver historial de solicitudes", Icono.Tipo.INVENTARIO, UI.SECUNDARIO,
                    () -> Shell.irA("inventario"))), BorderLayout.SOUTH);
        }
        return UI.seccion(titulo, cont);
    }

    /** Doble clic en una fila -> abre el ticket (la primera columna es "#0023"). */
    private void abrirAlDobleClic(JTable t, String pestana) {
        t.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Object v = UI.seleccionado(t, 0);
                    if (v != null) {
                        Shell.abrirTicket(Integer.parseInt(v.toString().replace("#", "")), pestana);
                    }
                }
            }
        });
    }
}
