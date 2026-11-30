package hoteles.modelo.dao.jpa;

import hoteles.modelo.ElementoDuplicadoException;
import hoteles.modelo.ElementoNoEncontradoException;
import hoteles.modelo.Habitacion;
import hoteles.modelo.Hotel;
import hoteles.modelo.dao.HabitacionDAO;
import hoteles.modelo.dao.jpa.JpaUtil.Sesion;
import jakarta.persistence.FlushModeType;

/** DAO de habitaciones con JPA. Las habitaciones se guardan a través de su hotel (composición con cascade). */
final class JpaHabitacionDAO implements HabitacionDAO {

    @Override
    public void insertar(int idHotel, Habitacion habitacion)
            throws ElementoNoEncontradoException, ElementoDuplicadoException {
        try (Sesion s = JpaUtil.sesion()) {
            Hotel hotel = s.em().find(Hotel.class, idHotel);
            if (hotel == null) {
                throw new ElementoNoEncontradoException("No existe un hotel con id " + idHotel);
            }
            if (existeNumero(idHotel, habitacion.getNumero())) {
                throw new ElementoDuplicadoException(
                        "El hotel " + hotel.getNombre() + " ya tiene la habitación " + habitacion.getNumero());
            }
            // Al añadirla a la lista del hotel, el cascade la guarda con su clave foránea id_hotel
            hotel.anadirHabitacion(habitacion);
            s.guardar("El hotel " + hotel.getNombre() + " ya tiene la habitación " + habitacion.getNumero());
            s.confirmar();
        }
    }

    @Override
    public boolean existeNumero(int idHotel, String numero) {
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery("SELECT COUNT(hab) FROM Hotel h JOIN h.habitaciones hab "
                            + "WHERE h.idHotel = :hotel AND hab.numero = :numero", Long.class)
                    .setParameter("hotel", idHotel)
                    .setParameter("numero", numero)
                    .setFlushMode(FlushModeType.COMMIT)
                    .getSingleResult() > 0;
        }
    }
}
