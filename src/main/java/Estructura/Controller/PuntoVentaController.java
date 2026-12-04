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
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.lang.reflect.Method;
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
    @FXML private ComboBox<String> cmbMetodoPago;
    @FXML private Button btnQuitarConsumo;
    @FXML private Button btnCancelarCuenta;
    @FXML private Button btnPagarCuenta;
    @FXML private Button btnCerrarCuenta;

    private final ObservableList<FilaConsumo> listaConsumo = FXCollections.observableArrayList();
    private SqlQueryLoader sqlCuentas;
    private double totalActual = 0.0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            sqlCuentas = new SqlQueryLoader("/sql/cuentas_mesa.sql");
            inicializarBaseDatosCuentas();
            configurarTabla();
            configurarMetodosPago();

            if (btnMostrarFormCuenta != null) btnMostrarFormCuenta.setOnAction(e -> abrirFormularioNuevaCuenta());
            if (btnCancelarFormCuenta != null) btnCancelarFormCuenta.setOnAction(e -> ocultarFormularioNuevaCuenta());
            if (btnCrearCuentaEIrMenu != null) btnCrearCuentaEIrMenu.setOnAction(e -> crearCuentaYRedirigirMenu());
            if (btnIrAMenuCuenta != null) btnIrAMenuCuenta.setOnAction(e -> irAMenuConCuentaActiva());
            if (btnQuitarConsumo != null) btnQuitarConsumo.setOnAction(e -> quitarConsumoSeleccionado());
            if (btnCancelarCuenta != null) btnCancelarCuenta.setOnAction(e -> cancelarCuentaActiva());
            if (btnPagarCuenta != null) btnPagarCuenta.setOnAction(e -> pagarCuentaActiva());
            if (btnCerrarCuenta != null) btnCerrarCuenta.setOnAction(e -> cerrarCuentaActiva());

            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();
        } catch (Exception ex) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al inicializar Punto de Venta", ex.getMessage());
        }
    }

    private void limpiarSesionCuenta() {
        String[] nombresPosibles = {"limpiar", "limpiarCuenta", "limpiarSesion", "reset"};
        for (String nombre : nombresPosibles) {
            try {
                Method m = SesionCuenta.class.getMethod(nombre);
                m.invoke(null);
                return;
            } catch (Exception ignored) {
            }
        }
    }

    private void inicializarBaseDatosCuentas() {
        if (sqlCuentas == null) return;
        String sql = sqlCuentas.obtener("inicializarTablasCuentas");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error de base de datos", e.getMessage());
        }
    }

    private void configurarMetodosPago() {
        if (cmbMetodoPago != null) {
            cmbMetodoPago.setItems(FXCollections.observableArrayList("Efectivo", "Tarjeta", "Transferencia"));
            cmbMetodoPago.setValue("Efectivo");
        }
    }

    private void configurarTabla() {
        if (colConsumoCodigo != null) {
            colConsumoCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        }
        if (colConsumoProducto != null) {
            colConsumoProducto.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().producto()));
        }
        if (colConsumoCant != null) {
            colConsumoCant.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().cantidad())));
        }
        if (colConsumoPrecio != null) {
            colConsumoPrecio.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().precio())));
        }
        if (colConsumoSubtotal != null) {
            colConsumoSubtotal.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().subtotal())));
        }
        if (tablaConsumoCuenta != null) {
            tablaConsumoCuenta.setItems(listaConsumo);
        }
    }

    private void abrirFormularioNuevaCuenta() {
        if (lblCodigoAutomatico != null) lblCodigoAutomatico.setText(generarCodigoAutomatico());
        if (txtNombreCuenta != null) txtNombreCuenta.clear();
        if (txtCantidadPersonas != null) txtCantidadPersonas.clear();
        if (txtMesaCuenta != null) txtMesaCuenta.clear();
        if (panelFormularioCuenta != null) {
            panelFormularioCuenta.setVisible(true);
            panelFormularioCuenta.setManaged(true);
        }
    }

    private void ocultarFormularioNuevaCuenta() {
        if (panelFormularioCuenta != null) {
            panelFormularioCuenta.setVisible(false);
            panelFormularioCuenta.setManaged(false);
        }
    }

    private String generarCodigoAutomatico() {
        if (sqlCuentas == null) return "CTA-0001";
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
        String codigo = lblCodigoAutomatico != null ? lblCodigoAutomatico.getText().trim() : "CTA-0001";
        String nombre = txtNombreCuenta != null ? txtNombreCuenta.getText().trim() : "";
        String personasTxt = txtCantidadPersonas != null ? txtCantidadPersonas.getText().trim() : "";
        String mesa = txtMesaCuenta != null ? txtMesaCuenta.getText().trim() : "";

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
                mostrarAlerta(Alert.AlertType.WARNING, "Dato invalido",
                        "La cantidad de personas debe ser un numero entero mayor a 0.");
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
        if (contenedorCuentas == null || sqlCuentas == null) return;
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
        card.setPrefWidth(195.0);
        card.setPadding(new Insets(12));
        String borde = seleccionada ? "#38bdf8" : "rgba(255,255,255,0.25)";
        String fondo = seleccionada ? "rgba(13, 130, 203, 0.32)" : "rgba(255,255,255,0.09)";
        card.setStyle("-fx-background-color: " + fondo + "; -fx-background-radius: 14; -fx-border-color: " + borde + "; -fx-border-radius: 14; -fx-border-width: 1.5; -fx-cursor: hand;");

        Label lblCod = new Label(codigo + " - Mesa " + mesa);
        lblCod.setStyle("-fx-text-fill: #7ce0ff; -fx-font-size: 11px; -fx-font-weight: bold;");

        Label lblNom = new Label(nombre);
        lblNom.setStyle("-fx-text-fill: #ffffff; -fx-font-size: 15px; -fx-font-weight: bold;");

        Label lblDet = new Label(personas + " pers. | " + String.format(Locale.US, "$%.2f", total));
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
            if (lblCuentaActivaBadge != null) lblCuentaActivaBadge.setText("Sin cuenta seleccionada");
            if (lblTotalCuenta != null) lblTotalCuenta.setText("$0.00");
            return;
        }

        if (lblCuentaActivaBadge != null) lblCuentaActivaBadge.setText(SesionCuenta.getResumenEtiqueta());
        if (sqlCuentas == null) return;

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
            if (lblTotalCuenta != null) {
                lblTotalCuenta.setText(String.format(Locale.US, "$%.2f", totalActual));
            }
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
        FilaConsumo seleccionado = tablaConsumoCuenta != null ? tablaConsumoCuenta.getSelectionModel().getSelectedItem() : null;
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Selecciona un articulo",
                    "Elige un articulo de la tabla para quitarlo de la cuenta.");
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
            mostrarAlerta(Alert.AlertType.ERROR, "Error al eliminar articulo", e.getMessage());
        }
    }

    private void pagarCuentaActiva() {
        if (!SesionCuenta.hayCuentaActiva()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cuenta activa",
                    "Selecciona la cuenta/mesa que deseas pagar.");
            return;
        }

        String metodo = cmbMetodoPago != null && cmbMetodoPago.getValue() != null ? cmbMetodoPago.getValue() : "Efectivo";

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Pagar Cuenta");
        confirm.setHeaderText("Registrar pago de " + SesionCuenta.getCodigoCuentaActiva() + " (" + SesionCuenta.getNombreCuentaActiva() + ")?");
        confirm.setContentText("Metodo: " + metodo + "\nTotal a pagar: " + String.format(Locale.US, "$%.2f", totalActual));

        Optional<ButtonType> resp = confirm.showAndWait();
        if (resp.isEmpty() || resp.get() != ButtonType.OK) {
            return;
        }

        String sql = sqlCuentas.obtener("pagarCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, metodo);
            ps.setDouble(2, totalActual);
            ps.setInt(3, SesionCuenta.getIdCuentaActiva());
            ps.executeUpdate();

            limpiarSesionCuenta();
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cuenta pagada",
                    "La cuenta se marco como PAGADA y aparecera en Corte de Caja.");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al pagar cuenta", e.getMessage());
        }
    }

    private void cancelarCuentaActiva() {
        if (!SesionCuenta.hayCuentaActiva()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cuenta activa",
                    "Selecciona la cuenta/mesa que deseas cancelar.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Cancelar Cuenta");
        confirm.setHeaderText("Cancelar cuenta " + SesionCuenta.getCodigoCuentaActiva() + " (" + SesionCuenta.getNombreCuentaActiva() + ")?");
        confirm.setContentText("La cuenta quedara marcada como CANCELADA y no entrara al corte de caja.");

        Optional<ButtonType> resp = confirm.showAndWait();
        if (resp.isEmpty() || resp.get() != ButtonType.OK) {
            return;
        }

        String sql = sqlCuentas.obtener("cancelarCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, SesionCuenta.getIdCuentaActiva());
            ps.executeUpdate();

            limpiarSesionCuenta();
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cuenta cancelada",
                    "La cuenta se cancelo correctamente.");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cancelar cuenta", e.getMessage());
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
        confirm.setHeaderText("Cerrar cuenta " + SesionCuenta.getCodigoCuentaActiva() + " (" + SesionCuenta.getNombreCuentaActiva() + ")?");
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

            limpiarSesionCuenta();
            cargarCuentasAbiertas();
            actualizarVistaCuentaSeleccionada();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Cuenta cerrada",
                    "La cuenta se cerro correctamente y quedo registrada para el Corte de Caja.");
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
            mostrarAlerta(Alert.AlertType.ERROR, "Error de navegacion", "No se encontro MenuView.fxml.");
            return;
        }

        try {
            Node vistaMenu = FXMLLoader.load(urlMenu);
            if (contenedorCuentas != null && contenedorCuentas.getScene() != null) {
                Parent root = contenedorCuentas.getScene().getRoot();
                if (root != null) {
                    Node centro = root.lookup("#centerArea");
                    if (centro instanceof Pane pane) {
                        pane.getChildren().setAll(vistaMenu);
                    }
                }
            }
        } catch (IOException ex) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al abrir Menu", ex.getMessage());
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