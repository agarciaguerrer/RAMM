package hoteles.vista;

import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.List;

/** Pestaña de habitaciones de un hotel: listado, filtros y alta. */
class HabitacionVista {

    private final HabitacionControlador controlador;
    private final HotelControlador hoteles;
    private final ComboBox<String> hotel = new ComboBox<>();
    private final ListView<String> lista = Ui.lista();
    private final DatePicker entrada = new DatePicker(LocalDate.now().plusDays(1));
    private final DatePicker salida = new DatePicker(LocalDate.now().plusDays(3));
    private final TextField categoria = new TextField();
    private final Spinner<Integer> personas = new Spinner<>(1, 20, 2);

    HabitacionVista(HabitacionControlador controlador, HotelControlador hoteles) {
        this.controlador = controlador;
        this.hoteles = hoteles;
    }

    Node contenido() {
        hotel.setPrefWidth(480);
        hotel.setOnAction(e -> {
            if (hotel.getValue() != null) {
                Ui.intentar(this::listar);
            }
        });
        personas.setEditable(true);
        personas.setPrefWidth(80);
        categoria.setPromptText("Estándar, Familiar, Suite…");
        categoria.setPrefWidth(160);

        HBox fila1 = new HBox(8, new Label("Hotel:"), hotel, Ui.boton("Listar todas", this::listar),
                Ui.boton("Añadir habitación…", () -> {
                    if (anadir(Ui.idDe(hotel, Ui.ID_ENTRE_PARENTESIS, "un hotel"))) {
                        listar();
                    }
                }));
        FlowPane filtros = new FlowPane(8, 8,
                new Label("Entrada:"), entrada, new Label("Salida:"), salida,
                Ui.boton("Disponibles en esas fechas", this::disponibles),
                new Label("Categoría:"), categoria, Ui.boton("Filtrar por categoría", this::porCategoria),
                new Label("Personas:"), personas, Ui.boton("Filtrar por personas", this::porPersonas));

        VBox centro = new VBox(8, fila1, filtros, lista);
        centro.setPadding(new Insets(12));
        refrescar();
        return centro;
    }

    void refrescar() {
        Ui.recargar(hotel, hoteles.listarHoteles(), Ui.ID_ENTRE_PARENTESIS);
        if (hotel.getValue() == null) {
            Ui.rellenar(lista, List.of(), "No hay hoteles registrados.");
        } else {
            Ui.intentar(this::listar);
        }
    }

    private int idHotel() {
        return Ui.idDe(hotel, Ui.ID_ENTRE_PARENTESIS, "un hotel");
    }

    private void listar() throws Exception {
        Ui.rellenar(lista, controlador.listarHabitaciones(idHotel()), "Este hotel no tiene habitaciones.");
    }

    private void disponibles() throws Exception {
        LocalDate e = Ui.fecha(entrada, "la fecha de entrada");
        LocalDate s = Ui.fecha(salida, "la fecha de salida");
        controlador.validarRango(e, s);
        Ui.rellenar(lista, controlador.habitacionesDisponibles(idHotel(), e, s),
                "No hay habitaciones disponibles en esas fechas.");
    }

    private void porCategoria() throws Exception {
        controlador.validarCategoria(categoria.getText());
        Ui.rellenar(lista, controlador.buscarHabitacionesPorCategoria(idHotel(), categoria.getText()),
                "No hay habitaciones de esa categoría.");
    }

    private void porPersonas() throws Exception {
        controlador.validarPersonas(personas.getValue());
        Ui.rellenar(lista, controlador.buscarHabitacionesPorCapacidad(idHotel(), personas.getValue()),
                "No hay habitaciones con capacidad suficiente.");
    }

    /** Formulario de alta de una habitación; devuelve true si se ha añadido. También lo usa la pestaña de hoteles. */
    boolean anadir(int idHotel) {
        Formulario f = new Formulario("Añadir habitación");
        TextField numero = f.texto("Número", v -> controlador.validarNumeroHabitacion(idHotel, v));
        TextField tipo = f.texto("Categoría", controlador::validarCategoria);
        TextField capacidad = f.texto("Capacidad (personas)", v -> controlador.validarCapacidad(entero(v)));
        TextField precio = f.texto("Precio por noche (€)", v -> controlador.validarPrecio(decimal(v)));
        if (!f.mostrar()) {
            return false;
        }
        try {
            String h = controlador.anadirHabitacion(idHotel, numero.getText(), tipo.getText(),
                    entero(capacidad.getText()), decimal(precio.getText()));
            Ui.estado("Habitación añadida: " + h);
            return true;
        } catch (Exception e) {
            Ui.error(Ui.mensaje(e));
            return false;
        }
    }

    private static int entero(String texto) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Escribe un número entero.");
        }
    }

    private static double decimal(String texto) {
        try {
            return Double.parseDouble(texto.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Escribe un número (por ejemplo 89,50).");
        }
    }
}
