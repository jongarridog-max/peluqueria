package cl.duoc.peluqueria.model;

public class CitaProducto extends ItemCita {
    private final int cantidad;

    public CitaProducto(Producto producto, int cantidad) {
        this(producto, cantidad, producto.getPrecio());
    }

    public CitaProducto(Producto producto, int cantidad, int precioAplicado) {
        super(producto, precioAplicado);
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        this.cantidad = cantidad;
    }

    public int getCantidad() { return cantidad; }

    @Override public int getSubtotal() { return getPrecioAplicado() * cantidad; }
    @Override public int getDuracionMin() { return 0; }
}
