package Estructura.Controller;

import Estructura.Model.CorteCajaItem;
import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class CorteCajaController implements Initializable {

    @FXML private Label lblFondoInicial;
    @FXML private Label lblTotalVentasCorte;
    @FXML private Label lblEfectivoEsperado;

    @FXML private TextField txtEfectivoContado;
    @FXML private TextField txtObservacionesCorte;
    @FXML private Button btnGenerarCorte;

    @FXML private TableView<CorteCajaItem> tablaCortes;
    @FXML private TableColumn<CorteCajaItem, Integer> colCorteId;
    @FXML private TableColumn<CorteCajaItem, String> colCorteFecha;
    @FXML private TableColumn<CorteCajaItem, BigDecimal> colCorteTotal;
    @FXML private TableColumn<CorteCajaItem, BigDecimal> colCorteDiferencia;

    private final ObservableList<CorteCajaItem> listaCortes = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/corte_caja.sql");
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BigDecimal fondoInicialActual = BigDecimal.ZERO;
    private BigDecimal totalVentasActual = BigDecimal.ZERO;
    private BigDecimal efectivoEsperadoActual = BigDecimal.ZERO;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();
        if (btnGenerarCorte != null) {
            btnGenerarCorte.setOnAction(e -> generarCorte());
        }
        cargarResumenTurno();
        cargarHistorialCortes();
    }

    private void configurarTabla() {
        colCorteId.setCellValueFactory(new PropertyValueFactory<>("folio"));
        colCorteFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colCorteTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colCorteDiferencia.setCellValueFactory(new PropertyValueFactory<>("diferencia"));
        tablaCortes.setItems(listaCortes);
    }

    private void cargarResumenTurno() {
        String sql = consultasSql.obtener("obtenerResumenTurno");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                fondoInicialActual = rs.getBigDecimal("fondo_Inicial");
                totalVentasActual = rs.getBigDecimal("total_Ventas");
                if (fondoInicialActual == null) fondoInicialActual = BigDecimal.ZERO;
                if (totalVentasActual == null) totalVentasActual = BigDecimal.ZERO;
                efectivoEsperadoActual = fondoInicialActual.add(totalVentasActual);
            }

            lblFondoInicial.setText(fondoInicialActual.toPlainString());
            lblTotalVentasCorte.setText(totalVentasActual.toPlainString());
            lblEfectivoEsperado.setText(efectivoEsperadoActual.toPlainString());

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar resumen", e.getMessage());
        }
    }

    private void cargarHistorialCortes() {
        String sql = consultasSql.obtener("listarCortes");
        listaCortes.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("fecha_Corte");
                String fechaStr = ts != null ? ts.toLocalDateTime().format(formatoFecha) : "";
                listaCortes.add(new CorteCajaItem(
                        rs.getInt("id_Corte"),
                        fechaStr,
                        rs.getBigDecimal("total_Efectivo_Fisico"),
                        rs.getBigDecimal("diferencia")
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar historial", e.getMessage());
        }
    }

    private void generarCorte() {
        String contadoTexto = txtEfectivoContado.getText().trim();
        if (contadoTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Dato faltante",
                    "Ingresa el efectivo contado en caja para generar el corte.");
            return;
        }

        BigDecimal efectivoContado;
        try {
            efectivoContado = new BigDecimal(contadoTexto.replace(",", ""));
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto inválido",
                    "Escribe un valor numérico válido en efectivo contado.");
            return;
        }

        BigDecimal diferencia = efectivoContado.subtract(efectivoEsperadoActual);
        String observaciones = txtObservacionesCorte.getText().trim();
        String turno = observaciones.isEmpty() ? "General" :
                observaciones.substring(0, Math.min(observaciones.length(), 30));

        String sqlInsertar = consultasSql.obtener("insertarCorte");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement psInsert = conn.prepareStatement(sqlInsertar)) {

            // Ajusta id_Empleado según el empleado activo en tu tabla Empleados
            psInsert.setInt(1, 1);
            psInsert.setString(2, turno);
            psInsert.setBigDecimal(3, fondoInicialActual);
            psInsert.setBigDecimal(4, efectivoEsperadoActual);
            psInsert.setBigDecimal(5, efectivoContado);

            int idCorteGenerado = 0;
            try (ResultSet rs = psInsert.executeQuery()) {
                if (rs.next()) {
                    idCorteGenerado = rs.getInt(1);
                }
            }

            txtEfectivoContado.clear();
            txtObservacionesCorte.clear();
            cargarResumenTurno();
            cargarHistorialCortes();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Corte registrado",
                    "Corte #" + idCorteGenerado + " guardado con diferencia de " + diferencia.toPlainString() + ".");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar corte", e.getMessage());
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