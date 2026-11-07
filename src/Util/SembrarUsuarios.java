package Util;

import java.sql.Connection;
import java.sql.PreparedStatement;

/** Ejecútalo UNA sola vez (Run) para crear los usuarios iniciales con su contraseña cifrada. */
public class SembrarUsuarios {
    public static void main(String[] args) throws Exception {
        String sql = "INSERT INTO usuarios (id_rol, nombre_completo, usuario, clave_hash) "
                   + "VALUES ((SELECT id_rol FROM roles WHERE nombre = ?), ?, ?, ?)";

        // { rol, nombre completo, usuario }
        String[][] usuarios = {
            {"ADMINISTRADOR", "José Pérez", "jperez"},
            {"RECEPCIONISTA", "María González", "mgonzalez"},
            {"TECNICO", "Carlos Rodríguez", "crodriguez"},
            {"GERENTE", "Laura Alvarado", "lalvarado"}
        };

        try (Connection c = Conexion.abrir(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] u : usuarios) {
                ps.setString(1, u[0]);
                ps.setString(2, u[1]);
                ps.setString(3, u[2]);
                ps.setString(4, Seguridad.hash("Cambiar123"));   // contraseña inicial de todos
                ps.executeUpdate();
            }
        }
        System.out.println("Usuarios creados. Contraseña inicial: Cambiar123");
    }
}