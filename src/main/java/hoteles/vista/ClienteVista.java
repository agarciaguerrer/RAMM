package hoteles.vista;

import hoteles.controlador.ClienteControlador;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

/** Pestaña de gestión de clientes. */
class ClienteVista {

    private final ClienteControlador controlador;
    private final ListView<String> lista = Ui.lista();
    private final TextField busqueda = new TextField();

    ClienteVista(ClienteControlador controlador) {
        this.controlador = controlador;
    }

    Node contenido() {
        busqueda.setPromptText("Nombre o apellido");
        busqueda.setPrefWidth(260);
        busqueda.setOnAction(e -> Ui.intentar(this::buscar));
        HBox filtro = new HBox(8, new Label("Buscar cliente:"), busqueda,
                Ui.boton("Buscar", this::buscar), Ui.boton("Ver todos", this::refrescar));

        HBox acciones = new HBox(8,
                Ui.boton("Añadir…", this::anadir),
                Ui.boton("Modificar…", this::modificar),
                Ui.boton("Eliminar", this::eliminar),
                Ui.boton("Reservas del cliente", this::reservas));

        VBox centro = new VBox(8, filtro, lista, acciones);
        centro.setPadding(new Insets(12));
        BorderPane panel = new BorderPane(centro);
        refrescar();
        return panel;
    }

    void refrescar() {
        busqueda.clear();
        Ui.rellenar(lista, controlador.listarClientes(), "No hay clientes registrados.", Ui.ID_CLIENTE);
    }

    private void buscar() {
        Ui.rellenar(lista, controlador.buscarClientes(busqueda.getText()), "No se encontró ningún cliente.");
    }

    private void anadir() {
        Formulario f = new Formulario("Añadir cliente");
        TextField nombre = f.texto("Nombre", controlador::validarNombre);
        TextField apellidos = f.texto("Apellidos", controlador::validarApellidos);
        TextField email = f.texto("Email", v -> controlador.validarEmail(v, null));
        TextField telefono = f.texto("Teléfono", controlador::validarTelefono);
        if (f.mostrar()) {
            Ui.intentar(() -> {
                String cliente = controlador.anadirCliente(nombre.getText(), apellidos.getText(), email.getText(),
                        telefono.getText());
                refrescar();
                Ui.estado("Cliente añadido: " + cliente);
            });
        }
    }

    private void modificar() {
        int id = Ui.seleccionado(lista, Ui.ID_CLIENTE, "el cliente a modificar");
        Formulario f = new Formulario("Modificar cliente " + id);
        TextField nombre = f.texto("Nuevo nombre", controlador::validarNombre);
        TextField apellidos = f.texto("Nuevos apellidos", controlador::validarApellidos);
        TextField email = f.texto("Nuevo email", v -> controlador.validarEmail(v, id));
        TextField telefono = f.texto("Nuevo teléfono", controlador::validarTelefono);
        if (f.mostrar()) {
            Ui.intentar(() -> {
                String cliente = controlador.modificarCliente(id, nombre.getText(), apellidos.getText(),
                        email.getText(), telefono.getText());
                refrescar();
                Ui.estado("Cliente modificado: " + cliente);
            });
        }
    }

    private void eliminar() throws Exception {
        int id = Ui.seleccionado(lista, Ui.ID_CLIENTE, "el cliente a eliminar");
        String linea = lista.getSelectionModel().getSelectedItem();
        if (Ui.confirmar("Eliminar cliente", "¿Eliminar este cliente?\n\n" + linea)) {
            controlador.eliminarCliente(id);
            refrescar();
            Ui.estado("Cliente eliminado.");
        }
    }

    private void reservas() throws Exception {
        int id = Ui.seleccionado(lista, Ui.ID_CLIENTE, "el cliente");
        Ui.mostrarLista("Reservas del cliente", lista.getSelectionModel().getSelectedItem(),
                controlador.reservasDeCliente(id), "Este cliente no tiene reservas.");
    }
}
