package Vista;

import Modelo.Usuario;
import Modelo.UsuarioDAO;
import java.sql.SQLException;

/**
 * Sesión activa: guarda quién inició sesión y su rol.
 * Ahora valida contra la base de datos (UsuarioDAO).
 */
public class Sesion {

    private static int id = 0;
    private static String usuario = "";
    private static String nombre = "";
    private static String rol = "";

    /**
     * @return true si las credenciales son válidas (y guarda la sesión); false si no.
     * @throws SQLException si no se pudo consultar la base de datos
     */
    public static boolean iniciar(String user, String clave) throws SQLException {
        if (user == null || clave == null || user.trim().isEmpty() || clave.isEmpty()) {
            return false;
        }
        Usuario u = new UsuarioDAO().autenticar(user, clave);
        if (u == null) {
            return false;
        }
        id = u.id;
        usuario = u.usuario;
        nombre = u.nombreCompleto;
        rol = u.rol;
        return true;
    }

    public static void cerrar() {
        id = 0;
        usuario = "";
        nombre = "";
        rol = "";
    }

    public static int getId() { return id; }                 // lo usaremos como id_receptor al crear tickets
    public static String getUsuario() { return usuario; }
    public static String getNombre() { return nombre; }
    public static String getRol() { return rol; }

    public static boolean esAdministrador() { return rol.equals("ADMINISTRADOR"); }
    public static boolean esGerente() { return rol.equals("GERENTE"); }
    public static boolean esTecnico() { return rol.equals("TECNICO"); }
    public static boolean esRecepcionista() { return rol.equals("RECEPCIONISTA"); }
}