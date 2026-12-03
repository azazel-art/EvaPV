package Estructura.Controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.net.URL;
import java.util.ResourceBundle;

public class MenuController implements Initializable {

    @FXML private VBox cardPlatillos;
    @FXML private VBox cardBebidas;
    @FXML private VBox cardBotellas;
    @FXML private VBox cardPostres;
    @FXML private VBox cardCenas;
    @FXML private VBox cardRestaurante;

    @FXML private Button btnSeccionPlatillos;
    @FXML private Button btnSeccionBebidas;
    @FXML private Button btnSeccionBotellas;
    @FXML private Button btnSeccionPostres;
    @FXML private Button btnSeccionCenas;
    @FXML private Button btnSeccionRestaurante;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarSeccion(cardPlatillos, btnSeccionPlatillos, "Platillos");
        configurarSeccion(cardBebidas, btnSeccionBebidas, "Bebidas");
        configurarSeccion(cardBotellas, btnSeccionBotellas, "Botellas");
        configurarSeccion(cardPostres, btnSeccionPostres, "Postres");
        configurarSeccion(cardCenas, btnSeccionCenas, "Cenas");
        configurarSeccion(cardRestaurante, btnSeccionRestaurante, "Restaurante");
    }

    private void configurarSeccion(VBox card, Button boton, String categoria) {
        if (boton != null) {
            boton.setOnAction(e -> abrirArticulosFiltrados(categoria));
        }
        if (card != null) {
            card.setOnMouseClicked(e -> {
                if (e.getTarget() != boton) {
                    abrirArticulosFiltrados(categoria);
                }
            });
        }
    }

    private void abrirArticulosFiltrados(String categoria) {
        ProductosController.setFiltroInicial(categoria);

        URL fxmlUrl = getClass().getResource("/View/ProductosView.fxml");
        if (fxmlUrl == null) {
            fxmlUrl = getClass().getResource("/Vista/ProductosView.fxml");
        }
        if (fxmlUrl == null) {
            mostrarError("No se encontró ProductosView.fxml en /View/ ni en /Vista/.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(fxmlUrl);
            Node vistaProductos = loader.load();

            Node origen = cardPlatillos != null ? cardPlatillos : btnSeccionPlatillos;
            Pane contenedor = localizarContenedor(origen);

            if (contenedor != null) {
                contenedor.getChildren().setAll(vistaProductos);
            } else {
                mostrarError("No se encontró el contenedor central (#centerArea) para mostrar los productos.");
            }
        } catch (IOException ex) {
            ex.printStackTrace();
            mostrarError("Error al abrir ProductosView.fxml: " + ex.getMessage());
        }
    }

    private Pane localizarContenedor(Node nodo) {
        Node actual = nodo;
        while (actual != null) {
            if (actual instanceof Pane pane && "centerArea".equals(pane.getId())) {
                return pane;
            }
            actual = actual.getParent();
        }

        if (nodo != null && nodo.getScene() != null) {
            Parent root = nodo.getScene().getRoot();
            if (root != null) {
                Node encontrado = root.lookup("#centerArea");
                if (encontrado instanceof Pane pane) {
                    return pane;
                }
            }
        }
        return null;
    }

    private void mostrarError(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Navegación a Productos");
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}