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

    @FXML private StackPane centerArea;
    @FXML private SidebarController sidebarController;

    @FXML private Button btnHome;
    @FXML private Button btnCorteC;
    @FXML private Button btnDevoluciones;
    @FXML private Button btnPuntoV;
    @FXML private Button btnInventarios;
    @FXML private Button btnGraficas;
    @FXML private Button btnMenu;
    @FXML private Button btnVentas;
    @FXML private Button btnProductos;

    private Node vistaInicio;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (sidebarController != null) {
            sidebarController.setPrincipalController(this);
            // Oculta la barra lateral al iniciar en Home
            sidebarController.setSidebarVisible(false);
        }

        if (centerArea != null && !centerArea.getChildren().isEmpty()) {
            vistaInicio = centerArea.getChildren().get(0);
        }

        configurarBoton(btnHome, "/View/HomeView.fxml");
        configurarBoton(btnCorteC, "/View/CorteCajaView.fxml");
        configurarBoton(btnDevoluciones, "/View/DevolucionesView.fxml");
        configurarBoton(btnPuntoV, "/View/PuntoVentaView.fxml");
        configurarBoton(btnInventarios, "/View/InventarioView.fxml");
        configurarBoton(btnGraficas, "/View/GraficasView.fxml");
        configurarBoton(btnMenu, "/View/MenuView.fxml");
        configurarBoton(btnProductos, "/View/ProductosView.fxml");

        if (btnVentas != null) {
            btnVentas.setOnAction(e -> {
                if (getClass().getResource("/View/VentasView.fxml") != null) {
                    cambiarVista("/View/VentasView.fxml");
                } else {
                    mostrarAlerta(Alert.AlertType.INFORMATION,
                            "Ventas", "Aún no se ha creado VentasView.fxml en /View/.");
                }
            });
        }
    }

    private void configurarBoton(Button boton, String rutaFxml) {
        if (boton != null) {
            boton.setOnAction(e -> cambiarVista(rutaFxml));
        }
    }

    public void cambiarVista(String fxmlPath) {
        try {
            boolean esHome = "/View/HomeView.fxml".equals(fxmlPath);

            if (sidebarController != null) {
                sidebarController.setSidebarVisible(!esHome);
            }

            if (esHome && vistaInicio != null && centerArea != null) {
                centerArea.getChildren().setAll(vistaInicio);
                return;
            }

            URL url = getClass().getResource(fxmlPath);
            if (url == null) {
                mostrarAlerta(Alert.AlertType.WARNING, "Vista no encontrada",
                        "No se encontró " + fxmlPath + " en src/main/resources.");
                return;
            }

            FXMLLoader loader = new FXMLLoader(url);
            Node vista = loader.load();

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