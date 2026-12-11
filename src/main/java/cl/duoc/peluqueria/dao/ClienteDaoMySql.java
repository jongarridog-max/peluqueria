package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Cliente;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ClienteDaoMySql extends BaseDao implements ClienteDAO {

    private static final String COLUMNAS =
            "id_cliente, rut, nombre, apellido, telefono, correo, observaciones, fecha_registro";
    private static final String SQL_LISTAR =
            "SELECT " + COLUMNAS + " FROM cliente ORDER BY nombre, apellido";
    private static final String SQL_BUSCAR_RUT =
            "SELECT " + COLUMNAS + " FROM cliente WHERE rut = ?";
    private static final String SQL_BUSCAR_TEXTO =
            "SELECT " + COLUMNAS + " FROM cliente "
                    + "WHERE rut LIKE ? OR nombre LIKE ? OR apellido LIKE ? ORDER BY nombre, apellido";
    private static final String SQL_INSERTAR =
            "INSERT INTO cliente (rut, nombre, apellido, telefono, correo, observaciones, fecha_registro) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_ACTUALIZAR =
            "UPDATE cliente SET rut = ?, nombre = ?, apellido = ?, telefono = ?, correo = ?, observaciones = ? "
                    + "WHERE id_cliente = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM cliente WHERE id_cliente = ?";
    private static final String SQL_ELIMINAR_CITAS_CLIENTE = "DELETE FROM cita WHERE id_cliente = ?";

    @Override
    public List<Cliente> listar() throws PersistenciaException {
        List<Cliente> lista = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los clientes", e);
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Hay datos inválidos en la tabla cliente: " + e.getMessage(), e);
        }
        return lista;
    }

    @Override
    public Optional<Cliente> buscarPorRut(String rut) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR_RUT)) {
            ps.setString(1, rut);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapear(rs));
            }
        } catch (SQLException e) {
            throw traducir("No se pudo buscar el cliente por RUT", e);
        }
    }

    @Override
    public List<Cliente> buscarPorTexto(String texto) throws PersistenciaException {
        String patron = "%" + (texto == null ? "" : texto.trim()) + "%";
        List<Cliente> lista = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_BUSCAR_TEXTO)) {
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron buscar clientes", e);
        }
        return lista;
    }

    @Override
    public void insertar(Cliente cliente) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, cliente);
            ps.setDate(7, Date.valueOf(cliente.getFechaRegistro()));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    cliente.setId(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo registrar el cliente", e);
        }
    }

    @Override
    public void actualizar(Cliente cliente) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignar(ps, cliente);
            ps.setInt(7, cliente.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un cliente con ID " + cliente.getId() + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo actualizar el cliente", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un cliente con ID " + id + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar el cliente", e);
        }
    }

    @Override
    public void eliminarConCitas(int id) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psCitas = con.prepareStatement(SQL_ELIMINAR_CITAS_CLIENTE)) {
                    psCitas.setInt(1, id);
                    psCitas.executeUpdate();
                }
                try (PreparedStatement psCliente = con.prepareStatement(SQL_ELIMINAR)) {
                    psCliente.setInt(1, id);
                    if (psCliente.executeUpdate() == 0) {
                        throw new PersistenciaException("No existe un cliente con ID " + id + ".");
                    }
                }
                con.commit();
            } catch (SQLException | PersistenciaException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar el cliente", e);
        }
    }

    private Cliente mapear(ResultSet rs) throws SQLException {
        Cliente c = new Cliente(
                rs.getString("rut"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("telefono"),
                rs.getString("correo"));
        c.setId(rs.getInt("id_cliente"));
        c.setObservaciones(rs.getString("observaciones"));
        Date fecha = rs.getDate("fecha_registro");
        if (fecha != null) {
            c.setFechaRegistro(fecha.toLocalDate());
        }
        return c;
    }

    private void asignar(PreparedStatement ps, Cliente c) throws SQLException {
        ps.setString(1, c.getRut());
        ps.setString(2, c.getNombre());
        ps.setString(3, c.getApellido());
        ps.setString(4, c.getTelefono());
        ps.setString(5, c.getCorreo());
        ps.setString(6, c.getObservaciones());
    }
}
