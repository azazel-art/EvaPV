package Estructura.Controller;

import Estructura.Model.CarritoItem;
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
import java.math.RoundingMode;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ResourceBundle;

public class PuntoVentaController implements Initializable {

    @FXML private TextField txtCodigoArticulo;
    @FXML private TextField txtCantidadVenta;
    @FXML private Button btnAgregarProducto;

    @FXML private TableView<CarritoItem> tablaCarrito;
    @FXML private TableColumn<CarritoItem, String> colPosCodigo;
    @FXML private TableColumn<CarritoItem, String> colPosProducto;
    @FXML private TableColumn<CarritoItem, BigDecimal> colPosCantidad;
    @FXML private TableColumn<CarritoItem, BigDecimal> colPosPrecio;
    @FXML private TableColumn<CarritoItem, BigDecimal> colPosSubtotal;

    @FXML private Label lblSubtotalPos;
    @FXML private Label lblTotalPos;
    @FXML private TextField txtPagoRecibido;
    @FXML private Label lblCambioPos;
    @FXML private Button btnCobrarPos;
    @FXML private Button btnLimpiarPos;

    private final ObservableList<CarritoItem> carrito = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/punto_venta.sql");

    private BigDecimal totalActual = BigDecimal.ZERO;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();

        if (btnAgregarProducto != null) {
            btnAgregarProducto.setOnAction(e -> agregarProductoAlCarrito());
        }
        if (txtPagoRecibido != null) {
            txtPagoRecibido.textProperty().addListener((obs, oldVal, newVal) -> actualizarCambio());
        }
        if (btnCobrarPos != null) {
            btnCobrarPos.setOnAction(e -> cobrarVenta());
        }
        if (btnLimpiarPos != null) {
            btnLimpiarPos.setOnAction(e -> limpiarVenta());
        }

        recalcularTotales();
    }

    private void configurarTabla() {
        colPosCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colPosProducto.setCellValueFactory(new PropertyValueFactory<>("producto"));
        colPosCantidad.setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        colPosPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colPosSubtotal.setCellValueFactory(new PropertyValueFactory<>("subtotal"));
        tablaCarrito.setItems(carrito);
    }

    private void agregarProductoAlCarrito() {
        String criterio = txtCodigoArticulo.getText().trim();
        String cantTexto = txtCantidadVenta.getText().trim();

        if (criterio.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Dato faltante",
                    "Escribe el código o nombre del producto.");
            return;
        }

        BigDecimal cantidad;
        try {
            cantidad = cantTexto.isEmpty() ? BigDecimal.ONE : new BigDecimal(cantTexto.replace(",", ""));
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

        String sql = consultasSql.obtener("buscarProductoPorCodigoONombre");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, criterio);
            ps.setString(2, "%" + criterio + "%");

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    mostrarAlerta(Alert.AlertType.INFORMATION, "Sin resultados",
                            "No se encontró ningún producto con '" + criterio + "'.");
                    return;
                }

                int idProd = rs.getInt("id_Producto");
                String codigo = rs.getString("codigo");
                String nombre = rs.getString("nombre");
                BigDecimal precio = rs.getBigDecimal("costo_Unitario");
                if (precio == null) {
                    precio = BigDecimal.ZERO;
                }

                BigDecimal subtotal = precio.multiply(cantidad).setScale(2, RoundingMode.HALF_UP);
                carrito.add(new CarritoItem(idProd, codigo, nombre, cantidad, precio, subtotal));

                txtCodigoArticulo.clear();
                txtCantidadVenta.clear();
                recalcularTotales();
            }

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al buscar producto", e.getMessage());
        }
    }

    private void recalcularTotales() {
        BigDecimal suma = BigDecimal.ZERO;
        for (CarritoItem item : carrito) {
            suma = suma.add(item.getSubtotal());
        }
        totalActual = suma.setScale(2, RoundingMode.HALF_UP);

        lblSubtotalPos.setText("Subtotal: $" + totalActual.toPlainString());
        lblTotalPos.setText("Total: $" + totalActual.toPlainString());
        actualizarCambio();
    }

    private void actualizarCambio() {
        String pagoTexto = txtPagoRecibido.getText().trim();
        if (pagoTexto.isEmpty()) {
            lblCambioPos.setText("Cambio: $0.00");
            return;
        }
        try {
            BigDecimal pago = new BigDecimal(pagoTexto.replace(",", ""));
            BigDecimal cambio = pago.subtract(totalActual).setScale(2, RoundingMode.HALF_UP);
            if (cambio.compareTo(BigDecimal.ZERO) < 0) {
                cambio = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
            }
            lblCambioPos.setText("Cambio: $" + cambio.toPlainString());
        } catch (NumberFormatException ex) {
            lblCambioPos.setText("Cambio: $0.00");
        }
    }

    private void cobrarVenta() {
        if (carrito.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Carrito vacío",
                    "Agrega al menos un producto antes de cobrar.");
            return;
        }

        String sqlInsertVenta = consultasSql.obtener("insertarVenta");

        try (Connection conn = ConexionDB.obtenerConexion()) {
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(sqlInsertVenta)) {
                for (CarritoItem item : carrito) {
                    // Ajusta id_Empleado e id_Area según existan en dbo.Empleados y dbo.Areas
                    ps.setInt(1, 1);
                    ps.setInt(2, 1);
                    ps.setInt(3, item.getIdProducto());
                    ps.setBigDecimal(4, item.getCantidad());
                    ps.setBigDecimal(5, item.getPrecio());
                    ps.setBigDecimal(6, item.getSubtotal());
                    ps.setString(7, "Efectivo");
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            conn.commit();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Venta cobrada",
                    "Venta registrada en EvaniaDB por un total de $" + totalActual.toPlainString() + ".");
            limpiarVenta();

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar venta", e.getMessage());
        }
    }

    private void limpiarVenta() {
        carrito.clear();
        txtCodigoArticulo.clear();
        txtCantidadVenta.clear();
        txtPagoRecibido.clear();
        recalcularTotales();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}