package hoteles.vista;

import javafx.collections.FXCollections;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utilidades comunes de la Vista JavaFX: ventanas de aviso, listas y lectura de ids.
 *
 * Los controladores devuelven los elementos como texto (una línea por elemento), igual que cuando la Vista era la
 * consola, así que aquí se muestran tal cual en {@link ListView} y el id del elemento seleccionado se saca del
 * propio texto de la línea ("Cliente 3: ...", "... (id 5) ...", "Reserva 7 | ...").
 */
final class Ui {

    static final Pattern ID_CLIENTE = Pattern.compile("^Cliente (\\d+):");
    static final Pattern ID_ENTRE_PARENTESIS = Pattern.compile("\\(id (\\d+)\\)");
    static final Pattern ID_RESERVA = Pattern.compile("^Reserva (\\d+) \\|");

    private static Label barraEstado;

    /** Vista comercial activada: las listas se dibujan como tarjetas. */
    static boolean comercial;
    /** Hojas de estilo de la escena actual, para que las ventanas emergentes tengan el mismo aspecto. */
    static final List<String> HOJAS = new java.util.ArrayList<>();

    private Ui() {
    }

    /** Acción de la Vista que puede fallar con cualquier excepción del Modelo. */
    interface Accion {
        void ejecutar() throws Exception;
    }

    /** Comprobación de un valor escrito; lanza una excepción con el mensaje a mostrar si no es válido. */
    interface Validador {
        void validar(String valor) throws Exception;
    }

    static void asignarBarraEstado(Label etiqueta) {
        barraEstado = etiqueta;
    }

    static void estado(String texto) {
        if (barraEstado != null) {
            barraEstado.setText(texto);
        }
    }

    static String mensaje(Exception e) {
        return e.getMessage() == null || e.getMessage().isBlank() ? e.getClass().getSimpleName() : e.getMessage();
    }

    /** Ejecuta una acción y, si el Modelo lanza una excepción, muestra su mensaje en una ventana de error. */
    static void intentar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (Exception e) {
            error(mensaje(e));
        }
    }

    static void error(String texto) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, texto, ButtonType.OK);
        alerta.setTitle("Error");
        estilos(alerta.getDialogPane());
        alerta.setHeaderText(null);
        alerta.showAndWait();
    }

    static void info(String titulo, String texto) {
        Alert alerta = new Alert(Alert.AlertType.INFORMATION, texto, ButtonType.OK);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        estilos(alerta.getDialogPane());
        alerta.showAndWait();
    }

    static boolean confirmar(String titulo, String pregunta) {
        ButtonType si = new ButtonType("Sí", ButtonBar.ButtonData.YES);
        ButtonType no = new ButtonType("No", ButtonBar.ButtonData.NO);
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, pregunta, si, no);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        estilos(alerta.getDialogPane());
        return alerta.showAndWait().filter(b -> b == si).isPresent();
    }

    /** Ventana con una lista de líneas de solo lectura. */
    static void mostrarLista(String titulo, String cabecera, List<String> lineas, String vacio) {
        ListView<String> lista = lista();
        rellenar(lista, lineas, vacio);
        Label etiqueta = new Label(cabecera);
        etiqueta.setWrapText(true);
        VBox contenido = new VBox(8, etiqueta, lista);
        VBox.setVgrow(lista, Priority.ALWAYS);
        contenido.setPrefSize(620, 320);
        Alert alerta = new Alert(Alert.AlertType.NONE, null, ButtonType.CLOSE);
        alerta.setTitle(titulo);
        alerta.initModality(Modality.APPLICATION_MODAL);
        alerta.getDialogPane().setContent(contenido);
        estilos(alerta.getDialogPane());
        alerta.showAndWait();
    }

    static void estilos(javafx.scene.control.DialogPane panel) {
        panel.getStylesheets().setAll(HOJAS);
        // Los diálogos llevan el mismo icono que la ventana principal
        panel.sceneProperty().addListener((o, antes, escena) -> {
            if (escena != null) {
                escena.windowProperty().addListener((o2, w0, ventana) -> {
                    if (ventana instanceof javafx.stage.Stage) {
                        ((javafx.stage.Stage) ventana).getIcons().setAll(Logo.iconos());
                    }
                });
            }
        });
    }

    static ListView<String> lista() {
        ListView<String> lista = new ListView<>();
        lista.getStyleClass().add("lista");
        if (comercial) {
            lista.setCellFactory(v -> new Tarjeta());
        }
        VBox.setVgrow(lista, Priority.ALWAYS);
        return lista;
    }

    static void rellenar(ListView<String> lista, List<String> datos, String vacio) {
        lista.setPlaceholder(new Label(vacio));
        lista.setItems(FXCollections.observableArrayList(datos));
    }

    /** Igual que {@link #rellenar(ListView, List, String)}, pero mantiene seleccionado el mismo elemento (por su id). */
    static void rellenar(ListView<String> lista, List<String> datos, String vacio, Pattern patronId) {
        String actual = lista.getSelectionModel().getSelectedItem();
        Integer id = actual == null ? null : id(actual, patronId);
        rellenar(lista, datos, vacio);
        if (id != null) {
            for (int i = 0; i < datos.size(); i++) {
                if (id(datos.get(i), patronId) == id) {
                    lista.getSelectionModel().select(i);
                    break;
                }
            }
        }
    }

    static ComboBox<String> combo(List<String> datos) {
        ComboBox<String> combo = new ComboBox<>(FXCollections.observableArrayList(datos));
        combo.setPrefWidth(620);
        return combo;
    }

    /** Recarga las opciones de un desplegable intentando mantener la selección. */
    static void recargar(ComboBox<String> combo, List<String> datos, Pattern patronId) {
        String anterior = combo.getValue() == null ? null : String.valueOf(id(combo.getValue(), patronId));
        combo.setItems(FXCollections.observableArrayList(datos));
        combo.setValue(null);
        if (anterior != null) {
            for (String linea : datos) {
                if (String.valueOf(id(linea, patronId)).equals(anterior)) {
                    combo.setValue(linea);
                    break;
                }
            }
        }
        if (combo.getValue() == null && !datos.isEmpty()) {
            combo.getSelectionModel().selectFirst();
        }
    }

    static Button boton(String texto, Accion accion) {
        Button boton = new Button(texto);
        boton.setOnAction(e -> intentar(accion));
        return boton;
    }

    static int id(String linea, Pattern patron) {
        Matcher m = patron.matcher(linea);
        if (!m.find()) {
            throw new IllegalStateException("No se encuentra el id en: " + linea);
        }
        return Integer.parseInt(m.group(1));
    }

    /** Id de la línea seleccionada; avisa si no hay ninguna. */
    static int seleccionado(ListView<String> lista, Pattern patron, String queSeleccionar) {
        String linea = lista.getSelectionModel().getSelectedItem();
        if (linea == null) {
            throw new IllegalArgumentException("Selecciona " + queSeleccionar + " de la lista.");
        }
        return id(linea, patron);
    }

    static int idDe(ComboBox<String> combo, Pattern patron, String queElegir) {
        if (combo.getValue() == null) {
            throw new IllegalArgumentException("Elige " + queElegir + ".");
        }
        return id(combo.getValue(), patron);
    }

    static LocalDate fecha(javafx.scene.control.DatePicker selector, String nombre) {
        if (selector.getValue() == null) {
            throw new IllegalArgumentException("Elige " + nombre + ".");
        }
        return selector.getValue();
    }
}
