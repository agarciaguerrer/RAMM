package hoteles.vista;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.InicioControlador;
import hoteles.controlador.ReservaControlador;
import hoteles.modelo.Datos;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.geometry.Pos;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/**
 * Aplicación JavaFX: ventana principal con una pestaña por apartado. Es la única capa que ha cambiado respecto al
 * Producto 4 (la Vista ya no usa la consola); los controladores y el Modelo son los mismos.
 */
public class Aplicacion extends Application {

    private InicioControlador inicio;
    private ClienteControlador clientes;
    private HotelControlador hoteles;
    private HabitacionControlador habitaciones;
    private ReservaControlador reservas;
    private Stage ventana;
    private Scene escena;

    @Override
    public void start(Stage ventana) {
        this.ventana = ventana;
        try {
            Datos datos = new Datos();
            inicio = new InicioControlador(datos);
            clientes = new ClienteControlador(datos);
            hoteles = new HotelControlador(datos);
            habitaciones = new HabitacionControlador(datos);
            reservas = new ReservaControlador(datos);
        } catch (RuntimeException e) {
            Ui.error("No se pudo iniciar la aplicación:\n" + Ui.mensaje(e));
            Platform.exit();
            return;
        }

        if (Ui.confirmar("Datos de ejemplo", "¿Cargar datos de ejemplo?")) {
            cargarDatosEjemplo();
        }

        escena = new Scene(crearClasica(), 1050, 680);
        aplicarHojas(false);
        ventana.getIcons().setAll(Logo.iconos());
        ventana.setTitle("Gestión de hotel - Grupo RAMM");
        ventana.setScene(escena);
        ventana.show();
    }

    /** Vista clásica: pestañas, la que se entrega y se ha usado hasta ahora. */
    private Parent crearClasica() {
        Ui.comercial = false;
        java.util.List<Runnable> recargas = new java.util.ArrayList<>();
        ClienteVista vistaClientes = new ClienteVista(clientes);
        HabitacionVista vistaHabitaciones = new HabitacionVista(habitaciones, hoteles);
        HotelVista vistaHoteles = new HotelVista(hoteles, habitaciones, vistaHabitaciones);
        ReservaVista vistaReservas = new ReservaVista(reservas, clientes, hoteles, habitaciones);
        ConsultaVista vistaConsulta = new ConsultaVista(reservas, clientes, hoteles);

        TabPane pestanas = new TabPane(
                pestana(recargas, "Clientes", vistaClientes.contenido(), vistaClientes::refrescar),
                pestana(recargas, "Hoteles", vistaHoteles.contenido(), vistaHoteles::refrescar),
                pestana(recargas, "Habitaciones", vistaHabitaciones.contenido(), vistaHabitaciones::refrescar),
                pestana(recargas, "Reservas", vistaReservas.contenido(), vistaReservas::refrescar),
                pestana(recargas, "Consulta de reservas", vistaConsulta.contenido(), vistaConsulta::refrescar));
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        MenuItem cargar = new MenuItem("Cargar datos de ejemplo");
        cargar.setOnAction(e -> {
            cargarDatosEjemplo();
            recargas.forEach(Runnable::run);
        });
        MenuItem salir = new MenuItem("Salir");
        salir.setOnAction(e -> Platform.exit());
        MenuItem comercial = new MenuItem("Cambiar a vista comercial");
        comercial.setOnAction(e -> cambiarVista(true));
        MenuBar menu = new MenuBar(new Menu("Archivo", null, cargar, salir), new Menu("Ver", null, comercial));

        Label estado = new Label("Listo.");
        Ui.asignarBarraEstado(estado);
        Button botonComercial = new Button("Vista comercial");
        botonComercial.setOnAction(e -> cambiarVista(true));
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox barra = new HBox(estado, relleno, botonComercial);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("barra-estado");

        BorderPane raiz = new BorderPane(pestanas);
        raiz.setTop(menu);
        raiz.setBottom(barra);
        return raiz;
    }


    /** Vista comercial: barra lateral, panel de inicio y tarjetas. Mismos controladores, otro aspecto. */
    private Parent crearComercial() {
        Ui.comercial = true;
        return (Parent) new ModoComercial(clientes, hoteles, habitaciones, reservas, () -> cambiarVista(false)).crear();
    }

    private void cambiarVista(boolean comercial) {
        Parent raiz = comercial ? crearComercial() : crearClasica();
        aplicarHojas(comercial);
        escena.setRoot(raiz);
        ventana.setTitle(comercial ? "RAMM · Gestión de hoteles" : "Gestión de hotel - Grupo RAMM");
    }

    private void aplicarHojas(boolean comercial) {
        Ui.HOJAS.clear();
        Ui.HOJAS.add(getClass().getResource("/estilo.css").toExternalForm());
        if (comercial) {
            Ui.HOJAS.add(getClass().getResource("/comercial.css").toExternalForm());
        }
        escena.getStylesheets().setAll(Ui.HOJAS);
    }

    private Tab pestana(java.util.List<Runnable> recargas, String titulo, javafx.scene.Node contenido, Runnable refrescar) {
        Tab pestana = new Tab(titulo, contenido);
        recargas.add(refrescar);
        pestana.setOnSelectionChanged(e -> {
            if (pestana.isSelected()) {
                refrescar.run();
            }
        });
        return pestana;
    }

    private void cargarDatosEjemplo() {
        try {
            if (inicio.cargarDatosPrueba()) {
                Ui.estado("Datos de ejemplo cargados.");
            } else {
                Ui.info("Datos de ejemplo", "La base de datos ya contiene datos: no se han cargado los de ejemplo.");
            }
        } catch (Exception e) {
            Ui.error(Ui.mensaje(e));
        }
    }
}
