package Modelo;

import Util.Conexion;
import Util.Seguridad;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UsuarioDAO {

    /**
     * Valida usuario y contraseña contra la base de datos.
     * @return el Usuario si las credenciales son correctas y está activo; null si no.
     * @throws SQLException si no hay conexión con la base (distinto de "credenciales malas")
     */
    public Usuario autenticar(String usuario, String clave) throws SQLException {
        String sql = "SELECT u.id_usuario, u.usuario, u.nombre_completo, u.clave_hash, r.nombre AS rol "
                   + "FROM usuarios u JOIN roles r ON r.id_rol = u.id_rol "
                   + "WHERE u.usuario = ? AND u.activo = TRUE";

        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, usuario.trim().toLowerCase());   // el ? evita inyección SQL

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && Seguridad.verificar(clave, rs.getString("clave_hash"))) {
                    Usuario u = new Usuario();
                    u.id = rs.getInt("id_usuario");
                    u.usuario = rs.getString("usuario");
                    u.nombreCompleto = rs.getString("nombre_completo");
                    u.rol = rs.getString("rol");
                    return u;
                }
            }
        }
        return null;   // usuario inexistente, inactivo o contraseña incorrecta
    }
}