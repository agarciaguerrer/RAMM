package hoteles.controlador;

/**
 * Elemento que la vista puede mostrar en una lista o en un desplegable: el texto que ve el usuario y el id
 * que hay que devolver al controlador cuando lo elige. Así la vista no necesita conocer las clases del
 * modelo ni sacar el id del texto.
 */
public final class Opcion {

    private final int id;
    private final String texto;

    public Opcion(int id, String texto) {
        this.id = id;
        this.texto = texto;
    }

    public int getId() {
        return id;
    }

    public String getTexto() {
        return texto;
    }

    /** Las listas y desplegables de JavaFX muestran el toString(). */
    @Override
    public String toString() {
        return texto;
    }
}
