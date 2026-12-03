package Estructura.Controller;

import Estructura.Model.InventarioRow;
import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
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
import java.util.ResourceBundle;

public class InventarioController implements Initializable {

    @FXML private ComboBox<String> cmbProveedor;
    @FXML private TextField txtCodigoProducto;
    @FXML private TextField txtCantidad;
    @FXML private TextField txtPrecioCompra;
    @FXML private TextField txtPrecioVenta;

    @FXML private Button btnAgregarStock;
    @FXML private Button btnAjustarStock;

    @FXML private TableView<InventarioRow> tablaInventario;
    @FXML private TableColumn<InventarioRow, String> colCodigo;
    @FXML private TableColumn<InventarioRow, String> colNombre;
    @FXML private TableColumn<InventarioRow, BigDecimal> colStock;
    @FXML private TableColumn<InventarioRow, BigDecimal> colPrecioCompra;
    @FXML private TableColumn<InventarioRow, BigDecimal> colPrecioVenta;

    private final ObservableList<InventarioRow> listaInventario = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/inventario.sql");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();

        if (btnAgregarStock != null) {
            btnAgregarStock.setOnAction(e -> modificarStock(true));
        }
        if (btnAjustarStock != null) {
            btnAjustarStock.setOnAction(e -> modificarStock(false));
        }

        cargarInventario();
    }

    private void configurarTabla() {
        colCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colNombre.setCellValueFactory(new PropertyValueFactory<>("producto"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stock"));
        colPrecioCompra.setCellValueFactory(new PropertyValueFactory<>("precioCompra"));
        colPrecioVenta.setCellValueFactory(new PropertyValueFactory<>("precioVenta"));
        tablaInventario.setItems(listaInventario);
    }

    private void cargarInventario() {
        String sql = consultasSql.obtener("listarInventario");
        listaInventario.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                BigDecimal costo = rs.getBigDecimal("costo_Unitario");
                if (costo == null) costo = BigDecimal.ZERO;

                listaInventario.add(new InventarioRow(
                        rs.getString("codigo"),
                        rs.getString("producto"),
                        rs.getBigDecimal("stock_Actual"),
                        costo,
                        costo
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar inventario", e.getMessage());
        }
    }

    private void modificarStock(boolean esEntrada) {
        String criterioProd = txtCodigoProducto.getText().trim();
        String cantTexto = txtCantidad.getText().trim();

        if (criterioProd.isEmpty() || cantTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Ingresa el código o nombre del producto y la cantidad.");
            return;
        }

        BigDecimal cantidad;
        try {
            cantidad = new BigDecimal(cantTexto.replace(",", ""));
            if (cantidad.compareTo(BigDecimal.ZERO) <= 0) {
                mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida",
                        "La cantidad debe ser mayor a cero.");
                return;
            }
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida",
                    "Ingresa un número válido en cantidad.");
            return;
        }

        BigDecimal delta = esEntrada ? cantidad : cantidad.negate();
        String sqlBuscar = consultasSql.obtener("buscarIdProductoPorCodigoONombre");
        String sqlActualizar = consultasSql.obtener("actualizarStockAlmacen");
        String sqlInsertar = consultasSql.obtener("insertarStockAlmacen");

        try (Connection conn = ConexionDB.obtenerConexion()) {
            int idProducto = -1;
            try (PreparedStatement psBuscar = conn.prepareStatement(sqlBuscar)) {
                psBuscar.setString(1, criterioProd);
                psBuscar.setString(2, "%" + criterioProd + "%");
                try (ResultSet rs = psBuscar.executeQuery()) {
                    if (rs.next()) {
                        idProducto = rs.getInt("id_Producto");
                    }
                }
            }

            if (idProducto == -1) {
                mostrarAlerta(Alert.AlertType.WARNING, "Producto no encontrado",
                        "No se encontró el producto '" + criterioProd + "' en dbo.Productos.");
                return;
            }

            int filasActualizadas;
            try (PreparedStatement psUpd = conn.prepareStatement(sqlActualizar)) {
                psUpd.setBigDecimal(1, delta);
                psUpd.setInt(2, idProducto);
                filasActualizadas = psUpd.executeUpdate();
            }

            if (filasActualizadas == 0) {
                try (PreparedStatement psIns = conn.prepareStatement(sqlInsertar)) {
                    // Ajusta id_Area = 1 si tu área por defecto tiene otro ID en dbo.Areas
                    psIns.setInt(1, idProducto);
                    psIns.setInt(2, 1);
                    psIns.setString(3, txtPrecioCompra.getText().trim().isEmpty() ? null : "Compra: " + txtPrecioCompra.getText().trim());
                    psIns.setBigDecimal(4, delta);
                    psIns.setBigDecimal(5, BigDecimal.ZERO);
                    psIns.executeUpdate();
                }
            }

            txtCodigoProducto.clear();
            txtCantidad.clear();
            txtPrecioCompra.clear();
            txtPrecioVenta.clear();
            cargarInventario();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Inventario actualizado",
                    "Movimiento aplicado correctamente en dbo.Almacen.");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en inventario", e.getMessage());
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