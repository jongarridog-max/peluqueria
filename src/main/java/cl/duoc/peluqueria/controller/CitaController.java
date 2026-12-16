package cl.duoc.peluqueria.controller;

import cl.duoc.peluqueria.dao.CitaDAO;
import cl.duoc.peluqueria.dao.CitaDaoMySql;
import cl.duoc.peluqueria.dao.ClienteDAO;
import cl.duoc.peluqueria.dao.ClienteDaoMySql;
import cl.duoc.peluqueria.dao.EstilistaDAO;
import cl.duoc.peluqueria.dao.EstilistaDaoMySql;
import cl.duoc.peluqueria.dao.FeriadoDAO;
import cl.duoc.peluqueria.dao.FeriadoDaoMySql;
import cl.duoc.peluqueria.dao.HorarioDAO;
import cl.duoc.peluqueria.dao.HorarioDaoMySql;
import cl.duoc.peluqueria.dao.ProductoDAO;
import cl.duoc.peluqueria.dao.ProductoDaoMySql;
import cl.duoc.peluqueria.dao.ServicioDAO;
import cl.duoc.peluqueria.dao.ServicioDaoMySql;
import cl.duoc.peluqueria.exception.HorarioNoDisponibleException;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.exception.StockInsuficienteException;
import cl.duoc.peluqueria.model.Cita;
import cl.duoc.peluqueria.model.CitaProducto;
import cl.duoc.peluqueria.model.CitaResumen;
import cl.duoc.peluqueria.model.CitaServicio;
import cl.duoc.peluqueria.model.Cliente;
import cl.duoc.peluqueria.model.EstadoCita;
import cl.duoc.peluqueria.model.Estilista;
import cl.duoc.peluqueria.model.FeriadoBloqueado;
import cl.duoc.peluqueria.model.HorarioEstilista;
import cl.duoc.peluqueria.model.ItemCita;
import cl.duoc.peluqueria.model.Producto;
import cl.duoc.peluqueria.model.Servicio;
import cl.duoc.peluqueria.service.CitaService;
import cl.duoc.peluqueria.util.Entradas;
import cl.duoc.peluqueria.util.Mensajes;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class CitaController {

    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final int DIAS_DISPONIBILIDAD = 21;
    private static final List<String> MOTIVOS_BAJA_CITA = List.of(
            "Por cancelación de hora",
            "No confirmó hora",
            "No se presentó"
    );

    private final ClienteDAO clienteDao = new ClienteDaoMySql();
    private final EstilistaDAO estilistaDao = new EstilistaDaoMySql();
    private final ServicioDAO servicioDao = new ServicioDaoMySql();
    private final ProductoDAO productoDao = new ProductoDaoMySql();
    private final HorarioDAO horarioDao = new HorarioDaoMySql();
    private final FeriadoDAO feriadoDao = new FeriadoDaoMySql();
    private final CitaDAO citaDao = new CitaDaoMySql();
    private final CitaService citaService = new CitaService(citaDao, horarioDao, feriadoDao);

    private final ObservableList<Servicio> todosServicios = FXCollections.observableArrayList();
    private final ObservableList<ItemCita> itemsCita = FXCollections.observableArrayList();
    private final ObservableList<CitaResumen> agenda = FXCollections.observableArrayList();
    private final Set<Integer> serviciosAsignadosEstilista = new HashSet<>();

    private LocalDate filtroFechaActivo = null;  // null = próximas desde hoy
    private Runnable onIrAClientes;
    private Cita enEdicion;  // null = nueva cita; distinto de null = reprogramando

    @FXML private Label lblTituloForm;
    @FXML private Button btnAgendar;
    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private ComboBox<Estilista> cbEstilista;
    @FXML private Label lblHorarioEstilista;
    @FXML private DatePicker dpFecha;
    @FXML private ComboBox<LocalTime> cbHora;
    @FXML private ComboBox<Servicio> cbServicio;
    @FXML private CheckBox chkSoloCompatibles;
    @FXML private Label lblInfoServicio;
    @FXML private ComboBox<Producto> cbProducto;
    @FXML private TextField txtCantidad;
    @FXML private ListView<ItemCita> lvItems;
    @FXML private Label lblResumen;
    @FXML private Label lblMensaje;

    @FXML private DatePicker dpFiltroFecha;
    @FXML private TableView<CitaResumen> tabla;
    @FXML private TableColumn<CitaResumen, Integer> colId;
    @FXML private TableColumn<CitaResumen, String> colFechaHora;
    @FXML private TableColumn<CitaResumen, String> colCliente;
    @FXML private TableColumn<CitaResumen, String> colEstilista;
    @FXML private TableColumn<CitaResumen, String> colEstado;
    @FXML private TableColumn<CitaResumen, String> colTotal;

    @FXML
    private void initialize() {
        configurarCombos();
        configurarListaDetalle();
        configurarTablaAgenda();

        dpFecha.setValue(LocalDate.now().plusDays(1));
        dpFiltroFecha.setValue(LocalDate.now().plusDays(1));
        txtCantidad.setText("1");

        cbEstilista.valueProperty().addListener((obs, ant, act) -> {
            cargarServiciosAsignadosEstilista();
            actualizarServiciosDisponibles();
            actualizarHorarioEstilista();
        });
        dpFecha.valueProperty().addListener((obs, ant, act) -> actualizarHorarioEstilista());
        cbHora.valueProperty().addListener((obs, ant, act) -> actualizarResumen());
        chkSoloCompatibles.selectedProperty().addListener((obs, ant, act) -> actualizarServiciosDisponibles());
        cbServicio.valueProperty().addListener((obs, ant, act) -> actualizarInfoServicio(act));

        cargarCatalogos();
        cargarAgenda();
        actualizarResumen();
    }

    @FXML
    private void onAgregarServicio() {
        Servicio servicio = cbServicio.getValue();
        if (servicio == null) {
            Mensajes.error(lblMensaje, "Selecciona un servicio para agregar.");
            return;
        }
        Estilista estilista = cbEstilista.getValue();
        if (estilista != null && !serviciosAsignadosEstilista.contains(servicio.getId())) {
            Mensajes.error(lblMensaje, estilista.getNombreCompleto()
                    + " no tiene asignado el servicio " + servicio.getNombre() + ".");
            return;
        }
        boolean yaEsta = itemsCita.stream()
                .anyMatch(it -> it instanceof CitaServicio && it.getItem().getId() == servicio.getId());
        if (yaEsta) {
            Mensajes.error(lblMensaje, "Ese servicio ya fue agregado a la cita.");
            return;
        }
        itemsCita.add(new CitaServicio(servicio));
        actualizarResumen();
        Mensajes.info(lblMensaje, "Servicio agregado: " + servicio.getNombre()
                + " (" + servicio.getDuracionMin() + " min, " + formatearPesos(servicio.getPrecio()) + ").");
    }

    @FXML
    private void onAgregarProducto() {
        Producto producto = cbProducto.getValue();
        if (producto == null) {
            Mensajes.error(lblMensaje, "Selecciona un producto para agregar.");
            return;
        }
        int cantidad;
        try {
            cantidad = Entradas.entero(txtCantidad.getText(), "La cantidad debe ser un número entero mayor que cero.");
            if (cantidad <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }
        } catch (IllegalArgumentException e) {
            Mensajes.error(lblMensaje, e.getMessage());
            return;
        }
        itemsCita.add(new CitaProducto(producto, cantidad));
        actualizarResumen();
        Mensajes.info(lblMensaje, "Producto agregado: " + producto.getNombre() + " x" + cantidad + ".");
    }

    @FXML
    private void onQuitarItem() {
        ItemCita seleccionado = lvItems.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            Mensajes.error(lblMensaje, "Selecciona un ítem del detalle para quitar.");
            return;
        }
        itemsCita.remove(seleccionado);
        actualizarResumen();
    }

    @FXML
    private void onAgendar() {
        Cliente cliente = cbCliente.getValue();
        Estilista estilista = cbEstilista.getValue();
        LocalDate fecha = dpFecha.getValue();
        LocalTime hora = cbHora.getValue();

        if (fecha == null || hora == null) {
            Mensajes.error(lblMensaje, "Selecciona la fecha y la hora de la cita.");
            return;
        }

        Cita cita;
        boolean editando = (enEdicion != null);
        try {
            cita = new Cita(cliente, estilista, LocalDateTime.of(fecha, hora));
            for (ItemCita item : itemsCita) {
                if (item instanceof CitaServicio cs) {
                    Servicio s = (Servicio) cs.getItem();
                    if (!serviciosAsignadosEstilista.contains(s.getId())) {
                        throw new IllegalArgumentException(estilista.getNombreCompleto()
                                + " no tiene asignado el servicio " + s.getNombre() + ".");
                    }
                    cita.agregarServicioAsignado(s);
                } else if (item instanceof CitaProducto cp) {
                    cita.agregarProducto((Producto) cp.getItem(), cp.getCantidad());
                }
            }
            if (editando) {
                cita.setId(enEdicion.getId());
                cita.setEstado(enEdicion.getEstado());
                citaService.reprogramar(cita);
            } else {
                citaService.agendar(cita);
            }
        } catch (IllegalArgumentException | HorarioNoDisponibleException | PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
            return;
        }

        salirModoEdicion();
        itemsCita.clear();
        actualizarResumen();
        cargarAgenda();
        Mensajes.exito(lblMensaje, "Cita #" + cita.getId()
                + (editando ? " modificada" : " agendada")
                + " para " + cliente.getNombreCompleto()
                + " con " + estilista.getNombreCompleto()
                + " (" + FMT_FECHA_HORA.format(cita.getInicio()) + ").");
    }

    @FXML
    private void onModificarCita() {
        CitaResumen sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona una cita de la agenda para modificar.");
            return;
        }
        if (!sel.estado().ocupaAgenda() || sel.estado() == EstadoCita.ATENDIDA) {
            Mensajes.error(lblMensaje, "Solo se pueden modificar citas pendientes o confirmadas.");
            return;
        }
        try {
            Optional<Cita> opt = citaDao.buscarPorId(sel.idCita());
            if (opt.isEmpty()) {
                Mensajes.error(lblMensaje, "No se encontró la cita #" + sel.idCita() + ".");
                return;
            }
            Cita c = opt.get();
            enEdicion = c;
            cbCliente.getItems().stream()
                    .filter(cl -> cl.getId() == c.getCliente().getId())
                    .findFirst().ifPresent(cbCliente::setValue);
            cbEstilista.getItems().stream()
                    .filter(e -> e.getId() == c.getEstilista().getId())
                    .findFirst().ifPresent(cbEstilista::setValue);
            dpFecha.setValue(c.getInicio().toLocalDate());
            cbHora.setValue(c.getInicio().toLocalTime());
            itemsCita.setAll(c.getItems());
            lblTituloForm.setText("Modificar cita #" + c.getId());
            btnAgendar.setText("Guardar cambios");
            actualizarHorarioEstilista();
            actualizarResumen();
            int duracion = itemsCita.stream().mapToInt(ItemCita::getDuracionMin).sum();
            Optional<LocalDateTime> elegido = mostrarVentanaDisponibilidad(c.getEstilista(), duracion, c.getId());
            if (elegido.isPresent()) {
                aplicarHorarioSeleccionado(elegido.get());
                Mensajes.info(lblMensaje, "Nueva fecha seleccionada: " + FMT_FECHA_HORA.format(elegido.get())
                        + ". Presiona 'Guardar cambios' para confirmar la modificación.");
                btnAgendar.requestFocus();
            } else {
                Mensajes.info(lblMensaje, "Modificando cita #" + c.getId()
                        + ". Cambia fecha, hora, estilista o ítems y presiona 'Guardar cambios'.");
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    @FXML
    private void onVerDisponibilidad() {
        Estilista estilista = cbEstilista.getValue();
        if (estilista == null) {
            Mensajes.error(lblMensaje, "Selecciona primero un estilista para ver su disponibilidad.");
            return;
        }
        int duracion = itemsCita.stream().mapToInt(ItemCita::getDuracionMin).sum();
        int idExcluir = enEdicion != null ? enEdicion.getId() : 0;
        try {
            Optional<LocalDateTime> elegido = mostrarVentanaDisponibilidad(estilista, duracion, idExcluir);
            if (elegido.isPresent()) {
                aplicarHorarioSeleccionado(elegido.get());
                String accion = enEdicion != null ? "Guardar cambios" : "Agendar cita";
                Mensajes.info(lblMensaje, "Horario seleccionado: " + FMT_FECHA_HORA.format(elegido.get())
                        + ". Presiona '" + accion + "' para confirmar.");
                btnAgendar.requestFocus();
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void aplicarHorarioSeleccionado(LocalDateTime fechaHora) {
        dpFecha.setValue(fechaHora.toLocalDate());
        LocalTime hora = fechaHora.toLocalTime();
        if (!cbHora.getItems().contains(hora)) {
            cbHora.getItems().add(hora);
        }
        cbHora.setValue(hora);
        actualizarHorarioEstilista();
        actualizarResumen();
    }

    private Optional<LocalDateTime> mostrarVentanaDisponibilidad(
            Estilista estilista, int duracionMin, int idCitaExcluir) throws PersistenciaException {
        int duracion = Math.max(15, duracionMin);
        Map<LocalDate, List<LocalTime>> disponibilidad = citaService.obtenerDisponibilidad(
                estilista.getId(), duracion, DIAS_DISPONIBILIDAD, idCitaExcluir);

        if (disponibilidad.isEmpty()) {
            Mensajes.error(lblMensaje, estilista.getNombreCompleto()
                    + " no tiene días ni horas disponibles en los próximos " + DIAS_DISPONIBILIDAD + " días.");
            return Optional.empty();
        }

        Dialog<LocalDateTime> dialogo = new Dialog<>();
        dialogo.setTitle("Disponibilidad de " + estilista.getNombreCompleto());
        if (tabla.getScene() != null) {
            dialogo.initOwner(tabla.getScene().getWindow());
            dialogo.getDialogPane().getStylesheets().addAll(tabla.getScene().getStylesheets());
        }

        ButtonType btnElegir = new ButtonType("Seleccionar horario", ButtonBar.ButtonData.OK_DONE);
        dialogo.getDialogPane().getButtonTypes().addAll(btnElegir, ButtonType.CANCEL);

        Label lblCabecera = new Label("Estilista: " + estilista.getNombreCompleto()
                + "  |  Duración estimada: " + duracion + " min");
        lblCabecera.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        Label lblSub = new Label("Elige un día disponible a la izquierda y luego una hora libre a la derecha:");
        lblSub.setStyle("-fx-text-fill: #665B56; -fx-font-size: 12px;");

        ListView<LocalDate> lvDias = new ListView<>(FXCollections.observableArrayList(disponibilidad.keySet()));
        lvDias.setPrefWidth(250);
        lvDias.setPrefHeight(270);
        lvDias.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LocalDate fecha, boolean empty) {
                super.updateItem(fecha, empty);
                if (empty || fecha == null) {
                    setText(null);
                } else {
                    int libres = disponibilidad.getOrDefault(fecha, List.of()).size();
                    setText(abreviarDia(fecha.getDayOfWeek()) + " " + FMT_FECHA.format(fecha)
                            + "  (" + libres + " horas libres)");
                }
            }
        });

        ListView<LocalTime> lvHoras = new ListView<>();
        lvHoras.setPrefWidth(210);
        lvHoras.setPrefHeight(270);
        lvHoras.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(LocalTime hora, boolean empty) {
                super.updateItem(hora, empty);
                if (empty || hora == null) {
                    setText(null);
                } else {
                    setText(FMT_HORA.format(hora) + " a " + FMT_HORA.format(hora.plusMinutes(duracion)));
                }
            }
        });

        Button okButton = (Button) dialogo.getDialogPane().lookupButton(btnElegir);
        okButton.setDefaultButton(true);
        Runnable actualizarOk = () -> okButton.setDisable(
                lvDias.getSelectionModel().getSelectedItem() == null
                        || lvHoras.getSelectionModel().getSelectedItem() == null);

        lvDias.getSelectionModel().selectedItemProperty().addListener((obs, ant, fecha) -> {
            if (fecha != null) {
                List<LocalTime> horas = disponibilidad.getOrDefault(fecha, List.of());
                lvHoras.setItems(FXCollections.observableArrayList(horas));
                if (!horas.isEmpty()) {
                    lvHoras.getSelectionModel().selectFirst();
                }
            } else {
                lvHoras.getItems().clear();
            }
            actualizarOk.run();
        });
        lvHoras.getSelectionModel().selectedItemProperty().addListener((obs, ant, act) -> actualizarOk.run());

        // Doble clic en una hora confirma directamente
        lvHoras.setOnMouseClicked(ev -> {
            if (ev.getClickCount() == 2
                    && lvDias.getSelectionModel().getSelectedItem() != null
                    && lvHoras.getSelectionModel().getSelectedItem() != null) {
                dialogo.setResult(LocalDateTime.of(
                        lvDias.getSelectionModel().getSelectedItem(),
                        lvHoras.getSelectionModel().getSelectedItem()));
                dialogo.close();
            }
        });

        lvDias.getSelectionModel().selectFirst();
        actualizarOk.run();

        VBox colDias = new VBox(6, new Label("Días disponibles"), lvDias);
        VBox colHoras = new VBox(6, new Label("Horas libres"), lvHoras);
        HBox.setHgrow(colDias, Priority.ALWAYS);
        HBox.setHgrow(colHoras, Priority.ALWAYS);
        HBox columnas = new HBox(14, colDias, colHoras);

        VBox contenido = new VBox(10, lblCabecera, lblSub, columnas);
        contenido.setPadding(new Insets(12, 14, 8, 14));
        dialogo.getDialogPane().setContent(contenido);

        dialogo.setResultConverter(btn -> {
            if (btn == btnElegir) {
                LocalDate d = lvDias.getSelectionModel().getSelectedItem();
                LocalTime h = lvHoras.getSelectionModel().getSelectedItem();
                if (d != null && h != null) {
                    return LocalDateTime.of(d, h);
                }
            }
            return null;
        });

        return dialogo.showAndWait();
    }

    @FXML
    private void onLimpiar() {
        salirModoEdicion();
        itemsCita.clear();
        cbServicio.setValue(null);
        cbProducto.setValue(null);
        txtCantidad.setText("1");
        actualizarResumen();
        Mensajes.info(lblMensaje, "Formulario limpiado.");
    }

    private void salirModoEdicion() {
        enEdicion = null;
        lblTituloForm.setText("Agendar nueva cita");
        btnAgendar.setText("Agendar cita");
    }

    @FXML
    private void onFiltrarFecha() {
        if (dpFiltroFecha.getValue() == null) {
            Mensajes.error(lblMensaje, "Elige una fecha para filtrar.");
            return;
        }
        filtroFechaActivo = dpFiltroFecha.getValue();
        cargarAgenda();
    }

    @FXML
    private void onVerProximas() {
        filtroFechaActivo = null;
        cargarAgenda();
    }

    public void refrescar() {
        cargarCatalogos();
        cargarAgenda();
    }

    @FXML
    private void onActualizar() {
        refrescar();
    }

    @FXML
    private void onConfirmar() {
        cambiarEstadoSeleccionado(EstadoCita.CONFIRMADA);
    }

    @FXML
    private void onMarcarAtendida() {
        cambiarEstadoSeleccionado(EstadoCita.ATENDIDA);
    }

    public void setOnIrAClientes(Runnable onIrAClientes) {
        this.onIrAClientes = onIrAClientes;
    }

    @FXML
    private void onNuevoCliente() {
        if (onIrAClientes != null) {
            onIrAClientes.run();
        }
    }

    @FXML
    private void onCancelarCita() {
        CitaResumen sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona una cita de la agenda.");
            return;
        }
        Optional<String> motivoOpt = Mensajes.elegirMotivo(
                "Motivo de cancelación",
                "¿Por qué se anula la cita #" + sel.idCita() + " de " + sel.cliente() + "?",
                MOTIVOS_BAJA_CITA);
        if (motivoOpt.isEmpty()) {
            return;
        }
        String motivo = motivoOpt.get();
        EstadoCita nuevo = "No se presentó".equals(motivo) ? EstadoCita.NO_ASISTIO : EstadoCita.CANCELADA;
        try {
            citaDao.cambiarEstado(sel.idCita(), nuevo);
            cargarAgenda();
            Mensajes.exito(lblMensaje, "Cita #" + sel.idCita() + " marcada como " + nuevo + " (" + motivo + ").");
        } catch (PersistenciaException | StockInsuficienteException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    @FXML
    private void onEliminarCita() {
        CitaResumen sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona una cita de la agenda para eliminar.");
            return;
        }
        Optional<String> motivoOpt = Mensajes.elegirMotivo(
                "Motivo de eliminación",
                "¿Por qué se elimina la cita #" + sel.idCita() + " de " + sel.cliente() + "?",
                MOTIVOS_BAJA_CITA);
        if (motivoOpt.isEmpty()) {
            return;
        }
        String motivo = motivoOpt.get();
        try {
            citaDao.eliminar(sel.idCita());
            cargarAgenda();
            Mensajes.exito(lblMensaje, "Cita #" + sel.idCita() + " eliminada (" + motivo + ").");
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    // ------------------------------------------------------------ apoyo

    private void configurarCombos() {
        cbCliente.setConverter(new StringConverter<>() {
            @Override public String toString(Cliente c) {
                return c == null ? null : c.getNombreCompleto() + " (" + c.getRut() + ")";
            }
            @Override public Cliente fromString(String s) { return null; }
        });

        cbEstilista.setConverter(new StringConverter<>() {
            @Override public String toString(Estilista e) {
                return e == null ? null : e.getNombreCompleto() + " — " + e.getEspecialidad();
            }
            @Override public Estilista fromString(String s) { return null; }
        });

        cbServicio.setConverter(new StringConverter<>() {
            @Override public String toString(Servicio s) {
                return s == null ? null : s.getNombre() + " (" + s.getDuracionMin() + " min · "
                        + formatearPesos(s.getPrecio()) + ")";
            }
            @Override public Servicio fromString(String s) { return null; }
        });

        cbProducto.setConverter(new StringConverter<>() {
            @Override public String toString(Producto p) {
                return p == null ? null : p.getNombre() + " · " + formatearPesos(p.getPrecio())
                        + " (stock: " + p.getStock() + ")";
            }
            @Override public Producto fromString(String s) { return null; }
        });

        ObservableList<LocalTime> bloques = FXCollections.observableArrayList();
        for (int h = 9; h <= 20; h++) {
            for (int m = 0; m < 60; m += 15) {
                if (h == 20 && m > 0) break;
                bloques.add(LocalTime.of(h, m));
            }
        }
        cbHora.setItems(bloques);
        cbHora.setValue(LocalTime.of(10, 0));
    }

    private void configurarListaDetalle() {
        lvItems.setItems(itemsCita);
        lvItems.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ItemCita item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else if (item instanceof CitaServicio cs) {
                    setText("[Servicio] " + cs.getItem().getNombre() + " — " + cs.getDuracionMin()
                            + " min — " + formatearPesos(cs.getSubtotal()));
                } else if (item instanceof CitaProducto cp) {
                    setText("[Producto] " + cp.getItem().getNombre() + " x" + cp.getCantidad()
                            + " — " + formatearPesos(cp.getSubtotal()));
                }
            }
        });
    }

    private void configurarTablaAgenda() {
        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().idCita()));
        colFechaHora.setCellValueFactory(c -> new SimpleStringProperty(
                FMT_FECHA_HORA.format(c.getValue().inicio()) + " - " + FMT_HORA.format(c.getValue().fin())));
        colCliente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().cliente()));
        colEstilista.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().estilista()));
        colEstado.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().estado().toString()));
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(formatearPesos(c.getValue().total())));
        tabla.setPlaceholder(new Label("No hay citas para mostrar."));
        tabla.setItems(agenda);
    }

    private void cargarCatalogos() {
        try {
            Cliente clientePrevio = cbCliente.getValue();
            Estilista estilistaPrevio = cbEstilista.getValue();

            List<Cliente> clientes = clienteDao.listar();
            cbCliente.setItems(FXCollections.observableArrayList(clientes));
            if (clientePrevio != null) {
                clientes.stream().filter(c -> c.getId() == clientePrevio.getId()).findFirst()
                        .ifPresent(cbCliente::setValue);
            }
            if (cbCliente.getValue() == null && !clientes.isEmpty()) {
                cbCliente.getSelectionModel().selectFirst();
            }

            List<Estilista> estilistas = estilistaDao.listarActivos();
            cbEstilista.setItems(FXCollections.observableArrayList(estilistas));
            if (estilistaPrevio != null) {
                estilistas.stream().filter(e -> e.getId() == estilistaPrevio.getId()).findFirst()
                        .ifPresent(cbEstilista::setValue);
            }
            if (cbEstilista.getValue() == null && !estilistas.isEmpty()) {
                cbEstilista.getSelectionModel().selectFirst();
            }

            todosServicios.setAll(servicioDao.listarActivos());
            cbProducto.setItems(FXCollections.observableArrayList(productoDao.listarConStock()));

            cargarServiciosAsignadosEstilista();
            actualizarServiciosDisponibles();
            actualizarHorarioEstilista();
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void cargarServiciosAsignadosEstilista() {
        serviciosAsignadosEstilista.clear();
        Estilista estilista = cbEstilista.getValue();
        if (estilista == null) {
            return;
        }
        try {
            serviciosAsignadosEstilista.addAll(estilistaDao.listarIdsServicios(estilista.getId()));
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void actualizarServiciosDisponibles() {
        Estilista estilista = cbEstilista.getValue();
        boolean filtrar = chkSoloCompatibles.isSelected() && estilista != null;
        List<Servicio> visibles = todosServicios.stream()
                .filter(s -> !filtrar || serviciosAsignadosEstilista.contains(s.getId()))
                .toList();
        Servicio previo = cbServicio.getValue();
        cbServicio.setItems(FXCollections.observableArrayList(visibles));
        if (previo != null && visibles.stream().anyMatch(s -> s.getId() == previo.getId())) {
            cbServicio.setValue(previo);
        } else if (!visibles.isEmpty()) {
            cbServicio.getSelectionModel().selectFirst();
        } else {
            cbServicio.setValue(null);
        }
        actualizarInfoServicio(cbServicio.getValue());
    }

    private void actualizarInfoServicio(Servicio s) {
        if (s == null) {
            lblInfoServicio.setText("Selecciona un servicio para ver su duración y precio.");
        } else {
            lblInfoServicio.setText("Categoría: " + s.getCategoria()
                    + "  |  Duración por defecto: " + s.getDuracionMin() + " min"
                    + "  |  Precio: " + formatearPesos(s.getPrecio()));
        }
    }

    private void actualizarHorarioEstilista() {
        Estilista e = cbEstilista.getValue();
        LocalDate fecha = dpFecha.getValue();
        if (e == null || fecha == null) {
            lblHorarioEstilista.setText("");
            return;
        }
        try {
            Optional<FeriadoBloqueado> feriado = feriadoDao.buscarPorFecha(fecha);
            if (feriado.isPresent()) {
                lblHorarioEstilista.setStyle("-fx-text-fill: #b71c1c; -fx-font-weight: bold; -fx-font-size: 11px;");
                lblHorarioEstilista.setText("DÍA BLOQUEADO (" + feriado.get().motivo() + "): no se atiende ese día.");
                return;
            }
            lblHorarioEstilista.setStyle("-fx-text-fill: #555555; -fx-font-size: 11px;");
            List<HorarioEstilista> todos = horarioDao.listarPorEstilista(e.getId());
            String diasDisp = todos.isEmpty()
                    ? "sin días configurados"
                    : todos.stream().map(h -> abreviarDia(h.dia())).collect(Collectors.joining(", "));
            Optional<HorarioEstilista> delDia = todos.stream()
                    .filter(h -> h.dia() == fecha.getDayOfWeek())
                    .findFirst();
            if (delDia.isPresent()) {
                lblHorarioEstilista.setText("Horario ese día: " + FMT_HORA.format(delDia.get().inicio())
                        + " a " + FMT_HORA.format(delDia.get().fin())
                        + "  |  Días disponibles: " + diasDisp);
            } else {
                lblHorarioEstilista.setText("No trabaja ese día.  |  Días disponibles: " + diasDisp);
            }
        } catch (PersistenciaException ex) {
            lblHorarioEstilista.setText("");
        }
    }

    private String abreviarDia(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "Lun";
            case TUESDAY -> "Mar";
            case WEDNESDAY -> "Mié";
            case THURSDAY -> "Jue";
            case FRIDAY -> "Vie";
            case SATURDAY -> "Sáb";
            case SUNDAY -> "Dom";
        };
    }

    private void actualizarResumen() {
        int duracion = itemsCita.stream().mapToInt(ItemCita::getDuracionMin).sum();
        int total = itemsCita.stream().mapToInt(ItemCita::getSubtotal).sum();
        LocalTime inicio = cbHora.getValue();
        String rango = (inicio != null && duracion > 0)
                ? " (" + FMT_HORA.format(inicio) + " a " + FMT_HORA.format(inicio.plusMinutes(duracion)) + ")"
                : "";
        lblResumen.setText("Duración total: " + duracion + " min" + rango + "  |  Total: " + formatearPesos(total));
    }

    private void cargarAgenda() {
        try {
            if (filtroFechaActivo == null) {
                agenda.setAll(citaDao.listarDesde(LocalDate.now()));
            } else {
                agenda.setAll(citaDao.listarPorFecha(filtroFechaActivo));
            }
        } catch (PersistenciaException e) {
            agenda.clear();
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void cambiarEstadoSeleccionado(EstadoCita nuevo) {
        CitaResumen sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona una cita de la agenda.");
            return;
        }
        try {
            citaDao.cambiarEstado(sel.idCita(), nuevo);
            cargarCatalogos();  // actualiza stock visible si pasó a ATENDIDA
            cargarAgenda();
            Mensajes.exito(lblMensaje, "Cita #" + sel.idCita() + " actualizada a " + nuevo + ".");
        } catch (PersistenciaException | StockInsuficienteException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private String formatearPesos(int monto) {
        return String.format(Locale.forLanguageTag("es-CL"), "$%,d", monto);
    }
}
