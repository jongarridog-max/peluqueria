package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.*;
import cl.duoc.peluqueria.model.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CitaDAO {
    /** Guarda la cita y su detalle en una transacción; revisa el choque de horarios dentro de ella. */
    void insertar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException;

    /** Reprograma/modifica una cita existente y su detalle en una transacción, validando solapamiento. */
    void actualizar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException;

    /** Carga una cita completa (cliente, estilista, servicios y productos) para editarla. */
    Optional<Cita> buscarPorId(int idCita) throws PersistenciaException;

    /** Lista los rangos [inicio, fin] ocupados de un estilista en un período, excluyendo una cita opcional. */
    List<LocalDateTime[]> listarBloquesOcupados(int idEstilista, LocalDate desde, LocalDate hasta, int idCitaExcluir)
            throws PersistenciaException;

    /** Cambia el estado. Al pasar a ATENDIDA descuenta el stock de los productos vendidos. */
    void cambiarEstado(int idCita, EstadoCita nuevo) throws PersistenciaException, StockInsuficienteException;

    /** Agenda de un día, con nombre del cliente y del estilista (consulta con JOIN). */
    List<CitaResumen> listarPorFecha(LocalDate fecha) throws PersistenciaException;

    /** Agenda desde una fecha en adelante, ordenada cronológicamente. */
    List<CitaResumen> listarDesde(LocalDate desde) throws PersistenciaException;

    /** Elimina una cita (por cascada borra su detalle en cita_servicio/cita_producto). */
    void eliminar(int idCita) throws PersistenciaException;
}
