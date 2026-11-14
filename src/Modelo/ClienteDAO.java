package Modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla clientes.
 */
public class ClienteDAO {

    private static final String COLUMNAS =
            "id_cliente, nombre_completo, identificacion, telefono, correo, direccion, activo";

    private Cliente mapear(ResultSet rs) throws Exception {
        Cliente c = new Cliente();
        c.id = rs.getInt("id_cliente");
        c.nombre = rs.getString("nombre_completo");
        c.identificacion = rs.getString("identificacion");
        c.telefono = rs.getString("telefono");
        c.correo = rs.getString("correo");
        c.direccion = rs.getString("direccion");
        c.activo = rs.getBoolean("activo");
        return c;
    }

    /** Todos los clientes (activos e inactivos). */
    public List<Cliente> listar() throws Exception {
        String sql = "SELECT " + COLUMNAS + " FROM clientes ORDER BY id_cliente";
        List<Cliente> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public Cliente buscarPorId(int id) throws Exception {
        String sql = "SELECT " + COLUMNAS + " FROM clientes WHERE id_cliente = ?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public void insertar(Cliente c) throws Exception {
        String sql = "INSERT INTO clientes (nombre_completo, identificacion, telefono, correo, direccion, activo) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, c.nombre);
            ps.setString(2, c.identificacion);
            ps.setString(3, c.telefono);
            ps.setString(4, c.correo);
            ps.setString(5, c.direccion);
            ps.setBoolean(6, c.activo);
            ps.executeUpdate();
        }
    }

    public void actualizar(Cliente c) throws Exception {
        String sql = "UPDATE clientes SET nombre_completo=?, identificacion=?, telefono=?, "
                + "correo=?, direccion=?, activo=? WHERE id_cliente=?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setString(1, c.nombre);
            ps.setString(2, c.identificacion);
            ps.setString(3, c.telefono);
            ps.setString(4, c.correo);
            ps.setString(5, c.direccion);
            ps.setBoolean(6, c.activo);
            ps.setInt(7, c.id);
            ps.executeUpdate();
        }
    }

    /** "Dar de baja" = marcar inactivo. No se borra, porque tiene equipos y tickets asociados. */
    public void cambiarEstado(int id, boolean activo) throws Exception {
        String sql = "UPDATE clientes SET activo = ? WHERE id_cliente = ?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Clientes activos para llenar el desplegable de Equipos. */
    public List<ItemCombo> listarActivosParaCombo() throws Exception {
        String sql = "SELECT id_cliente, nombre_completo FROM clientes WHERE activo = TRUE ORDER BY nombre_completo";
        List<ItemCombo> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new ItemCombo(String.valueOf(rs.getInt(1)), rs.getString(2)));
            }
        }
        return lista;
    }
}