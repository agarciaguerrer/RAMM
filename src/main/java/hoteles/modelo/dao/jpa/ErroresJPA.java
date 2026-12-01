package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.PersistenciaException;

import java.sql.SQLException;

/**
 * Traduce los errores de JPA a la lógica del modelo. JPA envuelve los errores de la base de datos en una
 * {@code PersistenceException}; dentro (en la cadena de causas) está la {@link SQLException} original de MySQL
 * con su código. Se busca ahí para no depender de las clases propias de Hibernate.
 */
final class ErroresJPA {

    /** Error 1062 de MySQL: entrada duplicada en una clave UNIQUE o PRIMARY. */
    private static final int ENTRADA_DUPLICADA = 1062;

    private ErroresJPA() {
    }

    /** Indica si el error se debe a que se ha incumplido una restricción UNIQUE (email, número de habitación...). */
    static boolean esDuplicado(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && sql.getErrorCode() == ENTRADA_DUPLICADA) {
                return true;
            }
            if (t.getCause() == t) {
                break;
            }
        }
        return false;
    }

    /** Mensaje de la causa más profunda (normalmente el texto de MySQL), que es el que explica el problema. */
    static String causa(Throwable e) {
        Throwable raiz = e;
        while (raiz.getCause() != null && raiz.getCause() != raiz) {
            raiz = raiz.getCause();
        }
        return raiz.getMessage() == null ? raiz.getClass().getSimpleName() : raiz.getMessage();
    }

    static PersistenciaException tecnico(String operacion, RuntimeException e) {
        return new PersistenciaException("Error de base de datos al " + operacion + ": " + causa(e), e);
    }
}
