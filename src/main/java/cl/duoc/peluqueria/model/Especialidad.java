package cl.duoc.peluqueria.model;

public enum Especialidad {
    CORTE("Corte"), BARBERIA("Barbería"), COLOR("Color"),
    TRATAMIENTO("Tratamiento"), PEINADO("Peinado y estética"),
    GENERAL("General (todos los servicios)");

    private final String etiqueta;
    Especialidad(String etiqueta) { this.etiqueta = etiqueta; }

    /** GENERAL atiende todo; las demás solo su propia categoría. */
    public boolean puedeAtender(CategoriaServicio categoria) {
        return this == GENERAL || this.name().equals(categoria.name());
    }

    @Override public String toString() { return etiqueta; }
}
