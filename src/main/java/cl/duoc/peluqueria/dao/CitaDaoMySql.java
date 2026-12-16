package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.*;
import cl.duoc.peluqueria.model.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CitaDaoMySql extends BaseDao implements CitaDAO {

    private static final String SQL_SOLAPAMIENTO =
            "SELECT COUNT(*) FROM cita WHERE id_estilista = ? "
                    + "AND estado IN ('PENDIENTE','CONFIRMADA','ATENDIDA') "
                    + "AND fecha_hora_inicio < ? AND fecha_hora_fin > ? AND id_cita <> ?";
    private static final String SQL_INSERTAR_CITA =
            "INSERT INTO cita (id_cliente, id_estilista, fecha_hora_inicio, fecha_hora_fin, estado, total) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SQL_INSERTAR_SERVICIO =
            "INSERT INTO cita_servicio (id_cita, id_servicio, precio_aplicado, duracion_aplicada) VALUES (?, ?, ?, ?)";
    private static final String SQL_INSERTAR_PRODUCTO =
            "INSERT INTO cita_producto (id_cita, id_producto, cantidad, precio_aplicado) VALUES (?, ?, ?, ?)";
    private static final String SQL_LEER_ESTADO = "SELECT estado FROM cita WHERE id_cita = ? FOR UPDATE";
    private static final String SQL_ACTUALIZAR_ESTADO = "UPDATE cita SET estado = ? WHERE id_cita = ?";
    private static final String SQL_PRODUCTOS_CITA =
            "SELECT cp.id_producto, cp.cantidad, p.nombre FROM cita_producto cp "
                    + "JOIN producto p ON p.id_producto = cp.id_producto WHERE cp.id_cita = ?";
    private static final String SQL_DESCONTAR_STOCK =
            "UPDATE producto SET stock = stock - ? WHERE id_producto = ? AND stock >= ?";
    private static final String SQL_AGENDA =
            "SELECT c.id_cita, c.fecha_hora_inicio, c.fecha_hora_fin, c.estado, c.total, "
                    + "CONCAT(cl.nombre, ' ', cl.apellido) AS cliente, CONCAT(e.nombre, ' ', e.apellido) AS estilista "
                    + "FROM cita c JOIN cliente cl ON cl.id_cliente = c.id_cliente "
                    + "JOIN estilista e ON e.id_estilista = c.id_estilista "
                    + "WHERE c.fecha_hora_inicio >= ? AND c.fecha_hora_inicio < ? ORDER BY c.fecha_hora_inicio";
    private static final String SQL_AGENDA_DESDE =
            "SELECT c.id_cita, c.fecha_hora_inicio, c.fecha_hora_fin, c.estado, c.total, "
                    + "CONCAT(cl.nombre, ' ', cl.apellido) AS cliente, CONCAT(e.nombre, ' ', e.apellido) AS estilista "
                    + "FROM cita c JOIN cliente cl ON cl.id_cliente = c.id_cliente "
                    + "JOIN estilista e ON e.id_estilista = c.id_estilista "
                    + "WHERE c.fecha_hora_inicio >= ? ORDER BY c.fecha_hora_inicio";
    private static final String SQL_ELIMINAR = "DELETE FROM cita WHERE id_cita = ?";
    private static final String SQL_ACTUALIZAR_CITA =
            "UPDATE cita SET id_cliente = ?, id_estilista = ?, fecha_hora_inicio = ?, fecha_hora_fin = ?, total = ? "
                    + "WHERE id_cita = ?";
    private static final String SQL_BORRAR_SERVICIOS_CITA = "DELETE FROM cita_servicio WHERE id_cita = ?";
    private static final String SQL_BORRAR_PRODUCTOS_CITA = "DELETE FROM cita_producto WHERE id_cita = ?";
    private static final String SQL_BUSCAR_CITA =
            "SELECT c.id_cita, c.fecha_hora_inicio, c.estado, "
                    + "cl.id_cliente, cl.rut AS cl_rut, cl.nombre AS cl_nombre, cl.apellido AS cl_apellido, "
                    + "cl.telefono AS cl_tel, cl.correo AS cl_correo, cl.observaciones AS cl_obs, "
                    + "e.id_estilista, e.rut AS e_rut, e.nombre AS e_nombre, e.apellido AS e_apellido, "
                    + "e.telefono AS e_tel, e.correo AS e_correo, e.especialidad AS e_esp, e.activo AS e_activo "
                    + "FROM cita c "
                    + "JOIN cliente cl ON cl.id_cliente = c.id_cliente "
                    + "JOIN estilista e ON e.id_estilista = c.id_estilista "
                    + "WHERE c.id_cita = ?";
    private static final String SQL_SERVICIOS_DE_CITA =
            "SELECT s.id_servicio, s.nombre, s.categoria, s.precio, s.duracion_min, s.activo, "
                    + "cs.precio_aplicado, cs.duracion_aplicada "
                    + "FROM cita_servicio cs JOIN servicio s ON s.id_servicio = cs.id_servicio "
                    + "WHERE cs.id_cita = ?";
    private static final String SQL_PRODUCTOS_DE_CITA =
            "SELECT p.id_producto, p.nombre, p.marca, p.precio, p.stock, cp.cantidad, cp.precio_aplicado "
                    + "FROM cita_producto cp JOIN producto p ON p.id_producto = cp.id_producto "
                    + "WHERE cp.id_cita = ?";
    private static final String SQL_BLOQUES_OCUPADOS =
            "SELECT fecha_hora_inicio, fecha_hora_fin FROM cita "
                    + "WHERE id_estilista = ? AND estado IN ('PENDIENTE','CONFIRMADA','ATENDIDA') "
                    + "AND fecha_hora_inicio >= ? AND fecha_hora_inicio < ? AND id_cita <> ? "
                    + "ORDER BY fecha_hora_inicio";

    @Override
    public void insertar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);  // inicia la transacción
            try {
                if (haySolapamiento(con, cita)) {
                    throw new HorarioNoDisponibleException(cita.getEstilista().getNombreCompleto()
                            + " ya tiene una cita que se cruza con ese horario.");
                }
                int idCita = insertarCabecera(con, cita);
                insertarDetalle(con, idCita, cita);
                con.commit();
                cita.setId(idCita);
            } catch (SQLException | HorarioNoDisponibleException e) {
                con.rollback();  // si algo falla, no queda nada a medias
                throw e;
            }
        } catch (SQLException e) {
            throw traducir("No se pudo registrar la cita", e);
        }
    }

    @Override
    public void actualizar(Cita cita) throws PersistenciaException, HorarioNoDisponibleException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                EstadoCita actual = leerEstado(con, cita.getId());
                if (!actual.ocupaAgenda() || actual == EstadoCita.ATENDIDA) {
                    throw new PersistenciaException("Solo se pueden modificar citas pendientes o confirmadas.");
                }
                if (haySolapamiento(con, cita)) {
                    throw new HorarioNoDisponibleException(cita.getEstilista().getNombreCompleto()
                            + " ya tiene una cita que se cruza con ese horario.");
                }
                try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_CITA)) {
                    ps.setInt(1, cita.getCliente().getId());
                    ps.setInt(2, cita.getEstilista().getId());
                    ps.setObject(3, cita.getInicio());
                    ps.setObject(4, cita.getFin());
                    ps.setInt(5, cita.calcularTotal());
                    ps.setInt(6, cita.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement psDelS = con.prepareStatement(SQL_BORRAR_SERVICIOS_CITA);
                     PreparedStatement psDelP = con.prepareStatement(SQL_BORRAR_PRODUCTOS_CITA)) {
                    psDelS.setInt(1, cita.getId());
                    psDelS.executeUpdate();
                    psDelP.setInt(1, cita.getId());
                    psDelP.executeUpdate();
                }
                insertarDetalle(con, cita.getId(), cita);
                con.commit();
            } catch (SQLException | PersistenciaException | HorarioNoDisponibleException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw traducir("No se pudo modificar la cita", e);
        }
    }

    @Override
    public Optional<Cita> buscarPorId(int idCita) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR_CITA)) {
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Cliente cl = new Cliente(
                        rs.getString("cl_rut"), rs.getString("cl_nombre"), rs.getString("cl_apellido"),
                        rs.getString("cl_tel"), rs.getString("cl_correo"));
                cl.setId(rs.getInt("id_cliente"));
                cl.setObservaciones(rs.getString("cl_obs"));

                Estilista est = new Estilista(
                        rs.getString("e_rut"), rs.getString("e_nombre"), rs.getString("e_apellido"),
                        rs.getString("e_tel"), rs.getString("e_correo"),
                        Especialidad.valueOf(rs.getString("e_esp")));
                est.setId(rs.getInt("id_estilista"));
                est.setActivo(rs.getBoolean("e_activo"));

                Cita cita = new Cita(cl, est, rs.getObject("fecha_hora_inicio", LocalDateTime.class));
                cita.setId(rs.getInt("id_cita"));
                cita.setEstado(EstadoCita.valueOf(rs.getString("estado")));

                try (PreparedStatement psS = con.prepareStatement(SQL_SERVICIOS_DE_CITA)) {
                    psS.setInt(1, idCita);
                    try (ResultSet rsS = psS.executeQuery()) {
                        while (rsS.next()) {
                            Servicio s = new Servicio(
                                    rsS.getString("nombre"),
                                    CategoriaServicio.valueOf(rsS.getString("categoria")),
                                    rsS.getInt("precio"),
                                    rsS.getInt("duracion_min"));
                            s.setId(rsS.getInt("id_servicio"));
                            s.setActivo(rsS.getBoolean("activo"));
                            cita.cargarItem(new CitaServicio(s, rsS.getInt("precio_aplicado"), rsS.getInt("duracion_aplicada")));
                        }
                    }
                }
                try (PreparedStatement psP = con.prepareStatement(SQL_PRODUCTOS_DE_CITA)) {
                    psP.setInt(1, idCita);
                    try (ResultSet rsP = psP.executeQuery()) {
                        while (rsP.next()) {
                            Producto p = new Producto(
                                    rsP.getString("nombre"), rsP.getString("marca"),
                                    rsP.getInt("precio"), rsP.getInt("stock"));
                            p.setId(rsP.getInt("id_producto"));
                            cita.cargarItem(new CitaProducto(p, rsP.getInt("cantidad"), rsP.getInt("precio_aplicado")));
                        }
                    }
                }
                return Optional.of(cita);
            }
        } catch (SQLException e) {
            throw traducir("No se pudo cargar la cita", e);
        }
    }

    @Override
    public List<LocalDateTime[]> listarBloquesOcupados(int idEstilista, LocalDate desde, LocalDate hasta, int idCitaExcluir)
            throws PersistenciaException {
        List<LocalDateTime[]> bloques = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BLOQUES_OCUPADOS)) {
            ps.setInt(1, idEstilista);
            ps.setObject(2, desde.atStartOfDay());
            ps.setObject(3, hasta.plusDays(1).atStartOfDay());
            ps.setInt(4, idCitaExcluir);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bloques.add(new LocalDateTime[] {
                            rs.getObject("fecha_hora_inicio", LocalDateTime.class),
                            rs.getObject("fecha_hora_fin", LocalDateTime.class)
                    });
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo consultar la disponibilidad del estilista", e);
        }
        return bloques;
    }

    @Override
    public void cambiarEstado(int idCita, EstadoCita nuevo) throws PersistenciaException, StockInsuficienteException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                EstadoCita actual = leerEstado(con, idCita);
                if (!actual.ocupaAgenda() || actual == EstadoCita.ATENDIDA) {
                    throw new PersistenciaException("La cita ya está " + actual + " y no puede cambiar de estado.");
                }
                if (nuevo == EstadoCita.ATENDIDA) {
                    descontarStock(con, idCita);
                }
                try (PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR_ESTADO)) {
                    ps.setString(1, nuevo.name());
                    ps.setInt(2, idCita);
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException | PersistenciaException | StockInsuficienteException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw traducir("No se pudo cambiar el estado de la cita", e);
        }
    }

    @Override
    public List<CitaResumen> listarPorFecha(LocalDate fecha) throws PersistenciaException {
        List<CitaResumen> lista = new ArrayList<>();
        try (Connection con = obtenerConexion(); PreparedStatement ps = con.prepareStatement(SQL_AGENDA)) {
            ps.setObject(1, fecha.atStartOfDay());
            ps.setObject(2, fecha.plusDays(1).atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearResumen(rs));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo leer la agenda", e);
        }
        return lista;
    }

    @Override
    public List<CitaResumen> listarDesde(LocalDate desde) throws PersistenciaException {
        List<CitaResumen> lista = new ArrayList<>();
        try (Connection con = obtenerConexion(); PreparedStatement ps = con.prepareStatement(SQL_AGENDA_DESDE)) {
            ps.setObject(1, desde.atStartOfDay());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapearResumen(rs));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo leer la agenda", e);
        }
        return lista;
    }

    @Override
    public void eliminar(int idCita) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, idCita);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe una cita con ID " + idCita + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar la cita", e);
        }
    }

    private CitaResumen mapearResumen(ResultSet rs) throws SQLException {
        return new CitaResumen(
                rs.getInt("id_cita"),
                rs.getObject("fecha_hora_inicio", LocalDateTime.class),
                rs.getObject("fecha_hora_fin", LocalDateTime.class),
                rs.getString("cliente"),
                rs.getString("estilista"),
                EstadoCita.valueOf(rs.getString("estado")),
                rs.getInt("total"));
    }

    // ------------------------------------------------------------ apoyo (todo con PreparedStatement)

    /** Dos citas se cruzan si una empieza antes de que termine la otra y termina después de que empiece. */
    private boolean haySolapamiento(Connection con, Cita cita) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_SOLAPAMIENTO)) {
            ps.setInt(1, cita.getEstilista().getId());
            ps.setObject(2, cita.getFin());
            ps.setObject(3, cita.getInicio());
            ps.setInt(4, cita.getId());  // 0 si es nueva: excluye a la propia cita al reprogramar
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    private int insertarCabecera(Connection con, Cita cita) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(SQL_INSERTAR_CITA, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cita.getCliente().getId());
            ps.setInt(2, cita.getEstilista().getId());
            ps.setObject(3, cita.getInicio());
            ps.setObject(4, cita.getFin());
            ps.setString(5, cita.getEstado().name());
            ps.setInt(6, cita.calcularTotal());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }
        }
    }

    private void insertarDetalle(Connection con, int idCita, Cita cita) throws SQLException {
        try (PreparedStatement psS = con.prepareStatement(SQL_INSERTAR_SERVICIO);
             PreparedStatement psP = con.prepareStatement(SQL_INSERTAR_PRODUCTO)) {
            for (ItemCita item : cita.getItems()) {
                if (item instanceof CitaServicio cs) {
                    psS.setInt(1, idCita);
                    psS.setInt(2, cs.getItem().getId());
                    psS.setInt(3, cs.getPrecioAplicado());
                    psS.setInt(4, cs.getDuracionMin());
                    psS.addBatch();
                } else if (item instanceof CitaProducto cp) {
                    psP.setInt(1, idCita);
                    psP.setInt(2, cp.getItem().getId());
                    psP.setInt(3, cp.getCantidad());
                    psP.setInt(4, cp.getPrecioAplicado());
                    psP.addBatch();
                }
            }
            psS.executeBatch();
            psP.executeBatch();
        }
    }

    private EstadoCita leerEstado(Connection con, int idCita) throws SQLException, PersistenciaException {
        try (PreparedStatement ps = con.prepareStatement(SQL_LEER_ESTADO)) {
            // FOR UPDATE bloquea la fila
            ps.setInt(1, idCita);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new PersistenciaException("La cita " + idCita + " no existe.");
                }
                return EstadoCita.valueOf(rs.getString("estado"));
            }
        }
    }

    /** El UPDATE solo descuenta si hay stock suficiente; si no afecta ninguna fila, se aborta todo. */
    private void descontarStock(Connection con, int idCita) throws SQLException, StockInsuficienteException {
        try (PreparedStatement psItems = con.prepareStatement(SQL_PRODUCTOS_CITA);
             PreparedStatement psDescuento = con.prepareStatement(SQL_DESCONTAR_STOCK)) {
            psItems.setInt(1, idCita);
            try (ResultSet rs = psItems.executeQuery()) {
                while (rs.next()) {
                    int cantidad = rs.getInt("cantidad");
                    psDescuento.setInt(1, cantidad);
                    psDescuento.setInt(2, rs.getInt("id_producto"));
                    psDescuento.setInt(3, cantidad);
                    if (psDescuento.executeUpdate() == 0) {
                        throw new StockInsuficienteException("No hay stock suficiente de " + rs.getString("nombre") + ".");
                    }
                }
            }
        }
    }
}
