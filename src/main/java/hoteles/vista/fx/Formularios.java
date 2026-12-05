package hoteles.vista.fx;

import hoteles.controlador.Opcion;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.List;

/** Utilidades para construir formularios y leer sus campos con el mismo aspecto en todas las pantallas. */
final class Formularios {

    private Formularios() {
    }

    /** Rejilla de dos columnas (etiqueta | campo) con los pares indicados: "Etiqueta", campo, "Etiqueta", campo... */
    static GridPane rejilla(Object... etiquetaYCampo) {
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        ColumnConstraints etiquetas = new ColumnConstraints();
        etiquetas.setMinWidth(Region.USE_PREF_SIZE); // las etiquetas nunca se cortan con "..."
        ColumnConstraints campos = new ColumnConstraints();
        campos.setHgrow(Priority.ALWAYS);
        g.getColumnConstraints().addAll(etiquetas, campos);
        for (int i = 0; i < etiquetaYCampo.length; i += 2) {
            g.add(new Label((String) etiquetaYCampo[i]), 0, i / 2);
            Node campo = (Node) etiquetaYCampo[i + 1];
            g.add(campo, 1, i / 2);
        }
        return g;
    }

    static Label titulo(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0F4761;");
        l.setPadding(new Insets(4, 0, 2, 0));
        return l;
    }

    static TextField campo(String ayuda) {
        TextField t = new TextField();
        t.setPromptText(ayuda);
        return t;
    }

    /** Número entero escrito por el usuario; si no es válido lanza una excepción con un mensaje claro. */
    static int entero(TextField campo, String nombre) {
        try {
            return Integer.parseInt(campo.getText().trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(nombre + " debe ser un número entero.");
        }
    }

    /** Número decimal (admite coma o punto). */
    static double decimal(TextField campo, String nombre) {
        try {
            return Double.parseDouble(campo.getText().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(nombre + " debe ser un número (por ejemplo 85,50).");
        }
    }

    /** Id del elemento seleccionado en una lista, o error si no hay ninguno seleccionado. */
    static int seleccionado(ListView<Opcion> lista, String que) {
        Opcion o = lista.getSelectionModel().getSelectedItem();
        if (o == null) {
            throw new IllegalArgumentException("Selecciona " + que + " en la lista.");
        }
        return o.getId();
    }

    /** Sustituye el contenido de una lista de textos y muestra un aviso si está vacía. */
    static void mostrar(ListView<String> lista, List<String> elementos, String siVacia) {
        lista.getItems().setAll(elementos);
        lista.setPlaceholder(new Label(siVacia));
    }
}
