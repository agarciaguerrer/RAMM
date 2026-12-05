package hoteles.vista.fx;

import javafx.application.Application;

/**
 * Punto de entrada de la aplicación de escritorio.
 *
 * Se arranca desde esta clase, que no hereda de {@link Application}, para que el programa funcione igual
 * desde el IDE, con {@code mvn javafx:run} o con el .jar generado (si la clase principal hereda de
 * Application, Java exige que JavaFX esté configurado como módulo).
 */
public class MainFX {
    public static void main(String[] args) {
        Application.launch(AppFX.class, args);
    }
}
