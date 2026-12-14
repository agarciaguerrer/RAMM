package hoteles.vista;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.ReservaControlador;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ListView;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.Spinner;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pestaña de gestión de reservas: crear, consultar, modificar, confirmar, cancelar y calcular el importe. */
class ReservaVista {

    private final ReservaControlador controlador;
    private final ClienteControlador clientes;
    private final HotelControlador hoteles;
    private final HabitacionControlador habitaciones;
    private final ListView<String> lista = Ui.lista();

    ReservaVista(ReservaControlador controlador, ClienteControlador clientes, HotelControlador hoteles,
                 HabitacionControlador habitaciones) {
        this.controlador = controlador;
        this.clientes = clientes;
        this.hoteles = hoteles;
        this.habitaciones = habitaciones;
    }

    Node contenido() {
        HBox acciones = new HBox(8,
                Ui.boton("Nueva reserva…", this::crear),
                Ui.boton("Ver detalle", this::detalle),
                Ui.boton("Modificar…", this::modificar),
                Ui.boton("Confirmar", this::confirmar),
                Ui.boton("Cancelar reserva", this::cancelar),
                Ui.boton("Calcular importe", this::importe));
        VBox centro = new VBox(8, lista, acciones);
        centro.setPadding(new Insets(12));
        refrescar();
        return centro;
    }

    void refrescar() {
        Ui.rellenar(lista, controlador.listarReservas(), "No hay reservas registradas.", Ui.ID_RESERVA);
    }

    private int seleccionada() {
        return Ui.seleccionado(lista, Ui.ID_RESERVA, "la reserva");
    }

    private void crear() {
        Formulario f = new Formulario("Nueva reserva");
        ComboBox<String> cliente = f.control("Cliente", Ui.combo(clientes.listarClientes()));
        ComboBox<String> hotel = f.control("Hotel", Ui.combo(hoteles.listarHoteles()));
        DatePicker entrada = f.control("Fecha de entrada", new DatePicker(LocalDate.now().plusDays(1)));
        DatePicker salida = f.control("Fecha de salida", new DatePicker(LocalDate.now().plusDays(3)));
        Spinner<Integer> personas = f.control("Personas", new Spinner<>(1, 20, 2));
        personas.setEditable(true);
        Button buscar = f.control("", new Button("Buscar habitaciones disponibles"));
        ListView<String> libres = f.control("Habitaciones", Ui.lista());
        libres.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
        libres.setPrefHeight(150);
        libres.setPrefWidth(620);
        libres.setPlaceholder(new javafx.scene.control.Label("Pulsa «Buscar habitaciones disponibles»."));

        Runnable cambiaBusqueda = () -> {
            libres.getItems().clear();
            f.cambio();
        };
        cliente.setOnAction(e -> f.cambio());
        hotel.setOnAction(e -> cambiaBusqueda.run());
        entrada.valueProperty().addListener((o, a, b) -> cambiaBusqueda.run());
        salida.valueProperty().addListener((o, a, b) -> cambiaBusqueda.run());
        personas.valueProperty().addListener((o, a, b) -> cambiaBusqueda.run());
        libres.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> f.cambio());

        buscar.setOnAction(e -> Ui.intentar(() -> {
            int idHotel = Ui.idDe(hotel, Ui.ID_ENTRE_PARENTESIS, "un hotel");
            LocalDate e1 = Ui.fecha(entrada, "la fecha de entrada");
            LocalDate s1 = Ui.fecha(salida, "la fecha de salida");
            habitaciones.validarRango(e1, s1);
            habitaciones.validarPersonas(personas.getValue());
            List<String> disponibles = habitaciones.habitacionesDisponibles(idHotel, e1, s1);
            libres.setPlaceholder(new javafx.scene.control.Label("No hay habitaciones disponibles en esas fechas."));
            libres.getItems().setAll(disponibles);
            f.cambio();
        }));

        f.regla(() -> {
            try {
                Ui.idDe(cliente, Ui.ID_CLIENTE, "un cliente");
                int idHotel = Ui.idDe(hotel, Ui.ID_ENTRE_PARENTESIS, "un hotel");
                LocalDate e1 = Ui.fecha(entrada, "la fecha de entrada");
                LocalDate s1 = Ui.fecha(salida, "la fecha de salida");
                habitaciones.validarRango(e1, s1);
                habitaciones.validarPersonas(personas.getValue());
                List<Integer> ids = idsSeleccionados(libres);
                if (ids.isEmpty()) {
                    return "Busca las habitaciones disponibles y selecciona al menos una.";
                }
                controlador.validarHabitacionesReserva(idHotel, e1, s1, personas.getValue(), ids);
                return null;
            } catch (Exception ex) {
                return Ui.mensaje(ex);
            }
        });

        if (f.mostrar()) {
            Ui.intentar(() -> {
                String reserva = controlador.crearReserva(Ui.id(cliente.getValue(), Ui.ID_CLIENTE),
                        Ui.id(hotel.getValue(), Ui.ID_ENTRE_PARENTESIS), entrada.getValue(), salida.getValue(),
                        personas.getValue(), idsSeleccionados(libres));
                refrescar();
                Ui.estado("Reserva creada: " + reserva);
            });
        }
    }

    private static List<Integer> idsSeleccionados(ListView<String> libres) {
        List<Integer> ids = new ArrayList<>();
        for (String linea : libres.getSelectionModel().getSelectedItems()) {
            ids.add(Ui.id(linea, Ui.ID_ENTRE_PARENTESIS));
        }
        return ids;
    }

    private void detalle() throws Exception {
        int id = seleccionada();
        Ui.mostrarLista("Reserva " + id, controlador.buscarReserva(id), controlador.detallesReserva(id),
                "Esta reserva no tiene habitaciones.");
    }

    private void modificar() throws Exception {
        int id = seleccionada();
        controlador.validarReservaModificable(id);
        Formulario f = new Formulario("Modificar reserva " + id);
        DatePicker entrada = f.control("Nueva fecha de entrada", new DatePicker(LocalDate.now().plusDays(1)));
        DatePicker salida = f.control("Nueva fecha de salida", new DatePicker(LocalDate.now().plusDays(3)));
        Spinner<Integer> personas = f.control("Nuevo número de personas", new Spinner<>(1, 20, 2));
        personas.setEditable(true);
        entrada.valueProperty().addListener((o, a, b) -> f.cambio());
        salida.valueProperty().addListener((o, a, b) -> f.cambio());
        personas.valueProperty().addListener((o, a, b) -> f.cambio());
        f.regla(() -> {
            try {
                habitaciones.validarRango(Ui.fecha(entrada, "la fecha de entrada"),
                        Ui.fecha(salida, "la fecha de salida"));
                habitaciones.validarPersonas(personas.getValue());
                return null;
            } catch (Exception e) {
                return Ui.mensaje(e);
            }
        });
        if (f.mostrar()) {
            String reserva = controlador.modificarReserva(id, entrada.getValue(), salida.getValue(),
                    personas.getValue());
            refrescar();
            Ui.estado("Reserva modificada: " + reserva);
        }
    }

    private void confirmar() throws Exception {
        int id = seleccionada();
        String reserva = controlador.confirmarReserva(id);
        refrescar();
        Ui.estado("Reserva confirmada: " + reserva);
    }

    private void cancelar() throws Exception {
        int id = seleccionada();
        if (Ui.confirmar("Cancelar reserva", "¿Cancelar la reserva " + id + "?")) {
            String reserva = controlador.cancelarReserva(id);
            refrescar();
            Ui.estado("Reserva cancelada: " + reserva);
        }
    }

    private void importe() throws Exception {
        int id = seleccionada();
        Ui.info("Importe de la reserva " + id, String.format("Importe total: %.2f €", controlador.calcularImporte(id)));
    }
}
