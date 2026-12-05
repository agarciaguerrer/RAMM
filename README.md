# RAMM - Gestión de hotel (FP447, Producto 4: implementación mediante ORM)

Aplicación de escritorio (JavaFX) en Java con patrón MVC; la versión de consola se conserva. Respecto al Producto 3, la persistencia ya no se hace con
JDBC (SQL escrito a mano y procedimientos almacenados), sino con **mapeo objeto-relacional (ORM)** usando
**Jakarta Persistence (JPA) 3.1** con **Hibernate ORM 6.6** como proveedor, sobre la misma base de datos
**MySQL**.

## Qué ha cambiado respecto al Producto 3

| Parte | Producto 3 (JDBC) | Producto 4 (JPA) |
|---|---|---|
| Modelo (`hoteles.modelo`) | Clases Java normales | Mismas clases, anotadas como entidades (`@Entity`, `@Table`, `@Column`, `@ManyToOne`, `@OneToMany`...) |
| DAO | `dao.mysql.MySQL*DAO`: `PreparedStatement` / `CallableStatement` | `dao.jpa.JPA*DAO`: `EntityManager` (`persist`, `find`, `remove`), JPQL y Criteria API |
| Conexión y transacciones | `ConexionBD` (una `Connection`) | `GestorJPA` (`EntityManagerFactory` + `EntityManager` + `EntityTransaction`) |
| INSERT / UPDATE / DELETE | Procedimientos almacenados | Los genera Hibernate a partir del mapeo |
| Reglas en la BD | `SIGNAL` en los procedimientos | Comprobación en los DAO JPA con bloqueo `PESSIMISTIC_WRITE` (SELECT ... FOR UPDATE) |
| `Datos`, controladores y vistas | | **Sin cambios** por el ORM (solo comentarios) |
| Interfaz | Consola | **Aplicación de escritorio JavaFX** (la consola se conserva) |

Gracias a las interfaces DAO y a la `DAOFactory` del Producto 3, cambiar JDBC por JPA no ha obligado a
tocar la lógica de negocio, los controladores ni las vistas: el MVC se mantiene igual.

## Estructura

```
sql/hoteles.sql                      Script: base de datos, tablas y claves (borra los procedimientos del P3)
src/main/java/hoteles
├── modelo        Entidades JPA (Cliente, Hotel, Habitacion, Reserva, DetalleReserva; Persona es
│   │             @MappedSuperclass), Datos (lógica de negocio) y excepciones propias
│   └── dao       Interfaces DAO, DAOFactory (patrón Factory), Transaccion, PersistenciaException
│       └── jpa   GestorJPA, JPATransaccion, JPADAOFactory, JPAClienteDAO, JPAHotelDAO,
│                 JPAHabitacionDAO, JPAReservaDAO, ErroresJPA
├── controlador   ClienteControlador, HotelControlador, HabitacionControlador, ReservaControlador
│                 e InicioControlador (únicos puentes entre vista y modelo)
└── vista         MenuVista, ClienteVista, HotelVista, HabitacionVista, ReservaVista,
    │             Consola (lectura y validación de datos), SelectorHotel y Main (versión de consola)
    └── fx        Aplicación de escritorio JavaFX: MainFX, AppFX, un panel por pestaña
                  (Clientes, Hoteles, Habitaciones, Reservas, Consultas), Formularios y Dialogos
src/main/resources/META-INF/persistence.xml   Unidad de persistencia JPA "RAMM"
src/main/resources/bd.properties               Configuración de conexión por defecto
src/test/java/hoteles/modelo                   Pruebas JUnit 5
```

## Puesta en marcha

1. Ejecutar `sql/hoteles.sql` en MySQL 8.0.16 o superior (crea la base `RAMM_hoteles`; se puede lanzar
   varias veces y no borra datos). Si ya existía la base del Producto 3, se aprovecha tal cual.
2. Usuario y contraseña: en `bd.properties`, o mejor en un fichero `bd.local.properties` junto al proyecto
   (está en `.gitignore`) con `bd.url`, `bd.usuario` y `bd.password`.
   Prioridad: `-Dbd.xxx` en la JVM > `bd.local.properties` > `bd.properties`.
3. Abrir como proyecto Maven (IntelliJ descarga Hibernate, JavaFX y el driver de MySQL) y ejecutar
   `hoteles.vista.fx.MainFX`. O bien: `mvn javafx:run`, o `mvn package` y `java -jar target/RAMM-1.0.jar`.
4. La versión de consola sigue disponible ejecutando `hoteles.vista.Main`.

En la aplicación de escritorio, los datos de ejemplo se cargan desde el menú *Archivo → Cargar datos de ejemplo*.

Para ver el SQL que genera Hibernate mientras se usa el programa: `bd.mostrar_sql=true`.

## Aplicación de escritorio (JavaFX)

Interfaz gráfica con **JavaFX 21** que sustituye a la consola manteniendo el MVC:

- **Vista** (`hoteles.vista.fx`): una pestaña por área. *Clientes* (buscar, alta, modificar, eliminar y ver
  sus reservas), *Hoteles* (alta, detalle y disponibilidad), *Habitaciones* (alta y filtros por categoría,
  capacidad y fechas), *Reservas* (buscar habitaciones libres, crear, confirmar, cancelar, modificar e
  importe) y *Consultas* (filtros por estado, fechas, cliente y hotel).
- **Controlador**: los mismos controladores que la consola. Para las listas devuelven `Opcion`
  (identificador + texto), así la vista no importa ninguna clase del modelo.
- **Modelo y persistencia**: sin cambios; todo pasa por `Datos` y los DAO JPA.
- Los errores del modelo (duplicados, habitación no disponible...) se muestran en un diálogo y la
  aplicación sigue funcionando. Al cerrar la ventana, `GestorJPA` cierra la conexión.
- `MainFX` no hereda de `Application` para que el jar se pueda ejecutar sin configurar el module-path.

## Mapeo objeto-relacional

| Clase | Tabla | Anotaciones principales |
|---|---|---|
| `Persona` (abstracta) | (ninguna) | `@MappedSuperclass`: sus atributos van a la tabla de `Cliente` |
| `Cliente` | `cliente` | `@Id @GeneratedValue(IDENTITY)`, email `unique` |
| `Hotel` | `hotel` | `@OneToMany(mappedBy="hotel", cascade=ALL, orphanRemoval=true) @OrderBy` |
| `Habitacion` | `habitacion` | `@ManyToOne(LAZY) @JoinColumn("id_hotel")`, `@UniqueConstraint(id_hotel, numero)` |
| `Reserva` | `reserva` | `@ManyToOne` cliente y hotel, `@OneToMany(mappedBy="reserva", cascade=ALL)` detalles, `@Enumerated(STRING)` estado |
| `DetalleReserva` | `detalle_reserva` | `@ManyToOne` reserva y habitación (tabla intermedia N:M con atributo propio) |

- Cada entidad tiene un constructor sin parámetros `protected` (lo exige JPA) y los constructores y setters
  con validación del Producto 2 se mantienen. JPA accede a los atributos directamente (acceso por campo),
  así que las validaciones no interfieren al leer de la base de datos.
- Las relaciones bidireccionales se mantienen en los dos sentidos desde el propio modelo:
  `Hotel.anadirHabitacion()` y `Reserva.anadirDetalle()` asignan también el lado propietario.
- Las consultas usan `JOIN FETCH` para traer cada hotel con sus habitaciones, y cada reserva con su
  cliente, hotel y detalles, en una sola consulta (se evita el problema de las N+1 consultas).
- `filtrar` de reservas usa la **Criteria API**; el resto de consultas usan **JPQL** con parámetros con
  nombre (`:email`), por lo que no es posible la inyección de SQL.
- Transacciones: `try (Transaccion tx = fabrica.iniciarTransaccion()) { ...; tx.confirmar(); }`. Si no se
  confirma, se hace ROLLBACK. Las anidadas se unen a la externa. Cada operación de escritura de un DAO abre
  también su transacción (o se une a la que ya haya). Tras un ROLLBACK se descarta el `EntityManager` para
  que no queden en memoria objetos con cambios no guardados.
- Los errores de restricciones de MySQL (email o número de habitación repetidos) se traducen a las
  excepciones propias (`ElementoDuplicadoException`); los errores técnicos, a `PersistenciaException`.

## Pruebas

`mvn test`. Las pruebas de persistencia crean y borran la base `RAMM_hoteles_test`, así que necesitan un
MySQL accesible con la misma configuración; si no lo hay, se omiten. Incluyen pruebas propias del mapeo:
relaciones en los dos sentidos, cascadas al borrar, traducción de restricciones UNIQUE, habitaciones de otro
hotel, transacciones que se deshacen enteras y lectura de nuevo tras reiniciar el `EntityManager`.

## Decisiones de diseño

- Las vistas no importan nada del paquete modelo; los controladores les devuelven textos y tipos básicos.
- `Main` (consola) y `AppFX` (escritorio) crean el modelo (`Datos`), un controlador por área y sus vistas,
  y las conectan entre sí.
- El esquema lo crea `sql/hoteles.sql` (con CHECK, índices y collation sin acentos) y JPA no lo modifica
  (`schema-generation = none`).
- Se ha retirado la implementación JDBC del Producto 3 (paquete `dao.mysql`) y sus procedimientos
  almacenados. Sigue en el historial de Git (rama/commit del Producto 3).
- `Repositorio<T>` (Producto 2) se conserva en el proyecto, pero `Datos` no lo utiliza.
- Una habitación no está disponible si otra reserva no cancelada se solapa con el rango
  [entrada, salida); el día de salida queda libre para una nueva entrada.
