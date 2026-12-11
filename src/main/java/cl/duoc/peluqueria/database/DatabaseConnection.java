package cl.duoc.peluqueria.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Único lugar del proyecto que conoce los datos de conexión (se leen de config.properties). */
public final class DatabaseConnection {

    private static final Properties props = new Properties();
    private static String errorConfiguracion = null;

    static {
        try (InputStream in = DatabaseConnection.class.getResourceAsStream("/config.properties")) {
            if (in == null) {
                errorConfiguracion = "No se encontró config.properties. Copia config.example.properties "
                        + "como config.properties y completa tus datos.";
            } else {
                props.load(in);
            }
        } catch (IOException e) {
            errorConfiguracion = "Error al leer config.properties: " + e.getMessage();
        }
    }

    private DatabaseConnection() {}

    /** Abre una conexión nueva. Quien la reciba debe cerrarla (try-with-resources). */
    public static Connection getConnection() throws SQLException {
        if (errorConfiguracion != null) {
            throw new SQLException(errorConfiguracion);
        }
        String url = props.getProperty("db.url");
        String usuario = props.getProperty("db.user");
        String clave = props.getProperty("db.password", "");
        if (url == null || url.isBlank() || usuario == null || usuario.isBlank()) {
            throw new SQLException("Faltan db.url o db.user en config.properties.");
        }
        return DriverManager.getConnection(url, usuario, clave);
    }
}
