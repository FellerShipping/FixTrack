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
            "id_cliente, nombre, identificacion, telefono, correo, direccion, estado";

    private Cliente mapear(ResultSet rs) throws Exception {
        Cliente c = new Cliente();
        c.id = rs.getInt("id_cliente");
        c.nombre = rs.getString("nombre");
        c.identificacion = rs.getString("identificacion");
        c.telefono = rs.getString("telefono");
        c.correo = rs.getString("correo");
        c.direccion = rs.getString("direccion");
        c.activo = "ACTIVO".equals(rs.getString("estado"));
        return c;
    }

    /** Todos los clientes (activos e inactivos). */
    public List<Cliente> listar() throws Exception {
        String sql = "SELECT " + COLUMNAS + " FROM clientes ORDER BY nombre";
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

    /** Mismas reglas que la versión web. */
    public static void validar(Cliente c) throws ReglaNegocio {
        if (c.identificacion != null) {
            c.identificacion = Util.Formatos.identidad(c.identificacion, true) == null ? c.identificacion
                    : Util.Formatos.identidad(c.identificacion, true);
        }
        StringBuilder err = new StringBuilder();
        if (c.nombre == null || c.nombre.length() > 120 || !c.nombre.matches(Util.Formatos.RE_TEXTO_GENERAL)
                || !Util.Formatos.textoRazonable(c.nombre, 3)) err.append("• El nombre es obligatorio (al menos 3 letras, máximo 120 caracteres).\n");
        if (c.identificacion != null && Util.Formatos.identidad(c.identificacion, true) == null) err.append("• La identificación debe ser de 13 dígitos (0801-1990-01234) o un RTN de 14 dígitos.\n");
        if (c.telefono == null || !c.telefono.matches(Util.Formatos.RE_TELEFONO)) err.append("• El teléfono debe tener el formato (+504) 9999-9999.\n");
        if (c.correo != null && !Util.Formatos.correo(c.correo)) err.append("• El correo no es válido.\n");
        if (c.direccion != null && c.direccion.length() > 250) err.append("• La dirección no puede pasar de 250 caracteres.\n");
        if (err.length() > 0) {
            throw new ReglaNegocio(err.toString().trim());
        }
    }

    public void insertar(Cliente c) throws Exception {
        validar(c);
        BD.ejecutar("INSERT INTO clientes (nombre, identificacion, telefono, correo, direccion, estado) VALUES (?,?,?,?,?,?)",
                c.nombre, c.identificacion, c.telefono, c.correo, c.direccion, c.activo ? "ACTIVO" : "INACTIVO");
    }

    public void actualizar(Cliente c) throws Exception {
        validar(c);
        if (!c.activo) {
            reglaDesactivar(c.id);
        }
        BD.ejecutar("UPDATE clientes SET nombre=?, identificacion=?, telefono=?, correo=?, direccion=?, estado=? WHERE id_cliente=?",
                c.nombre, c.identificacion, c.telefono, c.correo, c.direccion, c.activo ? "ACTIVO" : "INACTIVO", c.id);
    }

    /** Regla del negocio: no se desactiva un cliente con tickets abiertos. */
    private void reglaDesactivar(int id) throws Exception {
        long abiertos = BD.escalar("SELECT COUNT(*) FROM tickets t JOIN equipos e ON e.id_equipo = t.id_equipo "
                + "WHERE e.id_cliente = ? AND t.estado IN (" + Catalogos.ABIERTOS + ")", id);
        if (abiertos > 0) {
            throw new ReglaNegocio("No se puede desactivar: el cliente tiene " + abiertos + " ticket(s) abierto(s).");
        }
    }

    /** "Dar de baja" = marcar inactivo. No se borra, porque tiene equipos y tickets asociados. */
    public void cambiarEstado(int id, boolean activo) throws Exception {
        if (!Util.Permisos.puede("clientes", 'D')) {
            throw new ReglaNegocio("Su rol no puede activar ni desactivar clientes.");
        }
        if (!activo) {
            reglaDesactivar(id);
        }
        BD.ejecutar("UPDATE clientes SET estado = ? WHERE id_cliente = ?", activo ? "ACTIVO" : "INACTIVO", id);
    }

    /** Clientes activos para llenar el desplegable de Equipos. */
    public List<ItemCombo> listarActivosParaCombo() throws Exception {
        List<ItemCombo> lista = new ArrayList<>();
        for (Fila f : BD.filas("SELECT id_cliente, nombre FROM clientes WHERE estado = 'ACTIVO' ORDER BY nombre")) {
            lista.add(new ItemCombo(f.str("id_cliente"), f.str("nombre")));
        }
        return lista;
    }
}
