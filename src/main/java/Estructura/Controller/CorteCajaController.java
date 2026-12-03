package Estructura.Controller;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

public class CorteCajaController implements Initializable {

    @FXML private Label lblFondoInicial;
    @FXML private Label lblTotalVentasCorte;
    @FXML private Label lblEfectivoEsperado;

    @FXML private TextField txtEfectivoContado;
    @FXML private TextField txtObservacionesCorte;
    @FXML private Button btnGenerarCorte;

    @FXML private TableView<?> tablaCortes;
    @FXML private TableColumn<?, ?> colCorteId;
    @FXML private TableColumn<?, ?> colCorteFecha;
    @FXML private TableColumn<?, ?> colCorteTotal;
    @FXML private TableColumn<?, ?> colCorteDiferencia;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        if (btnGenerarCorte != null) {
            btnGenerarCorte.setOnAction(e -> generarCorte());
        }
    }

    private void generarCorte() {
        // Lógica del corte de caja
    }
}