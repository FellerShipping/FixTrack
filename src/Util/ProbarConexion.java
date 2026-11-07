package Util;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

/** Prueba rápida: si imprime las tablas, la conexión funciona. */
public class ProbarConexion {
    public static void main(String[] args) {
        try (Connection c = Conexion.abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SHOW TABLES")) {
            System.out.println("CONECTADO. Tablas encontradas:");
            while (rs.next()) {
                System.out.println(" - " + rs.getString(1));
            }
        } catch (Exception e) {
            System.out.println("ERROR: " + e.getMessage());
        }
    }
}