package Estructura.Controller;

import Estructura.Model.MenuItemRow;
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

import java.math.BigDecimal;
import java.net.URL;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ResourceBundle;

public class MenuController implements Initializable {

    @FXML private TextField txtNombreMenu;
    @FXML private TextField txtCategoriaMenu;
    @FXML private TextField txtPrecioMenu;
    @FXML private Button btnGuardarMenu;

    @FXML private TableView<MenuItemRow> tablaMenu;
    @FXML private TableColumn<MenuItemRow, String> colMenuNombre;
    @FXML private TableColumn<MenuItemRow, String> colMenuCategoria;
    @FXML private TableColumn<MenuItemRow, BigDecimal> colMenuPrecio;
    @FXML private TableColumn<MenuItemRow, String> colMenuEstado;

    private final ObservableList<MenuItemRow> listaMenu = FXCollections.observableArrayList();
    private final SqlQueryLoader consultasSql = new SqlQueryLoader("/sql/menu.sql");

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarTabla();
        if (btnGuardarMenu != null) {
            btnGuardarMenu.setOnAction(e -> guardarElementoMenu());
        }
        cargarMenu();
    }

    private void configurarTabla() {
        colMenuNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colMenuCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        colMenuPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        colMenuEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaMenu.setItems(listaMenu);
    }

    private void cargarMenu() {
        String sql = consultasSql.obtener("listarElementosMenu");
        listaMenu.clear();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                BigDecimal precio = rs.getBigDecimal("costo_Unitario");
                if (precio == null) {
                    precio = BigDecimal.ZERO;
                }
                String unidad = rs.getString("unidad_Medida");
                String estado = (unidad != null && !unidad.isBlank()) ? "Disponible (" + unidad + ")" : "Disponible";

                listaMenu.add(new MenuItemRow(
                        rs.getInt("id_Producto"),
                        rs.getString("codigo_SKU"),
                        rs.getString("nombre"),
                        rs.getString("categoria"),
                        precio,
                        estado
                ));
            }
        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar menú", e.getMessage());
        }
    }

    private void guardarElementoMenu() {
        String nombre = txtNombreMenu.getText().trim();
        String categoria = txtCategoriaMenu.getText().trim();
        String precioTexto = txtPrecioMenu.getText().trim();

        if (nombre.isEmpty() || categoria.isEmpty() || precioTexto.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Campos incompletos",
                    "Completa nombre, categoría y precio del elemento.");
            return;
        }

        BigDecimal precio;
        try {
            precio = new BigDecimal(precioTexto.replace(",", ""));
        } catch (NumberFormatException ex) {
            mostrarAlerta(Alert.AlertType.WARNING, "Precio inválido",
                    "Ingresa un número válido en el campo de precio.");
            return;
        }

        String sql = consultasSql.obtener("insertarElementoMenu");

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setNull(1, Types.VARCHAR);
            ps.setString(2, nombre);
            ps.setString(3, categoria);
            ps.setString(4, "pza");
            ps.setBigDecimal(5, precio);

            ps.executeUpdate();
            txtNombreMenu.clear();
            txtCategoriaMenu.clear();
            txtPrecioMenu.clear();
            cargarMenu();

            mostrarAlerta(Alert.AlertType.INFORMATION, "Guardado",
                    "Elemento agregado al menú en EvaniaDB.");

        } catch (SQLException e) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error al guardar en menú", e.getMessage());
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