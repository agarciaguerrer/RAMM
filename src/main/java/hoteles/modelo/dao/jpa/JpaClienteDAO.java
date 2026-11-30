package hoteles.modelo.dao.jpa;

import hoteles.modelo.Cliente;
import hoteles.modelo.ElementoDuplicadoException;
import hoteles.modelo.ElementoNoEncontradoException;
import hoteles.modelo.EstadoReserva;
import hoteles.modelo.OperacionInvalidaException;
import hoteles.modelo.Reserva;
import hoteles.modelo.dao.ClienteDAO;
import hoteles.modelo.dao.jpa.JpaUtil.Sesion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.FlushModeType;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

/** DAO de clientes con JPA. Todas las consultas son JPQL con parámetros (sin riesgo de inyección SQL). */
final class JpaClienteDAO implements ClienteDAO {

    @Override
    public void insertar(Cliente cliente) throws ElementoDuplicadoException {
        try (Sesion s = JpaUtil.sesion()) {
            s.em().persist(cliente); // la base de datos genera el id y JPA lo asigna al objeto
            s.guardar("Ya existe un cliente con el email " + cliente.getEmail());
            s.confirmar();
        }
    }

    @Override
    public void modificar(Cliente cliente) throws ElementoNoEncontradoException, ElementoDuplicadoException {
        try (Sesion s = JpaUtil.sesion()) {
            EntityManager em = s.em();
            if (em.find(Cliente.class, cliente.getIdCliente()) == null) {
                throw new ElementoNoEncontradoException("No existe un cliente con id " + cliente.getIdCliente());
            }
            em.merge(cliente);
            s.guardar("Ya existe un cliente con el email " + cliente.getEmail());
            s.confirmar();
        }
    }

    @Override
    public void eliminar(int idCliente) throws ElementoNoEncontradoException, OperacionInvalidaException {
        try (Sesion s = JpaUtil.sesion()) {
            EntityManager em = s.em();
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
                    throw new OperacionInvalidaException(
                            "No se puede eliminar un cliente con reservas activas (reserva #" + r.getIdReserva() + ")");
                }
            }
            // Sus reservas canceladas se borran con él; sus detalles se borran por la composición (cascade)
            for (Reserva r : reservas) {
                em.remove(r);
            }
            em.remove(cliente);
            s.guardar();
            s.confirmar();
        }
    }

    @Override
    public Optional<Cliente> buscar(int idCliente) {
        try (Sesion s = JpaUtil.sesion()) {
            return Optional.ofNullable(s.em().find(Cliente.class, idCliente));
        }
    }

    @Override
    public List<Cliente> listar() {
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery("SELECT c FROM Cliente c ORDER BY c.idCliente", Cliente.class)
                    .getResultList();
        }
    }

    @Override
    public List<Cliente> buscarPorTexto(String texto) {
        // LIKE respeta la collation de MySQL (sin distinguir mayúsculas ni acentos). Los comodines % y _
        // que escriba el usuario se escapan con '!' para buscarlos como texto normal.
        String patron = "%" + texto.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        try (Sesion s = JpaUtil.sesion()) {
            return s.em().createQuery("SELECT c FROM Cliente c "
                            + "WHERE c.nombre LIKE :patron ESCAPE '!' OR c.apellidos LIKE :patron ESCAPE '!' "
                            + "ORDER BY c.idCliente", Cliente.class)
                    .setParameter("patron", patron)
                    .getResultList();
        }
    }

    @Override
    public boolean existeEmail(String email, Integer idClienteExcluido) {
        try (Sesion s = JpaUtil.sesion()) {
            String jpql = "SELECT COUNT(c) FROM Cliente c WHERE c.email = :email";
            if (idClienteExcluido != null) {
                jpql += " AND c.idCliente <> :excluido";
            }
            TypedQuery<Long> q = s.em().createQuery(jpql, Long.class).setParameter("email", email);
            if (idClienteExcluido != null) {
                q.setParameter("excluido", idClienteExcluido);
            }
            // COMMIT: no enviar antes de esta consulta los cambios pendientes del propio cliente que se
            // está modificando (si su nuevo email está repetido, el UPDATE fallaría antes de comprobarlo)
            q.setFlushMode(FlushModeType.COMMIT);
            return q.getSingleResult() > 0;
        }
    }
}
