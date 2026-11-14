package Modelo;

/** Datos de un usuario del sistema (tabla usuarios + nombre de su rol). */
public class Usuario {
    public int id;
    public String usuario;          // nombre de acceso, ej. jperez
    public String nombreCompleto;   // ej. José Pérez
    public String rol;              // ADMINISTRADOR, GERENTE, TECNICO o RECEPCIONISTA
}