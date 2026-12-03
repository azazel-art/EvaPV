package Estructura.Controller;

import Estructura.Model.VentaRow;
import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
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

public class VentasController implements Initializable {

    @FXML private TextField txtBuscarVenta;
    @FXML private Button btnBuscarVenta;
    @FXML private Button btnRefrescarVentas;

    @FXML private TableView<VentaRow> tablaVentas;
    @FXML private TableColumn<VentaRow, Integer> colVentaFolio;
    @FXML private TableColumn<VentaRow, String> colVentaFecha;
    @FXML private TableColumn<VentaRow, BigDecimal> colVentaArticulos;
    @FXML private TableColumn<VentaRow, BigDecimal> colVentaTotal;
    @FXML private TableColumn<VentaRow, String> colVentaEstado;

    private final ObservableList<VentaRow> listaVentas = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/ventas.sql");
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();

        if (btnBuscarVenta != null) {
            btnBuscarVenta.setOnAction(e -> buscarVentas());
        }
        if (btnRefrescarVentas != null) {
            btnRefrescarVentas.setOnAction(e -> {
                txtBuscarVenta.clear();
                cargarVentas();
            });
        }

        cargarVentas();
    }

    private void configurarTabla() {
        colVentaFolio.setCellValueFactory(new PropertyValueFactory<>("folio"));
        colVentaFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colVentaArticulos.setCellValueFactory(new PropertyValueFactory<>("articulos"));
        colVentaTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colVentaEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaVentas.setItems(listaVentas);
    }

    private void cargarVentas() {
        String sql = consultasSql.obtener("listarVentas");
        listaVentas.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            agregarFilasDesdeResultSet(rs);

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar ventas", e.getMessage());
        }
    }

    private void buscarVentas() {
        String filtro = txtBuscarVenta.getText().trim();
        if (filtro.isEmpty()) {
            cargarVentas();
            return;
        }

        String sql = consultasSql.obtener("buscarVentas");
        String patron = "%" + filtro + "%";
        listaVentas.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);

            try (ResultSet rs = ps.executeQuery()) {
                agregarFilasDesdeResultSet(rs);
            }

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al buscar ventas", e.getMessage());
        }
    }

    private void agregarFilasDesdeResultSet(ResultSet rs) throws SQLException {
        while (rs.next()) {
            Timestamp ts = rs.getTimestamp("fecha_Venta");
            String fechaStr = ts != null ? ts.toLocalDateTime().format(formatoFecha) : "";
            String metodo = rs.getString("metodo_Pago");
            String estado = (metodo != null && !metodo.isBlank()) ? "Pagada (" + metodo + ")" : "Pagada";

            listaVentas.add(new VentaRow(
                    rs.getInt("id_Venta"),
                    fechaStr,
                    rs.getBigDecimal("cantidad"),
                    rs.getBigDecimal("total"),
                    estado
            ));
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