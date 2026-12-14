package hoteles.vista;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.ReservaControlador;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

/** Pestaña de consulta de reservas por filtros (estado, fechas, cliente y hotel). Cada filtro es opcional. */
class ConsultaVista {

    private static final String TODOS = "(todos)";

    private final ReservaControlador controlador;
    private final ClienteControlador clientes;
    private final HotelControlador hoteles;
    private final ListView<String> lista = Ui.lista();
    private final ComboBox<String> estado = new ComboBox<>(
            FXCollections.observableArrayList(TODOS, "PENDIENTE", "CONFIRMADA", "CANCELADA"));
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();
    private final ComboBox<String> cliente = new ComboBox<>();
    private final ComboBox<String> hotel = new ComboBox<>();

    ConsultaVista(ReservaControlador controlador, ClienteControlador clientes, HotelControlador hoteles) {
        this.controlador = controlador;
        this.clientes = clientes;
        this.hoteles = hoteles;
    }

    Node contenido() {
        estado.setValue(TODOS);
        cliente.setPrefWidth(300);
        hotel.setPrefWidth(300);
        FlowPane filtros = new FlowPane(8, 8,
                new Label("Estado:"), estado,
                new Label("Entrada:"), entrada, new Label("Salida:"), salida,
                new Label("Cliente:"), cliente, new Label("Hotel:"), hotel,
                Ui.boton("Consultar", this::consultar),
                Ui.boton("Limpiar filtros", this::limpiar));
        VBox centro = new VBox(8, new Label("Deja «(todos)» o la fecha vacía en los filtros que no quieras aplicar."),
                filtros, lista);
        centro.setPadding(new Insets(12));
        refrescar();
        return centro;
    }

    void refrescar() {
        cargar(cliente, clientes.listarClientes(), Ui.ID_CLIENTE);
        cargar(hotel, hoteles.listarHoteles(), Ui.ID_ENTRE_PARENTESIS);
        consultar();
    }

    private void cargar(ComboBox<String> combo, List<String> datos, java.util.regex.Pattern patron) {
        List<String> opciones = new ArrayList<>();
        opciones.add(TODOS);
        opciones.addAll(datos);
        String anterior = combo.getValue() == null || TODOS.equals(combo.getValue()) ? null
                : String.valueOf(Ui.id(combo.getValue(), patron));
        combo.setItems(FXCollections.observableArrayList(opciones));
        combo.setValue(TODOS);
        if (anterior != null) {
            for (String linea : datos) {
                if (String.valueOf(Ui.id(linea, patron)).equals(anterior)) {
                    combo.setValue(linea);
                }
            }
        }
    }

    private void limpiar() {
        estado.setValue(TODOS);
        entrada.setValue(null);
        salida.setValue(null);
        cliente.setValue(TODOS);
        hotel.setValue(TODOS);
        consultar();
    }

    private void consultar() {
        Ui.intentar(() -> {
            String est = TODOS.equals(estado.getValue()) ? null : estado.getValue();
            Integer idCliente = cliente.getValue() == null || TODOS.equals(cliente.getValue()) ? null
                    : Ui.id(cliente.getValue(), Ui.ID_CLIENTE);
            Integer idHotel = hotel.getValue() == null || TODOS.equals(hotel.getValue()) ? null
                    : Ui.id(hotel.getValue(), Ui.ID_ENTRE_PARENTESIS);
            Ui.rellenar(lista, controlador.consultarReservas(est, entrada.getValue(), salida.getValue(),
                    idCliente, idHotel), "No hay reservas con esos filtros.");
        });
    }
}
