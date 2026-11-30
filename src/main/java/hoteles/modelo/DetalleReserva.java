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

@Entity
@Table(name = "detalle_reserva")
public class DetalleReserva {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private int idDetalle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_habitacion")
    private Habitacion habitacion;

    @Column(name = "precio_noche_aplicado")
    private double precioNocheAplicado;

    /** Constructor vacío que necesita JPA. */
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
