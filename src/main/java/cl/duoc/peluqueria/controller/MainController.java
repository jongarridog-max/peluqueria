package cl.duoc.peluqueria.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;

public class MainController {

    @FXML private TabPane tabPane;
    @FXML private Tab tabCitas;
    @FXML private Tab tabClientes;
    @FXML private Tab tabServicios;
    @FXML private Tab tabEstilistas;

    @FXML private CitaController citaViewController;
    @FXML private ClienteController clienteViewController;
    @FXML private ServicioController servicioViewController;
    @FXML private EstilistaController estilistaViewController;

    @FXML
    private void initialize() {
        if (citaViewController != null) {
            citaViewController.setOnIrAClientes(() -> tabPane.getSelectionModel().select(tabClientes));
        }
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, ant, actual) -> {
            if (actual == tabCitas && citaViewController != null) {
                citaViewController.refrescar();
            } else if (actual == tabClientes && clienteViewController != null) {
                clienteViewController.refrescar();
            } else if (actual == tabServicios && servicioViewController != null) {
                servicioViewController.refrescar();
            } else if (actual == tabEstilistas && estilistaViewController != null) {
                estilistaViewController.refrescar();
            }
        });
    }
}
