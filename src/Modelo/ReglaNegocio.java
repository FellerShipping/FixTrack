package Modelo;

/**
 * Error de una regla del negocio (por ejemplo: "no se puede desactivar un cliente con tickets abiertos").
 * La pantalla lo muestra como aviso, con el mensaje tal cual.
 */
public class ReglaNegocio extends Exception {

    public ReglaNegocio(String mensaje) {
        super(mensaje);
    }
}
