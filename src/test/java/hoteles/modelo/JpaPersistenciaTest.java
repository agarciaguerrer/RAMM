package hoteles.modelo;

import hoteles.modelo.dao.DAOFactory;
import hoteles.modelo.dao.ReservaDAO;
import hoteles.modelo.dao.TipoBD;
import hoteles.modelo.dao.Transaccion;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Pruebas específicas de la persistencia con JPA (mapeo ORM): que las relaciones LAZY llegan cargadas
 * cuando se van a usar, que la composición guarda y borra en cascada, y que los errores de la base de
 * datos llegan como excepciones del modelo. Usa siempre los DAO de JPA, sea cual sea bd.tipo.
 */
class JpaPersistenciaTest {

    private static final LocalDate D10 = LocalDate.of(2026, 12, 10);
    private static final LocalDate D13 = LocalDate.of(2026, 12, 13);
    private static final LocalDate D15 = LocalDate.of(2026, 12, 15);

    private final PersistenceUtil util = Persistence.getPersistenceUtil();
    private DAOFactory fabrica;
    private Datos datos;
    private Cliente cliente;
    private Hotel hotel;
    private Habitacion doble;
    private Habitacion suite;

    @BeforeAll
    static void comprobarBaseDeDatos() {
        assumeTrue(EntornoBD.preparar(), "No hay un MySQL accesible: se omiten las pruebas de JPA");
    }

    @BeforeEach
    void preparar() throws Exception {
        EntornoBD.limpiar();
        fabrica = DAOFactory.obtener(TipoBD.JPA);
        datos = new Datos(fabrica);
        cliente = datos.anadirCliente("Laura", "Martín", "laura@email.com", "600111222");
        hotel = datos.anadirHotel("Hotel Mar", "Mataró", "Passeig 1");
        doble = datos.anadirHabitacion(hotel.getIdHotel(), "101", "Doble", 2, 80);
        suite = datos.anadirHabitacion(hotel.getIdHotel(), "201", "Suite", 4, 150);
    }

    @Test
    void unaReservaLeidaTraeCargadasTodasSusRelaciones() throws Exception {
        Reserva creada = datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D10, D13, 2,
                List.of(doble.getIdHabitacion(), suite.getIdHabitacion()));

        // Se lee fuera de cualquier transacción: el EntityManager ya está cerrado cuando se usa la reserva
        Reserva r = fabrica.getReservaDAO().buscar(creada.getIdReserva()).orElseThrow();

        assertTrue(util.isLoaded(r, "cliente"));
        assertTrue(util.isLoaded(r, "hotel"));
        assertTrue(util.isLoaded(r, "detalles"));
        assertTrue(util.isLoaded(r.getDetalles().get(0), "habitacion"));
        // Y se pueden usar sin LazyInitializationException
        assertEquals("Laura", r.getCliente().getNombre());
        assertEquals("101", r.getDetalles().get(0).getHabitacion().getNumero());
        assertEquals((80 + 150) * 3, r.calcularImporte(), 0.001);
    }

    @Test
    void unHotelLeidoTraeCargadasSusHabitacionesEnOrden() {
        Hotel h = fabrica.getHotelDAO().buscar(hotel.getIdHotel()).orElseThrow();

        assertTrue(util.isLoaded(h, "habitaciones"));
        assertEquals(2, h.listarHabitaciones().size());
        assertEquals("101", h.listarHabitaciones().get(0).getNumero());
        assertEquals("201", h.listarHabitaciones().get(1).getNumero());
    }

    @Test
    void losListadosTraenCargadasLasRelaciones() throws Exception {
        datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D10, D13, 2, List.of(doble.getIdHabitacion()));
        datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D13, D15, 2, List.of(suite.getIdHabitacion()));

        List<Reserva> todas = fabrica.getReservaDAO().listar();
        assertEquals(2, todas.size(), "Sin reservas repetidas por el JOIN con los detalles");
        for (Reserva r : todas) {
            assertTrue(util.isLoaded(r, "detalles"));
            assertTrue(util.isLoaded(r, "hotel"));
        }
        for (Hotel h : fabrica.getHotelDAO().listar()) {
            assertTrue(util.isLoaded(h, "habitaciones"));
        }
    }

    @Test
    void guardarUnaReservaGuardaSusDetallesEnCascada() throws Exception {
        datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D10, D13, 2,
                List.of(doble.getIdHabitacion(), suite.getIdHabitacion()));

        assertEquals(1, EntornoBD.contar("reserva"));
        assertEquals(2, EntornoBD.contar("detalle_reserva"));
    }

    @Test
    void eliminarUnClienteBorraEnCascadaSusReservasCanceladasYSusDetalles() throws Exception {
        Reserva r = datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D10, D13, 2,
                List.of(doble.getIdHabitacion(), suite.getIdHabitacion()));
        assertThrows(OperacionInvalidaException.class, () -> datos.eliminarCliente(cliente.getIdCliente()));

        datos.cancelarReserva(r.getIdReserva());
        datos.eliminarCliente(cliente.getIdCliente());

        assertEquals(0, EntornoBD.contar("cliente"));
        assertEquals(0, EntornoBD.contar("reserva"));
        assertEquals(0, EntornoBD.contar("detalle_reserva"));
        assertEquals(2, EntornoBD.contar("habitacion"), "Las habitaciones no se borran: no son parte del cliente");
    }

    @Test
    void unEmailRepetidoLlegaComoElementoDuplicadoAunqueNoSeCompruebeAntes() {
        // El DAO directamente, sin la comprobación previa de Datos: lo detecta la restricción UNIQUE de MySQL
        Cliente otro = new Cliente("Otra", "Persona", "LAURA@email.com", "600000000");
        assertThrows(ElementoDuplicadoException.class, () -> fabrica.getClienteDAO().insertar(otro));
    }

    @Test
    void unaHabitacionDeOtroHotelSeRechaza() throws Exception {
        Hotel otro = datos.anadirHotel("Gran Hotel", "Barcelona", "Gran Via 1");
        Habitacion ajena = datos.anadirHabitacion(otro.getIdHotel(), "A1", "Doble", 2, 90);

        Reserva r = new Reserva(cliente, hotel, D10, D13, 2, EstadoReserva.PENDIENTE);
        r.anadirDetalle(new DetalleReserva(ajena, 90));
        ReservaDAO dao = fabrica.getReservaDAO();
        try (Transaccion tx = fabrica.iniciarTransaccion()) {
            assertThrows(HabitacionNoDisponibleException.class, () -> dao.insertar(r));
        }
        assertEquals(0, EntornoBD.contar("reserva"));
    }

    @Test
    void siFallaUnaParteDeLaTransaccionNoSeGuardaNada() throws Exception {
        datos.crearReserva(cliente.getIdCliente(), hotel.getIdHotel(), D10, D13, 2, List.of(suite.getIdHabitacion()));

        // La primera habitación está libre, la segunda (suite) ocupada: no debe quedar nada de esta reserva
        assertThrows(HabitacionNoDisponibleException.class, () -> datos.crearReserva(cliente.getIdCliente(),
                hotel.getIdHotel(), D10, D13, 2, List.of(doble.getIdHabitacion(), suite.getIdHabitacion())));
        assertEquals(1, EntornoBD.contar("reserva"));
        assertEquals(1, EntornoBD.contar("detalle_reserva"));
    }
}
