package Modelo;

/** Usuario que inicia sesión. */
public class Usuario {
    public int id;
    public String usuario;          // nombre de acceso, ej. jperez
    public String nombreCompleto;   // ej. José Pérez
    public String correo;
    public String rol;              // ADMINISTRADOR, GERENTE, TECNICO o RECEPCIONISTA
}
