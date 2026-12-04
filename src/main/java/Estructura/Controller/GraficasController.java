package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ResourceBundle;

public class GraficasController implements Initializable {

    private enum TipoGrafica {
        DIAS_VENTAS("Días con mayores ventas", "ventasPorDia", "Día", "Ventas ($)", true),
        PRODUCTOS_VENDIDOS("Productos más vendidos", "productosMasVendidos", "Producto", "Unidades", false),
        HORAS_VENTAS("Horas con más ventas", "ventasPorHora", "Hora", "Ventas ($)", true),
        INGRESOS_CATEGORIA("Ingresos por categoría", "ingresosPorCategoria", "Categoría", "Ingresos ($)", false);

        final String titulo;
        final String consultaSql;
        final String ejeX;
        final String ejeY;
        final boolean usarLinea;

        TipoGrafica(String titulo, String consultaSql, String ejeX, String ejeY, boolean usarLinea) {
            this.titulo = titulo;
            this.consultaSql = consultaSql;
            this.ejeX = ejeX;
            this.ejeY = ejeY;
            this.usarLinea = usarLinea;
        }
    }

    @FXML private VBox cuadroDiasVentas;
    @FXML private VBox cuadroProductosVendidos;
    @FXML private VBox cuadroHorasVentas;
    @FXML private VBox cuadroIngresos;

    @FXML private Button btnAbrirGrafica;
    @FXML private Label lblTituloGraficaActiva;
    @FXML private StackPane contenedorGrafica;

    private final SqlQueryLoader sqlGraficas = new SqlQueryLoader("/sql/graficas.sql");
    private TipoGrafica seleccionada = TipoGrafica.DIAS_VENTAS;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarCuadro(cuadroDiasVentas, TipoGrafica.DIAS_VENTAS);
        configurarCuadro(cuadroProductosVendidos, TipoGrafica.PRODUCTOS_VENDIDOS);
        configurarCuadro(cuadroHorasVentas, TipoGrafica.HORAS_VENTAS);
        configurarCuadro(cuadroIngresos, TipoGrafica.INGRESOS_CATEGORIA);

        btnAbrirGrafica.setOnAction(e -> desplegarGrafica(seleccionada));

        resaltarCuadroSeleccionado();
        desplegarGrafica(seleccionada);
    }

    private void configurarCuadro(VBox cuadro, TipoGrafica tipo) {
        cuadro.setOnMouseClicked(e -> {
            seleccionada = tipo;
            lblTituloGraficaActiva.setText(tipo.titulo);
            resaltarCuadroSeleccionado();
        });
    }

    private void resaltarCuadroSeleccionado() {
        List<VBox> todos = List.of(cuadroDiasVentas, cuadroProductosVendidos, cuadroHorasVentas, cuadroIngresos);
        List<TipoGrafica> tipos = List.of(
                TipoGrafica.DIAS_VENTAS,
                TipoGrafica.PRODUCTOS_VENDIDOS,
                TipoGrafica.HORAS_VENTAS,
                TipoGrafica.INGRESOS_CATEGORIA
        );

        for (int i = 0; i < todos.size(); i++) {
            VBox box = todos.get(i);
            boolean activa = tipos.get(i) == seleccionada;
            String fondo = activa ? "rgba(13, 130, 203, 0.28)" : "rgba(255,255,255,0.08)";
            String borde = activa ? "#38bdf8" : "rgba(255,255,255,0.25)";
            box.setStyle("-fx-background-color: " + fondo + "; -fx-background-radius: 14; -fx-border-color: " + borde + "; -fx-border-radius: 14; -fx-border-width: 1.5; -fx-padding: 12; -fx-cursor: hand;");
        }
    }

    private void desplegarGrafica(TipoGrafica tipo) {
        lblTituloGraficaActiva.setText(tipo.titulo);
        contenedorGrafica.getChildren().clear();

        XYChart.Series<String, Number> serie = new XYChart.Series<>();
        serie.setName(tipo.ejeY);

        String sql = sqlGraficas.obtener(tipo.consultaSql);
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String etiqueta = rs.getString("etiqueta");
                double valor = rs.getDouble("valor");
                serie.getData().add(new XYChart.Data<>(etiqueta != null ? etiqueta : "-", valor));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al consultar gráfica", e.getMessage());
        }

        CategoryAxis xAxis = new CategoryAxis();
        xAxis.setLabel(tipo.ejeX);
        xAxis.setStyle("-fx-tick-label-fill: #ffffff;");

        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(tipo.ejeY);
        yAxis.setStyle("-fx-tick-label-fill: #ffffff;");

        if (tipo.usarLinea) {
            LineChart<String, Number> lineChart = new LineChart<>(xAxis, yAxis);
            lineChart.getData().add(serie);
            lineChart.setLegendVisible(true);
            contenedorGrafica.getChildren().add(lineChart);
        } else {
            BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
            barChart.getData().add(serie);
            barChart.setLegendVisible(true);
            contenedorGrafica.getChildren().add(barChart);
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}