package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.CategoriaServicio;
import cl.duoc.peluqueria.model.Servicio;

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

public class ServicioDaoMySql extends BaseDao implements ServicioDAO {

    private static final String COLUMNAS = "id_servicio, nombre, categoria, precio, duracion_min, activo";
    private static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM servicio ORDER BY nombre";
    private static final String SQL_LISTAR_ACTIVOS =
            "SELECT " + COLUMNAS + " FROM servicio WHERE activo = TRUE ORDER BY nombre";
    private static final String SQL_INSERTAR =
            "INSERT INTO servicio (nombre, categoria, precio, duracion_min, activo) VALUES (?, ?, ?, ?, ?)";
    private static final String SQL_ACTUALIZAR =
            "UPDATE servicio SET nombre = ?, categoria = ?, precio = ?, duracion_min = ?, activo = ? "
                    + "WHERE id_servicio = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM servicio WHERE id_servicio = ?";
    private static final String SQL_LISTAR_ESTILISTAS_SERVICIO =
            "SELECT id_estilista FROM estilista_servicio WHERE id_servicio = ?";
    private static final String SQL_RESUMEN_ESTILISTAS =
            "SELECT es.id_servicio, CONCAT(e.nombre, ' ', e.apellido) AS nombre "
                    + "FROM estilista_servicio es "
                    + "JOIN estilista e ON e.id_estilista = es.id_estilista "
                    + "ORDER BY e.nombre, e.apellido";
    private static final String SQL_BORRAR_ESTILISTAS_SERVICIO =
            "DELETE FROM estilista_servicio WHERE id_servicio = ?";
    private static final String SQL_INSERTAR_ESTILISTA_SERVICIO =
            "INSERT INTO estilista_servicio (id_servicio, id_estilista) VALUES (?, ?)";

    @Override
    public List<Servicio> listar() throws PersistenciaException {
        return consultar(SQL_LISTAR);
    }

    @Override
    public List<Servicio> listarActivos() throws PersistenciaException {
        return consultar(SQL_LISTAR_ACTIVOS);
    }

    @Override
    public void insertar(Servicio servicio) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, servicio);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    servicio.setId(claves.getInt(1));  // la BD genera el id
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo registrar el servicio", e);
        }
    }

    @Override
    public void actualizar(Servicio servicio) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignar(ps, servicio);
            ps.setInt(6, servicio.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un servicio con ID " + servicio.getId() + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo actualizar el servicio", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un servicio con ID " + id + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar el servicio", e);
        }
    }

    @Override
    public List<Integer> listarIdsEstilistas(int idServicio) throws PersistenciaException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_LISTAR_ESTILISTAS_SERVICIO)) {
            ps.setInt(1, idServicio);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("id_estilista"));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los estilistas del servicio", e);
        }
        return ids;
    }

    @Override
    public Map<Integer, String> listarResumenEstilistasPorServicio() throws PersistenciaException {
        Map<Integer, StringJoiner> agrupados = new LinkedHashMap<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_RESUMEN_ESTILISTAS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int idServicio = rs.getInt("id_servicio");
                agrupados.computeIfAbsent(idServicio, k -> new StringJoiner(", "))
                        .add(rs.getString("nombre"));
            }
        } catch (SQLException e) {
            throw traducir("No se pudo leer el resumen de estilistas por servicio", e);
        }
        Map<Integer, String> resultado = new LinkedHashMap<>();
        agrupados.forEach((k, v) -> resultado.put(k, v.toString()));
        return resultado;
    }

    @Override
    public void guardarEstilistas(int idServicio, List<Integer> idsEstilistas) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDel = con.prepareStatement(SQL_BORRAR_ESTILISTAS_SERVICIO)) {
                    psDel.setInt(1, idServicio);
                    psDel.executeUpdate();
                }
                if (idsEstilistas != null && !idsEstilistas.isEmpty()) {
                    try (PreparedStatement psIns = con.prepareStatement(SQL_INSERTAR_ESTILISTA_SERVICIO)) {
                        for (Integer idEstilista : idsEstilistas) {
                            psIns.setInt(1, idServicio);
                            psIns.setInt(2, idEstilista);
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
            throw traducir("No se pudieron guardar los estilistas del servicio", e);
        }
    }

    // ------------------------------------------------------------ apoyo

    private List<Servicio> consultar(String sql) throws PersistenciaException {
        List<Servicio> lista = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los servicios", e);
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Hay datos inválidos guardados en la tabla servicio: " + e.getMessage(), e);
        }
        return lista;
    }

    /** Convierte la fila actual en un objeto Servicio. */
    private Servicio mapear(ResultSet rs) throws SQLException {
        Servicio s = new Servicio(
                rs.getString("nombre"),
                CategoriaServicio.valueOf(rs.getString("categoria")),
                rs.getInt("precio"),
                rs.getInt("duracion_min"));
        s.setId(rs.getInt("id_servicio"));
        s.setActivo(rs.getBoolean("activo"));
        return s;
    }

    private void asignar(PreparedStatement ps, Servicio s) throws SQLException {
        ps.setString(1, s.getNombre());
        ps.setString(2, s.getCategoria().name());
        ps.setInt(3, s.getPrecio());
        ps.setInt(4, s.getDuracionMin());
        ps.setBoolean(5, s.isActivo());
    }
}
