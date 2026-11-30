package hoteles.modelo.dao.jpa;

import hoteles.modelo.Cliente;
import hoteles.modelo.ElementoDuplicadoException;
import hoteles.modelo.ElementoNoEncontradoException;
import hoteles.modelo.EstadoReserva;
import hoteles.modelo.OperacionInvalidaException;
import hoteles.modelo.Reserva;
import hoteles.modelo.dao.ClienteDAO;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.PersistenceException;

import java.util.List;
import java.util.Optional;

/**
 * DAO de clientes con JPA. Ya no hay SQL escrito a mano: las inserciones, modificaciones y borrados los
 * genera Hibernate a partir de las anotaciones de {@link Cliente} ({@code persist}, cambios en un objeto
 * gestionado y {@code remove}), y las consultas se escriben en JPQL, que trabaja con clases y atributos
 * Java en lugar de tablas y columnas. Los valores del usuario van siempre como parámetros con nombre
 * ({@code :texto}), por lo que tampoco es posible la inyección de SQL.
 */
final class JPAClienteDAO implements ClienteDAO {

    @Override
    public void insertar(Cliente cliente) throws ElementoDuplicadoException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            em.persist(cliente);   // INSERT; el id AUTO_INCREMENT queda asignado en el objeto
            em.flush();            // se envía ya, para detectar aquí un email repetido
            tx.confirmar();
        } catch (PersistenceException e) {
            if (ErroresJPA.esDuplicado(e)) {
                throw new ElementoDuplicadoException("Ya existe un cliente con el email " + cliente.getEmail());
            }
            throw ErroresJPA.tecnico("insertar el cliente", e);
        }
    }

    @Override
    public void modificar(Cliente cliente) throws ElementoNoEncontradoException, ElementoDuplicadoException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Cliente gestionado = em.find(Cliente.class, cliente.getIdCliente());
            if (gestionado == null) {
                throw new ElementoNoEncontradoException("No existe un cliente con id " + cliente.getIdCliente());
            }
            if (gestionado != cliente) {
                gestionado.actualizarDatos(cliente.getNombre(), cliente.getApellidos(), cliente.getEmail(),
                        cliente.getTelefono());
            }
            em.flush();            // Hibernate detecta qué ha cambiado y genera el UPDATE
            tx.confirmar();
        } catch (PersistenceException e) {
            if (ErroresJPA.esDuplicado(e)) {
                throw new ElementoDuplicadoException("Ya existe un cliente con el email " + cliente.getEmail());
            }
            throw ErroresJPA.tecnico("modificar el cliente", e);
        }
    }

    @Override
    public void eliminar(int idCliente) throws ElementoNoEncontradoException, OperacionInvalidaException {
        try (JPATransaccion tx = new JPATransaccion()) {
            EntityManager em = GestorJPA.em();
            Cliente cliente = em.find(Cliente.class, idCliente);
            if (cliente == null) {
                throw new ElementoNoEncontradoException("No existe un cliente con id " + idCliente);
            }
            List<Reserva> reservas = em.createQuery(
                            "SELECT r FROM Reserva r WHERE r.cliente.idCliente = :id", Reserva.class)
                    .setParameter("id", idCliente)
                    .getResultList();
            for (Reserva r : reservas) {
                if (r.getEstado() != EstadoReserva.CANCELADA) {
                    throw new OperacionInvalidaException("No se puede eliminar un cliente con reservas activas");
                }
            }
            // Las reservas canceladas se borran con él; sus detalles caen por cascade = ALL de Reserva.detalles.
            for (Reserva r : reservas) {
                em.remove(r);
            }
            em.remove(cliente);
            em.flush();
            tx.confirmar();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("eliminar el cliente", e);
        }
    }

    @Override
    public Optional<Cliente> buscar(int idCliente) {
        try {
            return Optional.ofNullable(GestorJPA.em().find(Cliente.class, idCliente));
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("buscar el cliente", e);
        }
    }

    @Override
    public List<Cliente> listar() {
        try {
            return GestorJPA.em()
                    .createQuery("SELECT c FROM Cliente c ORDER BY c.idCliente", Cliente.class)
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("consultar los clientes", e);
        }
    }

    @Override
    public List<Cliente> buscarPorTexto(String texto) {
        // LIKE respeta la collation de las tablas (utf8mb4_0900_ai_ci), que no distingue mayúsculas ni
        // acentos: "martin" encuentra "Martín". Los comodines de LIKE (% y _) que escriba el usuario se
        // escapan con '!' para buscarlos como texto normal.
        String patron = "%" + escaparLike(texto) + "%";
        try {
            return GestorJPA.em().createQuery("""
                            SELECT c FROM Cliente c
                             WHERE c.nombre LIKE :patron ESCAPE '!' OR c.apellidos LIKE :patron ESCAPE '!'
                             ORDER BY c.idCliente""", Cliente.class)
                    .setParameter("patron", patron)
                    .getResultList();
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("buscar los clientes", e);
        }
    }

    /** Antepone el carácter de escape '!' a los comodines de LIKE (y al propio '!'). */
    private static String escaparLike(String texto) {
        return texto.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    @Override
    public boolean existeEmail(String email, Integer idClienteExcluido) {
        try {
            Long cuantos = GestorJPA.em().createQuery("""
                            SELECT COUNT(c) FROM Cliente c
                             WHERE c.email = :email AND c.idCliente <> :excluido""", Long.class)
                    .setParameter("email", email)
                    .setParameter("excluido", idClienteExcluido == null ? 0 : idClienteExcluido) // los ids empiezan en 1
                    // Se compara con lo que hay guardado: no se envían antes los cambios pendientes del cliente
                    // que se está modificando (si el email estuviera repetido, el UPDATE fallaría aquí mismo).
                    .setFlushMode(FlushModeType.COMMIT)
                    .getSingleResult();
            return cuantos > 0;
        } catch (PersistenceException e) {
            throw ErroresJPA.tecnico("comprobar el email", e);
        }
    }
}
