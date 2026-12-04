package Vista;

import Modelo.Catalogos;
import Util.Permisos;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

/**
 * Mi perfil: datos de la sesión y lo que el rol puede hacer (solo consulta).
 */
public class Perfil extends JPanel {

    public Perfil() {
        setLayout(new BorderLayout());
        setBackground(UI.GRIS_CLARO);
        JPanel pagina = UI.pagina();
        UI.apilar(pagina, UI.encabezado(Icono.Tipo.CLIENTES, "Mi perfil", Sesion.getNombre()), 22);

        JPanel dos = new UI.Bloque(new GridLayout(1, 2, 16, 0));
        dos.add(UI.seccion("Datos de la sesión", UI.datos(1,
                "Nombre", Sesion.getNombre(), "Usuario", Sesion.getUsuario(), "Correo", Sesion.getCorreo(),
                "Rol", Catalogos.texto(Catalogos.ROLES, Sesion.getRol()))));
        JPanel lista = UI.columna();
        for (String p : permisos()) {
            lista.add(UI.etiqueta("✓  " + p, 16, false, UI.GRIS_OSCURO));
            lista.add(javax.swing.Box.createVerticalStrut(6));
        }
        dos.add(UI.seccion("Lo que puede hacer su rol", lista));
        UI.apilar(pagina, dos, 18);
        UI.apilar(pagina, UI.nota("Para cambiar su contraseña o sus datos, solicítelo al administrador del sistema.", UI.AZUL_ELECTRICO), 0);
        add(UI.conScroll(pagina), BorderLayout.CENTER);
    }

    private List<String> permisos() {
        List<String> l = new ArrayList<>();
        agregar(l, "clientes", "clientes");
        agregar(l, "equipos", "equipos");
        if (Permisos.puede("tickets", 'C')) l.add("Registrar el ingreso de equipos (tickets)");
        if (Permisos.puede("tickets", 'E')) l.add("Gestionar todos los tickets y asignar técnicos");
        if (Permisos.puede("tickets", 'G')) l.add("Registrar diagnóstico y reparación de sus tickets");
        if (Permisos.puede("tickets", 'P')) l.add("Generar presupuestos y registrar la respuesta del cliente");
        if (Permisos.puede("tickets", 'X')) l.add("Entregar equipos y emitir facturas");
        if (Permisos.puede("tickets") && !Permisos.puede("tickets", 'C') && !Permisos.puede("tickets", 'G')) l.add("Consultar tickets");
        if (Permisos.puede("inventario", 'E')) l.add("Administrar el inventario y autorizar solicitudes de repuestos");
        else if (Permisos.puede("inventario", 'S')) l.add("Consultar existencias y solicitar repuestos");
        else if (Permisos.puede("inventario")) l.add("Consultar el inventario");
        if (Permisos.puede("facturacion")) l.add("Consultar el historial de facturas");
        if (Permisos.puede("reportes")) l.add("Ver los reportes del taller");
        if (Permisos.puede("usuarios", 'E')) l.add("Administrar usuarios y contraseñas");
        else if (Permisos.puede("usuarios")) l.add("Consultar usuarios");
        return l;
    }

    private void agregar(List<String> l, String modulo, String nombre) {
        if (Permisos.puede(modulo, 'C')) {
            l.add("Registrar y editar " + nombre);
        } else if (Permisos.puede(modulo)) {
            l.add("Consultar " + nombre);
        }
    }
}
