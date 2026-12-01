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

import java.time.LocalDate;
import java.util.List;

/**
 * Habitación de un hotel.
 * <p>
 * JPA: entidad de la tabla {@code habitacion}. Es el lado propietario de la relación con {@link Hotel}:
 * {@code @ManyToOne} + {@code @JoinColumn(name = "id_hotel")} es la clave ajena. Se carga LAZY porque
 * casi nunca hace falta el hotel cuando se trabaja con una habitación (siempre se llega a ella desde el hotel
 * o desde una reserva). La restricción UNIQUE (id_hotel, numero) evita números repetidos dentro de un hotel.
 */
@Entity
@Table(name = "habitacion",
        uniqueConstraints = @UniqueConstraint(name = "uq_habitacion_numero", columnNames = {"id_hotel", "numero"}))
public class Habitacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_habitacion")
    private int idHabitacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_hotel", nullable = false)
    private Hotel hotel;

    @Column(name = "numero", nullable = false, length = Validaciones.MAX_NUMERO_HABITACION)
    private String numero;

    @Column(name = "categoria", nullable = false, length = Validaciones.MAX_CATEGORIA)
    private String categoria;

    @Column(name = "capacidad", nullable = false)
    private int capacidad;

    @Column(name = "precio_noche", nullable = false, columnDefinition = "DECIMAL(10,2)")
    private double precioNoche;

    /** Constructor sin parámetros que necesita JPA. */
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
    /** Hotel al que pertenece (null si todavía no se ha añadido a ninguno). */
    public Hotel getHotel() { return hotel; }
    /** Solo lo llama {@link Hotel#anadirHabitacion(Habitacion)}, para mantener la relación en los dos sentidos. */
    void asignarHotel(Hotel h) { hotel = h; }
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
