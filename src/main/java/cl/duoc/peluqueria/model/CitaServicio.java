package cl.duoc.peluqueria.model;

public class CitaServicio extends ItemCita {
    private final int duracionAplicada;

    /** Al agendar: toma el precio y la duración vigentes del servicio. */
    public CitaServicio(Servicio servicio) {
        this(servicio, servicio.getPrecio(), servicio.getDuracionMin());
    }

    /** Al leer de la base de datos: usa los valores guardados en la cita. */
    public CitaServicio(Servicio servicio, int precioAplicado, int duracionAplicada) {
        super(servicio, precioAplicado);
        if (duracionAplicada <= 0) throw new IllegalArgumentException("La duración debe ser mayor que cero.");
        this.duracionAplicada = duracionAplicada;
    }

    @Override public int getSubtotal() { return getPrecioAplicado(); }
    @Override public int getDuracionMin() { return duracionAplicada; }
}
