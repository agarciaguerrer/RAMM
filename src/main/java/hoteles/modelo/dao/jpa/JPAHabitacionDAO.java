package hoteles.modelo.dao.jpa;

import hoteles.modelo.ElementoDuplicadoException;
import hoteles.modelo.ElementoNoEncontradoException;
import hoteles.modelo.Habitacion;
import hoteles.modelo.Hotel;
import hoteles.modelo.dao.HabitacionDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceException;

/** DAO de habitaciones con JPA. */
final class JPAHabitacionDAO implements HabitacionDAO {

    @Override
    public void insertar(int idHotel, Habitacion habitacion)
            throws ElementoNoEncontradoException, ElementoDuplicadoException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Hotel hotel = em.find(Hotel.class, idHotel);
            if (hotel == null) {
                throw new ElementoNoEncontradoException("No existe un hotel con id " + idHotel);
            }
            hotel.anadirHabitacion(habitacion); // la habitación queda apuntando al hotel (columna id_hotel)
            em.persist(habitacion);
            em.flush();                         // aquí salta un número repetido (UNIQUE id_hotel, numero)
            tx.confirmar();
        } catch (PersistenceException e) {
            if (ErroresJPA.esDuplicado(e)) {
                throw new ElementoDuplicadoException("El hotel ya tiene la habitación " + habitacion.getNumero());
            }
            throw ErroresJPA.tecnico("insertar la habitación", e);
        }
    }

    @Override
    public boolean existeNumero(int idHotel, String numero) {
        try {
            Long cuantas = GestorJPA.em().createQuery("""
                            SELECT COUNT(h) FROM Habitacion h
                             WHERE h.hotel.idHotel = :hotel AND h.numero = :numero""", Long.class)
                    .setParameter("hotel", idHotel)
                    .setParameter("numero", numero)
                    .setFlushMode(FlushModeType.COMMIT)
                    .getSingleResult();
            return cuantas > 0;
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("comprobar el número de habitación", e);
        }
    }
}
