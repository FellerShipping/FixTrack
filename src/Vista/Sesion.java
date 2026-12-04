package Vista;

import Modelo.Usuario;
import Modelo.UsuarioDAO;
import java.sql.SQLException;

/**
 * Sesión activa: guarda quién inició sesión y su rol.
 * Valida contra la base de datos (UsuarioDAO). Después de 5 intentos fallidos
 * se bloquea el ingreso durante 5 minutos (igual que la versión web).
 */
public class Sesion {

    private static int id = 0;
    private static String usuario = "";
    private static String nombre = "";
    private static String correo = "";
    private static String rol = "";

    private static int intentos = 0;
    private static long bloqueoHasta = 0;

    /** Resultado del intento de inicio de sesión. */
    public enum Resultado { CORRECTO, INCORRECTO, BLOQUEADO }

    /**
     * @throws SQLException si no se pudo consultar la base de datos
     */
    public static Resultado iniciar(String user, String clave) throws SQLException {
        if (System.currentTimeMillis() < bloqueoHasta) {
            return Resultado.BLOQUEADO;
        }
        if (user == null || clave == null || user.trim().isEmpty() || clave.isEmpty()) {
            return Resultado.INCORRECTO;
        }
        Usuario u;
        try {
            u = new UsuarioDAO().autenticar(user, clave);
        } catch (SQLException e) {
            throw e;
        } catch (Exception e) {
            throw new SQLException(e.getMessage(), e);
        }
        if (u == null) {
            intentos++;
            if (intentos >= 5) {
                intentos = 0;
                bloqueoHasta = System.currentTimeMillis() + 5 * 60 * 1000;
                return Resultado.BLOQUEADO;
            }
            return Resultado.INCORRECTO;
        }
        intentos = 0;
        id = u.id;
        usuario = u.usuario;
        nombre = u.nombreCompleto;
        correo = u.correo;
        rol = u.rol;
        return Resultado.CORRECTO;
    }

    public static void cerrar() {
        id = 0;
        usuario = "";
        nombre = "";
        correo = "";
        rol = "";
    }

    public static int getId() { return id; }                 // se usa como id_receptor al crear tickets
    public static String getUsuario() { return usuario; }
    public static String getNombre() { return nombre; }
    public static String getCorreo() { return correo; }
    public static String getRol() { return rol; }

    public static boolean esAdministrador() { return rol.equals("ADMINISTRADOR"); }
    public static boolean esGerente() { return rol.equals("GERENTE"); }
    public static boolean esTecnico() { return rol.equals("TECNICO"); }
    public static boolean esRecepcionista() { return rol.equals("RECEPCIONISTA"); }
}
