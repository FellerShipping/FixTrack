package Vista;

import Modelo.Catalogos;
import Modelo.FacturaDAO;
import Modelo.Fila;
import Modelo.ItemCombo;
import java.awt.BorderLayout;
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
 * Los campos de fecha y monto solo aceptan números (con formato automático).
 */
public class Facturacion extends JPanel {

    private final FacturaDAO dao = new FacturaDAO();
    private final DefaultTableModel modelo = UI.modelo("ID", "N.º", "Cliente", "Ticket", "Fecha", "Total", "Forma de pago", "Estado", "Acciones");
    private final JTable tabla = UI.tabla(modelo);
    private final JComboBox<ItemCombo> fForma = UI.comboCatalogo(Catalogos.FORMAS_PAGO, "Todas");
    private final JTextField fDesde = Entrada.fecha(UI.campo()), fHasta = Entrada.fecha(UI.campo());
    private final JTextField fMin = Entrada.monto(UI.campo()), fMax = Entrada.monto(UI.campo());
    private final JLabel lblResumen = UI.etiqueta(" ", 16, true, UI.AZUL_MARINO);

    public Facturacion() {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        tabla.removeColumn(tabla.getColumnModel().getColumn(0));   // id oculto
        UI.anchos(tabla, 110, 220, 80, 140, 110, 120, 80);
        Tablas.enlaceTicket(tabla, 3, id -> Shell.abrirTicket(id, "Entrega"));
        Tablas.acciones(tabla, 8, (fila, a) -> HojaFactura.mostrar(this, (Integer) modelo.getValueAt(fila, 0)));
        Tablas.anchoAcciones(tabla, 8, 120);
        fForma.addActionListener(e -> cargar());

        UI.Formulario filtros = new UI.Formulario(5);
        filtros.agregar("Forma de pago", fForma).agregar("Desde (año-mes-día)", fDesde).agregar("Hasta (año-mes-día)", fHasta)
                .agregar("Monto mínimo (L.)", fMin).agregar("Monto máximo (L.)", fMax);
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
                    cargar();
                })), BorderLayout.CENTER);
        arriba.add(lblResumen, BorderLayout.SOUTH);
        add(UI.pantalla(UI.encabezado(Icono.Tipo.FACTURA, "Facturación", "Historial de facturas emitidas al entregar los equipos"),
                UI.listado(arriba, UI.scrollTabla(tabla, 300),
                        UI.ayuda("Clic en el número de ticket para abrirlo, o en \"Ver factura\" para verla e imprimirla."))),
                BorderLayout.CENTER);
        cargar();
    }

    private void cargar() {
        String desde = fDesde.getText().trim(), hasta = fHasta.getText().trim();
        String min = fMin.getText().trim(), max = fMax.getText().trim();
        Validador v = new Validador().fecha(fDesde, "La fecha inicial").fecha(fHasta, "La fecha final")
                .regla(desde.isEmpty() || hasta.isEmpty() || desde.compareTo(hasta) <= 0, fHasta, "La fecha inicial no puede ser posterior a la final.")
                .regla(min.isEmpty() || min.matches("\\d+(\\.\\d{1,2})?"), fMin, "El monto mínimo no es válido.")
                .regla(max.isEmpty() || max.matches("\\d+(\\.\\d{1,2})?"), fMax, "El monto máximo no es válido.");
        if (!v.hayErrores() && !min.isEmpty() && !max.isEmpty()) {
            v.regla(new BigDecimal(min).compareTo(new BigDecimal(max)) <= 0, fMax, "El monto mínimo no puede ser mayor que el máximo.");
        }
        if (!v.ok(this)) {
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
                    Catalogos.texto(Catalogos.FORMAS_PAGO, f.str("forma_pago")), "Pagada", "Ver factura"});
            }
            lblResumen.setText(lista.size() + " factura(s)  ·  Total: " + UI.dinero(total));
        } catch (Exception ex) {
            UI.error(this, ex);
        }
    }
}
