package hoteles.vista.fx;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.Opcion;
import hoteles.controlador.ReservaControlador;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.util.List;

/** Consulta de reservas combinando filtros: estado, fechas de entrada o salida, cliente y hotel. */
class ConsultasPanel extends BorderPane implements Refrescable {

    private final ReservaControlador controlador;
    private final ClienteControlador clientes;
    private final HotelControlador hoteles;

    private final ComboBox<String> estado = new ComboBox<>();
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();
    private final ComboBox<Opcion> cliente = new ComboBox<>();
    private final ComboBox<Opcion> hotel = new ComboBox<>();
    private final ListView<String> resultados = new ListView<>();
    private final Label total = new Label();

    ConsultasPanel(ReservaControlador controlador, ClienteControlador clientes, HotelControlador hoteles) {
        this.controlador = controlador;
        this.clientes = clientes;
        this.hoteles = hoteles;
        setPadding(new Insets(12));

        estado.setPromptText("Todos");
        entrada.setPromptText("Cualquiera");
        salida.setPromptText("Cualquiera");
        cliente.setPromptText("Todos");
        hotel.setPromptText("Todos");
        cliente.setPrefWidth(260);
        hotel.setPrefWidth(260);

        Button buscar = new Button("Buscar");
        Button limpiar = new Button("Quitar filtros");
        buscar.setOnAction(e -> Dialogos.ejecutar(this::buscar));
        limpiar.setOnAction(e -> {
            estado.setValue(null);
            entrada.setValue(null);
            salida.setValue(null);
            cliente.setValue(null);
            hotel.setValue(null);
            Dialogos.ejecutar(this::buscar);
        });

        HBox fila1 = new HBox(8, new Label("Estado:"), estado, new Label("Entrada:"), entrada,
                new Label("Salida:"), salida);
        HBox fila2 = new HBox(8, new Label("Cliente:"), cliente, new Label("Hotel:"), hotel, buscar, limpiar);
        VBox filtros = new VBox(8, Formularios.titulo("Filtros (los vacíos no se aplican)"), fila1, fila2);
        filtros.setPadding(new Insets(0, 0, 10, 0));
        setTop(filtros);

        resultados.setPlaceholder(new Label("Ninguna reserva cumple los filtros."));
        VBox centro = new VBox(6, resultados, total);
        VBox.setVgrow(resultados, javafx.scene.layout.Priority.ALWAYS);
        setCenter(centro);
    }

    @Override
    public void refrescar() {
        String e = estado.getValue();
        estado.getItems().setAll(controlador.estadosReserva());
        estado.setValue(e);
        conservar(cliente, clientes.opcionesClientes(""));
        conservar(hotel, hoteles.opcionesHoteles(""));
        buscar();
    }

    private static void conservar(ComboBox<Opcion> combo, List<Opcion> opciones) {
        Opcion elegido = combo.getValue();
        combo.getItems().setAll(opciones);
        combo.setValue(elegido == null ? null
                : opciones.stream().filter(o -> o.getId() == elegido.getId()).findFirst().orElse(null));
    }

    private void buscar() {
        List<String> encontradas = controlador.consultarReservas(estado.getValue(), entrada.getValue(),
                salida.getValue(),
                cliente.getValue() == null ? null : cliente.getValue().getId(),
                hotel.getValue() == null ? null : hotel.getValue().getId());
        resultados.getItems().setAll(encontradas);
        total.setText(encontradas.size() + (encontradas.size() == 1 ? " reserva" : " reservas"));
    }
}
