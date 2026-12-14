package hoteles.vista;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Ventana de formulario. Cada campo de texto se valida con el controlador en cuanto se escribe (igual que hacía la
 * consola dato a dato): el error se muestra en rojo y el botón Aceptar queda desactivado mientras algo no sea válido.
 */
final class Formulario {

    private static final class Campo {
        final TextField campo;
        final Ui.Validador validador;
        boolean tocado;

        Campo(TextField campo, Ui.Validador validador) {
            this.campo = campo;
            this.validador = validador;
        }
    }

    private final ButtonType aceptar = new ButtonType("Aceptar", ButtonBar.ButtonData.OK_DONE);
    private final Dialog<ButtonType> dialogo = new Dialog<>();
    private final GridPane rejilla = new GridPane();
    private final Label aviso = new Label();
    private final List<Campo> campos = new ArrayList<>();
    private final List<Supplier<String>> reglas = new ArrayList<>();
    private int fila;
    private boolean interaccion;

    Formulario(String titulo) {
        dialogo.setTitle(titulo);
        dialogo.setHeaderText(null);
        Ui.estilos(dialogo.getDialogPane());
        rejilla.setHgap(10);
        rejilla.setVgap(8);
        rejilla.setPadding(new Insets(6));
        aviso.getStyleClass().add("aviso");
        aviso.setWrapText(true);
        aviso.setMinHeight(40);
        aviso.setPrefWidth(460);
        dialogo.getDialogPane().setContent(new VBox(8, rejilla, aviso));
        dialogo.getDialogPane().getButtonTypes().addAll(aceptar,
                new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE));
    }

    /** Campo de texto validado por el controlador. */
    TextField texto(String etiqueta, Ui.Validador validador) {
        TextField campo = new TextField();
        campo.setPrefWidth(320);
        Campo c = new Campo(campo, validador);
        campos.add(c);
        campo.textProperty().addListener((o, a, b) -> {
            c.tocado = true;
            revalidar();
        });
        anadir(etiqueta, campo);
        return campo;
    }

    /** Cualquier otro control (desplegable, fecha, lista...). Su cambio debe avisar con {@link #cambio()}. */
    <T extends Node> T control(String etiqueta, T control) {
        anadir(etiqueta, control);
        return control;
    }

    /** Regla que devuelve el mensaje de error, o null si todo está bien. */
    void regla(Supplier<String> regla) {
        reglas.add(regla);
    }

    void cambio() {
        interaccion = true;
        revalidar();
    }

    private void anadir(String etiqueta, Node nodo) {
        rejilla.add(new Label(etiqueta), 0, fila);
        rejilla.add(nodo, 1, fila);
        fila++;
    }

    private void revalidar() {
        String error = null;
        String visible = null;
        for (Campo c : campos) {
            try {
                c.validador.validar(c.campo.getText());
            } catch (Exception e) {
                String m = Ui.mensaje(e);
                error = error == null ? m : error;
                visible = visible == null && c.tocado ? m : visible;
            }
        }
        for (Supplier<String> regla : reglas) {
            String m = regla.get();
            if (m != null) {
                error = error == null ? m : error;
                visible = visible == null && interaccion ? m : visible;
            }
        }
        aviso.setText(visible == null ? "" : visible);
        dialogo.getDialogPane().lookupButton(aceptar).setDisable(error != null);
    }

    /** Muestra el formulario; devuelve true si el usuario pulsa Aceptar. */
    boolean mostrar() {
        revalidar();
        return dialogo.showAndWait().filter(b -> b == aceptar).isPresent();
    }
}
