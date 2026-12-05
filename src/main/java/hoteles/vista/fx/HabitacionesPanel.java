package hoteles.vista.fx;

import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.Opcion;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/**
 * Casos de uso de habitaciones: listar las de un hotel, filtrar por categoría, por número de personas o
 * por fechas (disponibles) y añadir habitaciones.
 */
class HabitacionesPanel extends BorderPane implements Refrescable {

    private final HotelControlador hoteles;
    private final HabitacionControlador controlador;

    private final ComboBox<Opcion> hotel = new ComboBox<>();
    private final ListView<String> lista = new ListView<>();
    private final Label resultado = new Label();
    private final TextField categoriaFiltro = Formularios.campo("Estándar, Suite...");
    private final Spinner<Integer> personasFiltro = new Spinner<>(1, 20, 2);
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();

    private final TextField numero = Formularios.campo("101");
    private final TextField categoria = Formularios.campo("Estándar");
    private final Spinner<Integer> capacidad = new Spinner<>(1, 20, 2);
    private final TextField precio = Formularios.campo("80,00");

    HabitacionesPanel(HotelControlador hoteles, HabitacionControlador controlador) {
        this.hoteles = hoteles;
        this.controlador = controlador;
        setPadding(new Insets(12));

        hotel.setPromptText("Elige un hotel");
        hotel.setPrefWidth(420);
        hotel.setOnAction(e -> Dialogos.ejecutar(this::listarTodas));
        HBox barra = new HBox(8, new Label("Hotel:"), hotel);
        barra.setPadding(new Insets(0, 0, 10, 0));
        setTop(barra);

        lista.setPlaceholder(new Label("Elige un hotel para ver sus habitaciones."));
        VBox centro = new VBox(6, lista, resultado);
        VBox.setVgrow(lista, javafx.scene.layout.Priority.ALWAYS);
        setCenter(centro);

        Button todas = new Button("Ver todas");
        Button porCategoria = new Button("Filtrar");
        Button porPersonas = new Button("Filtrar");
        Button libres = new Button("Ver disponibles");
        todas.setOnAction(e -> Dialogos.ejecutar(this::listarTodas));
        porCategoria.setOnAction(e -> Dialogos.ejecutar(() -> mostrar(
                controlador.buscarHabitacionesPorCategoria(idHotel(), categoriaFiltro.getText()),
                "de la categoría «" + categoriaFiltro.getText().trim() + "»")));
        porPersonas.setOnAction(e -> Dialogos.ejecutar(() -> mostrar(
                controlador.buscarHabitacionesPorCapacidad(idHotel(), personasFiltro.getValue()),
                "para " + personasFiltro.getValue() + " personas o más")));
        libres.setOnAction(e -> Dialogos.ejecutar(() -> mostrar(
                controlador.habitacionesDisponibles(idHotel(), entrada.getValue(), salida.getValue()),
                "libres en esas fechas")));

        Button anadir = new Button("Añadir habitación");
        anadir.setOnAction(e -> Dialogos.ejecutar(this::anadir));
        capacidad.setEditable(true);
        personasFiltro.setEditable(true);

        VBox derecha = new VBox(10,
                Formularios.titulo("Buscar habitaciones"),
                todas,
                Formularios.rejilla("Categoría", new HBox(6, categoriaFiltro, porCategoria),
                        "Personas", new HBox(6, personasFiltro, porPersonas)),
                Formularios.rejilla("Entrada", entrada, "Salida", salida),
                libres,
                Formularios.titulo("Nueva habitación"),
                Formularios.rejilla("Número", numero, "Categoría", categoria, "Capacidad", capacidad,
                        "Precio/noche (€)", precio),
                anadir);
        derecha.setPadding(new Insets(0, 0, 0, 12));
        derecha.setPrefWidth(440);
        setRight(derecha);
    }

    @Override
    public void refrescar() {
        Opcion elegido = hotel.getValue();
        hotel.getItems().setAll(hoteles.opcionesHoteles(""));
        if (elegido != null) {
            // se conserva el hotel elegido aunque la lista se haya vuelto a leer
            hotel.getItems().stream().filter(o -> o.getId() == elegido.getId()).findFirst().ifPresent(hotel::setValue);
        }
    }

    private int idHotel() {
        if (hotel.getValue() == null) {
            throw new IllegalArgumentException("Elige primero un hotel.");
        }
        return hotel.getValue().getId();
    }

    private void listarTodas() throws Exception {
        if (hotel.getValue() != null) {
            mostrar(controlador.listarHabitaciones(idHotel()), "del hotel");
        }
    }

    private void mostrar(java.util.List<String> habitaciones, String descripcion) {
        Formularios.mostrar(lista, habitaciones, "No hay habitaciones " + descripcion + ".");
        resultado.setText(habitaciones.size() + (habitaciones.size() == 1 ? " habitación " : " habitaciones ")
                + descripcion);
    }

    private void anadir() throws Exception {
        String r = controlador.anadirHabitacion(idHotel(), numero.getText(), categoria.getText(),
                capacidad.getValue(), Formularios.decimal(precio, "El precio"));
        Dialogos.info("Habitación añadida", r);
        numero.clear();
        categoria.clear();
        precio.clear();
        listarTodas();
    }
}
