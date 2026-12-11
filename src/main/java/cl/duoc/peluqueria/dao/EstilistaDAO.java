package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Estilista;

import java.util.List;
import java.util.Map;

public interface EstilistaDAO extends CrudDAO<Estilista> {
    List<Estilista> listarActivos() throws PersistenciaException;

    List<Integer> listarIdsServicios(int idEstilista) throws PersistenciaException;

    Map<Integer, String> listarResumenServiciosPorEstilista() throws PersistenciaException;

    void guardarServicios(int idEstilista, List<Integer> idsServicios) throws PersistenciaException;
}
