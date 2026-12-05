package hoteles.vista.fx;

import hoteles.controlador.HotelControlador;
import hoteles.controlador.Opcion;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Casos de uso de hoteles: listar, buscar por ciudad, añadir y contar habitaciones disponibles. */
class HotelesPanel extends BorderPane implements Refrescable {

    private final HotelControlador controlador;

    private final TextField ciudadFiltro = Formularios.campo("Ciudad");
    private final ListView<Opcion> lista = new ListView<>();
    private final TextField nombre = Formularios.campo("Nombre del hotel");
    private final TextField ciudad = Formularios.campo("Ciudad");
    private final TextField direccion = Formularios.campo("Dirección");
    private final TextArea detalle = new TextArea();
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();
    private final Label disponibles = new Label();

    HotelesPanel(HotelControlador controlador) {
        this.controlador = controlador;
        setPadding(new Insets(12));

        Button buscar = new Button("Buscar");
        Button todos = new Button("Ver todos");
        buscar.setOnAction(e -> Dialogos.ejecutar(this::refrescar));
        ciudadFiltro.setOnAction(e -> Dialogos.ejecutar(this::refrescar));
        todos.setOnAction(e -> {
            ciudadFiltro.clear();
            Dialogos.ejecutar(this::refrescar);
        });
        HBox barra = new HBox(8, new Label("Buscar por ciudad:"), ciudadFiltro, buscar, todos);
        HBox.setHgrow(ciudadFiltro, Priority.ALWAYS);
        barra.setPadding(new Insets(0, 0, 10, 0));
        setTop(barra);

        lista.setPlaceholder(new Label("No hay hoteles."));
        lista.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            disponibles.setText("");
            if (ahora != null) {
                Dialogos.ejecutar(() -> detalle.setText(controlador.mostrarHotel(ahora.getId())));
            }
        });
        setCenter(lista);

        Button anadir = new Button("Añadir hotel");
        anadir.setOnAction(e -> Dialogos.ejecutar(this::anadir));
        Button contar = new Button("Contar disponibles");
        contar.setOnAction(e -> Dialogos.ejecutar(this::contarDisponibles));
        detalle.setEditable(false);
        detalle.setWrapText(true);
        detalle.setPrefRowCount(3);

        VBox derecha = new VBox(10,
                Formularios.titulo("Nuevo hotel"),
                Formularios.rejilla("Nombre", nombre, "Ciudad", ciudad, "Dirección", direccion),
                anadir,
                Formularios.titulo("Hotel seleccionado"),
                detalle,
                Formularios.titulo("Habitaciones disponibles"),
                Formularios.rejilla("Entrada", entrada, "Salida", salida),
                new HBox(10, contar, disponibles));
        derecha.setPadding(new Insets(0, 0, 0, 12));
        derecha.setPrefWidth(440);
        setRight(derecha);
    }

    @Override
    public void refrescar() {
        lista.getItems().setAll(controlador.opcionesHoteles(ciudadFiltro.getText()));
        detalle.clear();
        disponibles.setText("");
    }

    private void anadir() throws Exception {
        int id = controlador.anadirHotel(nombre.getText(), ciudad.getText(), direccion.getText());
        Dialogos.info("Hotel añadido", controlador.mostrarHotel(id));
        nombre.clear();
        ciudad.clear();
        direccion.clear();
        refrescar();
    }

    private void contarDisponibles() throws Exception {
        int id = Formularios.seleccionado(lista, "un hotel");
        long libres = controlador.contarHabitacionesDisponibles(id, entrada.getValue(), salida.getValue());
        disponibles.setText(libres + (libres == 1 ? " habitación libre" : " habitaciones libres"));
    }
}
