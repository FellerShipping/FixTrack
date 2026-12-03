package Modelo;

import Util.BCrypt;
import java.security.SecureRandom;
import java.util.List;

/**
 * Usuarios del sistema: inicio de sesión y administración de cuentas.
 */
public class UsuarioDAO {

    /**
     * Valida usuario (o correo) y contraseña.
     * @return el Usuario si las credenciales son correctas y la cuenta está activa; null si no.
     */
    public Usuario autenticar(String usuarioOCorreo, String clave) throws Exception {
        String dato = usuarioOCorreo.trim().toLowerCase();
        if (dato.isEmpty() || clave.length() > 72) {
            return null;
        }
        Fila f = BD.fila("SELECT u.id_usuario, u.usuario, u.nombre, u.correo, u.password_hash, u.estado, r.nombre AS rol "
                + "FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol WHERE u.usuario = ? OR u.correo = ?", dato, dato);
        if (f == null || !"ACTIVO".equals(f.str("estado")) || !BCrypt.verificar(clave, f.str("password_hash"))) {
            return null;
        }
        Usuario u = new Usuario();
        u.id = f.entero("id_usuario");
        u.usuario = f.str("usuario");
        u.nombreCompleto = f.str("nombre");
        u.correo = f.str("correo");
        u.rol = f.str("rol");
        return u;
    }

    public List<Fila> listar() throws Exception {
        return BD.filas("SELECT u.id_usuario, u.nombre, u.usuario, u.correo, u.telefono, u.identidad, u.estado, "
                + "u.id_rol, r.nombre AS rol, u.fecha_creacion FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                + "ORDER BY u.nombre");
    }

    public Fila cargar(int id) throws Exception {
        return BD.fila("SELECT u.id_usuario, u.id_rol, u.nombre, u.identidad, u.telefono, u.usuario, u.correo, u.estado, "
                + "u.fecha_creacion, r.nombre AS rol FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                + "WHERE u.id_usuario = ?", id);
    }

    public List<Fila> roles() throws Exception {
        return BD.filas("SELECT id_rol, nombre FROM roles ORDER BY id_rol");
    }

    // ---------- Validaciones (las mismas de la web) ----------

    /** 13 dígitos -> 0801-1990-01234. Devuelve null si no tiene 13 dígitos. */
    public static String normalizarIdentidad(String s) {
        String d = s == null ? "" : s.replaceAll("\\D", "");
        return d.length() == 13 ? d.substring(0, 4) + "-" + d.substring(4, 8) + "-" + d.substring(8) : null;
    }

    private void validar(Fila v, boolean crear) throws ReglaNegocio {
        StringBuilder err = new StringBuilder();
        String nombre = v.texto("nombre", "");
        if (nombre.isEmpty() || nombre.length() > 100) err.append("• El nombre completo es obligatorio (máximo 100 caracteres).\n");
        if (normalizarIdentidad(v.str("identidad")) == null) err.append("• El número de identidad debe tener 13 dígitos (ej. 0801-1990-01234).\n");
        if (!v.texto("telefono", "").matches("[0-9+()\\s-]{7,25}")) err.append("• El teléfono es obligatorio (7 a 25 caracteres: números, espacios, + - ( )).\n");
        String correo = v.texto("correo", "");
        if (!correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") || correo.length() > 120) err.append("• El correo electrónico no es válido.\n");
        if (!v.texto("usuario", "").matches("[a-z0-9._]{3,50}")) err.append("• El nombre de usuario debe tener de 3 a 50 caracteres: letras minúsculas, números, punto o guion bajo.\n");
        if (crear) {
            String p = v.texto("password", "");
            if (p.length() < 8 || !p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*")) {
                err.append("• La contraseña inicial debe tener al menos 8 caracteres, con letras y números.\n");
            }
        }
        if (v.entero("id_rol") <= 0) err.append("• Seleccione un rol.\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
    }

    private void duplicado(Fila v, String ident, int id) throws Exception {
        if (BD.escalar("SELECT COUNT(*) FROM usuarios WHERE usuario = ? AND id_usuario <> ?", v.str("usuario"), id) > 0)
            throw new ReglaNegocio("Ya existe un usuario con ese nombre de usuario.");
        if (BD.escalar("SELECT COUNT(*) FROM usuarios WHERE correo = ? AND id_usuario <> ?", v.str("correo"), id) > 0)
            throw new ReglaNegocio("Ya existe un usuario con ese correo.");
        if (ident != null && BD.escalar("SELECT COUNT(*) FROM usuarios WHERE identidad = ? AND id_usuario <> ?", ident, id) > 0)
            throw new ReglaNegocio("Ya existe un empleado con ese número de identidad.");
    }

    private long adminsOtros(int excluir) throws Exception {
        return BD.escalar("SELECT COUNT(*) FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                + "WHERE r.nombre = 'ADMINISTRADOR' AND u.estado = 'ACTIVO' AND u.id_usuario <> ?", excluir);
    }

    private long abiertosTecnico(int id) throws Exception {
        return BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_tecnico = ? AND estado IN (" + Catalogos.ABIERTOS + ")", id);
    }

    private String rolDe(int idRol) throws Exception {
        Fila f = BD.fila("SELECT nombre FROM roles WHERE id_rol = ?", idRol);
        if (f == null) {
            throw new ReglaNegocio("Seleccione un rol.");
        }
        return f.str("nombre");
    }

    // ---------- Escrituras ----------

    /** v: nombre, identidad, telefono, correo, usuario, password, id_rol, estado */
    public void crear(Fila v) throws Exception {
        v.put("usuario", v.texto("usuario", "").toLowerCase());
        v.put("correo", v.texto("correo", "").toLowerCase());
        validar(v, true);
        rolDe(v.entero("id_rol"));
        String ident = normalizarIdentidad(v.str("identidad"));
        duplicado(v, ident, 0);
        BD.ejecutar("INSERT INTO usuarios (id_rol, nombre, identidad, telefono, usuario, correo, password_hash, estado) "
                + "VALUES (?,?,?,?,?,?,?,?)", v.entero("id_rol"), v.str("nombre").trim(), ident, v.str("telefono").trim(),
                v.str("usuario"), v.str("correo"), BCrypt.hash(v.str("password")), v.texto("estado", "ACTIVO"));
    }

    public void editar(int id, Fila v, int idSesion) throws Exception {
        Fila act = cargar(id);
        if (act == null) {
            throw new ReglaNegocio("Usuario no encontrado.");
        }
        v.put("usuario", v.texto("usuario", "").toLowerCase());
        v.put("correo", v.texto("correo", "").toLowerCase());
        if (id == idSesion) {   // nadie cambia su propio rol ni su propio estado
            v.put("id_rol", act.entero("id_rol"));
            v.put("estado", act.str("estado"));
        }
        validar(v, false);
        String ident = normalizarIdentidad(v.str("identidad"));
        duplicado(v, ident, id);
        String nuevoRol = rolDe(v.entero("id_rol"));
        String estado = v.texto("estado", "ACTIVO");
        if ("ADMINISTRADOR".equals(act.str("rol")) && "ACTIVO".equals(act.str("estado"))
                && (!"ADMINISTRADOR".equals(nuevoRol) || "INACTIVO".equals(estado)) && adminsOtros(id) == 0) {
            throw new ReglaNegocio("Debe quedar al menos un administrador activo.");
        }
        if ("TECNICO".equals(act.str("rol")) && (!"TECNICO".equals(nuevoRol) || "INACTIVO".equals(estado))
                && abiertosTecnico(id) > 0) {
            throw new ReglaNegocio("No se puede cambiar el rol ni desactivar: el técnico tiene tickets abiertos asignados. Reasígnelos primero.");
        }
        BD.ejecutar("UPDATE usuarios SET id_rol = ?, nombre = ?, identidad = ?, telefono = ?, usuario = ?, correo = ?, estado = ? "
                + "WHERE id_usuario = ?", v.entero("id_rol"), v.str("nombre").trim(), ident, v.str("telefono").trim(),
                v.str("usuario"), v.str("correo"), estado, id);
    }

    public void cambiarEstado(int id, boolean activar, int idSesion) throws Exception {
        Fila act = cargar(id);
        if (act == null) {
            throw new ReglaNegocio("Usuario no encontrado.");
        }
        if (!activar) {
            if (id == idSesion) throw new ReglaNegocio("No puede desactivar su propia cuenta.");
            if ("ADMINISTRADOR".equals(act.str("rol")) && "ACTIVO".equals(act.str("estado")) && adminsOtros(id) == 0)
                throw new ReglaNegocio("Debe quedar al menos un administrador activo.");
            long n = "TECNICO".equals(act.str("rol")) ? abiertosTecnico(id) : 0;
            if (n > 0) throw new ReglaNegocio("No se puede desactivar: el técnico tiene " + n + " ticket(s) abierto(s) asignado(s).");
        }
        BD.ejecutar("UPDATE usuarios SET estado = ? WHERE id_usuario = ?", activar ? "ACTIVO" : "INACTIVO", id);
    }

    /** Genera una contraseña temporal, la guarda (con hash) y la devuelve para entregarla al empleado. */
    public String restablecerClave(int id) throws Exception {
        if (cargar(id) == null) {
            throw new ReglaNegocio("Usuario no encontrado.");
        }
        String letras = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            sb.append(letras.charAt(r.nextInt(letras.length())));
        }
        sb.append(2 + r.nextInt(8));
        BD.ejecutar("UPDATE usuarios SET password_hash = ? WHERE id_usuario = ?", BCrypt.hash(sb.toString()), id);
        return sb.toString();
    }

    /** El usuario de la sesión cambia su propia contraseña. */
    public void cambiarMiClave(int id, String actual, String nueva) throws Exception {
        Fila f = BD.fila("SELECT password_hash FROM usuarios WHERE id_usuario = ?", id);
        if (f == null || !BCrypt.verificar(actual, f.str("password_hash"))) {
            throw new ReglaNegocio("La contraseña actual no es correcta.");
        }
        if (nueva.length() < 8 || !nueva.matches(".*[A-Za-z].*") || !nueva.matches(".*\\d.*")) {
            throw new ReglaNegocio("La nueva contraseña debe tener al menos 8 caracteres, con letras y números.");
        }
        BD.ejecutar("UPDATE usuarios SET password_hash = ? WHERE id_usuario = ?", BCrypt.hash(nueva), id);
    }
}
