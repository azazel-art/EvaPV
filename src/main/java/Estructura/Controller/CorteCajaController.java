package Estructura.Controller;

import Estructura.Servicios.ConexionDB;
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

import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ResourceBundle;

public class CorteCajaController implements Initializable {

    public record FilaCorte(
            String codigo,
            String cliente,
            String mesa,
            int personas,
            String estadoPago,
            double total,
            String horaCierre
    ) {}

    @FXML private TextField txtNombreTurno;
    @FXML private Button btnGuardarCorteTurno;
    @FXML private Button btnActualizarCorte;

    @FXML private Label lblCantidadCuentas;
    @FXML private Label lblMontoTotalCorte;
    @FXML private Label lblUltimoCorte;

    @FXML private TableView<FilaCorte> tablaCorteCuentas;
    @FXML private TableColumn<FilaCorte, String> colCorteCodigo;
    @FXML private TableColumn<FilaCorte, String> colCorteCliente;
    @FXML private TableColumn<FilaCorte, String> colCorteMesa;
    @FXML private TableColumn<FilaCorte, String> colCortePersonas;
    @FXML private TableColumn<FilaCorte, String> colCorteTotal;
    @FXML private TableColumn<FilaCorte, String> colCorteCierre;

    private final ObservableList<FilaCorte> listaCorte = FXCollections.observableArrayList();
    private final SqlQueryLoader sqlCorte = new SqlQueryLoader("/sql/corte_caja.sql");
    private final SqlQueryLoader sqlTurnos = new SqlQueryLoader("/sql/ventas_turnos.sql");
    private final DateTimeFormatter formatoHora = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private double sumaTotalActual = 0.0;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        asegurarEsquemaTurnos();
        configurarTabla();

        btnActualizarCorte.setOnAction(e -> cargarCorteDelDia());
        btnGuardarCorteTurno.setOnAction(e -> guardarCorteTurno());

        cargarCorteDelDia();
        cargarUltimoCorte();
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

    private void configurarTabla() {
        colCorteCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo()));
        colCorteCliente.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().cliente()));
        colCorteMesa.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().mesa()));
        colCortePersonas.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().personas())));
        colCorteTotal.setCellValueFactory(d -> new SimpleStringProperty(
                String.format(Locale.US, "$%.2f", d.getValue().total()) + " (" + d.getValue().estadoPago() + ")"
        ));
        colCorteCierre.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().horaCierre()));
        tablaCorteCuentas.setItems(listaCorte);
    }

    private void cargarCorteDelDia() {
        listaCorte.clear();
        sumaTotalActual = 0.0;

        String sql = sqlCorte.obtener("listarCuentasCerradasDelDia");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                double total = rs.getDouble("total_Cuenta");
                sumaTotalActual += total;
                Timestamp ts = rs.getTimestamp("fecha_Cierre");
                String cierre = ts != null ? ts.toLocalDateTime().format(formatoHora) : "-";
                String estadoDb = rs.getString("estado");
                String metodo = rs.getString("metodo_Pago");
                String etiquetaEstado = "PAGADA".equalsIgnoreCase(estadoDb)
                        ? "Pagada • " + (metodo != null ? metodo : "Efectivo")
                        : "Cerrada";

                listaCorte.add(new FilaCorte(
                        rs.getString("codigo_Cuenta"),
                        rs.getString("nombre_Cuenta"),
                        rs.getString("mesa"),
                        rs.getInt("cantidad_Personas"),
                        etiquetaEstado,
                        total,
                        cierre
                ));
            }

            lblCantidadCuentas.setText(String.valueOf(listaCorte.size()));
            lblMontoTotalCorte.setText(String.format(Locale.US, "$%.2f", sumaTotalActual));
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error en Corte de Caja", e.getMessage());
        }
    }

    private void cargarUltimoCorte() {
        String sql = sqlTurnos.obtener("listarCortesGuardados");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                lblUltimoCorte.setText(
                        rs.getString("folio_Corte") + " • " + rs.getString("nombre_Turno") +
                                " (" + String.format(Locale.US, "$%.2f", rs.getDouble("monto_Total")) + ")"
                );
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void guardarCorteTurno() {
        if (listaCorte.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Sin cuentas por cortar",
                    "No hay cuentas cerradas o pagadas pendientes para registrar en el corte.");
            return;
        }

        String turno = txtNombreTurno.getText().trim();
        if (turno.isEmpty()) {
            turno = "Turno General";
        }

        String folio = generarFolioCorte();
        String sqlInsert = sqlTurnos.obtener("registrarCorteTurno");
        String sqlAsoc = sqlTurnos.obtener("asociarCuentasCerradasACorte");

        try (Connection conn = ConexionDB.obtenerConexion()) {
            conn.setAutoCommit(false);
            try {
                int idCorte = 0;
                try (PreparedStatement psIns = conn.prepareStatement(sqlInsert)) {
                    psIns.setString(1, folio);
                    psIns.setString(2, turno);
                    psIns.setString(3, turno);
                    psIns.setInt(4, listaCorte.size());
                    psIns.setDouble(5, sumaTotalActual);
                    try (ResultSet rs = psIns.executeQuery()) {
                        if (rs.next()) {
                            idCorte = rs.getInt("id_Corte");
                        }
                    }
                }

                if (idCorte > 0) {
                    try (PreparedStatement psAsoc = conn.prepareStatement(sqlAsoc)) {
                        psAsoc.setInt(1, idCorte);
                        psAsoc.executeUpdate();
                    }
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }

            txtNombreTurno.clear();
            listaCorte.clear();
            sumaTotalActual = 0.0;
            lblCantidadCuentas.setText("0");
            lblMontoTotalCorte.setText("$0.00");
            tablaCorteCuentas.refresh();

            cargarUltimoCorte();
            cargarCorteDelDia();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Corte / Turno guardado",
                    "Se guardo el corte " + folio + " (" + turno + "). El detalle se limpio y las cuentas ya estan disponibles en Ventas.");
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar corte", e.getMessage());
        }
    }

    private String generarFolioCorte() {
        String sql = sqlTurnos.obtener("generarSiguienteFolioCorte");
        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return String.format("CRT-%04d", rs.getInt("siguiente"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "CRT-0001";
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}