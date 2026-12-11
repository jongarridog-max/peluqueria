package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.HorarioEstilista;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface HorarioDAO {
    Optional<HorarioEstilista> buscar(int idEstilista, DayOfWeek dia) throws PersistenciaException;

    List<HorarioEstilista> listarPorEstilista(int idEstilista) throws PersistenciaException;

    void guardarHorarios(int idEstilista, List<HorarioEstilista> horarios) throws PersistenciaException;
}
