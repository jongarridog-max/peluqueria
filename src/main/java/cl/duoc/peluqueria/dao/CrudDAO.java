package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import java.util.List;

public interface CrudDAO<T> {
    List<T> listar() throws PersistenciaException;
    void insertar(T entidad) throws PersistenciaException;  // deja el id generado en la entidad
    void actualizar(T entidad) throws PersistenciaException;
    void eliminar(int id) throws PersistenciaException;
}
