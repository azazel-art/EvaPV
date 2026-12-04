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
import javafx.scene.control.ComboBox;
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
import java.util.Set;

public class ProductosController implements Initializable {

    private static String filtroInicial = null;

    private static final Set<String> CATEGORIAS_SIN_STOCK = Set.of(
            "platillos", "bebidas", "bebidas preparadas", "postres", "cenas", "restaurante"
    );

    public record FilaProducto(
            int id,
            String codigo,
            String nombre,
            String categoria,
            double precio,
            int stockDisponible,
            int unidadesPorPack,
            String tipoPresentacion,
            String descripcion
    ) {
        public boolean esPreparadoSinExistencia() {
            if (categoria == null) return false;
            return CATEGORIAS_SIN_STOCK.contains(categoria.trim().toLowerCase(Locale.ROOT));
        }

        public String textoStock() {
            return esPreparadoSinExistencia() ? "Prep." : String.valueOf(stockDisponible);
        }

        public String resumenDescripcion() {
            String base = (descripcion != null && !descripcion.isBlank()) ? descripcion : tipoPresentacion;
            if (!esPreparadoSinExistencia() && "Pack".equalsIgnoreCase(tipoPresentacion) && unidadesPorPack > 1) {
                int packsEquivalentes = stockDisponible / unidadesPorPack;
                return base + " (" + packsEquivalentes + " packs / " + stockDisponible + " uds.)";
            }
            return base;
        }
    }

    @FXML private ImageView imgHeaderProductos;
    @FXML private Label lblSeccionActiva;
    @FXML private Label lblStockDisponible;

    @FXML private TextField txtProdCodigo;
    @FXML private TextField txtProdNombre;
    @FXML private TextField txtProdCategoria;
    @FXML private TextField txtProdPrecio;
    @FXML private TextField txtProdStock;
    @FXML private ComboBox<String> cmbPresentacion;
    @FXML private TextField txtProdUnidadesPack;
    @FXML private TextField txtProdDescripcion;
    @FXML private Button btnGuardarProducto;

    @FXML private TableView<FilaProducto> tablaProductos;
    @FXML private TableColumn<FilaProducto, String> colProdCodigo;
    @FXML private TableColumn<FilaProducto, String> colProdNombre;
    @FXML private TableColumn<FilaProducto, String> colProdCategoria;
    @FXML private TableColumn<FilaProducto, String> colProdPrecio;
    @FXML private TableColumn<FilaProducto, String> colProdStock;
    @FXML private TableColumn<FilaProducto, String> colProdPack;
    @FXML private TableColumn<FilaProducto, String> colProdDescripcion;

    @FXML private Button btnMenosCant;
    @FXML private TextField txtCantidadAgregar;
    @FXML private Button btnMasCant;
    @FXML private Button btnAgregarACuenta;

    @FXML private Button btnVolverCuenta;
    @FXML private Button btnVolverMenu;

    private final ObservableList<FilaProducto> listaProductos = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/productos.sql");

    public static void setFiltroInicial(String categoria) {
        filtroInicial = categoria;
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        asegurarEsquema();
        configurarColumnas();
        configurarPresentaciones();
        configurarSeleccionTabla();

        btnGuardarProducto.setOnAction(event -> guardarProducto());
        btnMenosCant.setOnAction(event -> ajustarCantidad(-1));
        btnMasCant.setOnAction(event -> ajustarCantidad(1));
        btnAgregarACuenta.setOnAction(event -> agregarSeleccionadoACuentaActiva());
        btnVolverCuenta.setOnAction(event -> volverAPuntoVenta());
        btnVolverMenu.setOnAction(event -> volverAMenu());

        if (filtroInicial != null && !filtroInicial.isBlank()) {
            String categoriaActiva = filtroInicial.trim();
            filtroInicial = null;

            lblSeccionActiva.setText("Sección: " + categoriaActiva);
            txtProdCategoria.setText(categoriaActiva);
            cargarProductosPorCategoria(categoriaActiva);
        } else {
            lblSeccionActiva.setText("Sección: Todos los artículos");
            cargarProductos();
        }

        if (SesionCuenta.hayCuentaActiva()) {
            lblSeccionActiva.setText(lblSeccionActiva.getText() + "  |  " + SesionCuenta.getCodigoCuentaActiva());
        }
    }

    private void asegurarEsquema() {
        String sql = consultasSql.obtener("asegurarColumnasInventarioProducto");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void configurarPresentaciones() {
        cmbPresentacion.setItems(FXCollections.observableArrayList("Unidad", "Pack"));
        cmbPresentacion.setValue("Unidad");
    }

    private void configurarColumnas() {
        colProdCodigo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().codigo()));
        colProdNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().nombre()));
        colProdCategoria.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().categoria()));
        colProdPrecio.setCellValueFactory(c -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", c.getValue().precio())));
        colProdStock.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().textoStock()));
        colProdPack.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().unidadesPorPack())));
        colProdDescripcion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().resumenDescripcion()));
        tablaProductos.setItems(listaProductos);
    }

    private void configurarSeleccionTabla() {
        tablaProductos.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, item) -> {
            if (item != null) {
                if (item.esPreparadoSinExistencia()) {
                    lblStockDisponible.setText("Stock disp.: Prep.");
                } else {
                    lblStockDisponible.setText("Stock disp.: " + item.stockDisponible() + " uds.");
                    int cantActual = leerCantidadEntera();
                    if (cantActual > item.stockDisponible()) {
                        txtCantidadAgregar.setText(String.valueOf(Math.max(1, item.stockDisponible())));
                    }
                }
            } else {
                lblStockDisponible.setText("Stock disp.: -");
            }
        });
    }

    private int leerCantidadEntera() {
        try {
            return Integer.parseInt(txtCantidadAgregar.getText().trim());
        } catch (Exception e) {
            return 1;
        }
    }

    private void ajustarCantidad(int delta) {
        FilaProducto seleccionado = tablaProductos.getSelectionModel().getSelectedItem();
        boolean sinLimite = seleccionado == null || seleccionado.esPreparadoSinExistencia();
        int maxStock = sinLimite ? Integer.MAX_VALUE : seleccionado.stockDisponible();

        if (!sinLimite && maxStock <= 0) {
            txtCantidadAgregar.setText("0");
            return;
        }

        int actual = leerCantidadEntera();
        int nueva = actual + delta;
        if (nueva < 1) {
            nueva = 1;
        }
        if (!sinLimite && nueva > maxStock) {
            nueva = maxStock;
            mostrarAlerta(Alert.AlertType.WARNING, "Stock máximo alcanzado",
                    "Solo hay " + maxStock + " unidades disponibles de este artículo.");
        }
        txtCantidadAgregar.setText(String.valueOf(nueva));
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
        return new FilaProducto(
                rs.getInt("id_Producto"),
                sku != null ? sku : "",
                rs.getString("nombre"),
                rs.getString("categoria"),
                rs.getDouble("costo_Unitario"),
                rs.getInt("stock_Disponible"),
                rs.getInt("unidades_Por_Pack"),
                rs.getString("tipo_Presentacion"),
                unidad != null ? unidad : ""
        );
    }

    private void guardarProducto() {
        String codigo = txtProdCodigo.getText().trim();
        String nombre = txtProdNombre.getText().trim();
        String categoria = txtProdCategoria.getText().trim();
        String precioTxt = txtProdPrecio.getText().trim();
        String stockTxt = txtProdStock.getText().trim();
        String packTxt = txtProdUnidadesPack.getText().trim();
        String presentacion = cmbPresentacion.getValue() != null ? cmbPresentacion.getValue() : "Unidad";
        String descripcion = txtProdDescripcion.getText().trim();

        if (nombre.isEmpty() || categoria.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Ingresa al menos el nombre y la categoría del producto.");
            return;
        }

        double precio = 0.0;
        if (!precioTxt.isEmpty()) {
            try {
                precio = Double.parseDouble(precioTxt.replace("$", "").trim());
                if (precio < 0) {
                    mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido", "El precio no puede ser negativo.");
                    return;
                }
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido", "Ingresa un número válido para el precio.");
                return;
            }
        }

        int unidadesPack = 1;
        if (!packTxt.isEmpty()) {
            try {
                unidadesPack = Integer.parseInt(packTxt);
                if (unidadesPack < 1) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Pack inválido", "Las unidades por pack deben ser al menos 1.");
                return;
            }
        }

        int stockUnidades = 0;
        boolean esPreparado = CATEGORIAS_SIN_STOCK.contains(categoria.trim().toLowerCase(Locale.ROOT));
        if (!esPreparado && !stockTxt.isEmpty()) {
            try {
                int ingresado = Integer.parseInt(stockTxt);
                if (ingresado < 0) throw new NumberFormatException();
                stockUnidades = "Pack".equalsIgnoreCase(presentacion) ? ingresado * unidadesPack : ingresado;
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Stock inválido", "Ingresa una cantidad entera válida (>= 0).");
                return;
            }
        }

        String sql = consultasSql.obtener("insertarProducto");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, codigo.isEmpty() ? null : codigo);
            ps.setString(2, nombre);
            ps.setString(3, categoria);
            ps.setString(4, descripcion.isEmpty() ? (presentacion + " (" + unidadesPack + " uds.)") : descripcion);
            ps.setDouble(5, precio);
            ps.setInt(6, stockUnidades);
            ps.setInt(7, unidadesPack);
            ps.setString(8, presentacion);
            ps.executeUpdate();

            txtProdCodigo.clear();
            txtProdNombre.clear();
            txtProdPrecio.clear();
            txtProdStock.clear();
            txtProdUnidadesPack.clear();
            txtProdDescripcion.clear();

            lblSeccionActiva.setText("Sección: " + categoria);
            cargarProductosPorCategoria(categoria);
            mostrarAlerta(Alert.AlertType.INFORMATION, "Producto guardado", "El artículo se registró correctamente.");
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

        int cantidad;
        try {
            cantidad = Integer.parseInt(txtCantidadAgregar.getText().trim());
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida", "Ingresa un número entero válido.");
            return;
        }

        if (cantidad <= 0) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cantidad inválida", "La cantidad debe ser mayor a 0.");
            return;
        }

        boolean descontarExistencia = !seleccionado.esPreparadoSinExistencia();
        if (descontarExistencia && cantidad > seleccionado.stockDisponible()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Stock insuficiente",
                    "Solo hay " + seleccionado.stockDisponible() + " unidades disponibles de \"" + seleccionado.nombre() + "\".");
            txtCantidadAgregar.setText(String.valueOf(Math.max(1, seleccionado.stockDisponible())));
            return;
        }

        SqlQueryLoader sqlCuentas = new SqlQueryLoader("/sql/cuentas_mesa.sql");
        String sqlDesc = consultasSql.obtener("descontarStockProducto");
        String sqlAdd = sqlCuentas.obtener("agregarConsumoACuenta");

        try (Connection conn = ConexionDB.obtenerConexion()) {
            conn.setAutoCommit(false);
            try (PreparedStatement psAdd = conn.prepareStatement(sqlAdd)) {

                if (descontarExistencia) {
                    try (PreparedStatement psDesc = conn.prepareStatement(sqlDesc)) {
                        psDesc.setInt(1, cantidad);
                        psDesc.setInt(2, seleccionado.id());
                        psDesc.setInt(3, cantidad);
                        int filasAfectadas = psDesc.executeUpdate();

                        if (filasAfectadas == 0) {
                            conn.rollback();
                            mostrarAlerta(Alert.AlertType.WARNING, "Stock insuficiente",
                                    "No se pudo descontar la cantidad solicitada por falta de existencia.");
                            return;
                        }
                    }
                }

                double subtotal = cantidad * seleccionado.precio();
                psAdd.setInt(1, SesionCuenta.getIdCuentaActiva());
                psAdd.setInt(2, seleccionado.id());
                psAdd.setInt(3, cantidad);
                psAdd.setDouble(4, seleccionado.precio());
                psAdd.setDouble(5, subtotal);
                psAdd.executeUpdate();

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

            txtCantidadAgregar.setText("1");
            cargarProductosPorCategoria(seleccionado.categoria());
            mostrarAlerta(Alert.AlertType.INFORMATION, "Artículo agregado",
                    "Se agregaron " + cantidad + " ud(s). de \"" + seleccionado.nombre() + "\" a " + SesionCuenta.getCodigoCuentaActiva() + ".");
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
            mostrarAlerta(Alert.AlertType.ERROR, "Error de navegación", "No se encontró la vista: " + rutaPrimaria);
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