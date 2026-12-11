package cl.duoc.peluqueria.model;

import java.time.LocalDate;

public class Cliente extends Persona {
    private String observaciones;
    private LocalDate fechaRegistro = LocalDate.now();

    public Cliente(String rut, String nombre, String apellido, String telefono, String correo) {
        super(rut, nombre, apellido, telefono, correo);
    }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) {
        if (observaciones != null && observaciones.length() > 255) {
            throw new IllegalArgumentException("Las observaciones no pueden superar los 255 caracteres.");
        }
        this.observaciones = (observaciones == null || observaciones.isBlank()) ? null : observaciones.trim();
    }

    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDate fechaRegistro) { this.fechaRegistro = fechaRegistro; }

    @Override public String getRol() { return "Cliente"; }
}
