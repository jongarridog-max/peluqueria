package cl.duoc.peluqueria.model;

import cl.duoc.peluqueria.util.Validaciones;

public class Servicio implements Cobrable {
    private int id;
    private String nombre;
    private CategoriaServicio categoria;
    private int precio;
    private int duracionMin;
    private boolean activo = true;

    public Servicio(String nombre, CategoriaServicio categoria, int precio, int duracionMin) {
        setNombre(nombre);
        setCategoria(categoria);
        setPrecio(precio);
        setDuracionMin(duracionMin);
    }

    @Override public int getId() { return id; }
    public void setId(int id) {
        if (id < 0) throw new IllegalArgumentException("El identificador no puede ser negativo.");
        this.id = id;
    }

    @Override public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = Validaciones.texto(nombre, "El nombre del servicio", 80); }

    public CategoriaServicio getCategoria() { return categoria; }
    public void setCategoria(CategoriaServicio categoria) {
        if (categoria == null) throw new IllegalArgumentException("Selecciona una categoría.");
        this.categoria = categoria;
    }

    @Override public int getPrecio() { return precio; }
    public void setPrecio(int precio) {
        if (precio <= 0) throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        this.precio = precio;
    }

    public int getDuracionMin() { return duracionMin; }
    public void setDuracionMin(int duracionMin) {
        if (duracionMin < 15 || duracionMin > 480 || duracionMin % 15 != 0) {
            throw new IllegalArgumentException("La duración debe ser múltiplo de 15 minutos, entre 15 y 480.");
        }
        this.duracionMin = duracionMin;
    }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override public String toString() { return nombre; }
}
