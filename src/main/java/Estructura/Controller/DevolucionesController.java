package Estructura.Controller;

import Estructura.Model.DevolucionItem;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class DevolucionesController implements Initializable {

    @FXML private TextField txtFolioTicket;
    @FXML private TextField txtMotivoDevolucion;
    @FXML private TextField txtMontoDevolucion;
    @FXML private Button btnProcesarDevolucion;

    @FXML private TableView<DevolucionItem> tablaDevoluciones;
    @FXML private TableColumn<DevolucionItem, String> colDevTicket;
    @FXML private TableColumn<DevolucionItem, String> colDevFecha;
    @FXML private TableColumn<DevolucionItem, String> colDevMotivo;
    @FXML private TableColumn<DevolucionItem, BigDecimal> colDevMonto;

    private final ObservableList<DevolucionItem> listaDevoluciones = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/devoluciones.sql");
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();
        if (btnProcesarDevolucion != null) {
            btnProcesarDevolucion.setOnAction(e -> procesarDevolucion());
        }
        cargarTicketsBase();
    }

    private void configurarTabla() {
        colDevTicket.setCellValueFactory(new PropertyValueFactory<>("ticket"));
        colDevFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colDevMotivo.setCellValueFactory(new PropertyValueFactory<>("motivo"));
        colDevMonto.setCellValueFactory(new PropertyValueFactory<>("monto"));
        tablaDevoluciones.setItems(listaDevoluciones);
    }

    private void cargarTicketsBase() {
        String sql = consultasSql.obtener("listarVentasRecientesParaDevolucion");
        listaDevoluciones.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("fecha_Venta");
                String fechaStr = ts != null ? ts.toLocalDateTime().format(formatoFecha) : "";
                listaDevoluciones.add(new DevolucionItem(
                        String.valueOf(rs.getInt("id_Venta")),
                        fechaStr,
                        "Venta registrada (" + rs.getString("metodo_Pago") + ")",
                        rs.getBigDecimal("total")
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al consultar ventas", e.getMessage());
        }
    }

    private void procesarDevolucion() {
        String folio = txtFolioTicket.getText().trim();
        String motivo = txtMotivoDevolucion.getText().trim();
        String montoTexto = txtMontoDevolucion.getText().trim();

        if (folio.isEmpty() || motivo.isEmpty() || montoTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Completa el folio del ticket, el motivo y el monto a devolver.");
            return;
        }

        BigDecimal monto;
        try {
            monto = new BigDecimal(montoTexto.replace(",", ""));
            if (monto.compareTo(BigDecimal.ZERO) <= 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Monto inválido",
                        "El monto a devolver debe ser mayor a cero.");
                return;
            }
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto inválido",
                    "Ingresa un valor numérico válido en monto a devolver.");
            return;
        }

        String sqlBuscar = consultasSql.obtener("buscarVentaPorFolio");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sqlBuscar)) {

            ps.setString(1, folio);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Ticket no encontrado",
                            "No existe ninguna venta con folio '" + folio + "'.");
                    return;
                }
            }

            String fechaActual = LocalDateTime.now().format(formatoFecha);
            listaDevoluciones.add(0, new DevolucionItem(folio, fechaActual, motivo, monto));

            txtFolioTicket.clear();
            txtMotivoDevolucion.clear();
            txtMontoDevolucion.clear();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Devolución registrada",
                    "Devolución del ticket #" + folio + " agregada al registro.");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al validar ticket", e.getMessage());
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