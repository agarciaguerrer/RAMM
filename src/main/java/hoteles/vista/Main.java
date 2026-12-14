package hoteles.vista;

import javafx.application.Application;

/**
 * Punto de entrada. Se separa de {@link Aplicacion} (que extiende Application) para que el programa también arranque
 * desde el jar con todas las dependencias, sin necesidad de pasar parámetros de módulos a la JVM.
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(Aplicacion.class, args);
    }
}
