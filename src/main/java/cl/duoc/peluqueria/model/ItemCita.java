package cl.duoc.peluqueria.model;

public abstract class ItemCita {
    private final Cobrable item;
    private final int precioAplicado;  // precio del momento en que se agendó

    protected ItemCita(Cobrable item, int precioAplicado) {
        if (item == null) throw new IllegalArgumentException("El ítem no puede ser nulo.");
        if (precioAplicado < 0) throw new IllegalArgumentException("El precio no puede ser negativo.");
        this.item = item;
        this.precioAplicado = precioAplicado;
    }

    public Cobrable getItem() { return item; }
    public int getPrecioAplicado() { return precioAplicado; }

    public abstract int getSubtotal();     // cada tipo de línea calcula el suyo (polimorfismo)
    public abstract int getDuracionMin();  // los productos no consumen tiempo de agenda
}
