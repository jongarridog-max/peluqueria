package cl.duoc.peluqueria.controller;

import cl.duoc.peluqueria.dao.EstilistaDAO;
import cl.duoc.peluqueria.dao.EstilistaDaoMySql;
import cl.duoc.peluqueria.dao.FeriadoDAO;
import cl.duoc.peluqueria.dao.FeriadoDaoMySql;
import cl.duoc.peluqueria.dao.HorarioDAO;
import cl.duoc.peluqueria.dao.HorarioDaoMySql;
import cl.duoc.peluqueria.dao.ServicioDAO;
import cl.duoc.peluqueria.dao.ServicioDaoMySql;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Especialidad;
import cl.duoc.peluqueria.model.Estilista;
import cl.duoc.peluqueria.model.FeriadoBloqueado;
import cl.duoc.peluqueria.model.HorarioEstilista;
import cl.duoc.peluqueria.model.Servicio;
import cl.duoc.peluqueria.util.Mensajes;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EstilistaController {

    private static final LocalTime INICIO_DEFECTO = LocalTime.of(10, 0);
    private static final LocalTime FIN_DEFECTO = LocalTime.of(19, 0);
    private static final DateTimeFormatter FMT_DIA_MES = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final EstilistaDAO dao = new EstilistaDaoMySql();
    private final ServicioDAO servicioDao = new ServicioDaoMySql();
    private final HorarioDAO horarioDao = new HorarioDaoMySql();
    private final FeriadoDAO feriadoDao = new FeriadoDaoMySql();
    private final ObservableList<Estilista> datos = FXCollections.observableArrayList();
    private final Map<Integer, CheckBox> checksServicios = new HashMap<>();
    private final Map<DayOfWeek, FilaHorario> filasHorario = new EnumMap<>(DayOfWeek.class);
    private final Map<LocalDate, FeriadoBloqueado> feriadosPorFecha = new HashMap<>();
    private Map<Integer, String> resumenServicios = Map.of();
    private List<Servicio> serviciosActivos = List.of();
    private Estilista enEdicion;

    @FXML private TextField txtRut;
    @FXML private TextField txtNombre;
    @FXML private TextField txtApellido;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtCorreo;
    @FXML private ComboBox<Especialidad> cbEspecialidad;
    @FXML private CheckBox chkActivo;
    @FXML private DatePicker dpSemana;
    @FXML private Label lblRangoSemana;
    @FXML private Label lblFeriadosResumen;
    @FXML private VBox boxHorarios;
    @FXML private VBox boxServicios;
    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;
    @FXML private Label lblMensaje;
    @FXML private TextField txtBuscar;
    @FXML private TableView<Estilista> tabla;
    @FXML private TableColumn<Estilista, Integer> colId;
    @FXML private TableColumn<Estilista, String> colRut;
    @FXML private TableColumn<Estilista, String> colNombre;
    @FXML private TableColumn<Estilista, String> colEspecialidad;
    @FXML private TableColumn<Estilista, String> colServicios;
    @FXML private TableColumn<Estilista, String> colActivo;

    private record FilaHorario(CheckBox activo, ComboBox<LocalTime> inicio, ComboBox<LocalTime> fin) {}

    @FXML
    private void initialize() {
        cbEspecialidad.setItems(FXCollections.observableArrayList(Especialidad.values()));
        cbEspecialidad.valueProperty().addListener((obs, ant, esp) -> {
            if (enEdicion == null && esp != null) {
                for (Servicio s : serviciosActivos) {
                    CheckBox chk = checksServicios.get(s.getId());
                    if (chk != null) {
                        chk.setSelected(esp.puedeAtender(s.getCategoria()));
                    }
                }
            }
        });

        colId.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getId()));
        colRut.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRut()));
        colNombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombreCompleto()));
        colEspecialidad.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEspecialidad().toString()));
        colServicios.setCellValueFactory(c -> new SimpleStringProperty(
                resumenServicios.getOrDefault(c.getValue().getId(), "Sin asignar")));
        colActivo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActivo() ? "Sí" : "No"));
        tabla.setPlaceholder(new Label("No hay estilistas para mostrar."));

        FilteredList<Estilista> filtrados = new FilteredList<>(datos, e -> true);
        txtBuscar.textProperty().addListener((obs, ant, texto) -> {
            String t = (texto == null) ? "" : texto.trim().toLowerCase();
            filtrados.setPredicate(e -> t.isEmpty()
                    || e.getNombreCompleto().toLowerCase().contains(t)
                    || e.getRut().toLowerCase().contains(t));
        });
        tabla.setItems(filtrados);

        tabla.getSelectionModel().selectedItemProperty().addListener((obs, ant, actual) -> {
            if (actual != null) {
                cargarEnFormulario(actual);
            }
        });

        construirFilasHorario();
        dpSemana.setValue(LocalDate.now());
        dpSemana.valueProperty().addListener((obs, ant, act) -> actualizarFechasSemana());
        cargarFeriados();
        actualizarFechasSemana();
        cargarServicios();
        limpiarFormulario();
        cargarTabla();
    }

    public void refrescar() {
        cargarFeriados();
        actualizarFechasSemana();
        cargarServicios();
        cargarTabla();
        if (enEdicion != null) {
            cargarChecksDeEstilista(enEdicion.getId());
            cargarHorariosDeEstilista(enEdicion.getId());
        }
    }

    @FXML
    private void onHorarioEstandar() {
        aplicarHorarioEstandar();
        Mensajes.info(lblMensaje, "Se aplicó horario estándar (Lunes a Sábado de 10:00 a 19:00). Presiona Guardar cambios o Registrar.");
    }

    @FXML
    private void onSemanaAnterior() {
        LocalDate base = dpSemana.getValue() != null ? dpSemana.getValue() : LocalDate.now();
        dpSemana.setValue(base.minusWeeks(1));
    }

    @FXML
    private void onSemanaSiguiente() {
        LocalDate base = dpSemana.getValue() != null ? dpSemana.getValue() : LocalDate.now();
        dpSemana.setValue(base.plusWeeks(1));
    }

    @FXML
    private void onGestionarFeriados() {
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setTitle("Feriados irrenunciables — Bloqueo de día completo");
        if (tabla.getScene() != null) {
            dialogo.initOwner(tabla.getScene().getWindow());
            dialogo.getDialogPane().getStylesheets().addAll(tabla.getScene().getStylesheets());
        }
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        Label lblInfo = new Label("Al bloquear una fecha como feriado irrenunciable, el sistema impedirá agendar o modificar citas durante todo ese día para todos los estilistas.");
        lblInfo.setWrapText(true);
        lblInfo.setStyle("-fx-text-fill: #665B56; -fx-font-size: 12px;");

        DatePicker dpFeriado = new DatePicker(dpSemana.getValue() != null ? dpSemana.getValue() : LocalDate.now());
        dpFeriado.setPrefWidth(135);
        TextField txtMotivo = new TextField("Feriado irrenunciable");
        txtMotivo.setPromptText("Ej: Navidad (Feriado irrenunciable)");
        HBox.setHgrow(txtMotivo, Priority.ALWAYS);
        Button btnBloquear = new Button("Bloquear día");
        btnBloquear.getStyleClass().add("btn-peligro");
        btnBloquear.setMinWidth(Region.USE_PREF_SIZE);

        HBox filaAgregar = new HBox(8, dpFeriado, txtMotivo, btnBloquear);
        filaAgregar.setAlignment(Pos.CENTER_LEFT);

        ObservableList<FeriadoBloqueado> listaFeriados = FXCollections.observableArrayList();
        ListView<FeriadoBloqueado> lvFeriados = new ListView<>(listaFeriados);
        lvFeriados.setPrefHeight(200);
        lvFeriados.setPlaceholder(new Label("No hay días feriados bloqueados."));
        lvFeriados.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(FeriadoBloqueado item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(FMT_FECHA.format(item.fecha()) + "  —  " + item.motivo());
                }
            }
        });

        Label lblEstado = new Label();
        lblEstado.setWrapText(true);
        lblEstado.setMaxWidth(Double.MAX_VALUE);

        Runnable recargarLista = () -> {
            try {
                listaFeriados.setAll(feriadoDao.listar());
            } catch (PersistenciaException e) {
                Mensajes.error(lblEstado, e.getMessage());
            }
        };
        recargarLista.run();

        btnBloquear.setOnAction(ev -> {
            LocalDate fecha = dpFeriado.getValue();
            if (fecha == null) {
                Mensajes.error(lblEstado, "Selecciona la fecha que deseas bloquear.");
                return;
            }
            try {
                FeriadoBloqueado nuevo = new FeriadoBloqueado(fecha, txtMotivo.getText());
                feriadoDao.guardar(nuevo);
                recargarLista.run();
                Mensajes.exito(lblEstado, "Día " + FMT_FECHA.format(fecha)
                        + " bloqueado (" + nuevo.motivo() + "). No se podrán agendar citas ese día.");
            } catch (PersistenciaException | IllegalArgumentException e) {
                Mensajes.error(lblEstado, e.getMessage());
            }
        });

        Button btnDesbloquear = new Button("Desbloquear día seleccionado");
        btnDesbloquear.setOnAction(ev -> {
            FeriadoBloqueado sel = lvFeriados.getSelectionModel().getSelectedItem();
            if (sel == null) {
                Mensajes.error(lblEstado, "Selecciona un feriado de la lista para desbloquear.");
                return;
            }
            try {
                feriadoDao.eliminar(sel.fecha());
                recargarLista.run();
                Mensajes.exito(lblEstado, "Día " + FMT_FECHA.format(sel.fecha()) + " desbloqueado.");
            } catch (PersistenciaException e) {
                Mensajes.error(lblEstado, e.getMessage());
            }
        });

        VBox contenido = new VBox(10,
                lblInfo,
                new Label("Agregar día bloqueado:"),
                filaAgregar,
                new Label("Días feriados bloqueados actualmente:"),
                lvFeriados,
                btnDesbloquear,
                lblEstado);
        contenido.setPadding(new Insets(12, 14, 8, 14));
        contenido.setPrefWidth(480);
        dialogo.getDialogPane().setContent(contenido);
        dialogo.showAndWait();

        cargarFeriados();
        actualizarFechasSemana();
    }

    @FXML
    private void onGuardar() {
        Estilista estilista;
        List<HorarioEstilista> horarios;
        try {
            estilista = leerFormulario();
            horarios = leerHorarios(enEdicion != null ? enEdicion.getId() : 0);
        } catch (IllegalArgumentException e) {
            Mensajes.error(lblMensaje, e.getMessage());
            return;
        }
        List<Integer> idsServicios = obtenerServiciosSeleccionados();
        try {
            boolean esNuevo = (enEdicion == null);
            if (esNuevo) {
                dao.insertar(estilista);
            } else {
                estilista.setId(enEdicion.getId());
                dao.actualizar(estilista);
            }
            dao.guardarServicios(estilista.getId(), idsServicios);
            horarioDao.guardarHorarios(estilista.getId(), horarios);
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Estilista " + estilista.getNombreCompleto()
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
        Mensajes.info(lblMensaje, "Lista de estilistas y servicios actualizada.");
    }

    @FXML
    private void onEliminar() {
        Estilista sel = tabla.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Mensajes.error(lblMensaje, "Selecciona un estilista de la tabla para eliminar.");
            return;
        }
        if (!Mensajes.confirmar("¿Eliminar a " + sel.getNombreCompleto() + "? Esta acción no se puede deshacer.")) {
            Mensajes.info(lblMensaje, "Eliminación cancelada.");
            return;
        }
        try {
            dao.eliminar(sel.getId());
            cargarTabla();
            limpiarFormulario();
            Mensajes.exito(lblMensaje, "Estilista " + sel.getNombreCompleto() + " eliminado correctamente.");
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    // ------------------------------------------------------------ apoyo

    private void construirFilasHorario() {
        ObservableList<LocalTime> horas = FXCollections.observableArrayList();
        for (int h = 8; h <= 22; h++) {
            horas.add(LocalTime.of(h, 0));
            if (h < 22) {
                horas.add(LocalTime.of(h, 30));
            }
        }

        boxHorarios.getChildren().clear();
        filasHorario.clear();
        for (DayOfWeek dia : DayOfWeek.values()) {
            CheckBox chk = new CheckBox(nombreDia(dia));
            chk.setPrefWidth(160);
            chk.setMinWidth(160);

            ComboBox<LocalTime> cbIni = new ComboBox<>(horas);
            cbIni.setPrefWidth(80);
            cbIni.setValue(INICIO_DEFECTO);

            Label sep = new Label("a");

            ComboBox<LocalTime> cbFin = new ComboBox<>(horas);
            cbFin.setPrefWidth(80);
            cbFin.setValue(FIN_DEFECTO);

            cbIni.disableProperty().bind(chk.selectedProperty().not());
            cbFin.disableProperty().bind(chk.selectedProperty().not());

            HBox fila = new HBox(8, chk, cbIni, sep, cbFin);
            fila.setAlignment(Pos.CENTER_LEFT);
            boxHorarios.getChildren().add(fila);
            filasHorario.put(dia, new FilaHorario(chk, cbIni, cbFin));
        }
    }

    private void cargarFeriados() {
        feriadosPorFecha.clear();
        try {
            List<FeriadoBloqueado> lista = feriadoDao.listar();
            for (FeriadoBloqueado f : lista) {
                feriadosPorFecha.put(f.fecha(), f);
            }
            if (lblFeriadosResumen != null) {
                if (lista.isEmpty()) {
                    lblFeriadosResumen.setText("Sin feriados bloqueados.");
                    lblFeriadosResumen.setStyle("-fx-text-fill: #665B56; -fx-font-size: 11px;");
                } else {
                    lblFeriadosResumen.setText(lista.size() + (lista.size() == 1
                            ? " feriado bloqueado" : " feriados bloqueados"));
                    lblFeriadosResumen.setStyle("-fx-text-fill: #b71c1c; -fx-font-weight: bold; -fx-font-size: 11px;");
                }
            }
        } catch (PersistenciaException e) {
            if (lblFeriadosResumen != null) {
                lblFeriadosResumen.setText("");
            }
        }
    }

    private void actualizarFechasSemana() {
        LocalDate ref = dpSemana.getValue() != null ? dpSemana.getValue() : LocalDate.now();
        LocalDate lunes = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate domingo = lunes.plusDays(6);
        lblRangoSemana.setText(FMT_DIA_MES.format(lunes) + " al " + FMT_FECHA.format(domingo));
        for (DayOfWeek dia : DayOfWeek.values()) {
            FilaHorario f = filasHorario.get(dia);
            if (f != null) {
                LocalDate fechaDia = lunes.plusDays(dia.getValue() - 1L);
                FeriadoBloqueado feriado = feriadosPorFecha.get(fechaDia);
                if (feriado != null) {
                    f.activo().setText(nombreDia(dia) + " " + FMT_DIA_MES.format(fechaDia) + " (FERIADO)");
                    f.activo().setStyle("-fx-text-fill: #b71c1c; -fx-font-weight: bold;");
                } else {
                    f.activo().setText(nombreDia(dia) + " " + FMT_DIA_MES.format(fechaDia));
                    f.activo().setStyle("");
                }
            }
        }
    }

    private void aplicarHorarioEstandar() {
        for (DayOfWeek dia : DayOfWeek.values()) {
            FilaHorario f = filasHorario.get(dia);
            f.activo().setSelected(dia != DayOfWeek.SUNDAY);
            f.inicio().setValue(INICIO_DEFECTO);
            f.fin().setValue(FIN_DEFECTO);
        }
    }

    private void cargarServicios() {
        try {
            serviciosActivos = servicioDao.listarActivos();
            boxServicios.getChildren().clear();
            checksServicios.clear();
            for (Servicio s : serviciosActivos) {
                CheckBox chk = new CheckBox(s.getNombre() + " (" + s.getCategoria() + ")");
                checksServicios.put(s.getId(), chk);
                boxServicios.getChildren().add(chk);
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void cargarTabla() {
        try {
            resumenServicios = dao.listarResumenServiciosPorEstilista();
            datos.setAll(dao.listar());
            tabla.refresh();
        } catch (PersistenciaException e) {
            datos.clear();
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private Estilista leerFormulario() {
        Especialidad especialidad = cbEspecialidad.getValue();
        if (especialidad == null) {
            throw new IllegalArgumentException("Selecciona una especialidad.");
        }
        Estilista e = new Estilista(
                txtRut.getText(),
                txtNombre.getText(),
                txtApellido.getText(),
                txtTelefono.getText(),
                txtCorreo.getText(),
                especialidad);
        e.setActivo(chkActivo.isSelected());
        return e;
    }

    private List<HorarioEstilista> leerHorarios(int idEstilista) {
        List<HorarioEstilista> lista = new ArrayList<>();
        for (DayOfWeek dia : DayOfWeek.values()) {
            FilaHorario f = filasHorario.get(dia);
            if (!f.activo().isSelected()) {
                continue;
            }
            LocalTime ini = f.inicio().getValue();
            LocalTime fin = f.fin().getValue();
            if (ini == null || fin == null || !fin.isAfter(ini)) {
                throw new IllegalArgumentException("En " + nombreDia(dia)
                        + ", la hora de término debe ser posterior a la de inicio.");
            }
            lista.add(new HorarioEstilista(idEstilista, dia, ini, fin));
        }
        if (lista.isEmpty()) {
            throw new IllegalArgumentException("Marca al menos un día de disponibilidad semanal.");
        }
        return lista;
    }

    private List<Integer> obtenerServiciosSeleccionados() {
        List<Integer> ids = new ArrayList<>();
        for (Map.Entry<Integer, CheckBox> entry : checksServicios.entrySet()) {
            if (entry.getValue().isSelected()) {
                ids.add(entry.getKey());
            }
        }
        return ids;
    }

    private void cargarEnFormulario(Estilista e) {
        enEdicion = e;
        txtRut.setText(e.getRut());
        txtNombre.setText(e.getNombre());
        txtApellido.setText(e.getApellido());
        txtTelefono.setText(e.getTelefono());
        txtCorreo.setText(e.getCorreo());
        cbEspecialidad.setValue(e.getEspecialidad());
        chkActivo.setSelected(e.isActivo());
        cargarHorariosDeEstilista(e.getId());
        cargarChecksDeEstilista(e.getId());
        btnGuardar.setText("Guardar cambios");
        btnCancelar.setDisable(false);
        Mensajes.info(lblMensaje, "Editando a " + e.getNombreCompleto()
                + ". Modifica sus datos, horarios o servicios y presiona Guardar cambios.");
    }

    private void cargarHorariosDeEstilista(int idEstilista) {
        for (DayOfWeek dia : DayOfWeek.values()) {
            FilaHorario f = filasHorario.get(dia);
            f.activo().setSelected(false);
            f.inicio().setValue(INICIO_DEFECTO);
            f.fin().setValue(FIN_DEFECTO);
        }
        try {
            for (HorarioEstilista h : horarioDao.listarPorEstilista(idEstilista)) {
                FilaHorario f = filasHorario.get(h.dia());
                if (f != null) {
                    f.activo().setSelected(true);
                    f.inicio().setValue(h.inicio());
                    f.fin().setValue(h.fin());
                }
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void cargarChecksDeEstilista(int idEstilista) {
        try {
            Set<Integer> asignados = new HashSet<>(dao.listarIdsServicios(idEstilista));
            for (Map.Entry<Integer, CheckBox> entry : checksServicios.entrySet()) {
                entry.getValue().setSelected(asignados.contains(entry.getKey()));
            }
        } catch (PersistenciaException e) {
            Mensajes.error(lblMensaje, e.getMessage());
        }
    }

    private void limpiarFormulario() {
        enEdicion = null;
        txtRut.clear();
        txtNombre.clear();
        txtApellido.clear();
        txtTelefono.setText("+569");
        txtCorreo.clear();
        cbEspecialidad.setValue(null);
        chkActivo.setSelected(true);
        aplicarHorarioEstandar();
        for (CheckBox chk : checksServicios.values()) {
            chk.setSelected(false);
        }
        btnGuardar.setText("Registrar");
        btnCancelar.setDisable(true);
        tabla.getSelectionModel().clearSelection();
    }

    private String nombreDia(DayOfWeek dia) {
        return switch (dia) {
            case MONDAY -> "Lunes";
            case TUESDAY -> "Martes";
            case WEDNESDAY -> "Miércoles";
            case THURSDAY -> "Jueves";
            case FRIDAY -> "Viernes";
            case SATURDAY -> "Sábado";
            case SUNDAY -> "Domingo";
        };
    }
}
