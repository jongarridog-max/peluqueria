package cl.duoc.peluqueria.model;

import cl.duoc.peluqueria.util.Validaciones;

public class Producto implements Cobrable {
    private int id;
    private String nombre;
    private String marca;
    private int precio;
    private int stock;

    public Producto(String nombre, String marca, int precio, int stock) {
        setNombre(nombre);
        setMarca(marca);
        setPrecio(precio);
        setStock(stock);
    }

    @Override public int getId() { return id; }
    public void setId(int id) {
        if (id < 0) throw new IllegalArgumentException("El identificador no puede ser negativo.");
        this.id = id;
    }

    @Override public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = Validaciones.texto(nombre, "El nombre del producto", 80); }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = Validaciones.texto(marca, "La marca", 50); }

    @Override public int getPrecio() { return precio; }
    public void setPrecio(int precio) {
        if (precio <= 0) throw new IllegalArgumentException("El precio debe ser mayor que cero.");
        this.precio = precio;
    }

    public int getStock() { return stock; }
    public void setStock(int stock) {
        if (stock < 0) throw new IllegalArgumentException("El stock no puede ser negativo.");
        this.stock = stock;
    }

    @Override public String toString() { return nombre + " (" + marca + ")"; }
}
