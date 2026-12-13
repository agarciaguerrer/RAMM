package hoteles.vista;

import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

/** Pestaña de gestión de hoteles. */
class HotelVista {

    private final HotelControlador controlador;
    private final HabitacionControlador habitaciones;
    private final HabitacionVista vistaHabitaciones;
    private final ListView<String> lista = Ui.lista();
    private final TextField ciudad = new TextField();

    HotelVista(HotelControlador controlador, HabitacionControlador habitaciones, HabitacionVista vistaHabitaciones) {
        this.controlador = controlador;
        this.habitaciones = habitaciones;
        this.vistaHabitaciones = vistaHabitaciones;
    }

    Node contenido() {
        ciudad.setPromptText("Ciudad");
        ciudad.setOnAction(e -> Ui.intentar(this::buscar));
        HBox filtro = new HBox(8, new Label("Buscar por ciudad:"), ciudad,
                Ui.boton("Buscar", this::buscar), Ui.boton("Ver todos", this::refrescar));
        HBox acciones = new HBox(8,
                Ui.boton("Añadir hotel…", this::anadir),
                Ui.boton("Habitaciones disponibles…", this::disponibles));
        VBox centro = new VBox(8, filtro, lista, acciones);
        centro.setPadding(new Insets(12));
        refrescar();
        return centro;
    }

    void refrescar() {
        ciudad.clear();
        Ui.rellenar(lista, controlador.listarHoteles(), "No hay hoteles registrados.");
    }

    private void buscar() {
        Ui.rellenar(lista, controlador.buscarHotelesPorCiudad(ciudad.getText()), "No hay hoteles en esa ciudad.");
    }

    private void anadir() {
        Formulario f = new Formulario("Añadir hotel");
        TextField nombre = f.texto("Nombre del hotel", controlador::validarNombreHotel);
        TextField ciudadNueva = f.texto("Ciudad", controlador::validarCiudad);
        TextField direccion = f.texto("Dirección", controlador::validarDireccion);
        if (!f.mostrar()) {
            return;
        }
        Ui.intentar(() -> {
            int idHotel = controlador.anadirHotel(nombre.getText(), ciudadNueva.getText(), direccion.getText());
            refrescar();
            Ui.estado("Hotel añadido: " + controlador.mostrarHotel(idHotel));
            while (Ui.confirmar("Habitaciones", "¿Añadir una habitación a este hotel?\n\n"
                    + controlador.mostrarHotel(idHotel))) {
                vistaHabitaciones.anadir(idHotel);
            }
            refrescar();
            Ui.estado("Hotel añadido: " + controlador.mostrarHotel(idHotel));
        });
    }

    private void disponibles() throws Exception {
        int idHotel = Ui.seleccionado(lista, Ui.ID_ENTRE_PARENTESIS, "el hotel");
        Formulario f = new Formulario("Habitaciones disponibles");
        DatePicker entrada = f.control("Fecha de entrada", new DatePicker(LocalDate.now().plusDays(1)));
        DatePicker salida = f.control("Fecha de salida", new DatePicker(LocalDate.now().plusDays(3)));
        entrada.valueProperty().addListener((o, a, b) -> f.cambio());
        salida.valueProperty().addListener((o, a, b) -> f.cambio());
        f.regla(() -> {
            try {
                habitaciones.validarRango(Ui.fecha(entrada, "la fecha de entrada"),
                        Ui.fecha(salida, "la fecha de salida"));
                return null;
            } catch (Exception e) {
                return Ui.mensaje(e);
            }
        });
        if (f.mostrar()) {
            long cuantas = controlador.contarHabitacionesDisponibles(idHotel, entrada.getValue(), salida.getValue());
            Ui.mostrarLista("Habitaciones disponibles",
                    lista.getSelectionModel().getSelectedItem() + "\nHabitaciones disponibles: " + cuantas,
                    habitaciones.habitacionesDisponibles(idHotel, entrada.getValue(), salida.getValue()),
                    "No hay habitaciones disponibles en esas fechas.");
        }
    }
}
