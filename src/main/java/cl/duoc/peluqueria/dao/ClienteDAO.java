package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Cliente;

import java.util.List;
import java.util.Optional;

public interface ClienteDAO extends CrudDAO<Cliente> {
    Optional<Cliente> buscarPorRut(String rut) throws PersistenciaException;
    List<Cliente> buscarPorTexto(String texto) throws PersistenciaException;
    void eliminarConCitas(int id) throws PersistenciaException;
}
