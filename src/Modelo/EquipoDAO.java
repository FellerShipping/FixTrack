package Modelo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla equipos.
 */
public class EquipoDAO {

    private static final String SELECT_BASE =
            "SELECT e.id_equipo, e.id_cliente, c.nombre_completo AS cliente, e.tipo, e.marca, "
            + "e.modelo, e.numero_serie, e.activo "
            + "FROM equipos e JOIN clientes c ON c.id_cliente = e.id_cliente ";

    private Equipo mapear(ResultSet rs) throws Exception {
        Equipo e = new Equipo();
        e.id = rs.getInt("id_equipo");
        e.idCliente = rs.getInt("id_cliente");
        e.clienteNombre = rs.getString("cliente");
        e.tipo = rs.getString("tipo");
        e.marca = rs.getString("marca");
        e.modelo = rs.getString("modelo");
        e.serie = rs.getString("numero_serie");
        e.activo = rs.getBoolean("activo");
        return e;
    }

    public List<Equipo> listar() throws Exception {
        String sql = SELECT_BASE + "ORDER BY e.id_equipo";
        List<Equipo> lista = new ArrayList<>();
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        }
        return lista;
    }

    public Equipo buscarPorId(int id) throws Exception {
        String sql = SELECT_BASE + "WHERE e.id_equipo = ?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapear(rs) : null;
            }
        }
    }

    public void insertar(Equipo e) throws Exception {
        String sql = "INSERT INTO equipos (id_cliente, tipo, marca, modelo, numero_serie, activo) "
                + "VALUES (?,?,?,?,?,?)";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, e.idCliente);
            ps.setString(2, e.tipo);
            ps.setString(3, e.marca);
            ps.setString(4, e.modelo);
            ps.setString(5, e.serie);
            ps.setBoolean(6, e.activo);
            ps.executeUpdate();
        }
    }

    public void actualizar(Equipo e) throws Exception {
        String sql = "UPDATE equipos SET id_cliente=?, tipo=?, marca=?, modelo=?, numero_serie=?, activo=? "
                + "WHERE id_equipo=?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, e.idCliente);
            ps.setString(2, e.tipo);
            ps.setString(3, e.marca);
            ps.setString(4, e.modelo);
            ps.setString(5, e.serie);
            ps.setBoolean(6, e.activo);
            ps.setInt(7, e.id);
            ps.executeUpdate();
        }
    }

    /** "Dar de baja" = marcar inactivo. No se borra, porque puede tener tickets asociados. */
    public void cambiarEstado(int id, boolean activo) throws Exception {
        String sql = "UPDATE equipos SET activo = ? WHERE id_equipo = ?";
        try (Connection cn = BD.abrir();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setBoolean(1, activo);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }
}