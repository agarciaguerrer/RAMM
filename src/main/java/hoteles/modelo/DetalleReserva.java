package hoteles.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Línea de una reserva: una habitación y el precio por noche que se le aplicó.
 * <p>
 * JPA: entidad de la tabla {@code detalle_reserva}, que es la tabla intermedia de la relación muchos a
 * muchos Reserva - Habitacion con un dato propio (el precio aplicado). Por eso se mapea como entidad con
 * dos {@code @ManyToOne} y no como un {@code @ManyToMany} sin más.
 */
@Entity
@Table(name = "detalle_reserva",
        uniqueConstraints = @UniqueConstraint(name = "uq_detalle_reserva_habitacion",
                columnNames = {"id_reserva", "id_habitacion"}))
public class DetalleReserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private int idDetalle;

    /** Reserva a la que pertenece (lado propietario de la relación Reserva 1 : N DetalleReserva). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_reserva", nullable = false)
    private Reserva reserva;

    /** La habitación se carga siempre (EAGER, valor por defecto de @ManyToOne): hace falta para mostrar el detalle. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_habitacion", nullable = false)
    private Habitacion habitacion;

    @Column(name = "precio_noche_aplicado", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private double precioNocheAplicado;

    /** Constructor sin parámetros que necesita JPA. */
    protected DetalleReserva() {
    }

    public DetalleReserva(int idDetalle, Habitacion habitacion, double precioNocheAplicado) {
        setIdDetalle(idDetalle); setHabitacion(habitacion); setPrecioNocheAplicado(precioNocheAplicado);
    }
    /** Detalle todavía no guardado: su id (0 hasta entonces) lo asigna la base de datos al insertarlo. */
    public DetalleReserva(Habitacion habitacion, double precioNocheAplicado) {
        setHabitacion(habitacion); setPrecioNocheAplicado(precioNocheAplicado);
    }
    public int getIdDetalle() { return idDetalle; }
    public void setIdDetalle(int v) {
        if (v <= 0) throw new IllegalArgumentException("El identificador debe ser positivo.");
        idDetalle = v;
    }
    /** Reserva a la que pertenece (null si todavía no se ha añadido a ninguna). */
    public Reserva getReserva() { return reserva; }
    /** Solo lo llama {@link Reserva#anadirDetalle(DetalleReserva)}, para mantener la relación en los dos sentidos. */
    void asignarReserva(Reserva r) { reserva = r; }
    public Habitacion getHabitacion() { return habitacion; }
    public void setHabitacion(Habitacion v) {
        if (v == null) throw new IllegalArgumentException("Debe indicarse una habitación.");
        habitacion = v;
    }
    public double getPrecioNocheAplicado() { return precioNocheAplicado; }
    public void setPrecioNocheAplicado(double v) {
        if (!Double.isFinite(v) || v < 0) throw new IllegalArgumentException("El precio no puede ser negativo.");
        precioNocheAplicado = v;
    }
    public double calcularSubtotal(int noches) {
        if (noches <= 0) throw new IllegalArgumentException("Las noches deben ser positivas.");
        return precioNocheAplicado * noches;
    }
    @Override public String toString() {
        return "Habitación " + habitacion.getNumero() + " (" + habitacion.getCategoria() + ") | "
               + String.format("%.2f", precioNocheAplicado) + " €/noche";
    }
}
