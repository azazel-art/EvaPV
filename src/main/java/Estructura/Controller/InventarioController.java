package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.ReporteService;
import Estructura.Servicios.SqlQueryLoader;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;

public class InventarioController implements Initializable {

    private static final String RUTA_REPORTE_INVENTARIO = "/Reportes/inventario.jrxml";
    private static final String RUTA_LOGO = "/Images/Logo.png";

    public record FilaInventario(
            int idProducto,
            String codigo,
            String producto,
            String categoria,
            String proveedor,
            int stock,
            double precioCompra,
            double precioVenta
    ) {}

    @FXML private TextField txtBuscarInventario;
    @FXML private Button btnLimpiarBusqueda;
    @FXML private Button btnAgregarProducto;
    @FXML private Button btnVerReporteInventario;
    @FXML private Button btnExportarPdfInventario;

    @FXML private TableView<FilaInventario> tablaInventario;
    @FXML private TableColumn<FilaInventario, String> colInvCodigo;
    @FXML private TableColumn<FilaInventario, String> colInvProducto;
    @FXML private TableColumn<FilaInventario, String> colInvCategoria;
    @FXML private TableColumn<FilaInventario, String> colInvProveedor;
    @FXML private TableColumn<FilaInventario, String> colInvStock;
    @FXML private TableColumn<FilaInventario, String> colInvPrecioCompra;
    @FXML private TableColumn<FilaInventario, String> colInvPrecioVenta;

    @FXML private TextField txtPasoStock;
    @FXML private Button btnBajarStock;
    @FXML private Button btnSubirStock;

    private final ObservableList<FilaInventario> listaInventario = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlInventario = new SqlQueryLoader("/sql/inventario.sql");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        asegurarEsquemaInventario();
        configurarTabla();

        if (txtBuscarInventario != null) {
            txtBuscarInventario.textProperty().addListener((obs, oldVal, val) ->
                    cargarInventario(val != null ? val.trim() : ""));
        }
        if (btnLimpiarBusqueda != null) {
            btnLimpiarBusqueda.setOnAction(e -> {
                if (txtBuscarInventario != null) txtBuscarInventario.clear();
                cargarInventario("");
            });
        }
        if (btnAgregarProducto != null) {
            btnAgregarProducto.setOnAction(e -> abrirModalNuevoProducto());
        }
        if (btnVerReporteInventario != null) {
            btnVerReporteInventario.setOnAction(e -> verReporteInventario());
        }
        if (btnExportarPdfInventario != null) {
            btnExportarPdfInventario.setOnAction(e -> exportarPdfInventario());
        }
        if (btnBajarStock != null) {
            btnBajarStock.setOnAction(e -> ajustarStockSeleccionado(-1));
        }
        if (btnSubirStock != null) {
            btnSubirStock.setOnAction(e -> ajustarStockSeleccionado(1));
        }

        cargarInventario("");
    }

    private void asegurarEsquemaInventario() {
        String sql = sqlInventario.obtener("asegurarTablaProductos");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de base de datos", e.getMessage());
        }
    }

    private void configurarTabla() {
        if (colInvCodigo != null) colInvCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        if (colInvProducto != null) colInvProducto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().producto()));
        if (colInvCategoria != null) colInvCategoria.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().categoria()));
        if (colInvProveedor != null) colInvProveedor.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().proveedor()));
        if (colInvStock != null) colInvStock.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().stock())));
        if (colInvPrecioCompra != null) colInvPrecioCompra.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f", d.getValue().precioCompra())));
        if (colInvPrecioVenta != null) colInvPrecioVenta.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f", d.getValue().precioVenta())));
        if (tablaInventario != null) tablaInventario.setItems(listaInventario);
    }

    private BufferedImage cargarLogo() {
        String[] rutas = {"/Images/Logo.png", "/Icons/Logo.png", "/Logo.png"};
        for (String ruta : rutas) {
            try (InputStream is = ReporteService.class.getResourceAsStream(ruta)) {
                if (is != null) {
                    return ImageIO.read(is);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Map<String, Object> construirParametrosReporte() {
        Map<String, Object> parametros = new HashMap<>();
        BufferedImage logo = cargarLogo();
        if (logo != null) {
            parametros.put("LOGO_IMG", logo);
        }
        return parametros;
    }

    private void verReporteInventario() {
        try {
            ReporteService.mostrarVistaPrevia(RUTA_REPORTE_INVENTARIO, construirParametrosReporte());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al mostrar reporte de inventario", e.getMessage());
        }
    }

    private void exportarPdfInventario() {
        try {
            File pdf = ReporteService.exportarAPdf(
                    RUTA_REPORTE_INVENTARIO,
                    construirParametrosReporte(),
                    "reportes_pdf/Reporte_Inventario.pdf"
            );
            mostrarAlerta(Alert.AlertType.INFORMATION, "PDF de inventario generado",
                    "Reporte exportado en:\n" + pdf.getAbsolutePath());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al exportar PDF de inventario", e.getMessage());
        }
    }

    private void cargarInventario(String filtro) {
        listaInventario.clear();
        boolean hayFiltro = filtro != null && !filtro.isBlank();
        String sql = hayFiltro ? sqlInventario.obtener("buscarProductos") : sqlInventario.obtener("listarProductos");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (hayFiltro) {
                String patron = "%" + filtro.trim() + "%";
                ps.setString(1, patron);
                ps.setString(2, patron);
                ps.setString(3, patron);
                ps.setString(4, patron);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listaInventario.add(new FilaInventario(
                            rs.getInt("id_Producto"),
                            rs.getString("codigo_SKU"),
                            rs.getString("nombre"),
                            rs.getString("categoria"),
                            rs.getString("proveedor"),
                            rs.getInt("stock"),
                            rs.getDouble("precio_Compra"),
                            rs.getDouble("precio")
                    ));
                }
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar inventario", e.getMessage());
        }
    }

    private boolean existeSkuEnBaseDatos(String codigoSku) throws SQLException {
        String sql = sqlInventario.obtener("existeProductoPorSku");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, codigoSku.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("total") > 0;
                }
            }
        }
        return false;
    }

    private void abrirModalNuevoProducto() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Agregar Producto al Inventario");

        VBox root = new VBox(12);
        root.setPadding(new Insets(22));
        root.setPrefWidth(390);
        root.setStyle("-fx-background-color: #0f2147;");

        Label titulo = new Label("Nuevo Producto en Inventario");
        titulo.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 18px; -fx-font-weight: bold;");

        String estiloInput = "-fx-background-color: #dcebff; -fx-background-radius: 8; -fx-pref-height: 36px; -fx-text-fill: #0f2147;";

        TextField txtSku = new TextField();
        txtSku.setPromptText("Código / SKU (obligatorio y único)");
        txtSku.setStyle(estiloInput);

        TextField txtNombre = new TextField();
        txtNombre.setPromptText("Nombre del producto");
        txtNombre.setStyle(estiloInput);

        TextField txtCategoria = new TextField();
        txtCategoria.setPromptText("Categoría (ej. Bebidas, Platillos, Insumos)");
        txtCategoria.setStyle(estiloInput);

        TextField txtProveedor = new TextField();
        txtProveedor.setPromptText("Proveedor");
        txtProveedor.setStyle(estiloInput);

        TextField txtStock = new TextField();
        txtStock.setPromptText("Stock inicial (entero >= 0)");
        txtStock.setStyle(estiloInput);

        TextField txtPrecioCompra = new TextField();
        txtPrecioCompra.setPromptText("Precio de compra (ej. 15.00)");
        txtPrecioCompra.setStyle(estiloInput);

        TextField txtPrecioVenta = new TextField();
        txtPrecioVenta.setPromptText("Precio de venta (ej. 35.00)");
        txtPrecioVenta.setStyle(estiloInput);

        Button btnGuardar = new Button("Guardar Producto");
        btnGuardar.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-background-radius: 8; -fx-pref-height: 38px; -fx-padding: 0 16; -fx-cursor: hand;");

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setStyle("-fx-background-color: rgba(255,255,255,0.18); -fx-text-fill: #ffffff; -fx-background-radius: 8; -fx-pref-height: 38px; -fx-padding: 0 16; -fx-cursor: hand;");

        btnCancelar.setOnAction(e -> modal.close());

        btnGuardar.setOnAction(e -> {
            String sku = txtSku.getText().trim();
            String nombre = txtNombre.getText().trim();
            String categoria = txtCategoria.getText().trim();
            String proveedor = txtProveedor.getText().trim();
            String stockTxt = txtStock.getText().trim();
            String compraTxt = txtPrecioCompra.getText().trim();
            String ventaTxt = txtPrecioVenta.getText().trim();

            if (sku.isEmpty()) {
                mostrarAlerta(Alert.AlertType.WARNING, "Código requerido",
                        "Ingresa un código/SKU para el producto.");
                return;
            }
            if (nombre.isEmpty()) {
                mostrarAlerta(Alert.AlertType.WARNING, "Nombre requerido",
                        "Ingresa el nombre del producto.");
                return;
            }
            if (categoria.isEmpty()) {
                categoria = "General";
            }
            if (proveedor.isEmpty()) {
                proveedor = "General";
            }

            int stock;
            double precioCompra;
            double precioVenta;

            try {
                stock = stockTxt.isEmpty() ? 0 : Integer.parseInt(stockTxt);
                if (stock < 0) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Stock inválido",
                            "El stock inicial no puede ser negativo.");
                    return;
                }
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Stock inválido",
                        "El stock inicial debe ser un número entero válido.");
                return;
            }

            try {
                precioCompra = compraTxt.isEmpty() ? 0.0 : Double.parseDouble(compraTxt.replace(",", "."));
                precioVenta = ventaTxt.isEmpty() ? 0.0 : Double.parseDouble(ventaTxt.replace(",", "."));
                if (precioCompra < 0 || precioVenta < 0) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido",
                            "Los precios no pueden ser negativos.");
                    return;
                }
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido",
                        "Ingresa valores numéricos válidos para los precios.");
                return;
            }

            try {
                if (existeSkuEnBaseDatos(sku)) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Código duplicado",
                            "Ya existe un producto registrado con ese código/SKU. Ingresa un código diferente.");
                    return;
                }

                String sqlInsert = sqlInventario.obtener("insertarProducto");
                try (Connection conn = ConexionDB.obtenerConexion();
                     PreparedStatement ps = conn.prepareStatement(sqlInsert)) {
                    ps.setString(1, sku);
                    ps.setString(2, nombre);
                    ps.setString(3, categoria);
                    ps.setString(4, proveedor);
                    ps.setInt(5, stock);
                    ps.setDouble(6, precioCompra);
                    ps.setDouble(7, precioVenta);
                    ps.executeUpdate();
                }

                modal.close();
                cargarInventario(txtBuscarInventario != null ? txtBuscarInventario.getText().trim() : "");
                mostrarAlerta(Alert.AlertType.INFORMATION, "Producto registrado",
                        "El producto \"" + nombre + "\" (" + sku + ") se guardó correctamente.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar producto", ex.getMessage());
            }
        });

        HBox botones = new HBox(10, btnGuardar, btnCancelar);
        botones.setStyle("-fx-alignment: center;");

        root.getChildren().addAll(
                titulo, txtSku, txtNombre, txtCategoria,
                txtProveedor, txtStock, txtPrecioCompra, txtPrecioVenta, botones
        );

        modal.setScene(new Scene(root));
        modal.showAndWait();
    }

    private void ajustarStockSeleccionado(int direccion) {
        FilaInventario seleccionado = tablaInventario != null ? tablaInventario.getSelectionModel().getSelectedItem() : null;
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona un producto",
                    "Selecciona primero un producto de la tabla para ajustar su stock.");
            return;
        }

        int paso = 1;
        if (txtPasoStock != null && !txtPasoStock.getText().trim().isEmpty()) {
            try {
                paso = Integer.parseInt(txtPasoStock.getText().trim());
                if (paso <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida",
                        "El paso de ajuste de stock debe ser un número entero mayor a 0.");
                return;
            }
        }

        int nuevoStock = seleccionado.stock() + (direccion * paso);
        if (nuevoStock < 0) {
            mostrarAlerta(Alert.AlertType.WARNING, "Stock insuficiente",
                    "No puedes bajar el stock por debajo de 0 (stock actual: " + seleccionado.stock() + ").");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar ajuste de stock");
        confirm.setHeaderText("¿Actualizar stock de \"" + seleccionado.producto() + "\"?");
        confirm.setContentText("Stock actual: " + seleccionado.stock() + "  →  Nuevo stock: " + nuevoStock);

        Optional<ButtonType> resp = confirm.showAndWait();
        if (resp.isEmpty() || resp.get() != ButtonType.OK) {
            return;
        }

        String sql = sqlInventario.obtener("actualizarStockProducto");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, nuevoStock);
            ps.setInt(2, seleccionado.idProducto());
            ps.executeUpdate();

            cargarInventario(txtBuscarInventario != null ? txtBuscarInventario.getText().trim() : "");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al actualizar stock", e.getMessage());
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