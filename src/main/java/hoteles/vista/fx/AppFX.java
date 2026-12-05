package hoteles.vista.fx;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.InicioControlador;
import hoteles.controlador.ReservaControlador;
import hoteles.modelo.Datos;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;

/**
 * Ventana principal de la aplicación de escritorio. Crea el modelo y los controladores (los mismos que usa
 * la versión de consola) y una pestaña por cada bloque de casos de uso. Las pantallas solo se comunican
 * con los controladores: no conocen las clases del modelo ni la base de datos.
 * <p>
 * Al cerrar la ventana termina el programa y {@code GestorJPA} cierra la conexión con la base de datos.
 */
public class AppFX extends Application {

    private InicioControlador inicio;
    private TabPane pestanas;

    @Override
    public void start(Stage ventana) {
        Datos datos = new Datos();
        inicio = new InicioControlador(datos);
        ClienteControlador clientes = new ClienteControlador(datos);
        HotelControlador hoteles = new HotelControlador(datos);
        HabitacionControlador habitaciones = new HabitacionControlador(datos);
        ReservaControlador reservas = new ReservaControlador(datos);

        pestanas = new TabPane();
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        pestanas.getTabs().addAll(
                pestana("Clientes", new ClientesPanel(clientes)),
                pestana("Hoteles", new HotelesPanel(hoteles)),
                pestana("Habitaciones", new HabitacionesPanel(hoteles, habitaciones)),
                pestana("Reservas", new ReservasPanel(reservas, clientes, hoteles, habitaciones)),
                pestana("Consultas", new ConsultasPanel(reservas, clientes, hoteles)));
        // Al cambiar de pestaña se vuelven a leer los datos, por si se modificaron en otra
        pestanas.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> refrescar(ahora));

        BorderPane raiz = new BorderPane();
        raiz.setTop(menu());
        raiz.setCenter(pestanas);

        ventana.setTitle("RAMM Hoteles");
        ventana.setScene(new Scene(raiz, 1100, 680));
        ventana.setMinWidth(900);
        ventana.setMinHeight(560);
        ventana.show();
        refrescar(pestanas.getSelectionModel().getSelectedItem());
    }

    private MenuBar menu() {
        MenuItem cargar = new MenuItem("Cargar datos de ejemplo");
        cargar.setOnAction(e -> Dialogos.ejecutar(() -> {
            if (inicio.cargarDatosPrueba()) {
                Dialogos.info("Datos de ejemplo", "Se han cargado los datos de ejemplo.");
            } else {
                Dialogos.info("Datos de ejemplo", "La base de datos ya tiene datos: no se ha cargado nada.");
            }
            refrescar(pestanas.getSelectionModel().getSelectedItem());
        }));
        MenuItem salir = new MenuItem("Salir");
        salir.setOnAction(e -> Platform.exit());
        Menu archivo = new Menu("Archivo");
        archivo.getItems().addAll(cargar, salir);
        return new MenuBar(archivo);
    }

    private static Tab pestana(String titulo, Node contenido) {
        return new Tab(titulo, contenido);
    }

    private static void refrescar(Tab pestana) {
        if (pestana != null && pestana.getContent() instanceof Refrescable) {
            Dialogos.ejecutar(((Refrescable) pestana.getContent())::refrescar);
        }
    }
}
