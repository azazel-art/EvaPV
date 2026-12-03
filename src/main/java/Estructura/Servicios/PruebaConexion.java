package Estructura.Servicios;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class PruebaConexion {

    public static void main(String[] args) {
        String sql = "SELECT TOP 5 nombre FROM Productos";

        try (Connection conn = ConexionDB.obtenerConexion();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            System.out.println("¡Conexión exitosa a EvaniaDB!");
            while (rs.next()) {
                System.out.println("Producto: " + rs.getString("nombre"));
            }

        } catch (SQLException e) {
            System.err.println("Falló la conexión o la consulta:");
            e.printStackTrace();
        }
    }
}