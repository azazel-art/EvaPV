package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SesionCuenta;
import Estructura.Servicios.SqlQueryLoader;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.ResourceBundle;

public class ProductosController implements Initializable {

    private static String filtroInicial = null;

    public record FilaProducto(
            int id,
            String codigo,
            String nombre,
            String categoria,
            double precio,
            String descripcion
    ) {}

    @FXML private ImageView imgHeaderProductos;
    @FXML private Label lblSeccionActiva;
    @FXML private Button btnAgregarACuenta;
    @FXML private Button btnVolverCuenta;
    @FXML private Button btnVolverMenu;

    @FXML private TextField txtProdCodigo;
    @FXML private TextField txtProdNombre;
    @FXML private TextField txtProdCategoria;
    @FXML private TextField txtProdPrecio;
    @FXML private TextField txtProdDescripcion;
    @FXML private Button btnGuardarProducto;

    @FXML private TableView<FilaProducto> tablaProductos;
    @FXML private TableColumn<FilaProducto, String> colProdCodigo;
    @FXML private TableColumn<FilaProducto, String> colProdNombre;
    @FXML private TableColumn<FilaProducto, String> colProdCategoria;
    @FXML private TableColumn<FilaProducto, String> colProdPrecio;
    @FXML private TableColumn<FilaProducto, String> colProdDescripcion;

    private final ObservableList<FilaProducto> listaProductos = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/productos.sql");

    public static void setFiltroInicial(String categoria) {
        filtroInicial = categoria;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarColumnas();

        if (btnGuardarProducto != null) {
            btnGuardarProducto.setOnAction(event -> guardarProducto());
        }
        if (btnVolverMenu != null) {
            btnVolverMenu.setOnAction(event -> volverAMenu());
        }
        if (btnAgregarACuenta != null) {
            btnAgregarACuenta.setOnAction(event -> agregarSeleccionadoACuentaActiva());
        }
        if (btnVolverCuenta != null) {
            btnVolverCuenta.setOnAction(event -> volverAPuntoVenta());
        }

        if (filtroInicial != null && !filtroInicial.isBlank()) {
            String categoriaActiva = filtroInicial.trim();
            filtroInicial = null;

            if (lblSeccionActiva != null) {
                lblSeccionActiva.setText("Sección: " + categoriaActiva);
            }
            if (txtProdCategoria != null) {
                txtProdCategoria.setText(categoriaActiva);
            }
            cargarProductosPorCategoria(categoriaActiva);
        } else {
            if (lblSeccionActiva != null) {
                lblSeccionActiva.setText("Sección: Todos los artículos");
            }
            cargarProductos();
        }

        if (lblSeccionActiva != null && SesionCuenta.hayCuentaActiva()) {
            lblSeccionActiva.setText(lblSeccionActiva.getText() + "  |  " + SesionCuenta.getCodigoCuentaActiva());
        }
    }

    private void configurarColumnas() {
        if (colProdCodigo != null) {
            colProdCodigo.setCellValueFactory(cellData ->
                    new SimpleStringProperty(cellData.getValue().codigo()));
        }
        if (colProdNombre != null) {
            colProdNombre.setCellValueFactory(cellData ->
                    new SimpleStringProperty(cellData.getValue().nombre()));
        }
        if (colProdCategoria != null) {
            colProdCategoria.setCellValueFactory(cellData ->
                    new SimpleStringProperty(cellData.getValue().categoria()));
        }
        if (colProdPrecio != null) {
            colProdPrecio.setCellValueFactory(cellData ->
                    new SimpleStringProperty(String.format(Locale.US, "$%.2f", cellData.getValue().precio())));
        }
        if (colProdDescripcion != null) {
            colProdDescripcion.setCellValueFactory(cellData ->
                    new SimpleStringProperty(cellData.getValue().descripcion()));
        }
        if (tablaProductos != null) {
            tablaProductos.setItems(listaProductos);
        }
    }

    private void cargarProductos() {
        String sql = consultasSql.obtener("listarProductos");
        listaProductos.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                listaProductos.add(mapearFila(rs));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar productos", e.getMessage());
        }
    }

    private void cargarProductosPorCategoria(String categoria) {
        String sql = consultasSql.obtener("listarProductosPorCategoria");
        listaProductos.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String limpia = categoria.trim();
            ps.setString(1, limpia);
            ps.setString(2, "%" + limpia + "%");

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listaProductos.add(mapearFila(rs));
                }
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al filtrar productos", e.getMessage());
        }
    }

    private FilaProducto mapearFila(ResultSet rs) throws SQLException {
        String sku = rs.getString("codigo_SKU");
        String unidad = rs.getString("unidad_Medida");
        double precio = rs.getDouble("costo_Unitario");
        return new FilaProducto(
                rs.getInt("id_Producto"),
                sku != null ? sku : "",
                rs.getString("nombre"),
                rs.getString("categoria"),
                precio,
                unidad != null ? unidad : ""
        );
    }

    private void guardarProducto() {
        String codigo = txtProdCodigo != null ? txtProdCodigo.getText().trim() : "";
        String nombre = txtProdNombre != null ? txtProdNombre.getText().trim() : "";
        String categoria = txtProdCategoria != null ? txtProdCategoria.getText().trim() : "";
        String precioTexto = txtProdPrecio != null ? txtProdPrecio.getText().trim() : "";
        String descripcion = txtProdDescripcion != null ? txtProdDescripcion.getText().trim() : "";

        if (nombre.isEmpty() || categoria.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Ingresa al menos el nombre y la categoría del producto.");
            return;
        }

        double precio = 0.0;
        if (!precioTexto.isEmpty()) {
            try {
                precio = Double.parseDouble(precioTexto.replace("$", "").trim());
                if (precio < 0) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido",
                            "El precio no puede ser negativo.");
                    return;
                }
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido",
                        "Ingresa un número válido para el precio.");
                return;
            }
        }

        String sql = consultasSql.obtener("insertarProducto");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, codigo.isEmpty() ? null : codigo);
            ps.setString(2, nombre);
            ps.setString(3, categoria);
            ps.setString(4, descripcion.isEmpty() ? "pza" : descripcion);
            ps.setDouble(5, precio);
            ps.executeUpdate();

            if (txtProdCodigo != null) txtProdCodigo.clear();
            if (txtProdNombre != null) txtProdNombre.clear();
            if (txtProdPrecio != null) txtProdPrecio.clear();
            if (txtProdDescripcion != null) txtProdDescripcion.clear();

            if (lblSeccionActiva != null) {
                lblSeccionActiva.setText("Sección: " + categoria);
            }
            cargarProductosPorCategoria(categoria);
            mostrarAlerta(Alert.AlertType.INFORMATION, "Producto guardado",
                    "El artículo se registró correctamente.");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar producto", e.getMessage());
        }
    }

    private void agregarSeleccionadoACuentaActiva() {
        if (!SesionCuenta.hayCuentaActiva()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cuenta activa",
                    "Abre o selecciona una cuenta en Punto de Venta antes de agregar consumo.");
            return;
        }

        FilaProducto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona un artículo",
                    "Haz clic sobre un artículo de la tabla para agregarlo a " + SesionCuenta.getCodigoCuentaActiva() + ".");
            return;
        }

        SqlQueryLoader sqlCuentas = new SqlQueryLoader("/sql/cuentas_mesa.sql");
        String sql = sqlCuentas.obtener("agregarConsumoACuenta");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            int cantidad = 1;
            double precio = seleccionado.precio();
            double subtotal = cantidad * precio;

            ps.setInt(1, SesionCuenta.getIdCuentaActiva());
            ps.setInt(2, seleccionado.id());
            ps.setInt(3, cantidad);
            ps.setDouble(4, precio);
            ps.setDouble(5, subtotal);
            ps.executeUpdate();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Artículo agregado",
                    "Se agregó \"" + seleccionado.nombre() + "\" a la cuenta " + SesionCuenta.getCodigoCuentaActiva() + ".");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al agregar a cuenta", e.getMessage());
        }
    }

    private void volverAMenu() {
        cambiarVistaCentro("/View/MenuView.fxml", "/Vista/MenuView.fxml");
    }

    private void volverAPuntoVenta() {
        cambiarVistaCentro("/View/PuntoVentaView.fxml", "/Vista/PuntoVentaView.fxml");
    }

    private void cambiarVistaCentro(String rutaPrimaria, String rutaSecundaria) {
        URL url = getClass().getResource(rutaPrimaria);
        if (url == null) {
            url = getClass().getResource(rutaSecundaria);
        }
        if (url == null) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de navegación",
                    "No se encontró la vista: " + rutaPrimaria);
            return;
        }

        try {
            Node vista = FXMLLoader.load(url);
            if (tablaProductos != null && tablaProductos.getScene() != null) {
                Parent root = tablaProductos.getScene().getRoot();
                if (root != null) {
                    Node centro = root.lookup("#centerArea");
                    if (centro instanceof Pane pane) {
                        pane.getChildren().setAll(vista);
                    }
                }
            }
        } catch (IOException ex) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cambiar de vista", ex.getMessage());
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