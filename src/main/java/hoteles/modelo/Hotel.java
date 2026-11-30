package hoteles.modelo;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Entity
@Table(name = "hotel")
public class Hotel {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_hotel")
    private int idHotel;

    private String nombre, ciudad, direccion;

    // Composición: las habitaciones se guardan y se borran con su hotel. La relación es unidireccional
    // (Habitacion no conoce su hotel), así que la clave foránea id_hotel se indica aquí con @JoinColumn.
    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_hotel", nullable = false)
    @OrderBy("idHabitacion")
    private List<Habitacion> habitaciones = new ArrayList<>();

    /** Constructor vacío que necesita JPA. */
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
    public void anadirHabitacion(Habitacion h) {
        if (h == null) throw new IllegalArgumentException("La habitación no puede ser nula.");
        if (habitaciones.stream().anyMatch(x -> x.getIdHabitacion() == h.getIdHabitacion()))
            throw new IllegalArgumentException("La habitación ya está añadida.");
        habitaciones.add(h);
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
