package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.exception.PersistenciaException;
import cl.duoc.peluqueria.model.HorarioEstilista;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class HorarioDaoMySql extends BaseDao implements HorarioDAO {

    private static final String SQL = "SELECT id_estilista, hora_inicio, hora_fin FROM horario_estilista "
            + "WHERE id_estilista = ? AND dia_semana = ?";
    private static final String SQL_LISTAR =
            "SELECT id_estilista, dia_semana, hora_inicio, hora_fin FROM horario_estilista "
                    + "WHERE id_estilista = ? ORDER BY dia_semana";
    private static final String SQL_BORRAR =
            "DELETE FROM horario_estilista WHERE id_estilista = ?";
    private static final String SQL_INSERTAR =
            "INSERT INTO horario_estilista (id_estilista, dia_semana, hora_inicio, hora_fin) VALUES (?, ?, ?, ?)";

    @Override
    public Optional<HorarioEstilista> buscar(int idEstilista, DayOfWeek dia) throws PersistenciaException {
        try (Connection con = obtenerConexion(); PreparedStatement ps = con.prepareStatement(SQL)) {
            ps.setInt(1, idEstilista);
            ps.setInt(2, dia.getValue());  // 1 = lunes ... 7 = domingo, igual que la tabla
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new HorarioEstilista(rs.getInt("id_estilista"), dia,
                        rs.getTime("hora_inicio").toLocalTime(), rs.getTime("hora_fin").toLocalTime()));
            }
        } catch (SQLException e) {
            throw traducir("No se pudo leer el horario del estilista", e);
        }
    }

    @Override
    public List<HorarioEstilista> listarPorEstilista(int idEstilista) throws PersistenciaException {
        List<HorarioEstilista> lista = new ArrayList<>();
        try (Connection con = obtenerConexion(); PreparedStatement ps = con.prepareStatement(SQL_LISTAR)) {
            ps.setInt(1, idEstilista);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new HorarioEstilista(
                            rs.getInt("id_estilista"),
                            DayOfWeek.of(rs.getInt("dia_semana")),
                            rs.getTime("hora_inicio").toLocalTime(),
                            rs.getTime("hora_fin").toLocalTime()));
                }
            }
        } catch (SQLException e) {
            throw traducir("No se pudieron leer los horarios del estilista", e);
        }
        return lista;
    }

    @Override
    public void guardarHorarios(int idEstilista, List<HorarioEstilista> horarios) throws PersistenciaException {
        try (Connection con = obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement psDel = con.prepareStatement(SQL_BORRAR)) {
                    psDel.setInt(1, idEstilista);
                    psDel.executeUpdate();
                }
                if (horarios != null && !horarios.isEmpty()) {
                    try (PreparedStatement psIns = con.prepareStatement(SQL_INSERTAR)) {
                        for (HorarioEstilista h : horarios) {
                            psIns.setInt(1, idEstilista);
                            psIns.setInt(2, h.dia().getValue());
                            psIns.setTime(3, Time.valueOf(h.inicio()));
                            psIns.setTime(4, Time.valueOf(h.fin()));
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
            throw traducir("No se pudieron guardar los horarios del estilista", e);
        }
    }
}
