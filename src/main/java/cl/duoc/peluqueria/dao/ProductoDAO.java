package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Producto;

import java.util.List;

public interface ProductoDAO extends CrudDAO<Producto> {
    List<Producto> listarConStock() throws PersistenciaException;
}
