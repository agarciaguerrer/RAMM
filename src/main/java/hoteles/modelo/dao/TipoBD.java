package hoteles.modelo.dao;

/** Motores de base de datos soportados por {@link DAOFactory}. Para añadir otro basta con un valor nuevo aquí y su fábrica. */
public enum TipoBD {
    /** JDBC con procedimientos almacenados (Producto 3). */
    MYSQL,
    /** Mapeo ORM con Jakarta Persistence (JPA) y Hibernate (Producto 4). */
    JPA
}
