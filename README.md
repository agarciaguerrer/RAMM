# RAMM - Gestión de hotel (FP447, Producto 5: interfaz gráfica con JavaFX)

Aplicación de escritorio en Java con patrón MVC. Respecto al Producto 4, **solo ha cambiado la capa Vista**: en
lugar de menús por consola, la aplicación tiene una ventana con **JavaFX**. El Modelo (entidades JPA, `Datos`,
DAO con Hibernate) y los Controladores son exactamente los mismos.

## Qué ha cambiado respecto al Producto 4

| Parte | Producto 4 | Producto 5 |
|---|---|---|
| Vista (`hoteles.vista`) | Consola: `MenuVista`, `Consola`, `SelectorHotel`, vistas con `Scanner` y `System.out` | JavaFX: `Aplicacion` (ventana con pestañas), `ClienteVista`, `HotelVista`, `HabitacionVista`, `ReservaVista`, `ConsultaVista`, `Formulario` y `Ui` |
| Punto de entrada | `Main` crea los objetos y arranca el menú | `Main` lanza `Aplicacion` (JavaFX); `Aplicacion` crea `Datos` y los controladores |
| Controladores, `Datos`, DAO, entidades | | **Sin cambios** |
| Dependencias (`pom.xml`) | JPA, Hibernate, MySQL | Se añade `javafx-controls` y el plugin `javafx-maven-plugin` |

## Estructura de la vista

```
Aplicacion        Ventana principal: menú Archivo, pestañas, barra de estado y arranque
ClienteVista      Pestaña Clientes: listar, buscar, añadir, modificar, eliminar y ver sus reservas
HotelVista        Pestaña Hoteles: listar, buscar por ciudad, añadir (con sus habitaciones) y habitaciones disponibles
HabitacionVista   Pestaña Habitaciones: listar por hotel, disponibles por fechas, filtrar por categoría y personas, añadir
ReservaVista      Pestaña Reservas: crear, ver detalle, modificar, confirmar, cancelar y calcular importe
ConsultaVista     Pestaña Consulta de reservas: filtros opcionales (estado, fechas, cliente y hotel)
Formulario        Ventana de formulario con validación en vivo a través de los controladores
Ui                Utilidades: avisos de error, confirmaciones, listas y lectura del id de la línea seleccionada
src/main/resources/estilo.css   Estilos de la ventana
```

## Puesta en marcha

1. Ejecutar `sql/hoteles.sql` en MySQL 8 (crea la base `RAMM_hoteles`).
2. Poner el usuario y la contraseña en `bd.local.properties` (junto al proyecto, ignorado por Git) o en
   `src/main/resources/bd.properties`.
3. Abrir la carpeta como proyecto Maven en IntelliJ y ejecutar `hoteles.vista.Main`, o desde la terminal:
   - `mvn javafx:run`
   - `mvn package` y `java -jar target/RAMM-1.0.jar`

Al arrancar pregunta si se quieren cargar los datos de ejemplo (también está en el menú Archivo).

## Decisiones de diseño

- **MVC intacto:** la Vista solo habla con los controladores. Los controladores devuelven los elementos como texto
  (una línea por elemento), así que las listas muestran ese texto y el id del elemento seleccionado se lee de la
  propia línea (`Cliente 3: ...`, `... (id 5) ...`, `Reserva 7 | ...`).
- **Validación en vivo:** los formularios llaman a los métodos `validar...` de los controladores cada vez que se
  escribe un dato. Si algo es incorrecto se muestra el mensaje en rojo y el botón Aceptar queda desactivado.
- **Errores del Modelo:** cualquier excepción (email repetido, habitación ocupada, fechas incorrectas...) se muestra
  en una ventana de error con el mismo mensaje que mostraba la consola.
- **Sin FXML:** la interfaz se construye en código Java, para tener un solo sitio donde mirar y mantener.
- **`Main` separado de `Aplicacion`:** así el jar con todas las dependencias arranca sin parámetros de módulos.

## Pruebas

Las pruebas JUnit del Modelo (`src/test/java/hoteles/modelo`) no cambian: no dependen de la Vista. Se ejecutan con
`mvn test` (necesitan MySQL en marcha y crean la base `RAMM_hoteles_test`).
