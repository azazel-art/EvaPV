package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ResourceBundle;

public class CorteCajaController implements Initializable {

    public record FilaCorte(
            String codigo,
            String cliente,
            String mesa,
            int personas,
            double total,
            String horaCierre
    ) {}

    @FXML private Button btnActualizarCorte;
    @FXML private Label lblCantidadCuentas;
    @FXML private Label lblMontoTotalCorte;

    @FXML private TableView<FilaCorte> tablaCorteCuentas;
    @FXML private TableColumn<FilaCorte, String> colCorteCodigo;
    @FXML private TableColumn<FilaCorte, String> colCorteCliente;
    @FXML private TableColumn<FilaCorte, String> colCorteMesa;
    @FXML private TableColumn<FilaCorte, String> colCortePersonas;
    @FXML private TableColumn<FilaCorte, String> colCorteTotal;
    @FXML private TableColumn<FilaCorte, String> colCorteCierre;

    private final ObservableList<FilaCorte> listaCorte = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlCorte = new SqlQueryLoader("/sql/corte_caja.sql");
    private final DateTimeFormatter formatoHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();
        if (btnActualizarCorte != null) {
            btnActualizarCorte.setOnAction(e -> cargarCorteDelDia());
        }
        cargarCorteDelDia();
    }

    private void configurarTabla() {
        colCorteCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colCorteCliente.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().cliente()));
        colCorteMesa.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().mesa()));
        colCortePersonas.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().personas())));
        colCorteTotal.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().total())));
        colCorteCierre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().horaCierre()));
        tablaCorteCuentas.setItems(listaCorte);
    }

    private void cargarCorteDelDia() {
        listaCorte.clear();
        double sumaTotal = 0.0;

        String sql = sqlCorte.obtener("listarCuentasCerradasDelDia");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                double total = rs.getDouble("total_Cuenta");
                sumaTotal += total;
                Timestamp ts = rs.getTimestamp("fecha_Cierre");
                String cierre = ts != null ? ts.toLocalDateTime().format(formatoHora) : "-";

                listaCorte.add(new FilaCorte(
                        rs.getString("codigo_Cuenta"),
                        rs.getString("nombre_Cuenta"),
                        rs.getString("mesa"),
                        rs.getInt("cantidad_Personas"),
                        total,
                        cierre
                ));
            }

            lblCantidadCuentas.setText(String.valueOf(listaCorte.size()));
            lblMontoTotalCorte.setText(String.format(Locale.US, "$%.2f", sumaTotal));
        } catch (SQLException e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error en Corte de Caja");
            alert.setHeaderText(null);
            alert.setContentText(e.getMessage());
            alert.showAndWait();
        }
    }
}