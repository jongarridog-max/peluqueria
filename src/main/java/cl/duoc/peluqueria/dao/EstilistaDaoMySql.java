package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Especialidad;
import cl.duoc.peluqueria.model.Estilista;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public class EstilistaDaoMySql extends BaseDao implements EstilistaDAO {

    private static final String COLUMNAS =
            "id_estilista, rut, nombre, apellido, telefono, correo, especialidad, activo";
    private static final String SQL_LISTAR =
            "SELECT " + COLUMNAS + " FROM estilista ORDER BY nombre, apellido";
    private static final String SQL_LISTAR_ACTIVOS =
            "SELECT " + COLUMNAS + " FROM estilista WHERE activo = TRUE ORDER BY nombre, apellido";
    private static final String SQL_INSERTAR =
            "INSERT INTO estilista (rut, nombre, apellido, telefono, correo, especialidad, activo) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_ACTUALIZAR =
            "UPDATE estilista SET rut = ?, nombre = ?, apellido = ?, telefono = ?, correo = ?, especialidad = ?, activo = ? "
                    + "WHERE id_estilista = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM estilista WHERE id_estilista = ?";
    private static final String SQL_LISTAR_SERVICIOS_ESTILISTA =
            "SELECT id_servicio FROM estilista_servicio WHERE id_estilista = ?";
    private static final String SQL_RESUMEN_SERVICIOS =
            "SELECT es.id_estilista, s.nombre "
                    + "FROM estilista_servicio es "
                    + "JOIN servicio s ON s.id_servicio = es.id_servicio "
                    + "ORDER BY s.nombre";
    private static final String SQL_BORRAR_SERVICIOS_ESTILISTA =
            "DELETE FROM estilista_servicio WHERE id_estilista = ?";
    private static final String SQL_INSERTAR_SERVICIO_ESTILISTA =
            "INSERT INTO estilista_servicio (id_estilista, id_servicio) VALUES (?, ?)";

    @Override
    public List<Estilista> listar() throws PersistenciaException {
        return consultar(SQL_LISTAR);
    }

    @Override
    public List<Estilista> listarActivos() throws PersistenciaException {
        return consultar(SQL_LISTAR_ACTIVOS);
    }

    @Override
    public void insertar(Estilista estilista) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, estilista);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    estilista.setId(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo registrar el estilista", e);
        }
    }

    @Override
    public void actualizar(Estilista estilista) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignar(ps, estilista);
            ps.setInt(8, estilista.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un estilista con ID " + estilista.getId() + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo actualizar el estilista", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un estilista con ID " + id + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar el estilista", e);
        }
    }

    @Override
    public List<Integer> listarIdsServicios(int idEstilista) throws PersistenciaException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR_SERVICIOS_ESTILISTA)) {
            ps.setInt(1, idEstilista);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("id_servicio"));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los servicios del estilista", e);
        }
        return ids;
    }

    @Override
    public Map<Integer, String> listarResumenServiciosPorEstilista() throws PersistenciaException {
        Map<Integer, StringJoiner> agrupados = new LinkedHashMap<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_RESUMEN_SERVICIOS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idEstilista = rs.getInt("id_estilista");
                agrupados.computeIfAbsent(idEstilista, k -> new StringJoiner(", "))
                        .add(rs.getString("nombre"));
            }
        } catch (SQLException e) {
            throw traducir("No se pudo leer el resumen de servicios por estilista", e);
        }
        Map<Integer, String> resultado = new LinkedHashMap<>();
        agrupados.forEach((k, v) -> resultado.put(k, v.toString()));
        return resultado;
    }

    @Override
    public void guardarServicios(int idEstilista, List<Integer> idsServicios) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDel = con.prepareStatement(SQL_BORRAR_SERVICIOS_ESTILISTA)) {
                    psDel.setInt(1, idEstilista);
                    psDel.executeUpdate();
                }
                if (idsServicios != null && !idsServicios.isEmpty()) {
                    try (PreparedStatement psIns = con.prepareStatement(SQL_INSERTAR_SERVICIO_ESTILISTA)) {
                        for (Integer idServicio : idsServicios) {
                            psIns.setInt(1, idEstilista);
                            psIns.setInt(2, idServicio);
                            psIns.addBatch();
                        }
                        psIns.executeBatch();
                    }
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron guardar los servicios del estilista", e);
        }
    }

    private List<Estilista> consultar(String sql) throws PersistenciaException {
        List<Estilista> lista = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los estilistas", e);
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Hay datos inválidos en la tabla estilista: " + e.getMessage(), e);
        }
        return lista;
    }

    private Estilista mapear(ResultSet rs) throws SQLException {
        Estilista e = new Estilista(
                rs.getString("rut"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("telefono"),
                rs.getString("correo"),
                Especialidad.valueOf(rs.getString("especialidad")));
        e.setId(rs.getInt("id_estilista"));
        e.setActivo(rs.getBoolean("activo"));
        return e;
    }

    private void asignar(PreparedStatement ps, Estilista e) throws SQLException {
        ps.setString(1, e.getRut());
        ps.setString(2, e.getNombre());
        ps.setString(3, e.getApellido());
        ps.setString(4, e.getTelefono());
        ps.setString(5, e.getCorreo());
        ps.setString(6, e.getEspecialidad().name());
        ps.setBoolean(7, e.isActivo());
    }
}
