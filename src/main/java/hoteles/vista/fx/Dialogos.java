package hoteles.vista.fx;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;

import java.util.Optional;

/** Mensajes al usuario y ejecución de acciones mostrando los errores en una ventana. */
final class Dialogos {

    private Dialogos() {
    }

    /** Acción de la vista que puede fallar (los controladores lanzan Exception con un mensaje para el usuario). */
    interface Accion {
        void ejecutar() throws Exception;
    }

    /** Ejecuta la acción y, si falla, muestra el motivo sin cerrar el programa. */
    static void ejecutar(Accion accion) {
        try {
            accion.ejecutar();
        } catch (Exception e) {
            error(e.getMessage() != null ? e.getMessage() : e.toString());
        }
    }

    static void info(String titulo, String mensaje) {
        mostrar(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    static void error(String mensaje) {
        mostrar(Alert.AlertType.ERROR, "No se ha podido completar la operación", mensaje);
    }

    static boolean confirmar(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.YES, ButtonType.NO);
        alerta.setHeaderText(null);
        alerta.setTitle("Confirmar");
        Optional<ButtonType> respuesta = alerta.showAndWait();
        return respuesta.isPresent() && respuesta.get() == ButtonType.YES;
    }

    private static void mostrar(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle("RAMM Hoteles");
        alerta.setHeaderText(titulo);
        // Etiqueta con ajuste de línea para que los mensajes largos (p. ej. una reserva) se lean enteros
        Label texto = new Label(mensaje);
        texto.setWrapText(true);
        texto.setMaxWidth(520);
        GridPane contenido = new GridPane();
        contenido.add(texto, 0, 0);
        GridPane.setHgrow(texto, Priority.ALWAYS);
        alerta.getDialogPane().setContent(contenido);
        alerta.showAndWait();
    }
}
