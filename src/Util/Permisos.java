package Util;

import Vista.Sesion;
import java.util.HashMap;
import java.util.Map;

/**
 * Matriz de permisos por rol (la misma de la versión web).
 * V = ver, C = crear, E = editar, D = activar/desactivar, G = gestionar los tickets asignados,
 * S = solicitar repuestos, P = presupuesto al cliente, X = entregar el equipo y facturar.
 * Si un módulo no tiene letras para un rol, ese rol no tiene acceso.
 */
public final class Permisos {

    private static final Map<String, Map<String, String>> MATRIZ = new HashMap<>();

    static {
        regla("dashboard",   "V",      "V",    "V",  "V");
        regla("clientes",    "VCED",   "V",    "V",  "VCE");    // recepción no desactiva clientes
        regla("equipos",     "VCED",   "V",    "V",  "VCE");    // ni equipos
        regla("tickets",     "VCEDPX", "V",    "VG", "VCPX");
        regla("facturacion", "V",      "V",    "",   "V");
        regla("inventario",  "VCED",   "V",    "VS", "");
        regla("reportes",    "V",      "V",    "",   "");
        regla("usuarios",    "VCED",   "V",    "",   "");
    }

    private Permisos() {
    }

    /** Orden de las columnas: Administrador, Gerente, Técnico, Recepcionista. */
    private static void regla(String modulo, String admin, String gerente, String tecnico, String recepcion) {
        Map<String, String> m = new HashMap<>();
        m.put("ADMINISTRADOR", admin);
        m.put("GERENTE", gerente);
        m.put("TECNICO", tecnico);
        m.put("RECEPCIONISTA", recepcion);
        MATRIZ.put(modulo, m);
    }

    /** ¿El usuario de la sesión puede hacer la acción en el módulo? */
    public static boolean puede(String modulo, char accion) {
        Map<String, String> m = MATRIZ.get(modulo);
        if (m == null) {
            return false;
        }
        String letras = m.getOrDefault(Sesion.getRol(), "");
        return letras.indexOf(accion) >= 0;
    }

    /** ¿Puede entrar al módulo? */
    public static boolean puede(String modulo) {
        return puede(modulo, 'V');
    }
}
