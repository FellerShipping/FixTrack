package Vista;

import Modelo.Catalogos;
import Modelo.FacturaDAO;
import Modelo.Fila;
import Modelo.ItemCombo;
import Modelo.TicketDAO;
import java.awt.BorderLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/**
 * Historial de facturas con filtros por forma de pago, fechas y montos.
 */
public class Facturacion extends JPanel {

    private final FacturaDAO dao = new FacturaDAO();
    private final DefaultTableModel modelo = UI.modelo("ID", "N.º", "Cliente", "Ticket", "Fecha", "Total", "Forma de pago", "Estado");
    private final JTable tabla = UI.tabla(modelo);
    private final JComboBox<ItemCombo> fForma = UI.comboCatalogo(Catalogos.FORMAS_PAGO, "Todas");
    private final JTextField fDesde = UI.campo(), fHasta = UI.campo(), fMin = UI.campo(), fMax = UI.campo();
    private final JLabel lblResumen = UI.etiqueta(" ", 16, true, UI.AZUL_MARINO);

    public Facturacion() {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.FACTURA, "Facturación", "Historial de facturas emitidas al entregar los equipos"), 22);

        tabla.removeColumn(tabla.getColumnModel().getColumn(0));   // id oculto
        UI.anchos(tabla, 110, 220, 80, 140, 110, 120, 90);
        tabla.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    ver();
                }
            }
        });
        fForma.addActionListener(e -> cargar());

        UI.Formulario filtros = new UI.Formulario(5);
        filtros.agregar("Forma de pago", fForma).agregar("Desde (AAAA-MM-DD)", fDesde).agregar("Hasta (AAAA-MM-DD)", fHasta)
                .agregar("Monto mínimo (L.)", fMin).agregar("Monto máximo (L.)", fMax);

        JPanel c = new JPanel(new BorderLayout(0, 12));
        c.setOpaque(false);
        JPanel arriba = new JPanel(new BorderLayout(0, 8));
        arriba.setOpaque(false);
        arriba.add(filtros, BorderLayout.NORTH);
        arriba.add(UI.fila(UI.boton("Aplicar filtros", Icono.Tipo.BUSCAR, UI.PRINCIPAL, this::cargar),
                UI.boton("Quitar filtros", Icono.Tipo.ACTIVAR, UI.SECUNDARIO, () -> {
                    fDesde.setText("");
                    fHasta.setText("");
                    fMin.setText("");
                    fMax.setText("");
                    fForma.setSelectedIndex(0);
                })), BorderLayout.CENTER);
        arriba.add(lblResumen, BorderLayout.SOUTH);
        c.add(arriba, BorderLayout.NORTH);
        c.add(UI.scrollTabla(tabla, 440), BorderLayout.CENTER);
        c.add(UI.fila(UI.boton("Ver / imprimir factura", Icono.Tipo.IMPRIMIR, UI.PRINCIPAL, this::ver),
                Util.Permisos.puede("tickets") ? UI.boton("Abrir ticket", Icono.Tipo.TICKETS, UI.SECUNDARIO, this::abrirTicket) : null),
                BorderLayout.SOUTH);
        UI.apilar(pagina, UI.seccion(null, c), 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);
        cargar();
    }

    private void cargar() {
        String desde = fDesde.getText().trim(), hasta = fHasta.getText().trim();
        String min = fMin.getText().trim(), max = fMax.getText().trim();
        if (!UI.fechaValida(desde) || !UI.fechaValida(hasta)) {
            UI.aviso(this, "Escriba las fechas con el formato AAAA-MM-DD (por ejemplo 2026-11-30).");
            return;
        }
        if (!desde.isEmpty() && !hasta.isEmpty() && desde.compareTo(hasta) > 0) {
            UI.aviso(this, "La fecha inicial no puede ser posterior a la final.");
            return;
        }
        if ((!min.isEmpty() && !min.matches(TicketDAO.RE_MONTO)) || (!max.isEmpty() && !max.matches(TicketDAO.RE_MONTO))) {
            UI.aviso(this, "Los montos deben ser números válidos (ej. 1500.00, con punto decimal).");
            return;
        }
        if (!min.isEmpty() && !max.isEmpty() && new BigDecimal(min).compareTo(new BigDecimal(max)) > 0) {
            UI.aviso(this, "El monto mínimo no puede ser mayor que el máximo.");
            return;
        }
        modelo.setRowCount(0);
        try {
            List<Fila> lista = dao.listar(UI.valor(fForma), desde, hasta, min, max, Sesion.esTecnico() ? Sesion.getId() : 0);
            BigDecimal total = BigDecimal.ZERO;
            for (Fila f : lista) {
                total = total.add(f.decimal("total"));
                modelo.addRow(new Object[]{f.entero("id_factura"), FacturaDAO.numero(f.entero("id_factura")), f.str("cliente_nombre"),
                    "#" + UI.num(f.entero("id_ticket")), UI.fechaHora(f.fecha("fecha")), UI.dinero(f.decimal("total")),
                    Catalogos.texto(Catalogos.FORMAS_PAGO, f.str("forma_pago")), "Pagada"});
            }
            lblResumen.setText(lista.size() + " factura(s)  ·  " + UI.dinero(total));
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }

    private void ver() {
        Object v = UI.seleccionado(tabla, 0);
        if (v == null) {
            UI.aviso(this, "Seleccione una factura de la tabla.");
            return;
        }
        HojaFactura.mostrar(this, (Integer) v);
    }

    private void abrirTicket() {
        Object v = UI.seleccionado(tabla, 3);
        if (v == null) {
            UI.aviso(this, "Seleccione una factura de la tabla.");
            return;
        }
        Shell.abrirTicket(Integer.parseInt(v.toString().replace("#", "")), "Entrega");
    }
}
