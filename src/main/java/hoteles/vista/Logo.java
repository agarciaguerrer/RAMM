package hoteles.vista;

import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/** Logo de «RAMM · Gestión de hoteles», dibujado con formas de JavaFX (no necesita ninguna imagen). */
final class Logo {

    private Logo() {
    }

    /** Solo el icono: un hexágono azul marino con borde ámbar, una «R» y la barra de una cama debajo. */
    static Node icono(double lado) {
        double r = lado / 2;
        Polygon hexagono = new Polygon();
        for (int i = 0; i < 6; i++) {
            double angulo = Math.toRadians(60 * i - 30);
            hexagono.getPoints().addAll(r + r * 0.95 * Math.cos(angulo), r + r * 0.95 * Math.sin(angulo));
        }
        hexagono.setFill(Color.web("#14283f"));
        hexagono.setStroke(Color.web("#f2a93b"));
        hexagono.setStrokeWidth(Math.max(1.5, lado / 16));
        Text letra = new Text("R");
        letra.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, lado * 0.50));
        letra.setFill(Color.WHITE);
        letra.setX(r - letra.getLayoutBounds().getWidth() / 2);
        letra.setY(r + lado * 0.12);
        Rectangle cama = new Rectangle(r - lado * 0.2, r + lado * 0.22, lado * 0.4, Math.max(2, lado * 0.07));
        cama.setFill(Color.web("#f2a93b"));
        return new Group(hexagono, letra, cama);
    }

    private static java.util.List<javafx.scene.image.Image> iconos;

    /** Icono de la ventana: hexágono ámbar con una «R» azul marino, sencillo para que se lea también en 16 píxeles. */
    private static Node iconoVentana(double lado) {
        double r = lado / 2;
        Polygon hexagono = new Polygon();
        for (int i = 0; i < 6; i++) {
            double angulo = Math.toRadians(60 * i - 30);
            hexagono.getPoints().addAll(r + r * 0.9 * Math.cos(angulo), r + r * 0.9 * Math.sin(angulo));
        }
        hexagono.setFill(Color.web("#f2a93b"));
        hexagono.setStroke(Color.web("#14283f"));
        hexagono.setStrokeWidth(Math.max(1, lado / 14));
        Text letra = new Text("R");
        letra.setFont(Font.font("Segoe UI", FontWeight.EXTRA_BOLD, lado * 0.62));
        letra.setFill(Color.web("#14283f"));
        letra.setX(r - letra.getLayoutBounds().getWidth() / 2);
        letra.setY(r + lado * 0.22);
        Rectangle marco = new Rectangle(0, 0, lado, lado);
        marco.setFill(Color.TRANSPARENT);
        return new Group(marco, hexagono, letra);
    }

    private static final int[] TAMANOS = {16, 24, 32, 48, 64, 128, 256};

    /**
     * Iconos de la ventana en varios tamaños (barra de tareas, título y diálogos). Se cargan de los PNG de
     * src/main/resources/iconos; si faltan, se dibujan con las mismas formas del logo.
     */
    static java.util.List<javafx.scene.image.Image> iconos() {
        if (iconos == null) {
            iconos = new java.util.ArrayList<>();
            for (int lado : TAMANOS) {
                try (java.io.InputStream in = Logo.class.getResourceAsStream("/iconos/icono-" + lado + ".png")) {
                    if (in != null) {
                        javafx.scene.image.Image imagen = new javafx.scene.image.Image(in);
                        if (!imagen.isError()) {
                            iconos.add(imagen);
                        }
                    }
                } catch (java.io.IOException e) {
                    // si no se puede leer, se usa el dibujo
                }
            }
            if (iconos.isEmpty()) {
                javafx.scene.SnapshotParameters parametros = new javafx.scene.SnapshotParameters();
                parametros.setFill(Color.TRANSPARENT);
                for (int lado : TAMANOS) {
                    iconos.add(iconoVentana(lado).snapshot(parametros, new javafx.scene.image.WritableImage(lado, lado)));
                }
            }
        }
        return iconos;
    }

    /** Icono con el nombre y el lema; para la barra de título. */
    static Node completo() {
        Label nombre = new Label("RAMM");
        nombre.getStyleClass().add("logo-nombre");
        Label lema = new Label("Gestión de hoteles");
        lema.getStyleClass().add("logo-lema");
        VBox textos = new VBox(0, nombre, lema);
        textos.setAlignment(Pos.CENTER_LEFT);
        HBox caja = new HBox(10, icono(40), textos);
        caja.setAlignment(Pos.CENTER_LEFT);
        return caja;
    }
}
