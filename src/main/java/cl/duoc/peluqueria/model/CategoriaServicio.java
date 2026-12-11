package cl.duoc.peluqueria.model;

public enum CategoriaServicio {
    CORTE("Corte"), BARBERIA("Barbería"), COLOR("Color"),
    TRATAMIENTO("Tratamiento"), PEINADO("Peinado y estética");

    private final String etiqueta;
    CategoriaServicio(String etiqueta) { this.etiqueta = etiqueta; }
    @Override public String toString() { return etiqueta; }  // lo que ve el usuario en el ComboBox
}
