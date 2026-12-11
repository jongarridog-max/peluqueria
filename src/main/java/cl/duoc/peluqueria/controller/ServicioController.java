package cl.duoc.peluqueria.controller;

import cl.duoc.peluqueria.dao.EstilistaDAO;
import cl.duoc.peluqueria.dao.EstilistaDaoMySql;
import cl.duoc.peluqueria.dao.ServicioDAO;
import cl.duoc.peluqueria.dao.ServicioDaoMySql;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.CategoriaServicio;
import cl.duoc.peluqueria.model.Estilista;
import cl.duoc.peluqueria.model.Servicio;
import cl.duoc.peluqueria.util.Entradas;
import cl.duoc.peluqueria.util.Mensajes;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class ServicioController {

    private final ServicioDAO dao = new ServicioDaoMySql();
    private final EstilistaDAO estilistaDao = new EstilistaDaoMySql();
    private final ObservableList<Servicio> datos = FXCollections.observableArrayList();
    private final Map<Integer, CheckBox> checksEstilistas = new HashMap<>();
    private Map<Integer, String> resumenEstilistas = Map.of();
    private List<Estilista> estilistasActivos = List.of();
    private Servicio enEdicion;  // null = se está registrando uno nuevo

    @FXML private TextField txtNombre;
    @FXML private ComboBox<CategoriaServicio> cbCategoria;
    @FXML private TextField txtPrecio;
    @FXML private TextField txtDuracion;
    @FXML private CheckBox chkActivo;
    @FXML private VBox boxEstilistas;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;
    @FXML private Label lblMensaje;
    @FXML private TextField txtBuscar;
    @FXML private TableView<Servicio> tabla;
    @FXML private TableColumn<Servicio, Integer> colId;
    @FXML private TableColumn<Servicio, String> colNombre;
    @FXML private TableColumn<Servicio, String> colCategoria;
    @FXML private TableColumn<Servicio, String> colPrecio;
    @FXML private TableColumn<Servicio, String> colDuracion;
    @FXML private TableColumn<Servicio, String> colEstilistas;
    @FXML private TableColumn<Servicio, String> colActivo;

    @FXML
    private void initialize() {
        cbCategoria.setItems(FXCollections.observableArrayList(CategoriaServicio.values()));
        cbCategoria.valueProperty().addListener((obs, ant, categoria) -> {
            // Al crear uno nuevo, pre-marca estilistas afines a la categoría como sugerencia editable
            if (enEdicion == null && categoria != null) {
                for (Estilista e : estilistasActivos) {
                    CheckBox chk = checksEstilistas.get(e.getId());
                    if (chk != null) {
                        chk.setSelected(e.getEspecialidad().puedeAtender(categoria));
                    }
                }
            }
        });

        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombre()));
        colCategoria.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoria().toString()));
        colPrecio.setCellValueFactory(c -> new SimpleStringProperty(formatearPesos(c.getValue().getPrecio())));
        colDuracion.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDuracionMin() + " min"));
        colEstilistas.setCellValueFactory(c -> new SimpleStringProperty(
                resumenEstilistas.getOrDefault(c.getValue().getId(), "Sin asignar")));
        colActivo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActivo() ? "Sí" : "No"));
        tabla.setPlaceholder(new Label("No hay servicios para mostrar."));

        FilteredList<Servicio> filtrados = new FilteredList<>(datos, s -> true);
        txtBuscar.textProperty().addListener((obs, anterior, texto) -> {
            String t = (texto == null) ? "" : texto.trim().toLowerCase();
            filtrados.setPredicate(s -> t.isEmpty() || s.getNombre().toLowerCase().contains(t));
        });
        tabla.setItems(filtrados);

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, anterior, actual) -> {
            if (actual != null) {
                cargarEnFormulario(actual);
            }
        });

        cargarEstilistas();
        limpiarFormulario();
        cargarTabla();
    }

    /** Recarga estilistas y servicios (usado al presionar Actualizar o cambiar de pestaña). */
    public void refrescar() {
        cargarEstilistas();
        cargarTabla();
        if (enEdicion != null) {
            cargarChecksDeServicio(enEdicion.getId());
        }
    }

    @FXML
    private void onGuardar() {
        Servicio servicio;
        try {
            servicio = leerFormulario();
        } catch (IllegalArgumentException e) {
            Mensajes.error(lblMensaje, e.getMessage());
            return;
        }
        List<Integer> idsEstilistas = obtenerEstilistasSeleccionados();
        try {
            boolean esNuevo = (enEdicion == null);
            if (esNuevo) {
                dao.insertar(servicio);
            } else {
                servicio.setId(enEdicion.getId());
                dao.actualizar(servicio);
            }
            dao.guardarEstilistas(servicio.getId(), idsEstilistas);
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Servicio " + servicio.getNombre()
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
        Mensajes.info(lblMensaje, "Lista de servicios y estilistas actualizada.");
    }

    @FXML
    private void onEliminar() {
        Servicio seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Mensajes.error(lblMensaje, "Selecciona un servicio de la tabla para eliminar.");
            return;
        }
        if (!Mensajes.confirmar("¿Eliminar el servicio " + seleccionado.getNombre() + "? Esta acción no se puede deshacer.")) {
            Mensajes.info(lblMensaje, "Eliminación cancelada.");
            return;
        }
        try {
            dao.eliminar(seleccionado.getId());
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Servicio " + seleccionado.getNombre() + " eliminado correctamente.");
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    // ------------------------------------------------------------ apoyo

    private void cargarEstilistas() {
        try {
            estilistasActivos = estilistaDao.listarActivos();
            boxEstilistas.getChildren().clear();
            checksEstilistas.clear();
            for (Estilista e : estilistasActivos) {
                CheckBox chk = new CheckBox(e.getNombreCompleto() + " (" + e.getEspecialidad() + ")");
                checksEstilistas.put(e.getId(), chk);
                boxEstilistas.getChildren().add(chk);
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void cargarTabla() {
        try {
            resumenEstilistas = dao.listarResumenEstilistasPorServicio();
            datos.setAll(dao.listar());
            tabla.refresh();
        } catch (PersistenciaException e) {
            datos.clear();
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private Servicio leerFormulario() {
        CategoriaServicio categoria = cbCategoria.getValue();
        if (categoria == null) {
            throw new IllegalArgumentException("Selecciona una categoría.");
        }
        int precio = Entradas.entero(txtPrecio.getText(), "Precio: debe ser un número entero en pesos (sin puntos).");
        int duracion = Entradas.entero(txtDuracion.getText(), "Duración: debe ser un número entero de minutos.");
        Servicio servicio = new Servicio(txtNombre.getText(), categoria, precio, duracion);
        servicio.setActivo(chkActivo.isSelected());
        return servicio;
    }

    private List<Integer> obtenerEstilistasSeleccionados() {
        List<Integer> ids = new ArrayList<>();
        for (Map.Entry<Integer, CheckBox> entry : checksEstilistas.entrySet()) {
            if (entry.getValue().isSelected()) {
                ids.add(entry.getKey());
            }
        }
        return ids;
    }

    private void cargarEnFormulario(Servicio s) {
        enEdicion = s;
        txtNombre.setText(s.getNombre());
        cbCategoria.setValue(s.getCategoria());
        txtPrecio.setText(String.valueOf(s.getPrecio()));
        txtDuracion.setText(String.valueOf(s.getDuracionMin()));
        chkActivo.setSelected(s.isActivo());
        cargarChecksDeServicio(s.getId());
        btnGuardar.setText("Guardar cambios");
        btnCancelar.setDisable(false);
        Mensajes.info(lblMensaje, "Editando " + s.getNombre() + ". Modifica datos o estilistas y presiona Guardar cambios.");
    }

    private void cargarChecksDeServicio(int idServicio) {
        try {
            Set<Integer> asignados = new HashSet<>(dao.listarIdsEstilistas(idServicio));
            for (Map.Entry<Integer, CheckBox> entry : checksEstilistas.entrySet()) {
                entry.getValue().setSelected(asignados.contains(entry.getKey()));
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void limpiarFormulario() {
        enEdicion = null;
        txtNombre.clear();
        cbCategoria.setValue(null);
        txtPrecio.clear();
        txtDuracion.clear();
        chkActivo.setSelected(true);
        for (CheckBox chk : checksEstilistas.values()) {
            chk.setSelected(false);
        }
        btnGuardar.setText("Registrar");
        btnCancelar.setDisable(true);
        tabla.getSelectionModel().clearSelection();
    }

    private String formatearPesos(int monto) {
        return String.format(Locale.forLanguageTag("es-CL"), "$%,d", monto);
    }
}
