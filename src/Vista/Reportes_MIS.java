package Vista;

import Modelo.Catalogos;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.ReporteDAO;
import soportetecnico_g7.CambiarEscena;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Reportes (MIS): indicadores del taller por periodo y cuatro gráficas
 * (tickets por estado, por técnico, repuestos más usados y facturación por mes).
 */
public class Reportes_MIS extends JPanel {

    private final ReporteDAO dao = new ReporteDAO();
    private final JComboBox<ItemCombo> periodo = UI.combo();
    private final JLabel kTickets = UI.etiqueta("—", 34, true, UI.AZUL_ELECTRICO);
    private final JLabel kEntregados = UI.etiqueta("—", 34, true, UI.AZUL_MARINO);
    private final JLabel kFacturado = UI.etiqueta("—", 34, true, UI.VERDE);
    private final JLabel kSolicitudes = UI.etiqueta("—", 34, true, UI.AMBAR);
    private final Grafica gEstado = new Grafica(Grafica.Tipo.PASTEL, "Tickets por estado");
    private final Grafica gTecnico = new Grafica(Grafica.Tipo.COLUMNAS, "Tickets por técnico");
    private final Grafica gRepuestos = new Grafica(Grafica.Tipo.BARRAS, "Repuestos más usados (autorizados)");
    private final Grafica gMes = new Grafica(Grafica.Tipo.LINEA, "Facturación por mes");

    public Reportes_MIS(CambiarEscena cambiarEscena) {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.REPORTES, "Reportes",
                "Indicadores del taller por periodo. Cada gráfica se puede guardar como imagen."), 18);

        periodo.addItem(new ItemCombo("0", "Todo el tiempo"));
        periodo.addItem(new ItemCombo("30", "Últimos 30 días"));
        periodo.addItem(new ItemCombo("90", "Últimos 90 días"));
        periodo.addItem(new ItemCombo("365", "Últimos 12 meses"));
        periodo.addActionListener(e -> cargar());
        periodo.setPreferredSize(new java.awt.Dimension(300 + 8 * Util.Letra.EXTRA, periodo.getPreferredSize().height));
        JPanel filtro = new UI.Bloque(new BorderLayout());
        filtro.add(UI.celda("Periodo", periodo), BorderLayout.WEST);
        UI.apilar(pagina, filtro, 16);

        UI.apilar(pagina, UI.filaKpis(kpi(kTickets, "Tickets ingresados"), kpi(kEntregados, "Tickets entregados"),
                kpi(kFacturado, "Total facturado"), kpi(kSolicitudes, "Solicitudes de repuestos")), 18);

        gMes.setFormato(v -> UI.dinero(BigDecimal.valueOf(v)).replace(".00", ""));
        JPanel graficas = new UI.Bloque(new GridLayout(2, 2, 16, 16));
        for (Grafica g : new Grafica[]{gEstado, gTecnico, gRepuestos, gMes}) {
            JPanel c = new JPanel(new BorderLayout(0, 8));
            c.setOpaque(false);
            c.add(g, BorderLayout.CENTER);
            c.add(UI.fila(UI.boton("Guardar imagen", Icono.Tipo.IMPRIMIR, UI.SECUNDARIO, g::guardarImagen)), BorderLayout.SOUTH);
            graficas.add(UI.seccion(null, c));
        }
        UI.apilar(pagina, graficas, 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);
        cargar();
    }

    private JPanel kpi(JLabel valor, String titulo) {
        UI.Tarjeta t = new UI.Tarjeta();
        t.setLayout(new BorderLayout(0, 2));
        t.add(valor, BorderLayout.CENTER);
        t.add(UI.etiqueta(titulo, 15, false, UI.GRIS_MEDIO), BorderLayout.SOUTH);
        return t;
    }

    private void cargar() {
        try {
            ReporteDAO.Resultado r = dao.consultar(UI.valorEntero(periodo));
            kTickets.setText(String.valueOf(r.tickets));
            kEntregados.setText(String.valueOf(r.entregados));
            kFacturado.setText(UI.dinero(r.facturado));
            kSolicitudes.setText(String.valueOf(r.solicitudes));

            gEstado.limpiar();
            for (Fila f : r.porEstado) {
                String t = Catalogos.texto(Catalogos.ESTADOS, f.str("nombre"));
                gEstado.agregar(t, f.decimal("total").doubleValue(), UI.colorEtiqueta(t));
            }
            gTecnico.limpiar();
            for (Fila f : r.porTecnico) {
                gTecnico.agregar(f.str("nombre"), f.decimal("total").doubleValue(), UI.AZUL_ELECTRICO);
            }
            gRepuestos.limpiar();
            for (Fila f : r.topRepuestos) {
                gRepuestos.agregar(f.str("nombre"), f.decimal("total").doubleValue(), UI.AZUL_MARINO);
            }
            gMes.limpiar();
            String[] meses = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};
            for (Fila f : r.porMes) {
                String ym = f.str("nombre");   // AAAA-MM
                String etiqueta = meses[Integer.parseInt(ym.substring(5, 7)) - 1] + " " + ym.substring(2, 4);
                gMes.agregar(etiqueta, f.decimal("total").doubleValue(), null);
            }
            repaint();
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
