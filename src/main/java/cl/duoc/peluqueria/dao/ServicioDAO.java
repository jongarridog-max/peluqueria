package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Servicio;
import java.util.List;
import java.util.Map;

public interface ServicioDAO extends CrudDAO<Servicio> {
    /** Solo los servicios que se pueden agendar (para el formulario de citas). */
    List<Servicio> listarActivos() throws PersistenciaException;

    List<Integer> listarIdsEstilistas(int idServicio) throws PersistenciaException;

    Map<Integer, String> listarResumenEstilistasPorServicio() throws PersistenciaException;

    void guardarEstilistas(int idServicio, List<Integer> idsEstilistas) throws PersistenciaException;
}
