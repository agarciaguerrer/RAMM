package hoteles.vista;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

/**
 * Celda de la vista comercial: dibuja una línea de texto del controlador ("Reserva 3 | Laura ... | PENDIENTE | ...")
 * como una fila de tabla: el título en negrita, los datos separados en columnas y, si es una reserva, el estado como
 * una etiqueta de color y el total a la derecha. Solo cambia cómo se muestra el texto; los controladores devuelven
 * exactamente lo mismo que en la vista clásica.
 */
final class Tarjeta extends ListCell<String> {

    @Override
    protected void updateItem(String linea, boolean vacio) {
        super.updateItem(linea, vacio);
        setText(null);
        setGraphic(vacio || linea == null ? null : construir(linea));
    }

    static HBox construir(String linea) {
        String[] partes = linea.split(" \\| ");
        int desde = 1;
        String titulo = partes[0];
        if (titulo.startsWith("Reserva ") && partes.length > 1) {
            titulo = titulo + "  ·  " + partes[1];
            desde = 2;
        }
        Label etiquetaTitulo = new Label(titulo);
        etiquetaTitulo.getStyleClass().add("fila-titulo");
        etiquetaTitulo.setMinWidth(230);
        HBox fila = new HBox(14, etiquetaTitulo);
        fila.setAlignment(Pos.CENTER_LEFT);
        String estado = null;
        String total = null;
        for (int i = desde; i < partes.length; i++) {
            String p = partes[i];
            if (p.equals("PENDIENTE") || p.equals("CONFIRMADA") || p.equals("CANCELADA")) {
                estado = p;
            } else if (p.startsWith("Total:")) {
                total = p.substring(6).trim();
            } else {
                Label dato = new Label(p);
                dato.getStyleClass().add("fila-dato");
                fila.getChildren().add(dato);
            }
        }
        Region relleno = new Region();
        HBox.setHgrow(relleno, Priority.ALWAYS);
        fila.getChildren().add(relleno);
        if (estado != null) {
            Label e = new Label(estado);
            e.getStyleClass().addAll("fila-estado", "etiqueta-" + estado.toLowerCase());
            fila.getChildren().add(e);
        }
        if (total != null) {
            Label t = new Label(total);
            t.getStyleClass().add("fila-total");
            t.setMinWidth(90);
            t.setAlignment(Pos.CENTER_RIGHT);
            fila.getChildren().add(t);
        }
        fila.getStyleClass().add("fila");
        return fila;
    }
}
