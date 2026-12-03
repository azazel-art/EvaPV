package Estructura.Controller;

import Estructura.Model.ProductoItem;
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
import javafx.scene.image.ImageView;

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ResourceBundle;

public class ProductosController implements Initializable {

    @FXML private ImageView imgHeaderProductos;

    @FXML private TextField txtProdCodigo;
    @FXML private TextField txtProdNombre;
    @FXML private TextField txtProdCategoria;
    @FXML private TextField txtProdDescripcion;
    @FXML private Button btnGuardarProducto;

    @FXML private TableView<ProductoItem> tablaProductos;
    @FXML private TableColumn<ProductoItem, String> colProdCodigo;
    @FXML private TableColumn<ProductoItem, String> colProdNombre;
    @FXML private TableColumn<ProductoItem, String> colProdCategoria;
    @FXML private TableColumn<ProductoItem, String> colProdDescripcion;

    private final ObservableList<ProductoItem> listaProductos = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/productos.sql");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarColumnas();
        btnGuardarProducto.setOnAction(event -> guardarProducto());
        cargarProductos();
    }

    private void configurarColumnas() {
        colProdCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        colProdNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colProdCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colProdDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        tablaProductos.setItems(listaProductos);
    }

    private void cargarProductos() {
        String sql = consultasSql.obtener("listarProductos");
        listaProductos.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                String sku = rs.getString("codigo_SKU");
                listaProductos.add(new ProductoItem(
                        rs.getInt("id_Producto"),
                        sku != null ? sku : "",
                        rs.getString("nombre"),
                        rs.getString("categoria"),
                        rs.getString("unidad_Medida")
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar productos", e.getMessage());
        }
    }

    private void guardarProducto() {
        String codigo = txtProdCodigo.getText().trim();
        String nombre = txtProdNombre.getText().trim();
        String categoria = txtProdCategoria.getText().trim();
        String descripcion = txtProdDescripcion.getText().trim();

        if (nombre.isEmpty() || categoria.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Ingresa al menos el nombre y la categoría del producto.");
            return;
        }

        String unidadMedida = descripcion.isEmpty() ? "pza" :
                descripcion.substring(0, Math.min(descripcion.length(), 20));

        String sql = consultasSql.obtener("insertarProducto");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (codigo.isEmpty()) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, codigo);
            }

            ps.setString(2, nombre);
            ps.setString(3, categoria);
            ps.setString(4, unidadMedida);
            ps.setBigDecimal(5, BigDecimal.ZERO);

            ps.executeUpdate();
            limpiarCampos();
            cargarProductos();
            mostrarAlerta(Alert.AlertType.INFORMATION, "Guardado", "Producto registrado en EvaniaDB.");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar producto", e.getMessage());
        }
    }

    private void limpiarCampos() {
        txtProdCodigo.clear();
        txtProdNombre.clear();
        txtProdCategoria.clear();
        txtProdDescripcion.clear();
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}