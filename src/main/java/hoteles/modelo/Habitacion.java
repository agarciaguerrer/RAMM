package hoteles.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "habitacion")
public class Habitacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_habitacion")
    private int idHabitacion;

    private int capacidad;
    private String numero, categoria;

    @Column(name = "precio_noche")
    private double precioNoche;

    /** Constructor vacío que necesita JPA. */
    protected Habitacion() {
    }


    public Habitacion(int idHabitacion, String numero, String categoria, int capacidad, double precioNoche) {
        setIdHabitacion(idHabitacion); setNumero(numero); setCategoria(categoria);
        setCapacidad(capacidad); setPrecioNoche(precioNoche);
    }
    /** Habitación todavía no guardada: su id (0 hasta entonces) lo asigna la base de datos al insertarla. */
    public Habitacion(String numero, String categoria, int capacidad, double precioNoche) {
        setNumero(numero); setCategoria(categoria); setCapacidad(capacidad); setPrecioNoche(precioNoche);
    }
    public int getIdHabitacion() { return idHabitacion; }
    public void setIdHabitacion(int v) {
        if (v <= 0) throw new IllegalArgumentException("El identificador debe ser positivo.");
        idHabitacion = v;
    }
    public String getNumero() { return numero; }
    public void setNumero(String v) { numero = Validaciones.numeroHabitacion(v); }
    public String getCategoria() { return categoria; }
    public void setCategoria(String v) { categoria = Validaciones.categoria(v); }
    public int getCapacidad() { return capacidad; }
    public void setCapacidad(int v) { capacidad = Validaciones.capacidad(v); }
    public double getPrecioNoche() { return precioNoche; }
    public void setPrecioNoche(double v) { precioNoche = Validaciones.precio(v); }
    public boolean validarCapacidad(int personas) { return personas > 0 && personas <= capacidad; }

    public boolean estaDisponible(LocalDate entrada, LocalDate salida, List<Reserva> reservas) {
        if (entrada == null || salida == null || !salida.isAfter(entrada))
            throw new IllegalArgumentException("La salida debe ser posterior a la entrada.");
        if (reservas == null) return true;
        return reservas.stream().noneMatch(r -> r != null && r.getEstado() != EstadoReserva.CANCELADA
            && r.getFechaEntrada().isBefore(salida) && entrada.isBefore(r.getFechaSalida())
            && r.getDetalles().stream().anyMatch(d ->
                d.getHabitacion().getIdHabitacion() == idHabitacion));
    }
    @Override public String toString() {
        return "Habitación " + numero + " (id " + idHabitacion + ") | " + categoria + " | capacidad: "
               + capacidad + (capacidad == 1 ? " persona" : " personas")
               + " | " + String.format("%.2f", precioNoche) + " €/noche";
    }
}
