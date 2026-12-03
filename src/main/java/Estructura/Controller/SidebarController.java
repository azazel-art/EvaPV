package Estructura.Controller;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class SidebarController implements Initializable {

    private static final double ANCHO_EXPANDIDO = 190.0;
    private static final double ANCHO_COLAPSADO = 56.0;
    private static final String CLASE_ACTIVO = "sidebar-button-active";

    @FXML private VBox sideBar;
    @FXML private Button btnToggleMenu;

    @FXML private Button btnHome;
    @FXML private Button btnCorteC;
    @FXML private Button btnDevoluciones;
    @FXML private Button btnPuntoV;
    @FXML private Button btnInventarios;
    @FXML private Button btnGraficas;
    @FXML private Button btnMenu;
    @FXML private Button btnVentas;
    @FXML private Button btnProductos;

    private Cvprincipal principalController;
    private boolean expandida = true;
    private List<Button> botonesNav;
    private Map<String, Button> rutaABoton;
    private Button botonActivo;
    private Timeline animacionAncho;

    public void setPrincipalController(Cvprincipal principalController) {
        this.principalController = principalController;
    }

    public void setSidebarVisible(boolean visible) {
        if (sideBar != null) {
            sideBar.setManaged(visible);
            sideBar.setVisible(visible);
        }
    }

    public void marcarVistaActiva(String rutaFxml) {
        if (rutaABoton == null) return;
        Button objetivo = rutaABoton.get(rutaFxml);
        if (objetivo != null) {
            establecerBotonActivo(objetivo);
        }
    }

    private void establecerBotonActivo(Button nuevoActivo) {
        if (botonesNav != null) {
            for (Button btn : botonesNav) {
                if (btn != null) {
                    btn.getStyleClass().remove(CLASE_ACTIVO);
                }
            }
        }
        botonActivo = nuevoActivo;
        if (botonActivo != null && !botonActivo.getStyleClass().contains(CLASE_ACTIVO)) {
            botonActivo.getStyleClass().add(CLASE_ACTIVO);
        }
    }

    public void alternarTamanoSidebar() {
        expandida = !expandida;
        aplicarEstadoSidebar(expandida, true);
    }

    private void aplicarEstadoSidebar(boolean expandir, boolean animar) {
        if (sideBar == null) return;

        double anchoDestino = expandir ? ANCHO_EXPANDIDO : ANCHO_COLAPSADO;
        sideBar.setMinWidth(ANCHO_COLAPSADO);
        sideBar.setMaxWidth(ANCHO_EXPANDIDO);
        sideBar.setPadding(expandir
                ? new Insets(10.0, 10.0, 12.0, 10.0)
                : new Insets(10.0, 6.0, 12.0, 6.0));

        if (animacionAncho != null) {
            animacionAncho.stop();
        }

        if (animar) {
            animacionAncho = new Timeline(
                    new KeyFrame(Duration.millis(180),
                            new KeyValue(sideBar.prefWidthProperty(), anchoDestino))
            );
            animacionAncho.play();
        } else {
            sideBar.setPrefWidth(anchoDestino);
        }

        if (botonesNav != null) {
            for (Button btn : botonesNav) {
                if (btn == null) continue;
                if (expandir) {
                    btn.setContentDisplay(ContentDisplay.LEFT);
                    btn.setAlignment(Pos.CENTER_LEFT);
                    btn.setGraphicTextGap(14.0);
                } else {
                    btn.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                    btn.setAlignment(Pos.CENTER);
                    btn.setGraphicTextGap(0.0);
                }
            }
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        botonesNav = List.of(
                btnHome, btnCorteC, btnDevoluciones, btnPuntoV,
                btnInventarios, btnGraficas, btnMenu, btnVentas, btnProductos
        );

        rutaABoton = Map.of(
                "/View/HomeView.fxml", btnHome,
                "/View/CorteCajaView.fxml", btnCorteC,
                "/View/DevolucionesView.fxml", btnDevoluciones,
                "/View/PuntoVentaView.fxml", btnPuntoV,
                "/View/InventarioView.fxml", btnInventarios,
                "/View/GraficasView.fxml", btnGraficas,
                "/View/MenuView.fxml", btnMenu,
                "/View/VentasView.fxml", btnVentas,
                "/View/ProductosView.fxml", btnProductos
        );

        if (btnToggleMenu != null) {
            btnToggleMenu.setOnAction(e -> alternarTamanoSidebar());
        }

        rutaABoton.forEach(this::conectarNavegacion);

        aplicarEstadoSidebar(true, false);
        establecerBotonActivo(btnHome);
    }

    private void conectarNavegacion(String rutaFxml, Button boton) {
        if (boton != null) {
            boton.setOnAction(e -> {
                establecerBotonActivo(boton);
                if (principalController != null) {
                    principalController.cambiarVista(rutaFxml);
                }
            });
        }
    }
}