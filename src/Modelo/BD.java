package Modelo;

import Util.Conexion;
import java.sql.Connection;

/**
 * Único lugar donde se obtiene la conexión a la base de datos.
 */
public class BD {

    public static Connection abrir() throws Exception {
        // <-- AJUSTAR: pon aquí LA MISMA línea que ya funciona en
        //     DashboardDAO.abrirConexion() (lo que va después del return).
        return Conexion.abrir();
    }
}