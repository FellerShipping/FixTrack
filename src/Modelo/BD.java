package Modelo;

import Util.Conexion;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Único lugar donde se obtiene la conexión y se ejecutan las consultas.
 * Todas las consultas usan parámetros (?), nunca se pega texto del usuario en el SQL.
 */
public class BD {

    /** Trabajo que se hace dentro de una transacción. */
    public interface Trabajo<T> {
        T hacer(Connection cn) throws Exception;
    }

    public static Connection abrir() throws SQLException {
        return Conexion.abrir();
    }

    // ---------- Lecturas ----------

    public static List<Fila> filas(String sql, Object... params) throws SQLException {
        try (Connection cn = abrir()) {
            return filas(cn, sql, params);
        }
    }

    public static List<Fila> filas(Connection cn, String sql, Object... params) throws SQLException {
        List<Fila> lista = new ArrayList<>();
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData md = rs.getMetaData();
                int n = md.getColumnCount();
                while (rs.next()) {
                    Fila f = new Fila();
                    for (int i = 1; i <= n; i++) {
                        f.put(md.getColumnLabel(i), rs.getObject(i));
                    }
                    lista.add(f);
                }
            }
        }
        return lista;
    }

    /** Primera fila o null. */
    public static Fila fila(String sql, Object... params) throws SQLException {
        List<Fila> l = filas(sql, params);
        return l.isEmpty() ? null : l.get(0);
    }

    public static Fila fila(Connection cn, String sql, Object... params) throws SQLException {
        List<Fila> l = filas(cn, sql, params);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Primer valor de la primera fila como número (0 si no hay filas). Útil para COUNT(*). */
    public static long escalar(String sql, Object... params) throws SQLException {
        try (Connection cn = abrir()) {
            return escalar(cn, sql, params);
        }
    }

    public static long escalar(Connection cn, String sql, Object... params) throws SQLException {
        BigDecimal d = decimal(cn, sql, params);
        return d.longValue();
    }

    public static BigDecimal decimal(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            asignar(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || rs.getObject(1) == null) {
                    return BigDecimal.ZERO;
                }
                return new BigDecimal(rs.getObject(1).toString());
            }
        }
    }

    // ---------- Escrituras ----------

    /** INSERT / UPDATE / DELETE. Devuelve las filas afectadas. */
    public static int ejecutar(String sql, Object... params) throws SQLException {
        try (Connection cn = abrir()) {
            return ejecutar(cn, sql, params);
        }
    }

    public static int ejecutar(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            asignar(ps, params);
            return ps.executeUpdate();
        }
    }

    /** INSERT que devuelve el id generado (AUTO_INCREMENT). */
    public static int insertar(Connection cn, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, params);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                return k.next() ? k.getInt(1) : 0;
            }
        }
    }

    /** Ejecuta varias operaciones juntas: o se guardan todas o ninguna. */
    public static <T> T transaccion(Trabajo<T> trabajo) throws Exception {
        try (Connection cn = abrir()) {
            cn.setAutoCommit(false);
            try {
                T r = trabajo.hacer(cn);
                cn.commit();
                return r;
            } catch (Exception e) {
                cn.rollback();
                throw e;
            }
        }
    }

    private static void asignar(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            if (params[i] == null) {
                ps.setNull(i + 1, Types.VARCHAR);
            } else {
                ps.setObject(i + 1, params[i]);
            }
        }
    }

    /** "" -> null (los campos opcionales vacíos se guardan como NULL). */
    public static String nulo(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
