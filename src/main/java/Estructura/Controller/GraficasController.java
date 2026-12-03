package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class GraficasController implements Initializable {

    @FXML private BarChart<String, Number> graficaBarras;
    @FXML private LineChart<String, Number> graficaLineas;

    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/graficas.sql");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cargarGraficaBarras();
        cargarGraficaLineas();
    }

    private void cargarGraficaBarras() {
        if (graficaBarras == null) return;
        String sql = consultasSql.obtener("ventasPorCategoria");
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Monto ($)");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String categoria = rs.getString("categoria");
                BigDecimal monto = rs.getBigDecimal("monto_total");
                serie.getData().add(new XYChart.Data<>(categoria, monto != null ? monto : BigDecimal.ZERO));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en gráfica de barras", e.getMessage());
        }

        graficaBarras.getData().clear();
        graficaBarras.getData().add(serie);
    }

    private void cargarGraficaLineas() {
        if (graficaLineas == null) return;
        String sql = consultasSql.obtener("tendenciaIngresosPorFecha");
        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName("Ingresos ($)");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String periodo = rs.getString("periodo");
                BigDecimal total = rs.getBigDecimal("total_periodo");
                serie.getData().add(new XYChart.Data<>(periodo, total != null ? total : BigDecimal.ZERO));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en gráfica de líneas", e.getMessage());
        }

        graficaLineas.getData().clear();
        graficaLineas.getData().add(serie);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}