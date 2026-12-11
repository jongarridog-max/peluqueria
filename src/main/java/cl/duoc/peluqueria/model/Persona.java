package cl.duoc.peluqueria.model;

import cl.duoc.peluqueria.util.Validaciones;

public abstract class Persona {
    private int id;
    private String rut;
    private String nombre;
    private String apellido;
    private String telefono;
    private String correo;

    protected Persona(String rut, String nombre, String apellido, String telefono, String correo) {
        setRut(rut);
        setNombre(nombre);
        setApellido(apellido);
        setTelefono(telefono);
        setCorreo(correo);
    }

    public int getId() { return id; }
    public void setId(int id) {
        if (id < 0) throw new IllegalArgumentException("El identificador no puede ser negativo.");
        this.id = id;
    }

    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = Validaciones.rut(rut); }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = Validaciones.texto(nombre, "El nombre", 60); }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = Validaciones.texto(apellido, "El apellido", 60); }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = Validaciones.telefono(telefono); }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = Validaciones.correo(correo); }

    public String getNombreCompleto() { return nombre + " " + apellido; }

    /** Cada tipo de persona dice cuál es su rol (polimorfismo). */
    public abstract String getRol();

    @Override public String toString() { return getNombreCompleto(); }
}
