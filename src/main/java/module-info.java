module EvaPV {
    requires javafx.controls;
    requires javafx.fxml;

    exports Estructura;
    opens Estructura to javafx.fxml;

    exports Estructura.Controller;
    opens Estructura.Controller to javafx.fxml;

    exports Estructura.Model;
    opens Estructura.Model to javafx.fxml, javafx.base;
}