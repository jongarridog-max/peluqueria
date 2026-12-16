package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.FeriadoBloqueado;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FeriadoDAO {
    Optional<FeriadoBloqueado> buscarPorFecha(LocalDate fecha) throws PersistenciaException;

    List<FeriadoBloqueado> listar() throws PersistenciaException;

    void guardar(FeriadoBloqueado feriado) throws PersistenciaException;

    void eliminar(LocalDate fecha) throws PersistenciaException;
}
