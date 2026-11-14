package Modelo;

/**
 * Datos de un cliente (tabla clientes).
 */
public class Cliente {
    public int id;
    public String nombre;
    public String identificacion;   // puede ser null
    public String telefono;
    public String correo;           // puede ser null
    public String direccion;        // puede ser null
    public boolean activo = true;
}