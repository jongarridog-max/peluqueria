package cl.duoc.peluqueria.dao;

import cl.duoc.peluqueria.database.DatabaseConnection;
import cl.duoc.peluqueria.exception.PersistenciaException;

import java.sql.Connection;
import java.sql.SQLException;

public abstract class BaseDao {

    protected Connection obtenerConexion() throws SQLException {
        return DatabaseConnection.getConnection();
    }

    /** Traduce los errores más comunes de MySQL a mensajes que entiende el usuario. */
    protected PersistenciaException traducir(String operacion, SQLException e) {
        String estado = e.getSQLState();
        if (estado != null && estado.startsWith("08")) {
            return new PersistenciaException(operacion + ": no se pudo conectar con MySQL. Revisa que el "
                    + "servidor esté encendido y que config.properties sea correcto.", e);
        }
        return switch (e.getErrorCode()) {
            case 1045 -> new PersistenciaException(operacion + ": usuario o clave de MySQL incorrectos.", e);
            case 1062 -> new PersistenciaException(operacion + ": ya existe un registro con ese valor único "
                    + "(por ejemplo, un nombre o un RUT repetido).", e);
            case 1451 -> new PersistenciaException(operacion + ": el registro está en uso (por ejemplo, en "
                    + "citas). Desactívalo en lugar de eliminarlo.", e);
            case 3819 -> new PersistenciaException(operacion + ": algún dato no cumple las reglas de la "
                    + "base de datos.", e);
            default -> new PersistenciaException(operacion + ": " + e.getMessage(), e);
        };
    }
}
