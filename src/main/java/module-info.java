module EvaPV {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires java.desktop;
    requires jasperreports;

    opens Estructura to javafx.fxml;
    opens Estructura.Controller to javafx.fxml;
    opens Estructura.Model to javafx.base;

    exports Estructura;
    exports Estructura.Controller;
    exports Estructura.Model;
    exports Estructura.Servicios;
    opens Estructura.Servicios to javafx.base;
}