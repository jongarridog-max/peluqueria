package cl.duoc.peluqueria.service;

import cl.duoc.peluqueria.dao.CitaDAO;
import cl.duoc.peluqueria.dao.FeriadoDAO;
import cl.duoc.peluqueria.dao.FeriadoDaoMySql;
import cl.duoc.peluqueria.dao.HorarioDAO;
import cl.duoc.peluqueria.exception.HorarioNoDisponibleException;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Cita;
import cl.duoc.peluqueria.model.FeriadoBloqueado;
import cl.duoc.peluqueria.model.HorarioEstilista;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class CitaService {

    private static final int MINUTOS_ANTICIPACION = 60;
    public static final LocalTime COLACION_INICIO = LocalTime.of(13, 0);
    public static final LocalTime COLACION_FIN = LocalTime.of(14, 0);
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CitaDAO citaDao;
    private final HorarioDAO horarioDao;
    private final FeriadoDAO feriadoDao;

    public CitaService(CitaDAO citaDao, HorarioDAO horarioDao) {
        this(citaDao, horarioDao, new FeriadoDaoMySql());
    }

    public CitaService(CitaDAO citaDao, HorarioDAO horarioDao, FeriadoDAO feriadoDao) {
        this.citaDao = citaDao;
        this.horarioDao = horarioDao;
        this.feriadoDao = feriadoDao;
    }

    /**
     * @throws IllegalArgumentException     datos inválidos (sin servicios, hora fuera de bloque, sin anticipación)
     * @throws HorarioNoDisponibleException el estilista no trabaja, está fuera de horario o ya tiene una cita
     * @throws PersistenciaException        error de base de datos
     */
    public void agendar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        validarReglasAgenda(cita);
        citaDao.insertar(cita);
    }

    /** Reprograma/modifica una cita existente aplicando las mismas reglas de horario y anticipación. */
    public void reprogramar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        validarReglasAgenda(cita);
        citaDao.actualizar(cita);
    }

    /**
     * Calcula los días y horas libres de un estilista en los próximos {@code diasAdelante} días,
     * considerando su jornada semanal, la anticipación mínima y las citas ya ocupadas.
     */
    public Map<LocalDate, List<LocalTime>> obtenerDisponibilidad(
            int idEstilista, int duracionMin, int diasAdelante, int idCitaExcluir) throws PersistenciaException {
        int duracion = Math.max(15, duracionMin);
        Map<DayOfWeek, HorarioEstilista> porDia = new EnumMap<>(DayOfWeek.class);
        for (HorarioEstilista h : horarioDao.listarPorEstilista(idEstilista)) {
            porDia.put(h.dia(), h);
        }

        LocalDate hoy = LocalDate.now();
        LocalDate hasta = hoy.plusDays(Math.max(1, diasAdelante) - 1L);
        List<LocalDateTime[]> ocupados = citaDao.listarBloquesOcupados(idEstilista, hoy, hasta, idCitaExcluir);
        Set<LocalDate> feriados = new HashSet<>();
        for (FeriadoBloqueado f : feriadoDao.listar()) {
            feriados.add(f.fecha());
        }
        LocalDateTime minimoPermitido = LocalDateTime.now().plusMinutes(MINUTOS_ANTICIPACION);

        Map<LocalDate, List<LocalTime>> disponibles = new LinkedHashMap<>();
        for (LocalDate fecha = hoy; !fecha.isAfter(hasta); fecha = fecha.plusDays(1)) {
            if (feriados.contains(fecha)) {
                continue;  // día bloqueado por feriado irrenunciable
            }
            HorarioEstilista jornada = porDia.get(fecha.getDayOfWeek());
            if (jornada == null) {
                continue;
            }
            List<LocalTime> horasLibres = new ArrayList<>();
            LocalTime t = jornada.inicio();
            while (!t.plusMinutes(duracion).isAfter(jornada.fin())) {
                LocalDateTime inicio = LocalDateTime.of(fecha, t);
                LocalDateTime fin = inicio.plusMinutes(duracion);
                if (!inicio.isBefore(minimoPermitido)
                        && !chocaConColacion(inicio.toLocalTime(), fin.toLocalTime())
                        && !chocaConOcupados(inicio, fin, ocupados)) {
                    horasLibres.add(t);
                }
                LocalTime siguiente = t.plusMinutes(15);
                if (!siguiente.isAfter(t)) {
                    break;  // evita desborde si cruza medianoche
                }
                t = siguiente;
            }
            if (!horasLibres.isEmpty()) {
                disponibles.put(fecha, horasLibres);
            }
        }
        return disponibles;
    }

    private boolean chocaConColacion(LocalTime inicio, LocalTime fin) {
        return inicio.isBefore(COLACION_FIN) && fin.isAfter(COLACION_INICIO);
    }

    private boolean chocaConOcupados(LocalDateTime inicio, LocalDateTime fin, List<LocalDateTime[]> ocupados) {
        for (LocalDateTime[] bloque : ocupados) {
            if (inicio.isBefore(bloque[1]) && fin.isAfter(bloque[0])) {
                return true;
            }
        }
        return false;
    }

    private void validarReglasAgenda(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        cita.validarParaGuardar();

        LocalDateTime inicio = cita.getInicio();
        if (inicio.getMinute() % 15 != 0) {
            throw new IllegalArgumentException("La hora debe ser en bloques de 15 minutos (por ejemplo 10:15).");
        }
        if (inicio.isBefore(LocalDateTime.now().plusMinutes(MINUTOS_ANTICIPACION))) {
            throw new IllegalArgumentException("La cita debe agendarse con al menos 1 hora de anticipación.");
        }

        Optional<FeriadoBloqueado> feriado = feriadoDao.buscarPorFecha(inicio.toLocalDate());
        if (feriado.isPresent()) {
            throw new HorarioNoDisponibleException("El día " + FMT_FECHA.format(inicio.toLocalDate())
                    + " está bloqueado (" + feriado.get().motivo() + "). No se pueden agendar citas.");
        }

        if (chocaConColacion(inicio.toLocalTime(), cita.getFin().toLocalTime())) {
            throw new HorarioNoDisponibleException(
                    "Horario de colación (13:00 a 14:00): la peluquería permanece cerrada en ese bloque.");
        }

        String nombre = cita.getEstilista().getNombreCompleto();
        HorarioEstilista horario = horarioDao.buscar(cita.getEstilista().getId(), inicio.getDayOfWeek())
                .orElseThrow(() -> new HorarioNoDisponibleException(nombre + " no trabaja ese día."));
        if (!horario.cubre(inicio, cita.getFin())) {
            throw new HorarioNoDisponibleException("La cita queda fuera del horario de " + nombre
                    + " (" + horario.inicio() + " a " + horario.fin() + ").");
        }
    }
}
