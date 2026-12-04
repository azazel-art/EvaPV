package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.SqlQueryLoader;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;

public class InventarioController implements Initializable {

    public record FilaInventario(
            int idProducto,
            String codigo,
            String producto,
            String categoria,
            String proveedor,
            String unidad,
            int stock,
            double precioCompra,
            double precioVenta
    ) {}

    @FXML private Button btnAbrirVentanaNuevoProducto;
    @FXML private TextField txtBuscarTabla;
    @FXML private Button btnLimpiarBusqueda;

    @FXML private TableView<FilaInventario> tablaInventario;
    @FXML private TableColumn<FilaInventario, String> colInvCodigo;
    @FXML private TableColumn<FilaInventario, String> colInvProducto;
    @FXML private TableColumn<FilaInventario, String> colInvCategoria;
    @FXML private TableColumn<FilaInventario, String> colInvProveedor;
    @FXML private TableColumn<FilaInventario, String> colInvStock;
    @FXML private TableColumn<FilaInventario, String> colInvCompra;
    @FXML private TableColumn<FilaInventario, String> colInvVenta;

    @FXML private Label lblProductoSeleccionado;
    @FXML private TextField txtPasoAjuste;
    @FXML private Button btnBajarStock;
    @FXML private Button btnSubirStock;

    private final ObservableList<FilaInventario> listaInventario = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlInventario = new SqlQueryLoader("/sql/inventario.sql");

    private static final List<String> CATEGORIAS_BASE = List.of(
            "Bebidas", "Platillos", "Postres", "Insumos",
            "Verduras", "Carnes", "Mariscos", "Limpieza", "Accesorios", "General"
    );

    private static final List<String> UNIDADES_BASE = List.of(
            "Pza", "Kg", "g", "L", "ml", "Paquete", "Caja", "Rollo", "Orden"
    );

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        asegurarEsquemaInventario();
        configurarTabla();

        if (txtBuscarTabla != null) {
            txtBuscarTabla.textProperty().addListener((obs, oldVal, val) ->
                    cargarInventario(val != null ? val.trim() : ""));
        }
        if (btnLimpiarBusqueda != null) {
            btnLimpiarBusqueda.setOnAction(e -> {
                if (txtBuscarTabla != null) txtBuscarTabla.clear();
                cargarInventario("");
            });
        }
        if (btnAbrirVentanaNuevoProducto != null) {
            btnAbrirVentanaNuevoProducto.setOnAction(e -> abrirModalNuevoProducto());
        }
        if (btnBajarStock != null) {
            btnBajarStock.setOnAction(e -> ajustarStockSeleccionado(-1));
        }
        if (btnSubirStock != null) {
            btnSubirStock.setOnAction(e -> ajustarStockSeleccionado(1));
        }

        if (tablaInventario != null && lblProductoSeleccionado != null) {
            tablaInventario.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, sel) -> {
                if (sel != null) {
                    lblProductoSeleccionado.setText(
                            "Seleccionado: " + sel.producto() +
                                    " (" + sel.unidad() + ") • Stock: " + sel.stock()
                    );
                } else {
                    lblProductoSeleccionado.setText("Selecciona un producto para ajustar su stock");
                }
            });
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
        if (colInvStock != null) colInvStock.setCellValueFactory(
                d -> new SimpleStringProperty(d.getValue().stock() + " " + d.getValue().unidad())
        );
        if (colInvCompra != null) colInvCompra.setCellValueFactory(
                d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().precioCompra()))
        );
        if (colInvVenta != null) colInvVenta.setCellValueFactory(
                d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().precioVenta()))
        );
        if (tablaInventario != null) tablaInventario.setItems(listaInventario);
    }

    private void cargarInventario(String filtro) {
        listaInventario.clear();
        if (lblProductoSeleccionado != null) {
            lblProductoSeleccionado.setText("Selecciona un producto para ajustar su stock");
        }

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
                ps.setString(5, patron);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listaInventario.add(new FilaInventario(
                            rs.getInt("id_Producto"),
                            rs.getString("codigo_SKU"),
                            rs.getString("nombre"),
                            rs.getString("categoria"),
                            rs.getString("proveedor"),
                            rs.getString("unidad"),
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

    private ObservableList<String> obtenerCategoriasDisponibles() {
        Set<String> categorias = new LinkedHashSet<>(CATEGORIAS_BASE);
        String sql = sqlInventario.obtener("listarCategoriasExistentes");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String cat = rs.getString("categoria");
                if (cat != null && !cat.isBlank()) {
                    categorias.add(cat.trim());
                }
            }
        } catch (SQLException ignored) {
        }
        return FXCollections.observableArrayList(categorias);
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

    private double parsearDecimal(String texto) throws NumberFormatException {
        String limpio = texto.trim().replace(",", ".");
        double valor = Double.parseDouble(limpio);
        if (!Double.isFinite(valor)) {
            throw new NumberFormatException();
        }
        return valor;
    }

    private VBox crearCampoConEtiqueta(String textoEtiqueta, javafx.scene.Node control) {
        Label lbl = new Label(textoEtiqueta);
        lbl.setStyle("-fx-text-fill: #93c5fd; -fx-font-size: 12px; -fx-font-weight: bold;");
        return new VBox(4, lbl, control);
    }

    private void abrirModalNuevoProducto() {
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Agregar Producto al Inventario");

        String estiloInput = "-fx-background-color: #eef6ff; -fx-background-radius: 8; -fx-border-color: rgba(147,197,253,0.45); -fx-border-radius: 8; -fx-pref-height: 36px; -fx-text-fill: #0b1936; -fx-font-size: 13px;";
        String estiloCombo = "-fx-background-color: #eef6ff; -fx-background-radius: 8; -fx-border-color: rgba(147,197,253,0.45); -fx-border-radius: 8; -fx-pref-height: 36px; -fx-font-size: 13px;";

        Label titulo = new Label("Nuevo Producto en Inventario");
        titulo.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 19px; -fx-font-weight: bold;");

        Label subtitulo = new Label("Selecciona una categoría o unidad existente o escribe una nueva.");
        subtitulo.setStyle("-fx-text-fill: rgba(255,255,255,0.72); -fx-font-size: 12px;");

        VBox headerBox = new VBox(3, titulo, subtitulo);

        TextField txtSku = new TextField();
        txtSku.setPromptText("Ej. INS-005 o 750100000101");
        txtSku.setStyle(estiloInput);

        TextField txtNombre = new TextField();
        txtNombre.setPromptText("Nombre del producto o insumo");
        txtNombre.setStyle(estiloInput);

        ComboBox<String> cmbCategoria = new ComboBox<>(obtenerCategoriasDisponibles());
        cmbCategoria.setEditable(true);
        cmbCategoria.setValue("Insumos");
        cmbCategoria.setMaxWidth(Double.MAX_VALUE);
        cmbCategoria.setStyle(estiloCombo);

        ComboBox<String> cmbUnidad = new ComboBox<>(FXCollections.observableArrayList(UNIDADES_BASE));
        cmbUnidad.setEditable(true);
        cmbUnidad.setValue("Pza");
        cmbUnidad.setMaxWidth(Double.MAX_VALUE);
        cmbUnidad.setStyle(estiloCombo);

        TextField txtProveedor = new TextField();
        txtProveedor.setPromptText("Nombre del proveedor");
        txtProveedor.setStyle(estiloInput);

        TextField txtStock = new TextField();
        txtStock.setPromptText("0");
        txtStock.setStyle(estiloInput);

        TextField txtPrecioCompra = new TextField();
        txtPrecioCompra.setPromptText("0.00");
        txtPrecioCompra.setStyle(estiloInput);

        TextField txtPrecioVenta = new TextField();
        txtPrecioVenta.setPromptText("0.00");
        txtPrecioVenta.setStyle(estiloInput);

        VBox campoSku = crearCampoConEtiqueta("Código / SKU *", txtSku);
        VBox campoNombre = crearCampoConEtiqueta("Nombre del producto *", txtNombre);

        VBox campoCategoria = crearCampoConEtiqueta("Categoría", cmbCategoria);
        HBox.setHgrow(campoCategoria, Priority.ALWAYS);

        VBox campoUnidad = crearCampoConEtiqueta("Unidad", cmbUnidad);
        campoUnidad.setPrefWidth(135);

        HBox filaCatUnidad = new HBox(10, campoCategoria, campoUnidad);

        VBox campoProveedor = crearCampoConEtiqueta("Proveedor", txtProveedor);

        VBox campoStock = crearCampoConEtiqueta("Stock inicial", txtStock);
        HBox.setHgrow(campoStock, Priority.ALWAYS);

        VBox campoCompra = crearCampoConEtiqueta("Precio compra", txtPrecioCompra);
        HBox.setHgrow(campoCompra, Priority.ALWAYS);

        VBox campoVenta = crearCampoConEtiqueta("Precio venta", txtPrecioVenta);
        HBox.setHgrow(campoVenta, Priority.ALWAYS);

        HBox filaNumeros = new HBox(10, campoStock, campoCompra, campoVenta);

        Separator separador = new Separator();
        separador.setStyle("-fx-opacity: 0.2;");

        Button btnGuardar = new Button("Guardar Producto");
        btnGuardar.setPrefHeight(40);
        btnGuardar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(btnGuardar, Priority.ALWAYS);
        btnGuardar.setStyle("-fx-background-color: #16a34a; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; -fx-background-radius: 8; -fx-cursor: hand;");

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.setPrefHeight(40);
        btnCancelar.setPrefWidth(110);
        btnCancelar.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-font-size: 13px; -fx-background-radius: 8; -fx-border-color: rgba(255,255,255,0.25); -fx-border-radius: 8; -fx-cursor: hand;");

        btnCancelar.setOnAction(e -> modal.close());

        btnGuardar.setOnAction(e -> {
            String sku = txtSku.getText().trim();
            String nombre = txtNombre.getText().trim();
            String categoria = cmbCategoria.getEditor().getText() != null && !cmbCategoria.getEditor().getText().isBlank()
                    ? cmbCategoria.getEditor().getText().trim()
                    : (cmbCategoria.getValue() != null ? cmbCategoria.getValue().trim() : "General");
            String unidad = cmbUnidad.getEditor().getText() != null && !cmbUnidad.getEditor().getText().isBlank()
                    ? cmbUnidad.getEditor().getText().trim()
                    : (cmbUnidad.getValue() != null ? cmbUnidad.getValue().trim() : "Pza");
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
            if (unidad.isEmpty()) {
                unidad = "Pza";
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
                precioCompra = compraTxt.isEmpty() ? 0.0 : parsearDecimal(compraTxt);
                precioVenta = ventaTxt.isEmpty() ? 0.0 : parsearDecimal(ventaTxt);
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
                    ps.setString(5, unidad);
                    ps.setString(6, unidad);
                    ps.setInt(7, stock);
                    ps.setDouble(8, precioCompra);
                    ps.setDouble(9, precioVenta);
                    ps.setDouble(10, precioVenta);
                    ps.executeUpdate();
                }

                modal.close();
                cargarInventario(txtBuscarTabla != null ? txtBuscarTabla.getText().trim() : "");
                mostrarAlerta(Alert.AlertType.INFORMATION, "Producto registrado",
                        "El producto \"" + nombre + "\" (" + sku + " • " + unidad + ") se guardó correctamente.");
            } catch (SQLException ex) {
                mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar producto", ex.getMessage());
            }
        });

        HBox botones = new HBox(12, btnGuardar, btnCancelar);
        botones.setAlignment(Pos.CENTER);

        VBox formBody = new VBox(12,
                headerBox,
                separador,
                campoSku,
                campoNombre,
                filaCatUnidad,
                campoProveedor,
                filaNumeros,
                botones
        );
        formBody.setPadding(new Insets(22));
        formBody.setStyle("-fx-background-color: linear-gradient(to bottom right, #132956, #0b1630);");

        ScrollPane scroll = new ScrollPane(formBody);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: #0b1630; -fx-background-color: #0b1630; -fx-border-color: transparent;");

        Scene scene = new Scene(scroll, 460, 560);
        modal.setScene(scene);
        modal.setResizable(false);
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
        if (txtPasoAjuste != null && !txtPasoAjuste.getText().trim().isEmpty()) {
            try {
                paso = Integer.parseInt(txtPasoAjuste.getText().trim());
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
        confirm.setContentText(
                "Stock actual: " + seleccionado.stock() + " " + seleccionado.unidad() +
                        "  →  Nuevo stock: " + nuevoStock + " " + seleccionado.unidad()
        );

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

            cargarInventario(txtBuscarTabla != null ? txtBuscarTabla.getText().trim() : "");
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