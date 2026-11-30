package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.Transaccion;

/** Transacción JPA ({@code EntityTransaction}). Se usa con try-with-resources: si no se confirma, se deshace. */
final class JpaTransaccion implements Transaccion {

    private boolean terminada = false;

    JpaTransaccion() {
        JpaUtil.iniciarTransaccion();
    }

    @Override
    public void confirmar() {
        if (terminada) {
            throw new IllegalStateException("La transacción ya ha terminado.");
        }
        terminada = true;
        JpaUtil.confirmarTransaccion();
    }

    @Override
    public void close() {
        if (!terminada) {
            terminada = true;
            JpaUtil.revertirTransaccion();
        }
    }
}
