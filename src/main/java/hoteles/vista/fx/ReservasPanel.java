package hoteles.vista.fx;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.Opcion;
import hoteles.controlador.ReservaControlador;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Casos de uso de reservas: crear, consultar con su importe, modificar, confirmar y cancelar. */
class ReservasPanel extends BorderPane implements Refrescable {

    private final ReservaControlador controlador;
    private final ClienteControlador clientes;
    private final HotelControlador hoteles;
    private final HabitacionControlador habitaciones;

    // Nueva reserva
    private final ComboBox<Opcion> cliente = new ComboBox<>();
    private final ComboBox<Opcion> hotel = new ComboBox<>();
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();
    private final Spinner<Integer> personas = new Spinner<>(1, 20, 2);
    private final ListView<Opcion> libres = new ListView<>();

    // Reservas existentes
    private final ListView<Opcion> lista = new ListView<>();
    private final TextArea detalle = new TextArea();

    ReservasPanel(ReservaControlador controlador, ClienteControlador clientes, HotelControlador hoteles,
                  HabitacionControlador habitaciones) {
        this.controlador = controlador;
        this.clientes = clientes;
        this.hoteles = hoteles;
        this.habitaciones = habitaciones;
        setPadding(new Insets(12));

        // Izquierda: nueva reserva
        cliente.setPromptText("Elige un cliente");
        hotel.setPromptText("Elige un hotel");
        cliente.setMaxWidth(Double.MAX_VALUE);
        hotel.setMaxWidth(Double.MAX_VALUE);
        personas.setEditable(true);
        libres.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        libres.setPlaceholder(new Label("Pulsa «Buscar habitaciones libres»."));
        hotel.setOnAction(e -> libres.getItems().clear());
        Button buscarLibres = new Button("Buscar habitaciones libres");
        Button crear = new Button("Crear reserva");
        buscarLibres.setOnAction(e -> Dialogos.ejecutar(this::buscarLibres));
        crear.setOnAction(e -> Dialogos.ejecutar(this::crear));

        VBox izquierda = new VBox(10,
                Formularios.titulo("Nueva reserva"),
                Formularios.rejilla("Cliente", cliente, "Hotel", hotel, "Entrada", entrada, "Salida", salida,
                        "Personas", personas),
                buscarLibres,
                new Label("Habitaciones libres (Ctrl + clic para elegir varias):"),
                libres,
                crear);
        VBox.setVgrow(libres, Priority.ALWAYS);
        izquierda.setPadding(new Insets(0, 12, 0, 0));
        izquierda.setPrefWidth(420);
        setLeft(izquierda);

        // Centro: reservas existentes y acciones
        lista.setPlaceholder(new Label("No hay reservas."));
        lista.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (ahora != null) {
                Dialogos.ejecutar(() -> mostrarDetalle(ahora.getId()));
            }
        });
        Button confirmar = new Button("Confirmar");
        Button cancelar = new Button("Cancelar reserva");
        Button modificar = new Button("Modificar fechas / personas");
        confirmar.setOnAction(e -> Dialogos.ejecutar(this::confirmar));
        cancelar.setOnAction(e -> Dialogos.ejecutar(this::cancelar));
        modificar.setOnAction(e -> Dialogos.ejecutar(this::modificar));
        detalle.setEditable(false);
        detalle.setWrapText(true);
        detalle.setPrefRowCount(6);

        VBox centro = new VBox(10,
                Formularios.titulo("Reservas"),
                lista,
                new HBox(8, confirmar, cancelar, modificar),
                Formularios.titulo("Detalle e importe"),
                detalle);
        VBox.setVgrow(lista, Priority.ALWAYS);
        setCenter(centro);
    }

    @Override
    public void refrescar() {
        conservar(cliente, clientes.opcionesClientes(""));
        conservar(hotel, hoteles.opcionesHoteles(""));
        lista.getItems().setAll(controlador.opcionesReservas(null, null, null, null, null));
        detalle.clear();
    }

    /** Vuelve a cargar un desplegable sin perder lo que estaba elegido. */
    private static void conservar(ComboBox<Opcion> combo, List<Opcion> opciones) {
        Opcion elegido = combo.getValue();
        combo.getItems().setAll(opciones);
        if (elegido != null) {
            opciones.stream().filter(o -> o.getId() == elegido.getId()).findFirst().ifPresent(combo::setValue);
        }
    }

    private int elegido(ComboBox<Opcion> combo, String que) {
        if (combo.getValue() == null) {
            throw new IllegalArgumentException("Elige " + que + ".");
        }
        return combo.getValue().getId();
    }

    private void buscarLibres() throws Exception {
        libres.getItems().setAll(habitaciones.opcionesHabitacionesDisponibles(
                elegido(hotel, "un hotel"), entrada.getValue(), salida.getValue()));
        libres.setPlaceholder(new Label("No hay habitaciones libres en esas fechas."));
    }

    private void crear() throws Exception {
        List<Integer> ids = new ArrayList<>();
        for (Opcion o : libres.getSelectionModel().getSelectedItems()) {
            ids.add(o.getId());
        }
        if (ids.isEmpty()) {
            throw new IllegalArgumentException("Elige al menos una habitación de la lista de libres.");
        }
        String r = controlador.crearReserva(elegido(cliente, "un cliente"), elegido(hotel, "un hotel"),
                entrada.getValue(), salida.getValue(), personas.getValue(), ids);
        Dialogos.info("Reserva creada", r);
        libres.getItems().clear();
        refrescar();
    }

    private void mostrarDetalle(int id) throws Exception {
        StringBuilder sb = new StringBuilder(controlador.buscarReserva(id)).append("\n\nHabitaciones:\n");
        for (String d : controlador.detallesReserva(id)) {
            sb.append("  • ").append(d).append('\n');
        }
        sb.append(String.format("%nImporte total: %.2f €", controlador.calcularImporte(id)));
        detalle.setText(sb.toString());
    }

    private void confirmar() throws Exception {
        int id = Formularios.seleccionado(lista, "una reserva");
        Dialogos.info("Reserva confirmada", controlador.confirmarReserva(id));
        refrescar();
    }

    private void cancelar() throws Exception {
        int id = Formularios.seleccionado(lista, "una reserva");
        if (Dialogos.confirmar("¿Seguro que quieres cancelar esta reserva?")) {
            Dialogos.info("Reserva cancelada", controlador.cancelarReserva(id));
            refrescar();
        }
    }

    private void modificar() throws Exception {
        int id = Formularios.seleccionado(lista, "una reserva");
        controlador.validarReservaModificable(id);

        DatePicker nuevaEntrada = new DatePicker();
        DatePicker nuevaSalida = new DatePicker();
        Spinner<Integer> nuevasPersonas = new Spinner<>(1, 20, 2);
        nuevasPersonas.setEditable(true);
        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Modificar reserva");
        dialogo.setHeaderText(controlador.buscarReserva(id));
        dialogo.getDialogPane().setContent(Formularios.rejilla(
                "Nueva entrada", nuevaEntrada, "Nueva salida", nuevaSalida, "Personas", nuevasPersonas));
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        Optional<ButtonType> respuesta = dialogo.showAndWait();
        if (respuesta.isPresent() && respuesta.get() == ButtonType.OK) {
            LocalDate e = nuevaEntrada.getValue();
            LocalDate s = nuevaSalida.getValue();
            Dialogos.info("Reserva modificada", controlador.modificarReserva(id, e, s, nuevasPersonas.getValue()));
            refrescar();
        }
    }
}
