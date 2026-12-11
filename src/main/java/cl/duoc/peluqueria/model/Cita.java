package cl.duoc.peluqueria.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Cita {
    private int id;
    private Cliente cliente;
    private Estilista estilista;
    private LocalDateTime inicio;
    private EstadoCita estado = EstadoCita.PENDIENTE;
    private final List<ItemCita> items = new ArrayList<>();

    public Cita(Cliente cliente, Estilista estilista, LocalDateTime inicio) {
        setCliente(cliente);
        setEstilista(estilista);
        setInicio(inicio);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) {
        if (cliente == null) throw new IllegalArgumentException("Selecciona un cliente.");
        this.cliente = cliente;
    }

    public Estilista getEstilista() { return estilista; }
    public void setEstilista(Estilista estilista) {
        if (estilista == null) throw new IllegalArgumentException("Selecciona un estilista.");
        if (!estilista.isActivo()) throw new IllegalArgumentException(estilista.getNombreCompleto() + " no está activo.");
        this.estilista = estilista;
    }

    public LocalDateTime getInicio() { return inicio; }
    public void setInicio(LocalDateTime inicio) {
        if (inicio == null) throw new IllegalArgumentException("Selecciona la fecha y la hora.");
        this.inicio = inicio;
    }

    public EstadoCita getEstado() { return estado; }
    public void setEstado(EstadoCita estado) { this.estado = estado; }

    public List<ItemCita> getItems() { return Collections.unmodifiableList(items); }

    /** Regla: el estilista debe poder atender la categoría del servicio y el servicio debe estar activo. */
    public void agregarServicio(Servicio servicio) {
        if (!servicio.isActivo()) {
            throw new IllegalArgumentException("El servicio " + servicio.getNombre() + " está inactivo.");
        }
        if (!estilista.getEspecialidad().puedeAtender(servicio.getCategoria())) {
            throw new IllegalArgumentException(estilista.getNombreCompleto() + " (" + estilista.getEspecialidad()
                    + ") no atiende servicios de " + servicio.getCategoria() + ".");
        }
        items.add(new CitaServicio(servicio));
    }

    /** Agrega un servicio explícitamente asignado al estilista en estilista_servicio. */
    public void agregarServicioAsignado(Servicio servicio) {
        if (!servicio.isActivo()) {
            throw new IllegalArgumentException("El servicio " + servicio.getNombre() + " está inactivo.");
        }
        items.add(new CitaServicio(servicio));
    }

    public void agregarProducto(Producto producto, int cantidad) {
        items.add(new CitaProducto(producto, cantidad));
    }

    /** Para reconstruir una cita desde la base de datos (sin volver a validar reglas de agenda). */
    public void cargarItem(ItemCita item) { items.add(item); }

    public int calcularDuracionTotal() { return items.stream().mapToInt(ItemCita::getDuracionMin).sum(); }
    public int calcularTotal() { return items.stream().mapToInt(ItemCita::getSubtotal).sum(); }
    public LocalDateTime getFin() { return inicio.plusMinutes(calcularDuracionTotal()); }

    public void validarParaGuardar() {
        if (calcularDuracionTotal() == 0) {
            throw new IllegalArgumentException("La cita debe incluir al menos un servicio.");
        }
    }
}
