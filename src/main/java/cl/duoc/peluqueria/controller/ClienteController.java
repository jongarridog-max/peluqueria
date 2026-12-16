package cl.duoc.peluqueria.controller;

import cl.duoc.peluqueria.dao.ClienteDAO;
import cl.duoc.peluqueria.dao.ClienteDaoMySql;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Cliente;
import cl.duoc.peluqueria.util.Mensajes;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class ClienteController {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<String> MOTIVOS_ELIMINACION = List.of(
            "Por cancelación de hora",
            "No confirmó hora",
            "No se presentó"
    );

    private final ClienteDAO dao = new ClienteDaoMySql();
    private final ObservableList<Cliente> datos = FXCollections.observableArrayList();
    private Cliente enEdicion;

    @FXML private TextField txtRut;
    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtCorreo;
    @FXML private TextArea txtObservaciones;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;
    @FXML private Label lblMensaje;
    @FXML private TextField txtBuscar;
    @FXML private TableView<Cliente> tabla;
    @FXML private TableColumn<Cliente, Integer> colId;
    @FXML private TableColumn<Cliente, String> colRut;
    @FXML private TableColumn<Cliente, String> colNombre;
    @FXML private TableColumn<Cliente, String> colTelefono;
    @FXML private TableColumn<Cliente, String> colCorreo;
    @FXML private TableColumn<Cliente, String> colObservaciones;
    @FXML private TableColumn<Cliente, String> colRegistro;

    @FXML
    private void initialize() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colRut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRut()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompleto()));
        colTelefono.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTelefono()));
        colCorreo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCorreo()));
        colObservaciones.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getObservaciones() != null ? c.getValue().getObservaciones() : ""));
        colRegistro.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getFechaRegistro() != null ? FMT_FECHA.format(c.getValue().getFechaRegistro()) : ""));
        tabla.setPlaceholder(new Label("No hay clientes para mostrar."));

        FilteredList<Cliente> filtrados = new FilteredList<>(datos, c -> true);
        txtBuscar.textProperty().addListener((obs, ant, texto) -> {
            String t = (texto == null) ? "" : texto.trim().toLowerCase();
            filtrados.setPredicate(c -> t.isEmpty()
                    || c.getNombreCompleto().toLowerCase().contains(t)
                    || c.getRut().toLowerCase().contains(t));
        });
        tabla.setItems(filtrados);

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, ant, actual) -> {
            if (actual != null) {
                cargarEnFormulario(actual);
            }
        });

        limpiarFormulario();
        cargarTabla();
    }

    public void refrescar() {
        cargarTabla();
    }

    @FXML
    private void onGuardar() {
        Cliente cliente;
        try {
            cliente = leerFormulario();
        } catch (IllegalArgumentException e) {
            Mensajes.error(lblMensaje, e.getMessage());
            return;
        }
        try {
            boolean esNuevo = (enEdicion == null);
            if (esNuevo) {
                dao.insertar(cliente);
            } else {
                cliente.setId(enEdicion.getId());
                cliente.setFechaRegistro(enEdicion.getFechaRegistro());
                dao.actualizar(cliente);
            }
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Cliente " + cliente.getNombreCompleto()
                    + (esNuevo ? " registrado" : " actualizado") + " correctamente.");
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    @FXML
    private void onCancelar() {
        limpiarFormulario();
        Mensajes.info(lblMensaje, "Edición cancelada.");
    }

    @FXML
    private void onActualizar() {
        refrescar();
        Mensajes.info(lblMensaje, "Lista de clientes actualizada.");
    }

    @FXML
    private void onEliminar() {
        Cliente sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona un cliente de la tabla para eliminar.");
            return;
        }
        Optional<String> motivoOpt = Mensajes.elegirMotivo(
                "Motivo de eliminación",
                "Selecciona el motivo para eliminar a " + sel.getNombreCompleto() + ":",
                MOTIVOS_ELIMINACION);
        if (motivoOpt.isEmpty()) {
            Mensajes.info(lblMensaje, "Eliminación cancelada.");
            return;
        }
        String motivo = motivoOpt.get();
        try {
            dao.eliminar(sel.getId());
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Cliente " + sel.getNombreCompleto() + " eliminado (" + motivo + ").");
        } catch (PersistenciaException e) {
            if (e.getMessage() != null && e.getMessage().contains("en uso")) {
                if (Mensajes.confirmar("El cliente " + sel.getNombreCompleto()
                        + " tiene citas asociadas.\n¿Deseas eliminarlo junto con sus citas? (Motivo: " + motivo + ")")) {
                    try {
                        dao.eliminarConCitas(sel.getId());
                        cargarTabla();
                        limpiarFormulario();
                        Mensajes.exito(lblMensaje, "Cliente " + sel.getNombreCompleto()
                                + " y sus citas fueron eliminados (" + motivo + ").");
                    } catch (PersistenciaException ex) {
                        Mensajes.error(lblMensaje, ex.getMessage());
                    }
                } else {
                    Mensajes.info(lblMensaje, "Eliminación cancelada.");
                }
            } else {
                Mensajes.error(lblMensaje, e.getMessage());
            }
        }
    }

    // ------------------------------------------------------------ apoyo

    private void cargarTabla() {
        try {
            datos.setAll(dao.listar());
            tabla.refresh();
        } catch (PersistenciaException e) {
            datos.clear();
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private Cliente leerFormulario() {
        Cliente c = new Cliente(
                txtRut.getText(),
                txtNombre.getText(),
                txtApellido.getText(),
                txtTelefono.getText(),
                txtCorreo.getText());
        c.setObservaciones(txtObservaciones.getText());
        return c;
    }

    private void cargarEnFormulario(Cliente c) {
        enEdicion = c;
        txtRut.setText(c.getRut());
        txtNombre.setText(c.getNombre());
        txtApellido.setText(c.getApellido());
        txtTelefono.setText(c.getTelefono());
        txtCorreo.setText(c.getCorreo());
        txtObservaciones.setText(c.getObservaciones() != null ? c.getObservaciones() : "");
        btnGuardar.setText("Guardar cambios");
        btnCancelar.setDisable(false);
        Mensajes.info(lblMensaje, "Editando a " + c.getNombreCompleto() + ". Modifica los datos y presiona Guardar cambios.");
    }

    private void limpiarFormulario() {
        enEdicion = null;
        txtRut.clear();
        txtNombre.clear();
        txtApellido.clear();
        txtTelefono.setText("+569");
        txtCorreo.clear();
        txtObservaciones.clear();
        btnGuardar.setText("Registrar");
        btnCancelar.setDisable(true);
        tabla.getSelectionModel().clearSelection();
    }
}
