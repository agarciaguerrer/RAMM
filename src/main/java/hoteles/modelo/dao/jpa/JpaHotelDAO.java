package hoteles.modelo.dao.jpa;

import hoteles.modelo.Hotel;
import hoteles.modelo.dao.HotelDAO;
import hoteles.modelo.dao.jpa.JpaUtil.Sesion;

import java.util.List;
import java.util.Optional;

/**
 * DAO de hoteles con JPA. Un hotel se lee siempre con sus habitaciones en la misma consulta
 * (LEFT JOIN FETCH): así no hace falta una consulta extra por hotel (problema N+1) y las habitaciones
 * se pueden usar aunque el EntityManager ya esté cerrado.
 */
final class JpaHotelDAO implements HotelDAO {

    private static final String CONSULTA = "SELECT DISTINCT h FROM Hotel h LEFT JOIN FETCH h.habitaciones ";

    @Override
    public void insertar(Hotel hotel) {
        try (Sesion s = JpaUtil.sesion()) {
            s.em().persist(hotel);
            s.guardar();
            s.confirmar();
        }
    }

    @Override
    public Optional<Hotel> buscar(int idHotel) {
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery(CONSULTA + "WHERE h.idHotel = :id", Hotel.class)
                    .setParameter("id", idHotel)
                    .getResultList().stream()
                    .findFirst();
        }
    }

    @Override
    public List<Hotel> listar() {
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery(CONSULTA + "ORDER BY h.idHotel", Hotel.class).getResultList();
        }
    }

    @Override
    public List<Hotel> buscarPorCiudad(String ciudad) {
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery(CONSULTA + "WHERE h.ciudad = :ciudad ORDER BY h.idHotel", Hotel.class)
                    .setParameter("ciudad", ciudad)
                    .getResultList();
        }
    }
}
