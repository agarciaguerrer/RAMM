package hoteles.modelo.dao.jpa;

import hoteles.modelo.Hotel;
import hoteles.modelo.dao.HotelDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;

import java.util.List;
import java.util.Optional;

/**
 * DAO de hoteles con JPA. Todas las consultas traen cada hotel con sus habitaciones en una sola consulta
 * ({@code LEFT JOIN FETCH}): sin eso, JPA haría una consulta para los hoteles y luego otra por cada hotel
 * para cargar sus habitaciones (el problema de las "N+1 consultas").
 */
final class JPAHotelDAO implements HotelDAO {

    private static final String SELECT = "SELECT DISTINCT h FROM Hotel h LEFT JOIN FETCH h.habitaciones ";

    @Override
    public void insertar(Hotel hotel) {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            em.persist(hotel);   // si llevara habitaciones, se guardarían también (cascade = ALL)
            em.flush();
            tx.confirmar();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("insertar el hotel", e);
        }
    }

    @Override
    public Optional<Hotel> buscar(int idHotel) {
        List<Hotel> encontrados = consultar("WHERE h.idHotel = :valor ", idHotel);
        return encontrados.isEmpty() ? Optional.empty() : Optional.of(encontrados.get(0));
    }

    @Override
    public List<Hotel> listar() {
        return consultar("", null);
    }

    @Override
    public List<Hotel> buscarPorCiudad(String ciudad) {
        // La collation de la tabla hace que "mataro" encuentre "Mataró".
        return consultar("WHERE h.ciudad = :valor ", ciudad);
    }

    /** Ejecuta la consulta base con una condición opcional de un solo parámetro (:valor). */
    private List<Hotel> consultar(String condicion, Object valor) {
        try {
            var consulta = GestorJPA.em().createQuery(SELECT + condicion + "ORDER BY h.idHotel", Hotel.class);
            if (valor != null) {
                consulta.setParameter("valor", valor);
            }
            return consulta.getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("consultar los hoteles", e);
        }
    }
}
