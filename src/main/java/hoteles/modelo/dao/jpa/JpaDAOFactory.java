package hoteles.modelo.dao.jpa;

import hoteles.modelo.dao.ClienteDAO;
import hoteles.modelo.dao.DAOFactory;
import hoteles.modelo.dao.HabitacionDAO;
import hoteles.modelo.dao.HotelDAO;
import hoteles.modelo.dao.ReservaDAO;
import hoteles.modelo.dao.Transaccion;

/**
 * Fábrica de los DAO que guardan los datos con JPA (mapeo ORM). Se elige con {@code bd.tipo=JPA}.
 * Implementa las mismas interfaces que los DAO de JDBC, así que Datos, los controladores y las vistas
 * no cambian: el cambio de tecnología de persistencia solo afecta a esta capa.
 */
public class JpaDAOFactory extends DAOFactory {

    @Override
    public ClienteDAO getClienteDAO() {
        return new JpaClienteDAO();
    }

    @Override
    public HotelDAO getHotelDAO() {
        return new JpaHotelDAO();
    }

    @Override
    public HabitacionDAO getHabitacionDAO() {
        return new JpaHabitacionDAO();
    }

    @Override
    public ReservaDAO getReservaDAO() {
        return new JpaReservaDAO();
    }

    @Override
    public Transaccion iniciarTransaccion() {
        return new JpaTransaccion();
    }

    /** Cierra el EntityManagerFactory (y con él las conexiones con MySQL). */
    @Override
    public void cerrar() {
        JpaUtil.cerrar();
    }
}
