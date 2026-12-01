package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.Configuracion;
import hoteles.modelo.dao.PersistenciaException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Punto central de JPA en la aplicación: crea la {@link EntityManagerFactory} de la unidad de persistencia
 * {@value #UNIDAD} (definida en {@code META-INF/persistence.xml}), mantiene el {@link EntityManager} que
 * usan todos los DAO y gestiona las transacciones.
 * <p>
 * Es la pieza que sustituye a {@code ConexionBD} del Producto 3:
 * <ul>
 *   <li>La {@code EntityManagerFactory} es costosa de crear (lee el mapeo de todas las entidades y prepara el
 *       pool de conexiones), así que se crea una sola vez, la primera vez que hace falta.</li>
 *   <li>Como la aplicación es de consola y de un solo usuario, todos los DAO comparten un mismo
 *       {@code EntityManager}. Eso permite que varias operaciones DAO formen parte de una misma transacción
 *       y que JPA no vuelva a pedir a la base de datos un objeto que ya tiene cargado (caché de primer nivel).</li>
 *   <li>Los datos de conexión no están en el persistence.xml: salen de {@link Configuracion}
 *       (bd.url, bd.usuario, bd.password), igual que en el Producto 3, para no subir contraseñas a GitHub.</li>
 * </ul>
 * Transacciones: si se pide una transacción estando ya dentro de otra, se une a ella; solo la más externa
 * hace el COMMIT y, si cualquier parte falla, al final se deshace todo (ROLLBACK). Tras un ROLLBACK se cierra
 * el {@code EntityManager}: los objetos que tenía en memoria podrían conservar cambios que no se han guardado,
 * y así la siguiente operación vuelve a leerlos de la base de datos.
 */
public final class GestorJPA {

    /** Nombre de la unidad de persistencia de META-INF/persistence.xml. */
    public static final String UNIDAD = "RAMM";

    /** Se guarda la referencia para que Java no la libere y se pierda el nivel de log configurado. */
    private static final Logger LOG_HIBERNATE = Logger.getLogger("org.hibernate");

    private static EntityManagerFactory fabrica;
    private static EntityManager em;
    private static int nivelTransaccion = 0;
    private static boolean soloRevertir = false;

    static {
        // Hibernate escribe mensajes informativos al arrancar: en una aplicación de consola solo molestan.
        LOG_HIBERNATE.setLevel(Level.SEVERE);
        Runtime.getRuntime().addShutdownHook(new Thread(GestorJPA::cerrar, "cierre-jpa"));
    }

    private GestorJPA() {
    }

    /** EntityManager compartido por los DAO; lo crea (o lo vuelve a crear) si hace falta. */
    static synchronized EntityManager em() {
        if (em == null || !em.isOpen()) {
            em = fabrica().createEntityManager();
        }
        return em;
    }

    private static EntityManagerFactory fabrica() {
        if (fabrica == null || !fabrica.isOpen()) {
            String url = Configuracion.get("bd.url", "jdbc:mysql://localhost:3306/RAMM_hoteles");
            Map<String, Object> propiedades = new HashMap<>();
            propiedades.put("jakarta.persistence.jdbc.url", url);
            propiedades.put("jakarta.persistence.jdbc.user", Configuracion.get("bd.usuario", "root"));
            propiedades.put("jakarta.persistence.jdbc.password", Configuracion.get("bd.password", ""));
            // bd.mostrar_sql=true enseña por consola el SQL que genera Hibernate (útil para entender el ORM)
            if (Boolean.parseBoolean(Configuracion.get("bd.mostrar_sql", "false"))) {
                propiedades.put("hibernate.show_sql", "true");
                propiedades.put("hibernate.format_sql", "true");
            }
            try {
                fabrica = Persistence.createEntityManagerFactory(UNIDAD, propiedades);
            } catch (RuntimeException e) {
                throw new PersistenciaException("No se pudo iniciar JPA con la base de datos (" + url + "): "
                        + ErroresJPA.causa(e) + ". Comprueba que MySQL está en marcha, que existe la base de datos "
                        + "(sql/hoteles.sql) y que el usuario y la contraseña de bd.properties son correctos.", e);
            }
        }
        return fabrica;
    }

    /**
     * Descarta el EntityManager actual (y con él todos los objetos que tenía en memoria). La siguiente
     * operación creará uno nuevo y leerá los datos otra vez de la base de datos. Lo usan las pruebas para
     * simular que el programa se ha cerrado y se ha vuelto a abrir.
     */
    public static synchronized void reiniciar() {
        if (em != null) {
            try {
                if (em.isOpen() && em.getTransaction().isActive()) {
                    em.getTransaction().rollback();
                }
                if (em.isOpen()) {
                    em.close();
                }
            } catch (RuntimeException e) {
                // Al descartarlo no hay nada más que hacer con el error.
            }
            em = null;
        }
        nivelTransaccion = 0;
        soloRevertir = false;
    }

    /** Cierra el EntityManager y la EntityManagerFactory (y con ella las conexiones). Se llama al salir. */
    public static synchronized void cerrar() {
        reiniciar();
        if (fabrica != null) {
            try {
                if (fabrica.isOpen()) {
                    fabrica.close();
                }
            } catch (RuntimeException e) {
                // Al cerrar no hay nada más que hacer con el error.
            }
            fabrica = null;
        }
    }

    // ------------------------------------------------------------- Transacciones

    static synchronized void iniciarTransaccion() {
        if (nivelTransaccion == 0) {
            try {
                em().getTransaction().begin();
            } catch (PersistenciaException e) {
                throw e;
            } catch (RuntimeException e) {
                reiniciar();
                throw ErroresJPA.tecnico("iniciar la transacción", e);
            }
            soloRevertir = false;
        }
        nivelTransaccion++;
    }

    static synchronized void confirmar() {
        if (nivelTransaccion == 0) {
            throw new IllegalStateException("No hay ninguna transacción abierta.");
        }
        nivelTransaccion--;
        if (nivelTransaccion > 0) {
            return; // transacción anidada: el COMMIT lo hará la más externa
        }
        EntityTransaction tx = em.getTransaction();
        try {
            if (soloRevertir || tx.getRollbackOnly()) {
                deshacer();
                throw new PersistenciaException("La operación se deshizo porque falló una de sus partes.");
            }
            tx.commit();
        } catch (PersistenciaException e) {
            throw e;
        } catch (RuntimeException e) {
            deshacer();
            throw ErroresJPA.tecnico("guardar los cambios", e);
        } finally {
            soloRevertir = false;
        }
    }

    static synchronized void revertir() {
        if (nivelTransaccion == 0) {
            return;
        }
        soloRevertir = true;
        nivelTransaccion--;
        if (nivelTransaccion == 0) {
            deshacer();
            soloRevertir = false;
        }
    }

    /** ROLLBACK y descarte del EntityManager (sus objetos podrían tener cambios que no se han guardado). */
    private static void deshacer() {
        try {
            if (em != null && em.isOpen() && em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
        } catch (RuntimeException e) {
            // Si ni siquiera se puede hacer el ROLLBACK, MySQL lo hará al cerrarse la conexión.
        }
        reiniciar();
    }
}
