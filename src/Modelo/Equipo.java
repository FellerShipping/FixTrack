package Modelo;

/**
 * Datos de un equipo (tabla equipos) junto con el nombre de su cliente.
 */
public class Equipo {
    public int id;
    public int idCliente;
    public String clienteNombre;   // viene del JOIN con clientes
    public String tipo;            // LAPTOP, ESCRITORIO, IMPRESORA, RED, OTRO
    public String marca;
    public String modelo;
    public String serie;           // puede ser null
    public boolean activo = true;
}