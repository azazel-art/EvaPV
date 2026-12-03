package Estructura.Servicios;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionDB {

    private static final String SERVIDOR = "localhost";
    private static final String PUERTO = "1433";
    private static final String BASE_DATOS = "EvaniaDB";
    private static final String USUARIO = "sa";
    private static final String CONTRASENA = "206100";

    private static final String URL =
            "jdbc:sqlserver://" + SERVIDOR + ":" + PUERTO +
                    ";databaseName=" + BASE_DATOS +
                    ";encrypt=true;trustServerCertificate=true;";

    private ConexionDB() {
    }

    public static Connection obtenerConexion() throws SQLException {
        return DriverManager.getConnection(URL, USUARIO, CONTRASENA);
    }

    public static boolean probarConexion() {
        try (Connection conn = obtenerConexion()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            System.err.println("Error al conectar con SQL Server: " + e.getMessage());
            return false;
        }
    }
}