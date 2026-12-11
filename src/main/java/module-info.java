module cl.duoc.peluqueria {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    // FXML necesita acceso a los controladores para inyectar los campos @FXML
    opens cl.duoc.peluqueria.controller to javafx.fxml;
    // Por si alguna tabla usa PropertyValueFactory sobre el modelo
    opens cl.duoc.peluqueria.model to javafx.base;

    exports cl.duoc.peluqueria;
}
