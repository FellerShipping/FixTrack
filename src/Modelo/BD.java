package Modelo;

import Util.Conexion;
import java.sql.Connection;

/**
 * Único lugar donde se obtiene la conexión a la base de datos.
 */
public class BD {

    public static Connection abrir() throws Exception {
        return Conexion.abrir();
    }
}