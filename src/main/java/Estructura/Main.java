package Estructura;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

public class  Main extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // Ajusta la ruta si tu ventana contenedora principal es otra (ej. /View/SidebarView.fxml)
            URL fxmlLocation = getClass().getResource("/View/HomeView.fxml");
            if (fxmlLocation == null) {
                throw new IllegalStateException("No se encontró /View/HomeView.fxml en resources.");
            }

            FXMLLoader loader = new FXMLLoader(fxmlLocation);
            Parent root = loader.load();

            Scene scene = new Scene(root, 1200, 720);
            primaryStage.setTitle("EvaPV - Punto de Venta");
            primaryStage.setScene(scene);
            primaryStage.setMinWidth(900);
            primaryStage.setMinHeight(600);
            primaryStage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}