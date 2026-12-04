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
            "SELECT e.id_equipo, e.id_cliente, c.nombre AS cliente, e.tipo, e.marca, "
            + "e.modelo, e.numero_serie, e.estado "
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
        e.activo = "ACTIVO".equals(rs.getString("estado"));
        return e;
    }

    public List<Equipo> listar() throws Exception {
        String sql = SELECT_BASE + "ORDER BY c.nombre, e.marca";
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

    private void validar(Equipo e, boolean crear) throws Exception {
        StringBuilder err = new StringBuilder();
        if (crear && e.idCliente <= 0) err.append("• Debe seleccionar el cliente dueño del equipo.\n");
        if (!Catalogos.TIPOS_EQUIPO.containsKey(e.tipo)) err.append("• Seleccione un tipo de equipo válido.\n");
        if (e.marca == null || e.marca.length() > 60 || !e.marca.matches(Util.Formatos.RE_TEXTO_GENERAL)
                || !Util.Formatos.textoRazonable(e.marca, 2)) err.append("• La marca es obligatoria (al menos 2 letras, máximo 60 caracteres).\n");
        if (e.modelo == null || e.modelo.isEmpty() || e.modelo.length() > 80 || !e.modelo.matches(Util.Formatos.RE_TEXTO_GENERAL))
            err.append("• El modelo es obligatorio (máximo 80 caracteres).\n");
        if (e.serie == null || !e.serie.matches("[A-Z0-9-]{3,40}")) err.append("• El número de serie es obligatorio (3 a 40 letras mayúsculas, números o guiones).\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
        if (crear && BD.escalar("SELECT COUNT(*) FROM clientes WHERE id_cliente = ? AND estado = 'ACTIVO'", e.idCliente) == 0) {
            throw new ReglaNegocio("El cliente seleccionado no existe o está inactivo.");
        }
        if (e.serie != null && BD.escalar("SELECT COUNT(*) FROM equipos WHERE numero_serie = ? AND id_equipo <> ?",
                e.serie, e.id) > 0) {
            throw new ReglaNegocio("Ya existe un equipo con ese número de serie.");
        }
    }

    public void insertar(Equipo e) throws Exception {
        validar(e, true);
        BD.ejecutar("INSERT INTO equipos (id_cliente, tipo, marca, modelo, numero_serie, estado) VALUES (?,?,?,?,?,?)",
                e.idCliente, e.tipo, e.marca, e.modelo, e.serie, e.activo ? "ACTIVO" : "INACTIVO");
    }

    /** Al editar NO se cambia el dueño: solo los datos del equipo (igual que en la web). */
    public void actualizar(Equipo e) throws Exception {
        validar(e, false);
        if (!e.activo) {
            reglaDesactivar(e.id);
        }
        BD.ejecutar("UPDATE equipos SET tipo=?, marca=?, modelo=?, numero_serie=?, estado=? WHERE id_equipo=?",
                e.tipo, e.marca, e.modelo, e.serie, e.activo ? "ACTIVO" : "INACTIVO", e.id);
    }

    private void reglaDesactivar(int id) throws Exception {
        long abiertos = BD.escalar("SELECT COUNT(*) FROM tickets WHERE id_equipo = ? AND estado IN ("
                + Catalogos.ABIERTOS + ")", id);
        if (abiertos > 0) {
            throw new ReglaNegocio("No se puede desactivar: el equipo tiene " + abiertos + " ticket(s) abierto(s).");
        }
    }

    /** "Dar de baja" = marcar inactivo. No se borra, porque puede tener tickets asociados. */
    public void cambiarEstado(int id, boolean activo) throws Exception {
        if (!Util.Permisos.puede("equipos", 'D')) {
            throw new ReglaNegocio("Su rol no puede activar ni desactivar equipos.");
        }
        if (!activo) {
            reglaDesactivar(id);
        }
        BD.ejecutar("UPDATE equipos SET estado = ? WHERE id_equipo = ?", activo ? "ACTIVO" : "INACTIVO", id);
    }
}
