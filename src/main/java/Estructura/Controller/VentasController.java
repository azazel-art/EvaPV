package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.ReporteService;
import Estructura.Servicios.SqlQueryLoader;
import javafx.beans.property.SimpleStringProperty;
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

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

public class VentasController implements Initializable {

    private static final String RUTA_REPORTE_VENTAS = "/Reportes/reporte_ventas.jrxml";
    private static final String RUTA_LOGO = "/Images/Logo.png";

    public record FilaVenta(
            int idCuenta,
            String folio,
            String fechaHora,
            String turno,
            String mesa,
            String cliente,
            int articulos,
            double total,
            String estado
    ) {}

    public record FilaDetalleVenta(
            String codigo,
            String articulo,
            String categoria,
            int cantidad,
            double precio,
            double subtotal
    ) {}

    @FXML private TextField txtBuscarVenta;
    @FXML private Button btnBuscarVenta;
    @FXML private Button btnActualizarVentas;
    @FXML private Button btnVerReporteVentas;
    @FXML private Button btnExportarPdfVentas;

    @FXML private TableView<FilaVenta> tablaVentas;
    @FXML private TableColumn<FilaVenta, String> colVentaFolio;
    @FXML private TableColumn<FilaVenta, String> colVentaFecha;
    @FXML private TableColumn<FilaVenta, String> colVentaTurno;
    @FXML private TableColumn<FilaVenta, String> colVentaMesa;
    @FXML private TableColumn<FilaVenta, String> colVentaCliente;
    @FXML private TableColumn<FilaVenta, String> colVentaArticulos;
    @FXML private TableColumn<FilaVenta, String> colVentaTotal;
    @FXML private TableColumn<FilaVenta, String> colVentaEstado;

    @FXML private Label lblDetalleVentaMesa;
    @FXML private TableView<FilaDetalleVenta> tablaDetalleVenta;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetCodigo;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetArticulo;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetCategoria;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetCant;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetPrecio;
    @FXML private TableColumn<FilaDetalleVenta, String> colDetSubtotal;

    private final ObservableList<FilaVenta> listaVentas = FXCollections.observableArrayList();
    private final ObservableList<FilaDetalleVenta> listaDetalle = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlTurnos = new SqlQueryLoader("/sql/ventas_turnos.sql");
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        asegurarEsquemaTurnos();
        configurarTablas();

        if (btnBuscarVenta != null) {
            btnBuscarVenta.setOnAction(e -> cargarVentas(txtBuscarVenta != null ? txtBuscarVenta.getText().trim() : ""));
        }
        if (btnActualizarVentas != null) {
            btnActualizarVentas.setOnAction(e -> {
                if (txtBuscarVenta != null) txtBuscarVenta.clear();
                cargarVentas("");
            });
        }
        if (btnVerReporteVentas != null) {
            btnVerReporteVentas.setOnAction(e -> verReporteVentas());
        }
        if (btnExportarPdfVentas != null) {
            btnExportarPdfVentas.setOnAction(e -> exportarPdfVentas());
        }
        if (txtBuscarVenta != null) {
            txtBuscarVenta.textProperty().addListener((obs, oldVal, val) ->
                    cargarVentas(val != null ? val.trim() : ""));
        }
        if (tablaVentas != null) {
            tablaVentas.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, venta) -> {
                if (venta != null) {
                    cargarDetalleDeVenta(venta);
                }
            });
        }

        cargarVentas("");
    }

    private void asegurarEsquemaTurnos() {
        String sql = sqlTurnos.obtener("asegurarTablasTurnosYVentas");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.execute();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void configurarTablas() {
        if (colVentaFolio != null) colVentaFolio.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().folio()));
        if (colVentaFecha != null) colVentaFecha.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().fechaHora()));
        if (colVentaTurno != null) colVentaTurno.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().turno()));
        if (colVentaMesa != null) colVentaMesa.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().mesa()));
        if (colVentaCliente != null) colVentaCliente.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().cliente()));
        if (colVentaArticulos != null) colVentaArticulos.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().articulos())));
        if (colVentaTotal != null) colVentaTotal.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "%.2f", d.getValue().total())));
        if (colVentaEstado != null) colVentaEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estado()));
        if (tablaVentas != null) tablaVentas.setItems(listaVentas);

        if (colDetCodigo != null) colDetCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        if (colDetArticulo != null) colDetArticulo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().articulo()));
        if (colDetCategoria != null) colDetCategoria.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().categoria()));
        if (colDetCant != null) colDetCant.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().cantidad())));
        if (colDetPrecio != null) colDetPrecio.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().precio())));
        if (colDetSubtotal != null) colDetSubtotal.setCellValueFactory(d -> new SimpleStringProperty(String.format(Locale.US, "$%.2f", d.getValue().subtotal())));
        if (tablaDetalleVenta != null) tablaDetalleVenta.setItems(listaDetalle);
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

    private void verReporteVentas() {
        try {
            ReporteService.mostrarVistaPrevia(RUTA_REPORTE_VENTAS, construirParametrosReporte());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al mostrar reporte de ventas", e.getMessage());
        }
    }

    private void exportarPdfVentas() {
        try {
            File pdf = ReporteService.exportarAPdf(
                    RUTA_REPORTE_VENTAS,
                    construirParametrosReporte(),
                    "reportes_pdf/Historial_Ventas.pdf"
            );
            mostrarAlerta(Alert.AlertType.INFORMATION, "PDF de ventas generado",
                    "Reporte exportado en:\n" + pdf.getAbsolutePath());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al exportar PDF de ventas", e.getMessage());
        }
    }

    private void cargarVentas(String filtro) {
        listaVentas.clear();
        listaDetalle.clear();

        boolean hayFiltro = filtro != null && !filtro.isBlank();
        String sql = hayFiltro ? sqlTurnos.obtener("buscarHistorialVentas") : sqlTurnos.obtener("listarHistorialVentas");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (hayFiltro) {
                String patron = "%" + filtro.trim() + "%";
                ps.setString(1, patron);
                ps.setString(2, patron);
                ps.setString(3, patron);
                ps.setString(4, patron);
                ps.setString(5, patron);
                ps.setString(6, patron);
                ps.setString(7, patron);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("fecha_Registro");
                    String fechaFmt = ts != null ? ts.toLocalDateTime().format(formatoFecha) : "-";
                    String turnoTxt = rs.getString("folio_Corte") + " • " + rs.getString("nombre_Turno");
                    String estadoDb = rs.getString("estado");
                    String metodo = rs.getString("metodo_Pago");
                    String estadoTxt = "PAGADA".equalsIgnoreCase(estadoDb) ? "Pagada (" + metodo + ")" : "Cerrada";

                    listaVentas.add(new FilaVenta(
                            rs.getInt("id_Cuenta"),
                            rs.getString("codigo_Cuenta"),
                            fechaFmt,
                            turnoTxt,
                            rs.getString("mesa"),
                            rs.getString("nombre_Cuenta"),
                            rs.getInt("total_Articulos"),
                            rs.getDouble("total_Cuenta"),
                            estadoTxt
                    ));
                }
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar ventas", e.getMessage());
        }
    }

    private void cargarDetalleDeVenta(FilaVenta venta) {
        listaDetalle.clear();
        if (lblDetalleVentaMesa != null) {
            lblDetalleVentaMesa.setText(
                    "Turno: " + venta.turno() + "  |  Mesa " + venta.mesa() + " • " + venta.folio() + " (" + venta.cliente() + ")"
            );
        }

        String sql = sqlTurnos.obtener("listarArticulosVendidosPorCuenta");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, venta.idCuenta());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    listaDetalle.add(new FilaDetalleVenta(
                            rs.getString("codigo_SKU") != null ? rs.getString("codigo_SKU") : "-",
                            rs.getString("nombre"),
                            rs.getString("categoria") != null ? rs.getString("categoria") : "-",
                            rs.getInt("cantidad"),
                            rs.getDouble("precio_Unitario"),
                            rs.getDouble("subtotal")
                    ));
                }
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar detalle de venta", e.getMessage());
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