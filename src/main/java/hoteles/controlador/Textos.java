package hoteles.controlador;

import java.util.ArrayList;
import java.util.List;

/** Utilidad común de los controladores: convierte objetos del modelo en textos para la Vista. */
final class Textos {

    private Textos() {
    }

    static List<String> aTexto(List<?> elementos) {
        List<String> textos = new ArrayList<>();
        for (Object elemento : elementos) {
            textos.add(elemento.toString());
        }
        return textos;
    }

    /** Convierte cada elemento en una {@link Opcion}: su id (con la función indicada) y su toString(). */
    static <T> List<Opcion> aOpciones(List<T> elementos, java.util.function.ToIntFunction<T> id) {
        List<Opcion> opciones = new ArrayList<>();
        for (T elemento : elementos) {
            opciones.add(new Opcion(id.applyAsInt(elemento), elemento.toString()));
        }
        return opciones;
    }
}
