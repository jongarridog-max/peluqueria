package cl.duoc.peluqueria.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.Label;

import java.util.List;
import java.util.Optional;

public final class Mensajes {

    private Mensajes() {}

    public static void exito(Label etiqueta, String mensaje) { mostrar(etiqueta, mensaje, "#e8f5e9", "#81c784", "#1b5e20"); }
    public static void info(Label etiqueta, String mensaje) { mostrar(etiqueta, mensaje, "#e3f2fd", "#90caf9", "#0d47a1"); }
    public static void error(Label etiqueta, String mensaje) { mostrar(etiqueta, mensaje, "#ffebee", "#e57373", "#b71c1c"); }

    private static void mostrar(Label etiqueta, String mensaje, String fondo, String borde, String texto) {
        etiqueta.setStyle("-fx-padding: 8 10 8 10; -fx-background-color: " + fondo
                + "; -fx-border-color: " + borde + "; -fx-text-fill: " + texto
                + "; -fx-background-radius: 6; -fx-border-radius: 6;");
        etiqueta.setText(mensaje);
    }

    /** Cuadro de confirmación; devuelve true solo si el usuario responde Sí. */
    public static boolean confirmar(String pregunta) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, pregunta, ButtonType.YES, ButtonType.NO);
        alerta.setTitle("Confirmar");
        alerta.setHeaderText(null);
        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == ButtonType.YES;
    }

    /** Diálogo para seleccionar un motivo de una lista; devuelve vacío si se cancela. */
    public static Optional<String> elegirMotivo(String titulo, String pregunta, List<String> opciones) {
        ChoiceDialog<String> dialogo = new ChoiceDialog<>(opciones.get(0), opciones);
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(null);
        dialogo.setContentText(pregunta);
        return dialogo.showAndWait();
    }
}
