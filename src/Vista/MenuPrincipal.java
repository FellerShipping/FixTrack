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

        // ---- Tickets urgentes (a todo el ancho) ----
        UI.apilar(pagina, urgentes(d.urgentes), 22);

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
        UI.anchos(t, 75, 220, 200, 80, 200, 160, 120);
        Tablas.enlaceTicket(t, 0, id -> Shell.abrirTicket(id, null));
        JPanel cont = new JPanel(new BorderLayout(0, 8));
        cont.setOpaque(false);
        cont.add(UI.ayuda("Ordenados por prioridad (alta primero) y por el ingreso más antiguo. Clic en el número para abrir el ticket."),
                BorderLayout.NORTH);
        cont.add(UI.scrollTabla(t, 44 * filas.size() + 40), BorderLayout.CENTER);
        return UI.seccion("Tickets urgentes", cont);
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
            UI.anchos(t, 80, 320, 80, 180, 120);
            Tablas.enlaceTicket(t, 0, id -> Shell.abrirTicket(id, "Solicitudes"));
            cont.add(UI.ayuda("Clic en el número de ticket para abrirlo en la sección de solicitudes."), BorderLayout.NORTH);
            cont.add(UI.scrollTabla(t, 44 * filas.size() + 40), BorderLayout.CENTER);
        }
        if (Util.Permisos.puede("inventario")) {
            cont.add(UI.fila(UI.boton("Ver todas las solicitudes", Icono.Tipo.INVENTARIO, UI.SECUNDARIO,
                    () -> Shell.abrirInventario("Solicitudes de repuestos"))), BorderLayout.SOUTH);
        }
        return UI.seccion(titulo, cont);
    }
}
