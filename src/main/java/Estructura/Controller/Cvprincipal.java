package Estructura.Controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class Cvprincipal implements Initializable {

    @FXML private StackPane centerArea; // o panelContenido según tu FXML

    @FXML private Button btnHome;
    @FXML private Button btnCorteC;
    @FXML private Button btnDevoluciones;
    @FXML private Button btnPuntoV;
    @FXML private Button btnInventarios;
    @FXML private Button btnGraficas;
    @FXML private Button btnMenu;
    @FXML private Button btnVentas;
    @FXML private Button btnProductos;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarBoton(btnHome, "/View/HomeView.fxml");
        configurarBoton(btnCorteC, "/View/CorteCajaView.fxml");
        configurarBoton(btnDevoluciones, "/View/DevolucionesView.fxml");
        configurarBoton(btnPuntoV, "/View/PuntoVentaView.fxml");
        configurarBoton(btnInventarios, "/View/InventarioView.fxml");
        configurarBoton(btnGraficas, "/View/GraficasView.fxml");
        configurarBoton(btnMenu, "/View/MenuView.fxml");
        configurarBoton(btnProductos, "/View/ProductosView.fxml");

        if (btnVentas != null) {
            btnVentas.setOnAction(e -> mostrarAlerta(Alert.AlertType.INFORMATION,
                    "Ventas", "Aún no se ha creado VentasView.fxml en /View/."));
        }
    }

    private void configurarBoton(Button boton, String rutaFxml) {
        if (boton != null) {
            boton.setOnAction(e -> cambiarVista(rutaFxml));
        }
    }

    public void cambiarVista(String fxmlPath) {
        try {
            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                mostrarAlerta(Alert.AlertType.WARNING, "Vista no encontrada",
                        "No se encontró " + fxmlPath + " en src/main/resources.");
                return;
            }
            Node vista = FXMLLoader.load(url);
            if (centerArea != null) {
                centerArea.getChildren().setAll(vista);
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            mostrarAlerta(Alert.AlertType.ERROR, "Error al cargar vista",
                    "No se pudo cargar " + fxmlPath + ":\n" + ex.getMessage());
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