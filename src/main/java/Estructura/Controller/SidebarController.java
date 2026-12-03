package Estructura.Controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import java.net.URL;
import java.util.ResourceBundle;

public class SidebarController implements Initializable {

    @FXML private VBox sideBar;
    @FXML private Button btnToggleMenu;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (btnToggleMenu != null && sideBar != null) {
            btnToggleMenu.setOnAction(e -> {
                boolean visible = !sideBar.isManaged();
                sideBar.setManaged(visible);
                sideBar.setVisible(visible);
            });
        }
    }
}