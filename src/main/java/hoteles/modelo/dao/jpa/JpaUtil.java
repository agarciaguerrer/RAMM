package hoteles.modelo.dao.jpa;

import hoteles.modelo.ElementoDuplicadoException;
import hoteles.modelo.dao.Configuracion;
import hoteles.modelo.dao.PersistenciaException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceException;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Clase de utilidad que controla el acceso a la base de datos con JPA. Es el equivalente a
 * {@code ConexionBD} de la versión JDBC:
 * <ul>
 *   <li>Crea un único {@link EntityManagerFactory} para toda la aplicación (es costoso de crear), con la URL,
 *       el usuario y la contraseña de la configuración del programa (bd.properties / bd.local.properties).</li>
 *   <li>Gestiona las transacciones: mientras hay una abierta, todos los DAO del mismo hilo comparten su
 *       {@link EntityManager}; las transacciones anidadas se unen a la exterior y solo la más externa
 *       hace el commit. Si cualquier parte falla, se deshace todo.</li>
 *   <li>Fuera de una transacción, cada operación de un DAO abre su propio EntityManager y lo cierra al terminar.</li>
 * </ul>
 * Se usa un {@link ThreadLocal} porque un EntityManager no se puede compartir entre hilos (la interfaz
 * JavaFX puede lanzar operaciones en segundo plano).
 */
final class JpaUtil {

    static final String UNIDAD_PERSISTENCIA = "RAMM";

    private static EntityManagerFactory fabrica;
    private static String urlFabrica;

    private static final ThreadLocal<Contexto> CONTEXTO = new ThreadLocal<>();

    /** Transacción abierta en el hilo actual. */
    private static final class Contexto {
        final EntityManager em;
        int nivel;
        boolean soloRevertir;

        Contexto(EntityManager em) {
            this.em = em;
        }
    }

    private JpaUtil() {
    }

    /** Devuelve la fábrica de EntityManager, creándola la primera vez (o si ha cambiado la URL configurada). */
    static synchronized EntityManagerFactory getFabrica() {
        String url = Configuracion.get("bd.url", "jdbc:mysql://localhost:3306/RAMM_hoteles");
        if (fabrica != null && fabrica.isOpen() && url.equals(urlFabrica)) {
            return fabrica;
        }
        cerrar();
        Map<String, Object> propiedades = new HashMap<>();
        propiedades.put("jakarta.persistence.jdbc.url", url);
        propiedades.put("jakarta.persistence.jdbc.user", Configuracion.get("bd.usuario", "root"));
        propiedades.put("jakarta.persistence.jdbc.password", Configuracion.get("bd.password", ""));
        try {
            fabrica = Persistence.createEntityManagerFactory(UNIDAD_PERSISTENCIA, propiedades);
            urlFabrica = url;
            return fabrica;
        } catch (PersistenceException e) {
            throw new PersistenciaException("No se pudo conectar con la base de datos (" + url + "): "
                    + mensajeOriginal(e), e);
        }
    }

    /** Cierra la fábrica (al salir del programa o al cambiar de base de datos). */
    static synchronized void cerrar() {
        if (fabrica != null && fabrica.isOpen()) {
            fabrica.close();
        }
        fabrica = null;
        urlFabrica = null;
    }

    // ------------------------------------------------------------------ transacciones

    static void iniciarTransaccion() {
        Contexto c = CONTEXTO.get();
        if (c == null) {
            EntityManager em = getFabrica().createEntityManager();
            try {
                em.getTransaction().begin();
            } catch (PersistenceException e) {
                em.close();
                throw new PersistenciaException("No se pudo iniciar la transacción: " + mensajeOriginal(e), e);
            }
            c = new Contexto(em);
            CONTEXTO.set(c);
        }
        c.nivel++;
    }

    static void confirmarTransaccion() {
        Contexto c = CONTEXTO.get();
        if (c == null) {
            throw new IllegalStateException("No hay ninguna transacción abierta.");
        }
        c.nivel--;
        if (c.nivel > 0) {
            return; // transacción anidada: confirma la exterior
        }
        try {
            EntityTransaction tx = c.em.getTransaction();
            if (c.soloRevertir || tx.getRollbackOnly()) {
                tx.rollback();
                throw new PersistenciaException("La operación se deshizo porque falló una de sus partes.");
            }
            tx.commit();
        } catch (PersistenceException e) {
            throw new PersistenciaException("No se pudieron guardar los cambios: " + mensajeOriginal(e), e);
        } finally {
            terminar(c);
        }
    }

    static void revertirTransaccion() {
        Contexto c = CONTEXTO.get();
        if (c == null) {
            return;
        }
        c.soloRevertir = true;
        c.nivel--;
        if (c.nivel == 0) {
            terminar(c);
        }
    }

    private static void terminar(Contexto c) {
        try {
            if (c.em.getTransaction().isActive()) {
                c.em.getTransaction().rollback();
            }
        } catch (PersistenceException ignorada) {
            // el rollback no puede fallar de forma que cambie nada: la transacción no se confirmó
        } finally {
            c.em.close();
            CONTEXTO.remove();
        }
    }

    // ------------------------------------------------------------------ sesiones de los DAO

    /**
     * Abre una sesión para una operación de un DAO. Si hay una transacción abierta en este hilo, la sesión
     * usa su EntityManager; si no, abre uno propio con su propia transacción, que se confirma con
     * {@link Sesion#confirmar()} y se deshace al cerrar la sesión si no se ha confirmado.
     */
    static Sesion sesion() {
        Contexto c = CONTEXTO.get();
        if (c != null) {
            return new Sesion(c.em, false);
        }
        EntityManager em = getFabrica().createEntityManager();
        em.getTransaction().begin();
        return new Sesion(em, true);
    }

    /** Operación de un DAO. Se usa con try-with-resources. */
    static final class Sesion implements AutoCloseable {
        private final EntityManager em;
        private final boolean propia;

        private Sesion(EntityManager em, boolean propia) {
            this.em = em;
            this.propia = propia;
        }

        EntityManager em() {
            return em;
        }

        /** Confirma la operación si la sesión tiene su propia transacción; dentro de otra, no hace nada. */
        void confirmar() {
            if (propia) {
                try {
                    em.getTransaction().commit();
                } catch (PersistenceException e) {
                    throw new PersistenciaException("No se pudieron guardar los cambios: " + mensajeOriginal(e), e);
                }
            }
        }

        @Override
        public void close() {
            if (!propia) {
                return; // la transacción exterior decide si se confirma o se deshace
            }
            try {
                if (em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
            } finally {
                em.close();
            }
        }

        /**
         * Envía los cambios pendientes a la base de datos (INSERT/UPDATE/DELETE) para que se generen los ids
         * y para detectar aquí, y no al confirmar, los errores de la base de datos. Una clave repetida se
         * convierte en {@link ElementoDuplicadoException} con el mensaje indicado.
         */
        void guardar(String siDuplicado) throws ElementoDuplicadoException {
            try {
                em.flush();
            } catch (PersistenceException e) {
                falloAlGuardar();
                if (codigoError(e) == 1062) {
                    throw new ElementoDuplicadoException(siDuplicado);
                }
                throw new PersistenciaException("Error al guardar en la base de datos: " + mensajeOriginal(e), e);
            }
        }

        /** Como {@link #guardar(String)}, para operaciones en las que no puede haber claves repetidas. */
        void guardar() {
            try {
                em.flush();
            } catch (PersistenceException e) {
                falloAlGuardar();
                throw new PersistenciaException("Error al guardar en la base de datos: " + mensajeOriginal(e), e);
            }
        }

        /** Si una escritura falla dentro de una transacción, la transacción entera tiene que deshacerse. */
        private void falloAlGuardar() {
            Contexto c = CONTEXTO.get();
            if (!propia && c != null) {
                c.soloRevertir = true;
            }
        }
    }

    // ------------------------------------------------------------------ errores

    /** Código de error de MySQL que hay dentro de una excepción de JPA (1062 = clave duplicada), o 0. */
    static int codigoError(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof SQLException) {
                return ((SQLException) t).getErrorCode();
            }
        }
        return 0;
    }

    /** Mensaje de la causa más interna, que es el que explica el problema real. */
    static String mensajeOriginal(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null && t.getCause() != t) {
            t = t.getCause();
        }
        return t.getMessage() != null ? t.getMessage() : t.toString();
    }
}
