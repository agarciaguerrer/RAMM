-- =============================================================================
--  RAMM - FP447 - Producto 4. Implementación mediante ORM (JPA)
--  Estructura de la base de datos MySQL 8.0 (tablas, claves y autonuméricos) a
--  partir del diagrama de clases del Producto 1. Es la misma del Producto 3: las
--  clases del modelo se han anotado con JPA (@Entity, @Table, @Column...) para
--  que Hibernate las guarde en estas tablas.
--
--  Cómo ejecutarlo: abrir en MySQL Workbench y ejecutar todo el script
--  (Ctrl+Shift+Enter), o desde consola:   mysql -u root -p < sql/hoteles.sql
--  Se puede ejecutar más de una vez sin perder datos: las tablas solo se crean
--  si no existen. Si la base de datos ya existía del Producto 3, el script borra
--  los procedimientos almacenados, que con JPA ya no se usan.
--
--  Modelo relacional (PK subrayada con *, FK con ->):
--
--     cliente   (*id_cliente, nombre, apellidos, email UNIQUE, telefono)
--     hotel     (*id_hotel, nombre, ciudad, direccion)
--     habitacion(*id_habitacion, id_hotel -> hotel, numero, categoria, capacidad,
--                precio_noche, UNIQUE (id_hotel, numero))
--     reserva   (*id_reserva, id_cliente -> cliente, id_hotel -> hotel,
--                fecha_entrada, fecha_salida, numero_personas, estado)
--     detalle_reserva(*id_detalle, id_reserva -> reserva, id_habitacion -> habitacion,
--                precio_noche_aplicado, UNIQUE (id_reserva, id_habitacion))
--
--  Decisiones de paso de clases a tablas:
--   - Persona es abstracta y Cliente es su única subclase concreta: se crea una sola
--     tabla "cliente" con los atributos heredados (nombre, apellidos, email, telefono).
--   - Hotel 1..* Habitacion  -> FK id_hotel en habitacion (composición: ON DELETE CASCADE).
--   - Cliente 1..* Reserva y Hotel 1..* Reserva -> FK en reserva.
--   - Reserva 1..* DetalleReserva *..1 Habitacion -> detalle_reserva es la tabla
--     intermedia de la relación muchos a muchos Reserva-Habitacion; guarda además el
--     precio aplicado por noche.
--   - EstadoReserva (enum) -> columna ENUM, que se corresponde uno a uno con el enum Java.
--   - Todas las claves primarias son AUTO_INCREMENT: el id lo genera MySQL al insertar
--     (en JPA: @GeneratedValue(strategy = GenerationType.IDENTITY)).
--
--  Correspondencia con el mapeo JPA (paquete hoteles.modelo):
--     Persona         @MappedSuperclass (sin tabla propia)
--     Cliente         @Entity @Table(name = "cliente")
--     Hotel           @Entity, @OneToMany(mappedBy = "hotel") habitaciones
--     Habitacion      @Entity, @ManyToOne hotel            -> columna id_hotel
--     Reserva         @Entity, @ManyToOne cliente y hotel  -> id_cliente, id_hotel
--                     @OneToMany(mappedBy = "reserva", cascade = ALL) detalles
--                     @Enumerated(STRING) estado           -> columna ENUM
--     DetalleReserva  @Entity, @ManyToOne reserva y habitacion
-- =============================================================================

CREATE DATABASE IF NOT EXISTS RAMM_hoteles
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE RAMM_hoteles;

-- Para empezar de cero (BORRA TODOS LOS DATOS), descomentar:
-- DROP TABLE IF EXISTS detalle_reserva, reserva, habitacion, hotel, cliente;

-- -----------------------------------------------------------------------------
--  TABLAS
--  Las longitudes coinciden con las que valida hoteles.modelo.Validaciones.
--  La collation utf8mb4_0900_ai_ci no distingue mayúsculas ni acentos, así que
--  "Laura@Email.com" y "laura@email.com" cuentan como el mismo email (UNIQUE).
-- -----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS cliente (
    id_cliente  INT          NOT NULL AUTO_INCREMENT,
    nombre      VARCHAR(100) NOT NULL,
    apellidos   VARCHAR(150) NOT NULL,
    email       VARCHAR(150) NOT NULL,
    telefono    VARCHAR(30)  NOT NULL,
    CONSTRAINT pk_cliente       PRIMARY KEY (id_cliente),
    CONSTRAINT uq_cliente_email UNIQUE (email)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS hotel (
    id_hotel   INT          NOT NULL AUTO_INCREMENT,
    nombre     VARCHAR(100) NOT NULL,
    ciudad     VARCHAR(80)  NOT NULL,
    direccion  VARCHAR(150) NOT NULL,
    CONSTRAINT pk_hotel PRIMARY KEY (id_hotel),
    INDEX idx_hotel_ciudad (ciudad)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS habitacion (
    id_habitacion INT           NOT NULL AUTO_INCREMENT,
    id_hotel      INT           NOT NULL,
    numero        VARCHAR(10)   NOT NULL,
    categoria     VARCHAR(40)   NOT NULL,
    capacidad     INT           NOT NULL,
    precio_noche  DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_habitacion        PRIMARY KEY (id_habitacion),
    CONSTRAINT uq_habitacion_numero UNIQUE (id_hotel, numero),
    CONSTRAINT fk_habitacion_hotel  FOREIGN KEY (id_hotel) REFERENCES hotel (id_hotel)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT ck_habitacion_capacidad CHECK (capacidad > 0),
    CONSTRAINT ck_habitacion_precio    CHECK (precio_noche > 0)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS reserva (
    id_reserva      INT  NOT NULL AUTO_INCREMENT,
    id_cliente      INT  NOT NULL,
    id_hotel        INT  NOT NULL,
    fecha_entrada   DATE NOT NULL,
    fecha_salida    DATE NOT NULL,
    numero_personas INT  NOT NULL,
    estado          ENUM ('PENDIENTE', 'CONFIRMADA', 'CANCELADA') NOT NULL DEFAULT 'PENDIENTE',
    CONSTRAINT pk_reserva PRIMARY KEY (id_reserva),
    -- Si se elimina un cliente (solo posible sin reservas activas) se van con él sus reservas canceladas.
    CONSTRAINT fk_reserva_cliente FOREIGN KEY (id_cliente) REFERENCES cliente (id_cliente)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_reserva_hotel   FOREIGN KEY (id_hotel)   REFERENCES hotel (id_hotel)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_reserva_fechas    CHECK (fecha_salida > fecha_entrada),
    CONSTRAINT ck_reserva_personas  CHECK (numero_personas > 0),
    -- Acelera la búsqueda de reservas que se solapan con un rango de fechas en un hotel.
    INDEX idx_reserva_hotel_fechas (id_hotel, fecha_entrada, fecha_salida)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS detalle_reserva (
    id_detalle            INT           NOT NULL AUTO_INCREMENT,
    id_reserva            INT           NOT NULL,
    id_habitacion         INT           NOT NULL,
    precio_noche_aplicado DECIMAL(10,2) NOT NULL,
    CONSTRAINT pk_detalle_reserva PRIMARY KEY (id_detalle),
    CONSTRAINT uq_detalle_reserva_habitacion UNIQUE (id_reserva, id_habitacion),
    CONSTRAINT fk_detalle_reserva    FOREIGN KEY (id_reserva)    REFERENCES reserva (id_reserva)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_detalle_habitacion FOREIGN KEY (id_habitacion) REFERENCES habitacion (id_habitacion)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT ck_detalle_precio CHECK (precio_noche_aplicado >= 0)
) ENGINE = InnoDB;

-- -----------------------------------------------------------------------------
--  PROCEDIMIENTOS ALMACENADOS DEL PRODUCTO 3
--
--  En el Producto 4 las sentencias INSERT, UPDATE y DELETE las genera Hibernate a
--  partir del mapeo JPA, y las reglas que comprobaban los procedimientos (que la
--  habitación esté libre, que exista el cliente...) se comprueban en el modelo y
--  en los DAO de JPA (hoteles.modelo.dao.jpa), bloqueando las filas afectadas con
--  SELECT ... FOR UPDATE. Por eso se eliminan si existían de la versión anterior.
-- -----------------------------------------------------------------------------

DROP PROCEDURE IF EXISTS sp_cliente_insertar;
DROP PROCEDURE IF EXISTS sp_cliente_modificar;
DROP PROCEDURE IF EXISTS sp_cliente_eliminar;
DROP PROCEDURE IF EXISTS sp_hotel_insertar;
DROP PROCEDURE IF EXISTS sp_habitacion_insertar;
DROP PROCEDURE IF EXISTS sp_reserva_insertar;
DROP PROCEDURE IF EXISTS sp_detalle_insertar;
DROP PROCEDURE IF EXISTS sp_reserva_modificar;
DROP PROCEDURE IF EXISTS sp_reserva_cambiar_estado;
