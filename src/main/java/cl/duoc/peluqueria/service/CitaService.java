package cl.duoc.peluqueria.service;

import cl.duoc.peluqueria.dao.CitaDAO;
import cl.duoc.peluqueria.dao.HorarioDAO;
import cl.duoc.peluqueria.exception.HorarioNoDisponibleException;
import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Cita;
import cl.duoc.peluqueria.model.HorarioEstilista;

import java.time.LocalDateTime;

public class CitaService {

    private static final int MINUTOS_ANTICIPACION = 60;

    private final CitaDAO citaDao;
    private final HorarioDAO horarioDao;

    public CitaService(CitaDAO citaDao, HorarioDAO horarioDao) {
        this.citaDao = citaDao;
        this.horarioDao = horarioDao;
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

    private void validarReglasAgenda(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        cita.validarParaGuardar();

        LocalDateTime inicio = cita.getInicio();
        if (inicio.getMinute() % 15 != 0) {
            throw new IllegalArgumentException("La hora debe ser en bloques de 15 minutos (por ejemplo 10:15).");
        }
        if (inicio.isBefore(LocalDateTime.now().plusMinutes(MINUTOS_ANTICIPACION))) {
            throw new IllegalArgumentException("La cita debe agendarse con al menos 1 hora de anticipación.");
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
