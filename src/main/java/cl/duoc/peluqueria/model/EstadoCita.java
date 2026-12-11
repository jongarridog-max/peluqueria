package cl.duoc.peluqueria.model;

public enum EstadoCita {
    PENDIENTE("Pendiente"), CONFIRMADA("Confirmada"), ATENDIDA("Atendida"),
    CANCELADA("Cancelada"), NO_ASISTIO("No asistió");

    private final String etiqueta;
    EstadoCita(String etiqueta) { this.etiqueta = etiqueta; }

    /** Las citas canceladas o no asistidas liberan el horario del estilista. */
    public boolean ocupaAgenda() {
        return this != CANCELADA && this != NO_ASISTIO;
    }

    @Override public String toString() { return etiqueta; }
}
