package hoteles.vista.fx;

import hoteles.controlador.ClienteControlador;
import hoteles.controlador.Opcion;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Casos de uso de clientes: listar, buscar, añadir, modificar, eliminar y ver sus reservas. */
class ClientesPanel extends BorderPane implements Refrescable {

    private final ClienteControlador controlador;

    private final TextField buscar = Formularios.campo("Nombre o apellidos");
    private final ListView<Opcion> lista = new ListView<>();
    private final TextField nombre = Formularios.campo("Nombre");
    private final TextField apellidos = Formularios.campo("Apellidos");
    private final TextField email = Formularios.campo("correo@ejemplo.com");
    private final TextField telefono = Formularios.campo("600111222");
    private final ListView<String> reservas = new ListView<>();

    ClientesPanel(ClienteControlador controlador) {
        this.controlador = controlador;
        setPadding(new Insets(12));

        // Arriba: búsqueda
        Button botonBuscar = new Button("Buscar");
        Button botonTodos = new Button("Ver todos");
        botonBuscar.setOnAction(e -> Dialogos.ejecutar(this::refrescar));
        buscar.setOnAction(e -> Dialogos.ejecutar(this::refrescar));
        botonTodos.setOnAction(e -> {
            buscar.clear();
            Dialogos.ejecutar(this::refrescar);
        });
        HBox barra = new HBox(8, new Label("Buscar cliente:"), buscar, botonBuscar, botonTodos);
        HBox.setHgrow(buscar, Priority.ALWAYS);
        barra.setPadding(new Insets(0, 0, 10, 0));
        setTop(barra);

        // Centro: lista de clientes
        lista.setPlaceholder(new Label("No hay clientes."));
        lista.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> {
            if (ahora != null) {
                Dialogos.ejecutar(() -> mostrarCliente(ahora.getId()));
            }
        });
        setCenter(lista);

        // Derecha: formulario y reservas del cliente seleccionado
        Button anadir = new Button("Añadir");
        Button guardar = new Button("Guardar cambios");
        Button eliminar = new Button("Eliminar");
        Button limpiar = new Button("Limpiar");
        anadir.setOnAction(e -> Dialogos.ejecutar(this::anadir));
        guardar.setOnAction(e -> Dialogos.ejecutar(this::guardar));
        eliminar.setOnAction(e -> Dialogos.ejecutar(this::eliminar));
        limpiar.setOnAction(e -> limpiar());

        reservas.setPrefHeight(180);
        reservas.setPlaceholder(new Label("Selecciona un cliente para ver sus reservas."));
        VBox derecha = new VBox(10,
                Formularios.titulo("Datos del cliente"),
                Formularios.rejilla("Nombre", nombre, "Apellidos", apellidos, "Email", email, "Teléfono", telefono),
                new HBox(8, anadir, guardar, eliminar, limpiar),
                Formularios.titulo("Reservas del cliente"),
                reservas);
        derecha.setPadding(new Insets(0, 0, 0, 12));
        derecha.setPrefWidth(470);
        VBox.setVgrow(reservas, Priority.ALWAYS);
        setRight(derecha);
    }

    @Override
    public void refrescar() {
        lista.getItems().setAll(controlador.opcionesClientes(buscar.getText()));
    }

    private void mostrarCliente(int id) throws Exception {
        String[] c = controlador.camposCliente(id);
        nombre.setText(c[0]);
        apellidos.setText(c[1]);
        email.setText(c[2]);
        telefono.setText(c[3]);
        Formularios.mostrar(reservas, controlador.reservasDeCliente(id), "Este cliente no tiene reservas.");
    }

    private void anadir() throws Exception {
        String resultado = controlador.anadirCliente(nombre.getText(), apellidos.getText(), email.getText(),
                telefono.getText());
        Dialogos.info("Cliente añadido", resultado);
        limpiar();
        refrescar();
    }

    private void guardar() throws Exception {
        int id = Formularios.seleccionado(lista, "un cliente");
        String resultado = controlador.modificarCliente(id, nombre.getText(), apellidos.getText(), email.getText(),
                telefono.getText());
        Dialogos.info("Cliente modificado", resultado);
        refrescar();
    }

    private void eliminar() throws Exception {
        int id = Formularios.seleccionado(lista, "un cliente");
        if (Dialogos.confirmar("¿Seguro que quieres eliminar este cliente?\n"
                + lista.getSelectionModel().getSelectedItem())) {
            controlador.eliminarCliente(id);
            limpiar();
            refrescar();
        }
    }

    private void limpiar() {
        lista.getSelectionModel().clearSelection();
        nombre.clear();
        apellidos.clear();
        email.clear();
        telefono.clear();
        reservas.getItems().clear();
    }
}
