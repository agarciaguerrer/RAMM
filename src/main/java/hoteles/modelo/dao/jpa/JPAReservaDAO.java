package hoteles.modelo.dao.jpa;

import hoteles.modelo.Cliente;
import hoteles.modelo.DetalleReserva;
import hoteles.modelo.ElementoNoEncontradoException;
import hoteles.modelo.EstadoReserva;
import hoteles.modelo.Habitacion;
import hoteles.modelo.HabitacionNoDisponibleException;
import hoteles.modelo.Hotel;
import hoteles.modelo.OperacionInvalidaException;
import hoteles.modelo.Reserva;
import hoteles.modelo.dao.ReservaDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * DAO de reservas con JPA.
 * <ul>
 *   <li>Guardar una reserva es un solo {@code persist}: sus detalles se guardan con ella gracias a
 *       {@code cascade = ALL} en {@link Reserva}.</li>
 *   <li>Las consultas traen la reserva con su cliente, su hotel, sus detalles y las habitaciones de los
 *       detalles en una sola consulta ({@code JOIN FETCH}).</li>
 *   <li>La consulta con filtros opcionales se construye con la API Criteria de JPA, que crea la consulta
 *       con objetos Java en lugar de ir pegando trozos de texto.</li>
 *   <li>Las reglas que en el Producto 3 repetían los procedimientos almacenados (existencia, habitación del
 *       mismo hotel, capacidad, que no se solape con otra reserva) se comprueban aquí otra vez justo antes de
 *       guardar, bloqueando las habitaciones afectadas ({@code PESSIMISTIC_WRITE} = SELECT ... FOR UPDATE)
 *       para que dos reservas simultáneas de la misma habitación no puedan pasar la comprobación a la vez.</li>
 * </ul>
 */
final class JPAReservaDAO implements ReservaDAO {

    /** Reserva + cliente + hotel + detalles + habitación de cada detalle, en una sola consulta. */
    private static final String SELECT = """
            SELECT DISTINCT r FROM Reserva r
              JOIN FETCH r.cliente
              JOIN FETCH r.hotel
              LEFT JOIN FETCH r.detalles d
              LEFT JOIN FETCH d.habitacion
            """;

    @Override
    public void insertar(Reserva reserva) throws ElementoNoEncontradoException, HabitacionNoDisponibleException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Cliente cliente = em.find(Cliente.class, reserva.getCliente().getIdCliente());
            if (cliente == null) {
                throw new ElementoNoEncontradoException("No existe el cliente indicado");
            }
            Hotel hotel = em.find(Hotel.class, reserva.getHotel().getIdHotel());
            if (hotel == null) {
                throw new ElementoNoEncontradoException("No existe el hotel indicado");
            }
            // La reserva apunta a los objetos que gestiona JPA (por si llegaron objetos de otra sesión).
            reserva.setCliente(cliente);
            reserva.setHotel(hotel);
            for (DetalleReserva detalle : reserva.getDetalles()) {
                Habitacion habitacion = bloquearHabitacion(em, detalle.getHabitacion().getIdHabitacion());
                comprobarHabitacion(em, habitacion, hotel, reserva, 0);
                detalle.setHabitacion(habitacion);
            }
            em.persist(reserva);   // INSERT de la reserva y, en cascada, de todos sus detalles
            em.flush();
            tx.confirmar();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("insertar la reserva", e);
        }
    }

    @Override
    public void actualizar(Reserva reserva)
            throws ElementoNoEncontradoException, OperacionInvalidaException, HabitacionNoDisponibleException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Reserva gestionada = em.find(Reserva.class, reserva.getIdReserva());
            if (gestionada == null) {
                throw new ElementoNoEncontradoException("No existe una reserva con id " + reserva.getIdReserva());
            }
            if (gestionada.getEstado() == EstadoReserva.CANCELADA) {
                throw new OperacionInvalidaException("No se puede modificar una reserva cancelada");
            }
            for (DetalleReserva detalle : gestionada.getDetalles()) {
                Habitacion habitacion = bloquearHabitacion(em, detalle.getHabitacion().getIdHabitacion());
                comprobarHabitacion(em, habitacion, gestionada.getHotel(), reserva, reserva.getIdReserva());
            }
            if (gestionada != reserva) {
                gestionada.modificar(reserva.getFechaEntrada(), reserva.getFechaSalida(), reserva.getNumeroPersonas());
            }
            em.flush();            // UPDATE de las columnas que han cambiado
            tx.confirmar();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("modificar la reserva", e);
        }
    }

    @Override
    public void cambiarEstado(int idReserva, EstadoReserva estado) throws ElementoNoEncontradoException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Reserva reserva = em.find(Reserva.class, idReserva);
            if (reserva == null) {
                throw new ElementoNoEncontradoException("No existe una reserva con id " + idReserva);
            }
            reserva.setEstado(estado);
            em.flush();
            tx.confirmar();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("cambiar el estado de la reserva", e);
        }
    }

    @Override
    public Optional<Reserva> buscar(int idReserva) {
        try {
            List<Reserva> encontradas = GestorJPA.em()
                    .createQuery(SELECT + "WHERE r.idReserva = :id", Reserva.class)
                    .setParameter("id", idReserva)
                    .getResultList();
            return encontradas.isEmpty() ? Optional.empty() : Optional.of(encontradas.get(0));
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("buscar la reserva", e);
        }
    }

    @Override
    public List<Reserva> listar() {
        try {
            return GestorJPA.em().createQuery(SELECT + "ORDER BY r.idReserva", Reserva.class).getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("consultar las reservas", e);
        }
    }

    @Override
    public List<Reserva> filtrar(EstadoReserva estado, LocalDate fechaEntrada, LocalDate fechaSalida,
                                 Integer idCliente, Integer idHotel) {
        try {
            EntityManager em = GestorJPA.em();
            CriteriaBuilder cb = em.getCriteriaBuilder();
            CriteriaQuery<Reserva> cq = cb.createQuery(Reserva.class);
            Root<Reserva> r = cq.from(Reserva.class);
            r.fetch("cliente");
            r.fetch("hotel");
            Fetch<Reserva, DetalleReserva> detalles = r.fetch("detalles", JoinType.LEFT);
            detalles.fetch("habitacion", JoinType.LEFT);

            // Solo se añaden las condiciones de los filtros que se han indicado.
            List<Predicate> condiciones = new ArrayList<>();
            if (estado != null) {
                condiciones.add(cb.equal(r.get("estado"), estado));
            }
            if (fechaEntrada != null) {
                condiciones.add(cb.equal(r.get("fechaEntrada"), fechaEntrada));
            }
            if (fechaSalida != null) {
                condiciones.add(cb.equal(r.get("fechaSalida"), fechaSalida));
            }
            if (idCliente != null) {
                condiciones.add(cb.equal(r.get("cliente").get("idCliente"), idCliente));
            }
            if (idHotel != null) {
                condiciones.add(cb.equal(r.get("hotel").get("idHotel"), idHotel));
            }
            cq.select(r).distinct(true)
                    .where(condiciones.toArray(new Predicate[0]))
                    .orderBy(cb.asc(r.get("idReserva")));
            return em.createQuery(cq).getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("consultar las reservas", e);
        }
    }

    @Override
    public List<Reserva> listarSolapadas(int idHotel, LocalDate entrada, LocalDate salida, Integer idReservaExcluida) {
        try {
            return GestorJPA.em().createQuery(SELECT + """
                            WHERE r.hotel.idHotel = :hotel
                              AND r.estado <> :cancelada
                              AND r.fechaEntrada < :salida AND :entrada < r.fechaSalida
                              AND r.idReserva <> :excluida
                            ORDER BY r.idReserva""", Reserva.class)
                    .setParameter("hotel", idHotel)
                    .setParameter("cancelada", EstadoReserva.CANCELADA)
                    .setParameter("entrada", entrada)
                    .setParameter("salida", salida)
                    .setParameter("excluida", idReservaExcluida == null ? 0 : idReservaExcluida)
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("consultar la disponibilidad", e);
        }
    }

    // ----------------------------------------------------------------- Privados

    /** Lee la habitación bloqueándola (SELECT ... FOR UPDATE) hasta el final de la transacción. */
    private static Habitacion bloquearHabitacion(EntityManager em, int idHabitacion)
            throws ElementoNoEncontradoException {
        Habitacion habitacion = em.find(Habitacion.class, idHabitacion, LockModeType.PESSIMISTIC_WRITE);
        if (habitacion == null) {
            throw new ElementoNoEncontradoException("No existe la habitación indicada (id " + idHabitacion + ")");
        }
        return habitacion;
    }

    /**
     * Comprueba que la habitación sea del hotel de la reserva, que tenga capacidad para sus personas y que
     * ninguna otra reserva no cancelada (distinta de {@code idExcluida}) la ocupe en esas fechas.
     */
    private static void comprobarHabitacion(EntityManager em, Habitacion habitacion, Hotel hotel, Reserva reserva,
                                            int idExcluida) throws HabitacionNoDisponibleException {
        if (habitacion.getHotel().getIdHotel() != hotel.getIdHotel()) {
            throw new HabitacionNoDisponibleException(
                    "La habitación " + habitacion.getNumero() + " no pertenece al hotel de la reserva");
        }
        if (!habitacion.validarCapacidad(reserva.getNumeroPersonas())) {
            throw new HabitacionNoDisponibleException("La habitación " + habitacion.getNumero()
                    + " no tiene capacidad suficiente para las personas de la reserva");
        }
        TypedQuery<Long> ocupada = em.createQuery("""
                SELECT COUNT(d) FROM DetalleReserva d
                 WHERE d.habitacion.idHabitacion = :habitacion
                   AND d.reserva.idReserva <> :excluida
                   AND d.reserva.estado <> :cancelada
                   AND d.reserva.fechaEntrada < :salida AND :entrada < d.reserva.fechaSalida""", Long.class);
        long choques = ocupada
                .setParameter("habitacion", habitacion.getIdHabitacion())
                .setParameter("excluida", idExcluida)
                .setParameter("cancelada", EstadoReserva.CANCELADA)
                .setParameter("entrada", reserva.getFechaEntrada())
                .setParameter("salida", reserva.getFechaSalida())
                .getSingleResult();
        if (choques > 0) {
            throw new HabitacionNoDisponibleException(
                    "La habitación " + habitacion.getNumero() + " no está disponible en las fechas de la reserva");
        }
    }
}
