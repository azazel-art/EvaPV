package Estructura.Controller;

import Estructura.Model.CorteCajaItem;
import Estructura.Servicios.ConexionDB;
import Estructura.Servicios.ReporteService;
import Estructura.Servicios.SqlQueryLoader;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.ResourceBundle;

public class CorteCajaController implements Initializable {

    private static final String RUTA_REPORTE_CORTE = "/Reportes/corte_caja.jrxml";
    private static final String RUTA_LOGO = "/Images/Logo.png";

    @FXML private Label lblFondoInicial;
    @FXML private Label lblTotalVentasCorte;
    @FXML private Label lblEfectivoEsperado;

    @FXML private TextField txtEfectivoContado;
    @FXML private TextField txtObservacionesCorte;
    @FXML private Button btnGenerarCorte;

    @FXML private Button btnVerReporteCorte;
    @FXML private Button btnExportarPdfCorte;

    @FXML private TableView<CorteCajaItem> tablaCortes;
    @FXML private TableColumn<CorteCajaItem, Integer> colCorteId;
    @FXML private TableColumn<CorteCajaItem, String> colCorteFecha;
    @FXML private TableColumn<CorteCajaItem, BigDecimal> colCorteTotal;
    @FXML private TableColumn<CorteCajaItem, BigDecimal> colCorteDiferencia;

    private final ObservableList<CorteCajaItem> listaCortes = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/corte_caja.sql");
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BigDecimal fondoInicialActual = BigDecimal.ZERO;
    private BigDecimal totalVentasActual = BigDecimal.ZERO;
    private BigDecimal efectivoEsperadoActual = BigDecimal.ZERO;
    private Integer ultimoIdCorteGenerado = 0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();

        if (btnGenerarCorte != null) {
            btnGenerarCorte.setOnAction(e -> generarCorte());
        }
        if (btnVerReporteCorte != null) {
            btnVerReporteCorte.setOnAction(e -> verReporteCorte());
        }
        if (btnExportarPdfCorte != null) {
            btnExportarPdfCorte.setOnAction(e -> exportarPdfCorte());
        }

        cargarResumenTurno();
        cargarHistorialCortes();
    }

    private void configurarTabla() {
        colCorteId.setCellValueFactory(new PropertyValueFactory<>("folio"));
        colCorteFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colCorteTotal.setCellValueFactory(new PropertyValueFactory<>("total"));
        colCorteDiferencia.setCellValueFactory(new PropertyValueFactory<>("diferencia"));
        tablaCortes.setItems(listaCortes);

        tablaCortes.setRowFactory(tv -> {
            TableRow<CorteCajaItem> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    abrirVistaPrevia();
                }
            });
            return row;
        });
    }

    private BufferedImage cargarLogo() {
        try (InputStream is = getClass().getResourceAsStream(RUTA_LOGO)) {
            if (is != null) {
                return ImageIO.read(is);
            }
        } catch (IOException e) {
            e.printStackTrace();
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

    private void verReporteCorte() {
        abrirVistaPrevia();
    }

    private void abrirVistaPrevia() {
        try {
            ReporteService.mostrarVistaPrevia(RUTA_REPORTE_CORTE, construirParametrosReporte());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al mostrar reporte", e.getMessage());
        }
    }

    private void exportarPdfCorte() {
        String nombreArchivo = "reportes_pdf/Historial_Cortes_Caja.pdf";

        try {
            File pdf = ReporteService.exportarAPdf(
                    RUTA_REPORTE_CORTE,
                    construirParametrosReporte(),
                    nombreArchivo
            );
            mostrarAlerta(Alert.AlertType.INFORMATION, "PDF generado",
                    "Reporte con todos los cortes exportado en:\n" + pdf.getAbsolutePath());
        } catch (Exception e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al exportar PDF", e.getMessage());
        }
    }

    private void cargarResumenTurno() {
        String sql = consultasSql.obtener("obtenerResumenTurno");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                fondoInicialActual = rs.getBigDecimal("fondo_Inicial");
                totalVentasActual = rs.getBigDecimal("total_Ventas");
                if (fondoInicialActual == null) fondoInicialActual = BigDecimal.ZERO;
                if (totalVentasActual == null) totalVentasActual = BigDecimal.ZERO;
                efectivoEsperadoActual = fondoInicialActual.add(totalVentasActual);
            }

            lblFondoInicial.setText(fondoInicialActual.toPlainString());
            lblTotalVentasCorte.setText(totalVentasActual.toPlainString());
            lblEfectivoEsperado.setText(efectivoEsperadoActual.toPlainString());

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar resumen", e.getMessage());
        }
    }

    private void cargarHistorialCortes() {
        String sql = consultasSql.obtener("listarCortes");
        listaCortes.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Timestamp ts = rs.getTimestamp("fecha_Corte");
                String fechaStr = ts != null ? ts.toLocalDateTime().format(formatoFecha) : "";
                listaCortes.add(new CorteCajaItem(
                        rs.getInt("id_Corte"),
                        fechaStr,
                        rs.getBigDecimal("efectivo_Contado"),
                        rs.getBigDecimal("diferencia")
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar historial", e.getMessage());
        }
    }

    private void generarCorte() {
        String contadoTexto = txtEfectivoContado.getText().trim();
        if (contadoTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Dato faltante",
                    "Ingresa el efectivo contado en caja para generar el corte.");
            return;
        }

        BigDecimal efectivoContado;
        try {
            efectivoContado = new BigDecimal(contadoTexto.replace(",", ""));
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto inválido",
                    "Escribe un valor numérico válido en efectivo contado.");
            return;
        }

        BigDecimal diferencia = efectivoContado.subtract(efectivoEsperadoActual);
        String observaciones = txtObservacionesCorte.getText().trim();

        String sqlInsertar = consultasSql.obtener("insertarCorte");
        String sqlCerrarVentas = consultasSql.obtener("cerrarVentasDelCorte");

        try (Connection conn = ConexionDB.obtenerConexion()) {
            conn.setAutoCommit(false);

            int idCorteGenerado = 0;
            try (PreparedStatement psInsert = conn.prepareStatement(sqlInsertar)) {
                psInsert.setBigDecimal(1, fondoInicialActual);
                psInsert.setBigDecimal(2, totalVentasActual);
                psInsert.setBigDecimal(3, efectivoEsperadoActual);
                psInsert.setBigDecimal(4, efectivoContado);
                psInsert.setBigDecimal(5, diferencia);
                psInsert.setString(6, observaciones.isEmpty() ? null : observaciones);

                try (ResultSet rs = psInsert.executeQuery()) {
                    if (rs.next()) {
                        idCorteGenerado = rs.getInt(1);
                    }
                }
            }

            try (PreparedStatement psUpdate = conn.prepareStatement(sqlCerrarVentas)) {
                psUpdate.setInt(1, idCorteGenerado);
                psUpdate.executeUpdate();
            }

            conn.commit();
            ultimoIdCorteGenerado = idCorteGenerado;

            txtEfectivoContado.clear();
            txtObservacionesCorte.clear();
            cargarResumenTurno();
            cargarHistorialCortes();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Corte registrado",
                    "Corte #" + idCorteGenerado + " guardado con diferencia de " + diferencia.toPlainString() + ".");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al registrar corte", e.getMessage());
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