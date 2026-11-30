package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.Transaccion;

/**
 * Transacción de JPA ({@code EntityTransaction}): delega en {@link GestorJPA}, que es quien tiene el
 * EntityManager. Los DAO también la usan en cada operación que modifica datos: si ya hay una transacción
 * abierta (la del modelo) se unen a ella; si no, la operación tiene la suya propia.
 */
final class JPATransaccion implements Transaccion {

    private boolean terminada = false;

    JPATransaccion() {
        GestorJPA.iniciarTransaccion();
    }

    @Override
    public void confirmar() {
        if (terminada) {
            throw new IllegalStateException("La transacción ya ha terminado.");
        }
        terminada = true;
        GestorJPA.confirmar();
    }

    @Override
    public void close() {
        if (!terminada) {
            terminada = true;
            GestorJPA.revertir();
        }
    }
}
