package hoteles.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/**
 * Clase abstracta con los datos comunes de una persona.
 * <p>
 * JPA: {@code @MappedSuperclass} indica que Persona no tiene tabla propia; sus atributos se guardan como
 * columnas de la tabla de cada subclase (aquí, la tabla {@code cliente}). Es la misma decisión que se
 * tomó en el Producto 3 al pasar el diagrama de clases a tablas.
 */
@MappedSuperclass
public abstract class Persona {

    @Column(name = "nombre", nullable = false, length = Validaciones.MAX_NOMBRE)
    private String nombre;

    @Column(name = "apellidos", nullable = false, length = Validaciones.MAX_APELLIDOS)
    private String apellidos;

    @Column(name = "email", nullable = false, unique = true, length = Validaciones.MAX_EMAIL)
    private String email;

    @Column(name = "telefono", nullable = false, length = Validaciones.MAX_TELEFONO)
    private String telefono;

    /** Constructor sin parámetros que necesita JPA para crear el objeto al leerlo de la base de datos. */
    protected Persona() {
    }

    public Persona(String nombre, String apellidos, String email, String telefono) {
        setNombre(nombre); setApellidos(apellidos); setEmail(email); setTelefono(telefono);
    }
    public String getNombre() { return nombre; }
    public void setNombre(String v) { nombre = Validaciones.nombre(v); }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String v) { apellidos = Validaciones.apellidos(v); }
    public String getEmail() { return email; }
    public void setEmail(String v) { email = Validaciones.email(v); }
    public String getTelefono() { return telefono; }
    public void setTelefono(String v) { telefono = Validaciones.telefono(v); }
    protected static String obligatorio(String v, String mensaje) {
        return Validaciones.texto(v, mensaje);
    }
    @Override public String toString() {
        return nombre + " " + apellidos + " | " + email + " | Tel: " + telefono;
    }
}
