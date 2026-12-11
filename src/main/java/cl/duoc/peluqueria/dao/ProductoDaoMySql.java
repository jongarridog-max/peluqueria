package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.Producto;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ProductoDaoMySql extends BaseDao implements ProductoDAO {

    private static final String COLUMNAS = "id_producto, nombre, marca, precio, stock";
    private static final String SQL_LISTAR = "SELECT " + COLUMNAS + " FROM producto ORDER BY nombre";
    private static final String SQL_LISTAR_CON_STOCK =
            "SELECT " + COLUMNAS + " FROM producto WHERE stock > 0 ORDER BY nombre";
    private static final String SQL_INSERTAR =
            "INSERT INTO producto (nombre, marca, precio, stock) VALUES (?, ?, ?, ?)";
    private static final String SQL_ACTUALIZAR =
            "UPDATE producto SET nombre = ?, marca = ?, precio = ?, stock = ? WHERE id_producto = ?";
    private static final String SQL_ELIMINAR = "DELETE FROM producto WHERE id_producto = ?";

    @Override
    public List<Producto> listar() throws PersistenciaException {
        return consultar(SQL_LISTAR);
    }

    @Override
    public List<Producto> listarConStock() throws PersistenciaException {
        return consultar(SQL_LISTAR_CON_STOCK);
    }

    @Override
    public void insertar(Producto producto) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_INSERTAR, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, producto);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                if (claves.next()) {
                    producto.setId(claves.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo registrar el producto", e);
        }
    }

    @Override
    public void actualizar(Producto producto) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ACTUALIZAR)) {
            asignar(ps, producto);
            ps.setInt(5, producto.getId());
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un producto con ID " + producto.getId() + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo actualizar el producto", e);
        }
    }

    @Override
    public void eliminar(int id) throws PersistenciaException {
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
            ps.setInt(1, id);
            if (ps.executeUpdate() == 0) {
                throw new PersistenciaException("No existe un producto con ID " + id + ".");
            }
        } catch (SQLException e) {
            throw traducir("No se pudo eliminar el producto", e);
        }
    }

    private List<Producto> consultar(String sql) throws PersistenciaException {
        List<Producto> lista = new ArrayList<>();
        try (Connection con = obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(mapear(rs));
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los productos", e);
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Hay datos inválidos en la tabla producto: " + e.getMessage(), e);
        }
        return lista;
    }

    private Producto mapear(ResultSet rs) throws SQLException {
        Producto p = new Producto(
                rs.getString("nombre"),
                rs.getString("marca"),
                rs.getInt("precio"),
                rs.getInt("stock"));
        p.setId(rs.getInt("id_producto"));
        return p;
    }

    private void asignar(PreparedStatement ps, Producto p) throws SQLException {
        ps.setString(1, p.getNombre());
        ps.setString(2, p.getMarca());
        ps.setInt(3, p.getPrecio());
        ps.setInt(4, p.getStock());
    }
}
