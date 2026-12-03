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
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;

public class PuntoVentaController implements Initializable {

    public record FilaConsumo(
            int idDetalle,
            String codigo,
            String producto,
            int cantidad,
            double precio,
            double subtotal
    ) {}

    @FXML private Label lblCuentaActivaBadge;
    @FXML private Button btnMostrarFormCuenta;
    @FXML private FlowPane contenedorCuentas;

    @FXML private VBox panelFormularioCuenta;
    @FXML private Label lblCodigoAutomatico;
    @FXML private TextField txtNombreCuenta;
    @FXML private TextField txtCantidadPersonas;
    @FXML private TextField txtMesaCuenta;
    @FXML private Button btnCrearCuentaEIrMenu;
    @FXML private Button btnCancelarFormCuenta;

    @FXML private Button btnIrAMenuCuenta;
    @FXML private TableView<FilaConsumo> tablaConsumoCuenta;
    @FXML private TableColumn<FilaConsumo, String> colConsumoCodigo;
    @FXML private TableColumn<FilaConsumo, String> colConsumoProducto;
    @FXML private TableColumn<FilaConsumo, String> colConsumoCant;
    @FXML private TableColumn<FilaConsumo, String> colConsumoPrecio;
    @FXML private TableColumn<FilaConsumo, String> colConsumoSubtotal;

    @FXML private Label lblTotalCuenta;
    @FXML private Button btnQuitarConsumo;
    @FXML private Button btnCerrarCuenta;

    private final ObservableList<FilaConsumo> listaConsumo = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlCuentas = new SqlQueryLoader("/sql/cuentas_mesa.sql");
    private double totalActual = 0.0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        inicializarBaseDatosCuentas();
        configurarTabla();

        btnMostrarFormCuenta.setOnAction(e -> abrirFormularioNuevaCuenta());
        btnCancelarFormCuenta.setOnAction(e -> ocultarFormularioNuevaCuenta());
        btnCrearCuentaEIrMenu.setOnAction(e -> crearCuentaYRedirigirMenu());
        btnIrAMenuCuenta.setOnAction(e -> irAMenuConCuentaActiva());
        btnQuitarConsumo.setOnAction(e -> quitarConsumoSeleccionado());
        btnCerrarCuenta.setOnAction(e -> cerrarCuentaActiva());

        cargarCuentasAbiertas();
        actualizarVistaCuentaSeleccionada();
    }

    private void inicializarBaseDatosCuentas() {
        String sql = sqlCuentas.obtener("inicializarTablasCuentas");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de base de datos", e.getMessage());
        }
    }

    private void configurarTabla() {
        colConsumoCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colConsumoProducto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().producto()));
        colConsumoCant.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().cantidad())));
        colConsumoPrecio.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().precio())));
        colConsumoSubtotal.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().subtotal())));
        tablaConsumoCuenta.setItems(listaConsumo);
    }

    private void abrirFormularioNuevaCuenta() {
        lblCodigoAutomatico.setText(generarCodigoAutomatico());
        txtNombreCuenta.clear();
        txtCantidadPersonas.clear();
        txtMesaCuenta.clear();
        panelFormularioCuenta.setVisible(true);
        panelFormularioCuenta.setManaged(true);
    }

    private void ocultarFormularioNuevaCuenta() {
        panelFormularioCuenta.setVisible(false);
        panelFormularioCuenta.setManaged(false);
    }

    private String generarCodigoAutomatico() {
        String sql = sqlCuentas.obtener("obtenerSiguienteCodigoCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int siguiente = rs.getInt("siguiente");
                return String.format("CTA-%04d", siguiente);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "CTA-0001";
    }

    private void crearCuentaYRedirigirMenu() {
        String codigo = lblCodigoAutomatico.getText().trim();
        String nombre = txtNombreCuenta.getText().trim();
        String personasTxt = txtCantidadPersonas.getText().trim();
        String mesa = txtMesaCuenta.getText().trim();

        if (nombre.isEmpty() || mesa.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos incompletos",
                    "Ingresa el nombre de la cuenta y la mesa.");
            return;
        }

        int personas = 1;
        if (!personasTxt.isEmpty()) {
            try {
                personas = Integer.parseInt(personasTxt);
                if (personas <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                mostrarAlerta(Alert.AlertType.WARNING, "Dato inválido",
                        "La cantidad de personas debe ser un número entero mayor a 0.");
                return;
            }
        }

        String sqlInsert = sqlCuentas.obtener("insertarCuenta");
        String sqlBuscar = sqlCuentas.obtener("buscarCuentaPorCodigo");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sqlInsert)) {

            ps.setString(1, codigo);
            ps.setString(2, nombre);
            ps.setInt(3, personas);
            ps.setString(4, mesa);
            ps.executeUpdate();

            try (PreparedStatement psBuscar = conn.prepareStatement(sqlBuscar)) {
                psBuscar.setString(1, codigo);
                try (ResultSet rs = psBuscar.executeQuery()) {
                    if (rs.next()) {
                        SesionCuenta.seleccionarCuenta(
                                rs.getInt("id_Cuenta"),
                                rs.getString("codigo_Cuenta"),
                                rs.getString("nombre_Cuenta"),
                                rs.getString("mesa"),
                                rs.getInt("cantidad_Personas")
                        );
                    }
                }
            }

            ocultarFormularioNuevaCuenta();
            navegarAMenu();
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al crear cuenta", e.getMessage());
        }
    }

    private void cargarCuentasAbiertas() {
        contenedorCuentas.getChildren().clear();
        String sql = sqlCuentas.obtener("listarCuentasAbiertas");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id_Cuenta");
                String codigo = rs.getString("codigo_Cuenta");
                String nombre = rs.getString("nombre_Cuenta");
                int personas = rs.getInt("cantidad_Personas");
                String mesa = rs.getString("mesa");
                double total = rs.getDouble("total_Calculado");

                contenedorCuentas.getChildren().add(
                        crearTarjetaCuenta(id, codigo, nombre, personas, mesa, total)
                );
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al listar cuentas", e.getMessage());
        }
    }

    private VBox crearTarjetaCuenta(int id, String codigo, String nombre, int personas, String mesa, double total) {
        boolean seleccionada = SesionCuenta.hayCuentaActiva() && SesionCuenta.getIdCuentaActiva() == id;

        VBox card = new VBox(5.0);
        card.setPrefWidth(200.0);
        card.setPadding(new Insets(12));
        String borde = seleccionada ? "#38bdf8" : "rgba(255,255,255,0.25)";
        String fondo = seleccionada ? "rgba(13, 130, 203, 0.32)" : "rgba(255,255,255,0.09)";
        card.setStyle("-fx-background-color: " + fondo + "; -fx-background-radius: 14; -fx-border-color: " + borde + "; -fx-border-radius: 14; -fx-border-width: 1.5; -fx-cursor: hand;");

        Label lblCod = new Label(codigo + "  •  Mesa " + mesa);
        lblCod.setStyle("-fx-text-fill: #7ce0ff; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label lblNom = new Label(nombre);
        lblNom.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 15px; -fx-font-weight: bold;");

        Label lblDet = new Label(personas + " pers.  |  " + String.format(Locale.US, "$%.2f", total));
        lblDet.setStyle("-fx-text-fill: rgba(255,255,255,0.8); -fx-font-size: 12px;");

        card.getChildren().addAll(lblCod, lblNom, lblDet);

        card.setOnMouseClicked(e -> {
            SesionCuenta.seleccionarCuenta(id, codigo, nombre, mesa, personas);
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();
        });

        return card;
    }

    private void actualizarVistaCuentaSeleccionada() {
        listaConsumo.clear();
        totalActual = 0.0;

        if (!SesionCuenta.hayCuentaActiva()) {
            lblCuentaActivaBadge.setText("Sin cuenta seleccionada");
            lblTotalCuenta.setText("$0.00");
            return;
        }

        lblCuentaActivaBadge.setText(SesionCuenta.getResumenEtiqueta());
        String sql = sqlCuentas.obtener("listarDetalleCuenta");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, SesionCuenta.getIdCuentaActiva());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    double sub = rs.getDouble("subtotal");
                    totalActual += sub;
                    listaConsumo.add(new FilaConsumo(
                            rs.getInt("id_Detalle"),
                            rs.getString("codigo_SKU") != null ? rs.getString("codigo_SKU") : "-",
                            rs.getString("nombre"),
                            rs.getInt("cantidad"),
                            rs.getDouble("precio_Unitario"),
                            sub
                    ));
                }
            }
            lblTotalCuenta.setText(String.format(Locale.US, "$%.2f", totalActual));
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar detalle de cuenta", e.getMessage());
        }
    }

    private void irAMenuConCuentaActiva() {
        if (!SesionCuenta.hayCuentaActiva()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona una cuenta",
                    "Primero crea o selecciona una cuenta/mesa para agregar consumo.");
            return;
        }
        navegarAMenu();
    }

    private void quitarConsumoSeleccionado() {
        FilaConsumo seleccionado = tablaConsumoCuenta.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona un artículo",
                    "Elige un artículo de la tabla para quitarlo de la cuenta.");
            return;
        }

        String sql = sqlCuentas.obtener("eliminarDetalleCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, seleccionado.idDetalle());
            ps.executeUpdate();
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar artículo", e.getMessage());
        }
    }

    private void cerrarCuentaActiva() {
        if (!SesionCuenta.hayCuentaActiva()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cuenta activa",
                    "Selecciona la cuenta/mesa que deseas cerrar.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Cerrar Cuenta");
        confirm.setHeaderText("¿Cerrar cuenta " + SesionCuenta.getCodigoCuentaActiva() + " (" + SesionCuenta.getNombreCuentaActiva() + ")?");
        confirm.setContentText("Total a registrar para Corte de Caja: " + String.format(Locale.US, "$%.2f", totalActual));

        Optional<ButtonType> resp = confirm.showAndWait();
        if (resp.isEmpty() || resp.get() != ButtonType.OK) {
            return;
        }

        String sql = sqlCuentas.obtener("cerrarCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDouble(1, totalActual);
            ps.setInt(2, SesionCuenta.getIdCuentaActiva());
            ps.executeUpdate();

            SesionCuenta.limpiar();
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cuenta cerrada",
                    "La cuenta se cerró correctamente y quedó registrada para el Corte de Caja.");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cerrar cuenta", e.getMessage());
        }
    }

    private void navegarAMenu() {
        URL urlMenu = getClass().getResource("/View/MenuView.fxml");
        if (urlMenu == null) {
            urlMenu = getClass().getResource("/Vista/MenuView.fxml");
        }
        if (urlMenu == null) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de navegación", "No se encontró MenuView.fxml.");
            return;
        }

        try {
            Node vistaMenu = FXMLLoader.load(urlMenu);
            Parent root = contenedorCuentas.getScene().getRoot();
            Node centro = root.lookup("#centerArea");
            if (centro instanceof Pane pane) {
                pane.getChildren().setAll(vistaMenu);
            }
        } catch (IOException ex) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al abrir Menú", ex.getMessage());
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