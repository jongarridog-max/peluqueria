package cl.duoc.peluqueria.model;

public class Estilista extends Persona {
    private Especialidad especialidad;
    private boolean activo = true;

    public Estilista(String rut, String nombre, String apellido, String telefono, String correo,
                     Especialidad especialidad) {
        super(rut, nombre, apellido, telefono, correo);
        setEspecialidad(especialidad);
    }

    public Especialidad getEspecialidad() { return especialidad; }
    public void setEspecialidad(Especialidad especialidad) {
        if (especialidad == null) throw new IllegalArgumentException("Selecciona una especialidad.");
        this.especialidad = especialidad;
    }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override public String getRol() { return "Estilista"; }
}
