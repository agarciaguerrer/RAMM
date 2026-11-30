package hoteles.modelo.dao;

/**
 * Tecnologías de persistencia soportadas por {@link DAOFactory}. Para añadir otra basta con un valor nuevo
 * aquí y su fábrica.
 * <p>
 * Desde el Producto 4 la persistencia se hace con JPA (mapeo objeto-relacional) sobre MySQL. La
 * implementación JDBC del Producto 3 (paquete {@code mysql}, con SQL escrito a mano y procedimientos
 * almacenados) se ha retirado: ver README.
 */
public enum TipoBD {
    /** Jakarta Persistence (JPA) con Hibernate como proveedor, sobre MySQL. */
    JPA
}
