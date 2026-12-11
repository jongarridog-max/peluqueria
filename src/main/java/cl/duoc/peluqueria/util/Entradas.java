package cl.duoc.peluqueria.util;

public final class Entradas {

    private Entradas() {}

    /** Convierte texto a entero o lanza IllegalArgumentException con el mensaje indicado. */
    public static int entero(String texto, String mensajeError) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IllegalArgumentException(mensajeError);
        }
    }
}
