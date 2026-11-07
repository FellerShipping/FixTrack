package Util;

import java.io.FileInputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Abre conexiones a MySQL leyendo db.properties (este archivo no se sube a GitHub). */
public class Conexion {

    private static final Properties P = new Properties();

    static {
        try (FileInputStream in = new FileInputStream("db.properties")) {
            P.load(in);
        } catch (Exception e) {
            System.err.println("No se pudo leer db.properties: " + e.getMessage());
        }
    }

    /** Cada operación abre y cierra su propia conexión (con try-with-resources). */
    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection(
                P.getProperty("db.url"), P.getProperty("db.user"), P.getProperty("db.password"));
    }
}