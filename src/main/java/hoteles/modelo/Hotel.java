package hoteles.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Hotel con sus habitaciones.
 * <p>
 * JPA: entidad de la tabla {@code hotel}. La relación 1 hotel : N habitaciones es una composición:
 * {@code @OneToMany(mappedBy = "hotel")} dice que la clave ajena está en {@code habitacion.id_hotel}
 * (lado propietario: {@link Habitacion#getHotel()}), {@code cascade = ALL} hace que guardar o borrar el
 * hotel guarde o borre sus habitaciones y {@code orphanRemoval} borra una habitación que se quite de la lista.
 * Las habitaciones se cargan de forma perezosa (LAZY, valor por defecto de @OneToMany); las consultas de
 * {@code JPAHotelDAO} las traen ya cargadas con {@code JOIN FETCH} para evitar el problema de las N+1 consultas.
 */
@Entity
@Table(name = "hotel")
public class Hotel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hotel")
    private int idHotel;

    @Column(name = "nombre", nullable = false, length = Validaciones.MAX_NOMBRE_HOTEL)
    private String nombre;

    @Column(name = "ciudad", nullable = false, length = Validaciones.MAX_CIUDAD)
    private String ciudad;

    @Column(name = "direccion", nullable = false, length = Validaciones.MAX_DIRECCION)
    private String direccion;

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("idHabitacion ASC")
    private List<Habitacion> habitaciones = new ArrayList<>();

    /** Constructor sin parámetros que necesita JPA. */
    protected Hotel() {
    }

    public Hotel(int idHotel, String nombre, String ciudad, String direccion) {
        setIdHotel(idHotel); setNombre(nombre); setCiudad(ciudad); setDireccion(direccion);
    }
    /** Hotel todavía no guardado: su id (0 hasta entonces) lo asigna la base de datos al insertarlo. */
    public Hotel(String nombre, String ciudad, String direccion) {
        setNombre(nombre); setCiudad(ciudad); setDireccion(direccion);
    }
    public int getIdHotel() { return idHotel; }
    public void setIdHotel(int v) {
        if (v <= 0) throw new IllegalArgumentException("El identificador del hotel debe ser positivo.");
        idHotel = v;
    }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = Validaciones.nombreHotel(v); }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String v) { ciudad = Validaciones.ciudad(v); }
    public String getDireccion() { return direccion; }
    public void setDireccion(String v) { direccion = Validaciones.direccion(v); }
    public List<Habitacion> getHabitaciones() { return Collections.unmodifiableList(habitaciones); }

    /**
     * Añade la habitación al hotel y mantiene los dos lados de la relación: la habitación queda apuntando
     * a este hotel, que es lo que JPA guarda en la columna {@code id_hotel}.
     */
    public void anadirHabitacion(Habitacion h) {
        if (h == null) throw new IllegalArgumentException("La habitación no puede ser nula.");
        if (habitaciones.stream().anyMatch(x -> x == h
                || (h.getIdHabitacion() != 0 && x.getIdHabitacion() == h.getIdHabitacion())))
            throw new IllegalArgumentException("La habitación ya está añadida.");
        habitaciones.add(h);
        h.asignarHotel(this);
    }
    public List<Habitacion> listarHabitaciones() { return getHabitaciones(); }
    public List<Habitacion> buscarPorCategoria(String categoria) {
        if (categoria == null || categoria.isBlank()) return List.of();
        return habitaciones.stream().filter(h -> h.getCategoria().equalsIgnoreCase(categoria.trim())).toList();
    }
    public long contarHabitacionesDisponibles(LocalDate entrada, LocalDate salida, List<Reserva> reservas) {
        return habitaciones.stream().filter(h -> h.estaDisponible(entrada, salida, reservas)).count();
    }
    @Override public String toString() {
        return nombre + " (id " + idHotel + ") | " + ciudad + " | " + direccion + " | "
               + habitaciones.size() + (habitaciones.size() == 1 ? " habitación" : " habitaciones");
    }
}
