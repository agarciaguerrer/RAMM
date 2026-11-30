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
import hoteles.modelo.dao.jpa.JpaUtil.Sesion;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.TypedQuery;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DAO de reservas con JPA.
 *
 * Las relaciones de Reserva son LAZY. Para mostrar una reserva hacen falta su cliente, su hotel, sus detalles
 * y la habitación de cada detalle, así que las consultas los cargan todos a la vez con un grafo de entidad
 * (EntityGraph, estándar de JPA). Así se evita una consulta extra por cada reserva (problema N+1) y la
 * reserva se puede usar después de cerrar el EntityManager.
 *
 * Las mismas reglas que comprobaban los procedimientos almacenados en la versión JDBC (capacidad, habitación
 * del hotel, fechas sin solapar) se comprueban aquí antes de guardar, con consultas JPQL.
 */
final class JpaReservaDAO implements ReservaDAO {

    private static final String SELECT = "SELECT DISTINCT r FROM Reserva r ";
    private static final String ORDEN = " ORDER BY r.idReserva";

    // ------------------------------------------------------------------ escritura

    @Override
    public void insertar(Reserva reserva) throws ElementoNoEncontradoException, HabitacionNoDisponibleException {
        try (Sesion s = JpaUtil.sesion()) {
            EntityManager em = s.em();
            Cliente cliente = em.find(Cliente.class, reserva.getCliente().getIdCliente());
            if (cliente == null) {
                throw new ElementoNoEncontradoException("No existe un cliente con id " + reserva.getCliente().getIdCliente());
            }
            Hotel hotel = em.find(Hotel.class, reserva.getHotel().getIdHotel());
            if (hotel == null) {
                throw new ElementoNoEncontradoException("No existe un hotel con id " + reserva.getHotel().getIdHotel());
            }
            // La reserva y sus detalles apuntan a las entidades gestionadas por este EntityManager
            reserva.setCliente(cliente);
            reserva.setHotel(hotel);
            for (DetalleReserva d : reserva.getDetalles()) {
                Habitacion h = habitacionDelHotel(em, hotel, d.getHabitacion().getIdHabitacion());
                comprobarHabitacion(em, h, reserva, null);
                d.setHabitacion(h);
            }
            em.persist(reserva); // con cascade se guardan también los detalles
            s.guardar();
            s.confirmar();
        }
    }

    @Override
    public void actualizar(Reserva reserva)
            throws ElementoNoEncontradoException, OperacionInvalidaException, HabitacionNoDisponibleException {
        try (Sesion s = JpaUtil.sesion()) {
            EntityManager em = s.em();
            Reserva guardada = em.find(Reserva.class, reserva.getIdReserva());
            if (guardada == null) {
                throw new ElementoNoEncontradoException("No existe una reserva con id " + reserva.getIdReserva());
            }
            if (guardada.getEstado() == EstadoReserva.CANCELADA) {
                throw new OperacionInvalidaException("No se puede modificar una reserva cancelada");
            }
            for (DetalleReserva d : guardada.getDetalles()) {
                comprobarHabitacion(em, d.getHabitacion(), reserva, reserva.getIdReserva());
            }
            guardada.setFechas(reserva.getFechaEntrada(), reserva.getFechaSalida());
            guardada.setNumeroPersonas(reserva.getNumeroPersonas());
            s.guardar(); // UPDATE: JPA detecta qué ha cambiado
            s.confirmar();
        }
    }

    @Override
    public void cambiarEstado(int idReserva, EstadoReserva estado) throws ElementoNoEncontradoException {
        try (Sesion s = JpaUtil.sesion()) {
            Reserva reserva = s.em().find(Reserva.class, idReserva);
            if (reserva == null) {
                throw new ElementoNoEncontradoException("No existe una reserva con id " + idReserva);
            }
            reserva.setEstado(estado);
            s.guardar();
            s.confirmar();
        }
    }

    // ------------------------------------------------------------------ lectura

    @Override
    public Optional<Reserva> buscar(int idReserva) {
        try (Sesion s = JpaUtil.sesion()) {
            return consulta(s.em(), "WHERE r.idReserva = :id", Map.of("id", idReserva))
                    .getResultList().stream()
                    .findFirst();
        }
    }

    @Override
    public List<Reserva> listar() {
        try (Sesion s = JpaUtil.sesion()) {
            return consulta(s.em(), "", Map.of()).getResultList();
        }
    }

    @Override
    public List<Reserva> filtrar(EstadoReserva estado, LocalDate fechaEntrada, LocalDate fechaSalida,
                                 Integer idCliente, Integer idHotel) {
        // Solo se añaden las condiciones de los filtros que no son null; los valores van como parámetros
        List<String> condiciones = new ArrayList<>();
        Map<String, Object> parametros = new LinkedHashMap<>();
        if (estado != null) {
            condiciones.add("r.estado = :estado");
            parametros.put("estado", estado);
        }
        if (fechaEntrada != null) {
            condiciones.add("r.fechaEntrada = :entrada");
            parametros.put("entrada", fechaEntrada);
        }
        if (fechaSalida != null) {
            condiciones.add("r.fechaSalida = :salida");
            parametros.put("salida", fechaSalida);
        }
        if (idCliente != null) {
            condiciones.add("r.cliente.idCliente = :cliente");
            parametros.put("cliente", idCliente);
        }
        if (idHotel != null) {
            condiciones.add("r.hotel.idHotel = :hotel");
            parametros.put("hotel", idHotel);
        }
        String where = condiciones.isEmpty() ? "" : "WHERE " + String.join(" AND ", condiciones);
        try (Sesion s = JpaUtil.sesion()) {
            return consulta(s.em(), where, parametros).getResultList();
        }
    }

    @Override
    public List<Reserva> listarSolapadas(int idHotel, LocalDate entrada, LocalDate salida, Integer idReservaExcluida) {
        Map<String, Object> parametros = new LinkedHashMap<>();
        parametros.put("hotel", idHotel);
        parametros.put("cancelada", EstadoReserva.CANCELADA);
        parametros.put("entrada", entrada);
        parametros.put("salida", salida);
        String where = "WHERE r.hotel.idHotel = :hotel AND r.estado <> :cancelada "
                + "AND r.fechaEntrada < :salida AND :entrada < r.fechaSalida";
        if (idReservaExcluida != null) {
            where += " AND r.idReserva <> :excluida";
            parametros.put("excluida", idReservaExcluida);
        }
        try (Sesion s = JpaUtil.sesion()) {
            return consulta(s.em(), where, parametros).getResultList();
        }
    }

    // ------------------------------------------------------------------ auxiliares

    /** Consulta de reservas que carga a la vez cliente, hotel, detalles y la habitación de cada detalle. */
    private static TypedQuery<Reserva> consulta(EntityManager em, String where, Map<String, Object> parametros) {
        EntityGraph<Reserva> grafo = em.createEntityGraph(Reserva.class);
        grafo.addAttributeNodes("cliente", "hotel");
        grafo.addSubgraph("detalles").addAttributeNodes("habitacion");

        TypedQuery<Reserva> q = em.createQuery(SELECT + where + ORDEN, Reserva.class)
                .setHint("jakarta.persistence.loadgraph", grafo)
                .setFlushMode(FlushModeType.COMMIT);
        parametros.forEach(q::setParameter);
        return q;
    }

    /** La habitación tiene que pertenecer al hotel de la reserva. */
    private static Habitacion habitacionDelHotel(EntityManager em, Hotel hotel, int idHabitacion)
            throws HabitacionNoDisponibleException {
        Long pertenece = em.createQuery("SELECT COUNT(hab) FROM Hotel h JOIN h.habitaciones hab "
                        + "WHERE h.idHotel = :hotel AND hab.idHabitacion = :hab", Long.class)
                .setParameter("hotel", hotel.getIdHotel())
                .setParameter("hab", idHabitacion)
                .setFlushMode(FlushModeType.COMMIT)
                .getSingleResult();
        if (pertenece == 0) {
            throw new HabitacionNoDisponibleException(
                    "La habitación " + idHabitacion + " no pertenece al hotel " + hotel.getNombre());
        }
        return em.find(Habitacion.class, idHabitacion);
    }

    /** Capacidad suficiente y sin otra reserva activa que se solape en esas fechas (el día de salida queda libre). */
    private static void comprobarHabitacion(EntityManager em, Habitacion h, Reserva reserva, Integer idExcluida)
            throws HabitacionNoDisponibleException {
        if (!h.validarCapacidad(reserva.getNumeroPersonas())) {
            throw new HabitacionNoDisponibleException("La habitación " + h.getNumero() + " no tiene capacidad para "
                    + reserva.getNumeroPersonas() + " personas");
        }
        String jpql = "SELECT COUNT(r) FROM Reserva r JOIN r.detalles d "
                + "WHERE d.habitacion.idHabitacion = :hab AND r.estado <> :cancelada "
                + "AND r.fechaEntrada < :salida AND :entrada < r.fechaSalida";
        if (idExcluida != null) {
            jpql += " AND r.idReserva <> :excluida";
        }
        TypedQuery<Long> q = em.createQuery(jpql, Long.class)
                .setParameter("hab", h.getIdHabitacion())
                .setParameter("cancelada", EstadoReserva.CANCELADA)
                .setParameter("entrada", reserva.getFechaEntrada())
                .setParameter("salida", reserva.getFechaSalida())
                .setFlushMode(FlushModeType.COMMIT);
        if (idExcluida != null) {
            q.setParameter("excluida", idExcluida);
        }
        if (q.getSingleResult() > 0) {
            throw new HabitacionNoDisponibleException("La habitación " + h.getNumero()
                    + " ya está reservada en esas fechas");
        }
    }
}
