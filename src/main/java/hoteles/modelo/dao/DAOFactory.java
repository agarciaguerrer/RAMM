package hoteles.modelo.dao;

import hoteles.modelo.dao.jpa.JPADAOFactory;

/**
 * Patrón Factory (fábrica abstracta) para crear los DAO.
 * <p>
 * El modelo ({@code Datos}) solo conoce esta clase y las interfaces DAO. Qué tecnología de persistencia
 * hay detrás lo decide {@link #obtener()} leyendo {@code bd.tipo} de la configuración.
 * <p>
 * En el Producto 4 se ha cambiado la implementación JDBC del Producto 3 por una implementación con JPA
 * ({@link JPADAOFactory}) sin tocar ni la lógica de negocio ({@code Datos}), ni los controladores, ni
 * las vistas: es justo lo que este patrón permite.
 */
public abstract class DAOFactory {

    /** Fábrica de la tecnología indicada en la configuración (JPA por defecto). */
    public static DAOFactory obtener() {
        String tipo = Configuracion.get("bd.tipo", TipoBD.JPA.name());
        try {
            return obtener(TipoBD.valueOf(tipo.toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new PersistenciaException("Tipo de persistencia no soportado en bd.tipo: " + tipo, e);
        }
    }

    public static DAOFactory obtener(TipoBD tipo) {
        switch (tipo) {
            case JPA:
                return new JPADAOFactory();
            default:
                throw new PersistenciaException("Tipo de persistencia no soportado: " + tipo);
        }
    }

    public abstract ClienteDAO getClienteDAO();

    public abstract HotelDAO getHotelDAO();

    public abstract HabitacionDAO getHabitacionDAO();

    public abstract ReservaDAO getReservaDAO();

    /** Abre una transacción (ver {@link Transaccion}). */
    public abstract Transaccion iniciarTransaccion();
}
