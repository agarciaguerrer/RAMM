# RAMM - Gestión de hotel (FP447)

Aplicación en Java con patrón MVC. Desde el Producto 4 la persistencia se hace con **mapeo ORM**
(Jakarta Persistence con Hibernate); la versión JDBC del Producto 3 se conserva y se puede seleccionar
desde la configuración.

Producto 3. Respecto al Producto 2, los datos ya no viven en memoria:
se guardan en una base de datos MySQL mediante JDBC. Además, siguiendo el comentario del Producto 2, la
Vista y el Controlador, antes de una sola clase cada uno, se han repartido por áreas (clientes, hoteles,
habitaciones y reservas).

## Estructura

```
sql/hoteles.sql                      Script: base de datos, tablas, claves y procedimientos almacenados
src/main/java/hoteles
├── modelo        Dominio (Cliente, Hotel, Habitacion, Reserva...), Datos y excepciones propias
│   └── dao       Interfaces DAO, DAOFactory (patrón Factory), Transaccion, PersistenciaException
│       ├── jpa   Implementaciones JPA (Producto 4): JpaUtil (utilidad de conexión y transacciones),
│       │         Jpa*DAO, JpaTransaccion y JpaDAOFactory
│       └── mysql Implementaciones JDBC (Producto 3): ConexionBD, MySQL*DAO, ErroresSQL
├── controlador   ClienteControlador, HotelControlador, HabitacionControlador, ReservaControlador
│                 e InicioControlador (únicos puentes entre vista y modelo)
└── vista         MenuVista, ClienteVista, HotelVista, HabitacionVista, ReservaVista,
                  Consola (lectura y validación de datos), SelectorHotel y Main
src/main/resources/bd.properties     Configuración de conexión por defecto y tecnología (bd.tipo)
src/main/resources/META-INF/persistence.xml   Unidad de persistencia JPA "RAMM"
src/test/java/hoteles/modelo         Pruebas JUnit 5
```

## Puesta en marcha

1. Ejecutar `sql/hoteles.sql` en MySQL 8.0.16 o superior (crea la base `RAMM_hoteles`; se puede lanzar varias veces):
   `mysql -u root -p < sql/hoteles.sql`
2. Indicar usuario y contraseña. Se puede editar `bd.properties`, o mejor crear un fichero
   `bd.local.properties` junto al proyecto (está en `.gitignore`) con las claves `bd.url`, `bd.usuario`
   y `bd.password`. Orden de prioridad: `-Dbd.xxx` en la JVM > `bd.local.properties` > `bd.properties`.
3. Ejecutar:
   - Desde el IDE: abrir como proyecto Maven y ejecutar `hoteles.vista.Main`.
   - Con Maven: `mvn package` y `java -jar target/RAMM-1.0.jar` (el jar incluye el driver MySQL).

Al arrancar pregunta si se quieren cargar datos de ejemplo; solo se cargan si la base está vacía.
Las fechas se pueden escribir como `dd/MM/yyyy` o `yyyy-MM-dd`.

## Persistencia con JPA (Producto 4)

Se usa **Jakarta Persistence 3.2** (JPA) con **Hibernate ORM 7.4** como proveedor. El código solo usa
las interfaces estándar de `jakarta.persistence`, así que el proveedor se podría cambiar (por ejemplo,
por EclipseLink) sin tocar el código, solo `persistence.xml` y el `pom.xml`.

- **Selección**: `bd.tipo=JPA` en `bd.properties` (por defecto). Con `bd.tipo=MYSQL` se usa la versión JDBC.
  `JpaDAOFactory` implementa las mismas interfaces DAO, así que `Datos`, los controladores y las vistas
  no cambian: el cambio de tecnología solo afecta a la capa DAO.
- **Mapeo**: las clases del modelo son entidades (`@Entity`, `@Table`, `@Id`, `@GeneratedValue(IDENTITY)`)
  sobre las tablas que crea `sql/hoteles.sql`; Hibernate no crea ni modifica tablas.
  `Persona` es `@MappedSuperclass`. Las composiciones (hotel → habitaciones, reserva → detalles) son
  `@OneToMany` con `cascade = ALL` y `orphanRemoval`; las asociaciones a cliente, hotel y habitación
  son `@ManyToOne`. El estado se guarda con `@Enumerated(STRING)`.
- **Carga**: todas las relaciones son `LAZY`. Los DAO cargan lo que se va a mostrar en la misma
  consulta (`LEFT JOIN FETCH` en hoteles y un `EntityGraph` en reservas), lo que evita el problema N+1
  y la `LazyInitializationException` al usar los objetos con el `EntityManager` ya cerrado.
- **Conexión y transacciones**: `JpaUtil` crea un único `EntityManagerFactory` con la URL, el usuario y la
  contraseña de `bd.properties` / `bd.local.properties` y lo cierra al salir. Con `Transaccion` abierta,
  todos los DAO del hilo comparten su `EntityManager` (`EntityTransaction`); las anidadas se unen a la
  externa y, si cualquier parte falla, se deshace todo. Fuera de una transacción cada operación abre y
  cierra su propio `EntityManager`.
- **Consultas**: JPQL con parámetros con nombre (`:email`), sin concatenar valores (sin inyección SQL).
- **Errores**: una clave única repetida (error 1062 de MySQL) llega como `ElementoDuplicadoException`;
  las reglas de los antiguos procedimientos (capacidad, habitación del hotel, fechas que se solapan)
  se comprueban en los DAO con JPQL y llegan como las mismas excepciones del modelo.

## Persistencia con JDBC (Producto 3)

- **DAO**: una interfaz por entidad (`ClienteDAO`, `HotelDAO`, `HabitacionDAO`, `ReservaDAO`) y su
  implementación MySQL. `Datos` solo conoce las interfaces.
- **Factory**: `DAOFactory.obtener()` devuelve la fábrica del motor indicado en `bd.tipo`
  (hoy solo `MYSQL`); cambiar de motor no obligaría a tocar `Datos`.
- **Conexión**: `ConexionBD` centraliza la conexión (una sola, perezosa, con reconexión) y las transacciones.
- **Transacciones**: `try (Transaccion tx = fabrica.iniciarTransaccion()) { ...; tx.confirmar(); }`.
  Si no se confirma, al cerrar se hace ROLLBACK. Las transacciones anidadas se unen a la externa.
- **Procedimientos almacenados**: todas las operaciones de inserción, modificación y borrado
  (`sp_cliente_*`, `sp_hotel_insertar`, `sp_habitacion_insertar`, `sp_reserva_*`, `sp_detalle_insertar`)
  se ejecutan con `CallableStatement`. Las consultas usan `PreparedStatement`.
- **Inyección SQL**: ningún valor del usuario se concatena en el SQL; siempre se pasa como parámetro.
- Las reglas de negocio siguen en Java; los procedimientos repiten las críticas (habitación libre,
  existencia) con `SIGNAL`, que `ErroresSQL` traduce a las excepciones propias.
- Los errores técnicos de la base lanzan `PersistenciaException` (sin comprobar), que la Vista muestra
  sin cerrar el programa.

## Pruebas

`mvn test`. Las pruebas de persistencia crean y borran la base `RAMM_hoteles_test`, así que necesitan un MySQL
accesible con la misma configuración; si no lo hay, se omiten.
`JpaPersistenciaTest` prueba lo propio de JPA: que las relaciones llegan cargadas, las cascadas de la
composición y la traducción de errores.

## Nota

`Repositorio<T>` (Producto 2) se conserva en el proyecto, pero `Datos` ya no lo utiliza.

## Decisiones de diseño

- Las vistas no importan nada del paquete modelo; los controladores les devuelven textos y tipos básicos.
- `Main` crea el modelo (`Datos`), un controlador y una vista por área, y las conecta entre sí.
- Modelo relacional: `cliente`, `hotel`, `habitacion` (1 hotel : N habitaciones), `reserva` y
  `detalle_reserva` (tabla N:M entre reserva y habitación, con el precio aplicado). Todas las claves
  primarias son AUTO_INCREMENT; el código lo asigna la base de datos.
- En memoria, `ArrayList` para las habitaciones de cada hotel y los detalles de cada reserva.
- Excepciones propias: `ElementoDuplicadoException`, `ElementoNoEncontradoException`,
  `HabitacionNoDisponibleException` y `OperacionInvalidaException`.
- Una habitación no está disponible si otra reserva no cancelada se solapa con el rango
  [entrada, salida); el día de salida queda libre para una nueva entrada.
