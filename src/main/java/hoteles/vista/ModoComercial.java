package hoteles.vista;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.ReservaControlador;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.RowConstraints;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Vista comercial: la misma aplicación con el aspecto de un programa de recepción. Barra de título con el logo,
 * pestañas de escritorio, el plano de ocupación como pantalla principal y las mismas pantallas de la vista clásica
 * (reutilizadas). Usa los mismos controladores: no hay ninguna lógica nueva, solo presentación.
 */
final class ModoComercial {

    private final ClienteControlador clientes;
    private final HotelControlador hoteles;
    private final HabitacionControlador habitaciones;
    private final ReservaControlador reservas;
    private final Runnable volverAClasica;

    private final Map<String, Node> secciones = new LinkedHashMap<>();
    private final Map<String, Runnable> recargas = new LinkedHashMap<>();
    private final Map<String, ToggleButton> botones = new LinkedHashMap<>();
    private final StackPane zona = new StackPane();

    ModoComercial(ClienteControlador clientes, HotelControlador hoteles, HabitacionControlador habitaciones,
                  ReservaControlador reservas, Runnable volverAClasica) {
        this.clientes = clientes;
        this.hoteles = hoteles;
        this.habitaciones = habitaciones;
        this.reservas = reservas;
        this.volverAClasica = volverAClasica;
    }

    Node crear() {
        PlanoOcupacion plano = new PlanoOcupacion(hoteles, habitaciones, reservas);
        ClienteVista vistaClientes = new ClienteVista(clientes);
        HabitacionVista vistaHabitaciones = new HabitacionVista(habitaciones, hoteles);
        HotelVista vistaHoteles = new HotelVista(hoteles, habitaciones, vistaHabitaciones);
        ReservaVista vistaReservas = new ReservaVista(reservas, clientes, hoteles, habitaciones);
        ConsultaVista vistaConsulta = new ConsultaVista(reservas, clientes, hoteles);

        anadir("Inicio", menuInicio(), this::refrescarInicio);
        anadir("Plano de ocupación", plano.contenido(), plano::refrescar);
        anadir("Clientes", vistaClientes.contenido(), vistaClientes::refrescar);
        anadir("Hoteles", vistaHoteles.contenido(), vistaHoteles::refrescar);
        anadir("Habitaciones", vistaHabitaciones.contenido(), vistaHabitaciones::refrescar);
        anadir("Reservas", seccionReservas(vistaConsulta, vistaReservas), this::refrescarReservas);

        // Barra de título con el logo
        Button clasica = new Button("Vista clásica");
        clasica.getStyleClass().add("boton-titulo");
        clasica.setOnAction(e -> volverAClasica.run());
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        HBox titulo = new HBox(Logo.completo(), relleno, clasica);
        titulo.getStyleClass().add("barra-titulo");
        titulo.setAlignment(Pos.CENTER_LEFT);

        // Pestañas de escritorio
        HBox pestanas = new HBox(2);
        pestanas.getStyleClass().add("pestanas");
        ToggleGroup grupo = new ToggleGroup();
        for (String nombre : secciones.keySet()) {
            ToggleButton boton = new ToggleButton(nombre);
            boton.setToggleGroup(grupo);
            boton.getStyleClass().add("pestana");
            boton.setOnAction(e -> {
                if (!boton.isSelected()) {
                    boton.setSelected(true);
                }
                mostrar(nombre);
            });
            botones.put(nombre, boton);
            pestanas.getChildren().add(boton);
        }

        zona.getStyleClass().add("zona");
        BorderPane pagina = new BorderPane(zona);
        pagina.getStyleClass().add("pagina");
        pagina.setPadding(new Insets(0));

        Label estado = new Label("Listo.");
        Ui.asignarBarraEstado(estado);
        HBox barra = new HBox(estado);
        barra.getStyleClass().add("barra-estado");

        VBox arriba = new VBox(titulo, pestanas);
        BorderPane raiz = new BorderPane(pagina);
        raiz.setTop(arriba);
        raiz.setBottom(barra);
        raiz.getStyleClass().add("raiz-comercial");

        botones.values().iterator().next().setSelected(true);
        mostrar(secciones.keySet().iterator().next());
        return raiz;
    }

    // ------------------------------------------------------------ Menú de inicio (cuadrícula de baldosas)

    private final Label datoPlano = new Label();
    private final Label datoClientes = new Label();
    private final Label datoHoteles = new Label();
    private final Label datoHabitaciones = new Label("Categorías, capacidad y precios");
    private final Label datoReservas = new Label();

    private Node menuInicio() {
        GridPane cuadricula = new GridPane();
        cuadricula.setHgap(12);
        cuadricula.setVgap(12);
        cuadricula.setPadding(new Insets(16));
        for (int i = 0; i < 4; i++) {
            ColumnConstraints c = new ColumnConstraints();
            c.setPercentWidth(25);
            cuadricula.getColumnConstraints().add(c);
        }
        RowConstraints arriba = new RowConstraints();
        arriba.setPercentHeight(58);
        RowConstraints abajo = new RowConstraints();
        abajo.setPercentHeight(42);
        cuadricula.getRowConstraints().addAll(arriba, abajo);
        // El plano de ocupación es una baldosa alargada que ocupa toda la fila de arriba; los demás apartados van debajo
        cuadricula.add(baldosa("Plano de ocupación", datoPlano, true), 0, 0, 4, 1);
        cuadricula.add(baldosa("Clientes", datoClientes, false), 0, 1);
        cuadricula.add(baldosa("Hoteles", datoHoteles, false), 1, 1);
        cuadricula.add(baldosa("Habitaciones", datoHabitaciones, false), 2, 1);
        cuadricula.add(baldosa("Reservas", datoReservas, false), 3, 1);
        return cuadricula;
    }

    private Button baldosa(String seccion, Label dato, boolean grande) {
        Label nombre = new Label(seccion);
        nombre.getStyleClass().add(grande ? "baldosa-titulo-grande" : "baldosa-titulo");
        dato.getStyleClass().add(grande ? "baldosa-dato-grande" : "baldosa-dato");
        dato.setWrapText(true);
        VBox contenido = new VBox(6, nombre, dato);
        contenido.setAlignment(Pos.BOTTOM_LEFT);
        Button boton = new Button();
        boton.setGraphic(contenido);
        boton.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        boton.setAlignment(Pos.BOTTOM_LEFT);
        boton.getStyleClass().addAll("baldosa", grande ? "baldosa-grande" : "baldosa-normal");
        boton.setOnAction(e -> {
            botones.get(seccion).setSelected(true);
            mostrar(seccion);
        });
        GridPane.setFillWidth(boton, true);
        GridPane.setFillHeight(boton, true);
        return boton;
    }

    private void refrescarInicio() {
        Ui.intentar(() -> {
            int pendientes = reservas.consultarReservas("PENDIENTE", null, null, null, null).size();
            datoPlano.setText("Habitaciones por días y reservas de un vistazo"
                    + (pendientes > 0 ? "\n" + pendientes + (pendientes == 1 ? " reserva pendiente de confirmar"
                    : " reservas pendientes de confirmar") : ""));
            datoClientes.setText(clientes.listarClientes().size() + " registrados");
            datoHoteles.setText(hoteles.listarHoteles().size() + " en gestión");
            datoReservas.setText(reservas.listarReservas().size() + " en total · consultar y gestionar");
        });
    }

    // ------------------------------------------------------------ Reservas: consultar y gestionar en un solo apartado

    private Runnable recargaConsulta = () -> { };
    private Runnable recargaGestion = () -> { };
    private boolean gestionando;

    private Node seccionReservas(ConsultaVista consulta, ReservaVista gestion) {
        recargaConsulta = consulta::refrescar;
        recargaGestion = gestion::refrescar;
        Node verConsulta = consulta.contenido();
        Node verGestion = gestion.contenido();
        StackPane contenido = new StackPane(verConsulta);

        ToggleButton botonConsulta = new ToggleButton("Consultar reservas");
        ToggleButton botonGestion = new ToggleButton("Gestionar reservas");
        ToggleGroup grupo = new ToggleGroup();
        botonConsulta.setToggleGroup(grupo);
        botonGestion.setToggleGroup(grupo);
        botonConsulta.setSelected(true);
        botonConsulta.getStyleClass().add("conmutador");
        botonGestion.getStyleClass().add("conmutador");
        Label ayuda = new Label("Consultar sirve para ver y filtrar las reservas; para crearlas, modificarlas, "
                + "confirmarlas o cancelarlas entra en Gestionar.");
        ayuda.getStyleClass().add("ayuda");
        botonConsulta.setOnAction(e -> {
            botonConsulta.setSelected(true);
            gestionando = false;
            contenido.getChildren().setAll(verConsulta);
            recargaConsulta.run();
        });
        botonGestion.setOnAction(e -> {
            botonGestion.setSelected(true);
            gestionando = true;
            contenido.getChildren().setAll(verGestion);
            recargaGestion.run();
        });
        HBox barra = new HBox(8, botonConsulta, botonGestion, ayuda);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.setPadding(new Insets(6, 0, 6, 0));
        VBox caja = new VBox(barra, contenido);
        VBox.setVgrow(contenido, Priority.ALWAYS);
        return caja;
    }

    private void refrescarReservas() {
        (gestionando ? recargaGestion : recargaConsulta).run();
    }

    private void anadir(String nombre, Node contenido, Runnable recargar) {
        secciones.put(nombre, contenido);
        recargas.put(nombre, recargar);
    }

    private void mostrar(String nombre) {
        zona.getChildren().setAll(secciones.get(nombre));
        recargas.get(nombre).run();
    }
}
