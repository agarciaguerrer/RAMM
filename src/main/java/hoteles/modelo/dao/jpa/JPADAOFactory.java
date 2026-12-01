package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.ClienteDAO;
import hoteles.modelo.dao.DAOFactory;
import hoteles.modelo.dao.HabitacionDAO;
import hoteles.modelo.dao.HotelDAO;
import hoteles.modelo.dao.ReservaDAO;
import hoteles.modelo.dao.Transaccion;

/**
 * Fábrica concreta: crea los DAO que guardan los objetos con JPA. Crear los DAO no abre ninguna conexión;
 * JPA se pone en marcha la primera vez que un DAO necesita la base de datos.
 */
public class JPADAOFactory extends DAOFactory {

    @Override
    public ClienteDAO getClienteDAO() {
        return new JPAClienteDAO();
    }

    @Override
    public HotelDAO getHotelDAO() {
        return new JPAHotelDAO();
    }

    @Override
    public HabitacionDAO getHabitacionDAO() {
        return new JPAHabitacionDAO();
    }

    @Override
    public ReservaDAO getReservaDAO() {
        return new JPAReservaDAO();
    }

    @Override
    public Transaccion iniciarTransaccion() {
        return new JPATransaccion();
    }
}
