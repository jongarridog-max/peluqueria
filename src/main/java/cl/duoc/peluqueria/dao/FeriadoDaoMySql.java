package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.FeriadoBloqueado;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FeriadoDaoMySql extends BaseDao implements FeriadoDAO {

    private static volatile boolean tablaVerificada = false;

    private static final String SQL_CREAR_TABLA =
            "CREATE TABLE IF NOT EXISTS feriado_bloqueado ("
                    + "fecha DATE NOT NULL, "
                    + "motivo VARCHAR(120) NOT NULL, "
                    + "CONSTRAINT pk_feriado_bloqueado PRIMARY KEY (fecha)"
                    + ") ENGINE=InnoDB";
    private static final String SQL_BUSCAR =
            "SELECT fecha, motivo FROM feriado_bloqueado WHERE fecha = ?";
    private static final String SQL_LISTAR =
            "SELECT fecha, motivo FROM feriado_bloqueado ORDER BY fecha";
    private static final String SQL_GUARDAR =
            "INSERT INTO feriado_bloqueado (fecha, motivo) VALUES (?, ?) "
                    + "ON DUPLICATE KEY UPDATE motivo = VALUES(motivo)";
    private static final String SQL_ELIMINAR =
            "DELETE FROM feriado_bloqueado WHERE fecha = ?";

    private void asegurarTabla(Connection con) throws SQLException {
        if (!tablaVerificada) {
            try (Statement st = con.createStatement()) {
                st.execute(SQL_CREAR_TABLA);
            }
            tablaVerificada = true;
        }
    }

    @Override
    public Optional<FeriadoBloqueado> buscarPorFecha(LocalDate fecha) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            asegurarTabla(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_BUSCAR)) {
                ps.setDate(1, Date.valueOf(fecha));
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new FeriadoBloqueado(
                            rs.getDate("fecha").toLocalDate(),
                            rs.getString("motivo")));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudo verificar si la fecha es feriado", e);
        }
    }

    @Override
    public List<FeriadoBloqueado> listar() throws PersistenciaException {
        List<FeriadoBloqueado> lista = new ArrayList<>();
        try (Connection con = obtenerConexion()) {
            asegurarTabla(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_LISTAR);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new FeriadoBloqueado(
                            rs.getDate("fecha").toLocalDate(),
                            rs.getString("motivo")));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron listar los días feriados", e);
        }
        return lista;
    }

    @Override
    public void guardar(FeriadoBloqueado feriado) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            asegurarTabla(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_GUARDAR)) {
                ps.setDate(1, Date.valueOf(feriado.fecha()));
                ps.setString(2, feriado.motivo());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw traducir("No se pudo bloquear el día feriado", e);
        }
    }

    @Override
    public void eliminar(LocalDate fecha) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            asegurarTabla(con);
            try (PreparedStatement ps = con.prepareStatement(SQL_ELIMINAR)) {
                ps.setDate(1, Date.valueOf(fecha));
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw traducir("No se pudo desbloquear el día feriado", e);
        }
    }
}
