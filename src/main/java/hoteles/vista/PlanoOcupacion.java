package hoteles.vista;

import hoteles.controlador.HabitacionControlador;
import hoteles.controlador.HotelControlador;
import hoteles.controlador.ReservaControlador;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plano de ocupación («planning» de recepción): una fila por habitación, una columna por día y una barra por cada
 * reserva. Es la pantalla principal de la vista comercial. Solo usa los controladores: las habitaciones salen de
 * listarHabitaciones, las reservas de consultarReservas y las habitaciones de cada reserva de detallesReserva.
 */
final class PlanoOcupacion {

    private static final Locale ES = new Locale("es", "ES");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Pattern FECHAS = Pattern.compile("(\\d{2}/\\d{2}/\\d{4}) -> (\\d{2}/\\d{2}/\\d{4})");
    private static final Pattern NUMERO_HABITACION = Pattern.compile("^Habitación (\\S+) ");

    private static final double ANCHO_ETIQUETA = 150;
    private static final double ALTO_FILA = 30;
    private static final double ALTO_CABECERA = 46;

    /** Un hotel del desplegable (se muestra solo el nombre). */
    private record Hotel(int id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    private final HotelControlador hoteles;
    private final HabitacionControlador habitaciones;
    private final ReservaControlador reservas;

    private final ComboBox<Hotel> selectorHotel = new ComboBox<>();
    private final Pane plano = new Pane();
    private final Label llegadas = new Label();
    private final Label salidas = new Label();
    private final Label ocupacion = new Label();
    private final Label pendientes = new Label();
    private final Label rango = new Label();
    private boolean mensual = false;
    private int dias = 7;
    private double anchoDia = 122;
    private LocalDate inicio = LocalDate.now().with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    private final ToggleButton botonSemana = new ToggleButton("Semana");
    private final ToggleButton botonMes = new ToggleButton("Mes");
    private final Button anterior = new Button();
    private final Button siguiente = new Button();
    private boolean primeraCarga = true;

    PlanoOcupacion(HotelControlador hoteles, HabitacionControlador habitaciones, ReservaControlador reservas) {
        this.hoteles = hoteles;
        this.habitaciones = habitaciones;
        this.reservas = reservas;
    }

    Node contenido() {
        selectorHotel.setPrefWidth(230);
        Region separador = new Region();
        HBox.setHgrow(separador, Priority.ALWAYS);
        ToggleGroup modo = new ToggleGroup();
        botonSemana.setToggleGroup(modo);
        botonMes.setToggleGroup(modo);
        botonSemana.setSelected(true);
        botonSemana.getStyleClass().add("conmutador");
        botonMes.getStyleClass().add("conmutador");
        botonSemana.setOnAction(e -> cambiarModo(false));
        botonMes.setOnAction(e -> cambiarModo(true));
        anterior.setOnAction(e -> mover(-1));
        Button hoy = new Button("Hoy");
        hoy.setOnAction(e -> {
            inicio = normalizar(LocalDate.now());
            dibujar();
        });
        siguiente.setOnAction(e -> mover(1));
        etiquetasNavegacion();
        rango.getStyleClass().add("plano-rango");

        Label etiquetaHotel = new Label("Hotel:");
        HBox barra = new HBox(8, etiquetaHotel, selectorHotel, separador, botonSemana, botonMes, new Label("   "), anterior, hoy, siguiente, rango);
        barra.setAlignment(Pos.CENTER_LEFT);
        barra.getStyleClass().add("plano-barra");

        HBox resumen = new HBox(0, dato("Llegadas hoy", llegadas), dato("Salidas hoy", salidas),
                dato("Ocupación hoy", ocupacion), dato("Pendientes de confirmar", pendientes));
        resumen.getStyleClass().add("plano-resumen");

        ScrollPane desplazamiento = new ScrollPane(plano);
        desplazamiento.getStyleClass().add("plano-scroll");
        VBox.setVgrow(desplazamiento, Priority.ALWAYS);

        HBox leyenda = new HBox(16, tipo("Pendiente", "barra-pendiente"), tipo("Confirmada", "barra-confirmada"),
                tipo("Cancelada", "barra-cancelada"), new Label("Pulsa una reserva para ver su detalle."));
        leyenda.setAlignment(Pos.CENTER_LEFT);
        leyenda.getStyleClass().add("plano-leyenda");

        VBox caja = new VBox(8, barra, resumen, desplazamiento, leyenda);
        caja.setPadding(new Insets(10));
        return caja;
    }

    private Node dato(String texto, Label valor) {
        Label t = new Label(texto);
        t.getStyleClass().add("resumen-texto");
        valor.getStyleClass().add("resumen-valor");
        VBox caja = new VBox(1, t, valor);
        caja.getStyleClass().add("resumen-dato");
        return caja;
    }

    private Node tipo(String texto, String clase) {
        Region muestra = new Region();
        muestra.setMinSize(22, 12);
        muestra.setPrefSize(22, 12);
        muestra.getStyleClass().addAll("muestra", clase);
        HBox caja = new HBox(5, muestra, new Label(texto));
        caja.setAlignment(Pos.CENTER_LEFT);
        return caja;
    }

    /** Primer día que se muestra: el lunes de la semana o el día 1 del mes. */
    private LocalDate normalizar(LocalDate fecha) {
        return mensual ? fecha.withDayOfMonth(1)
                : fecha.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private void cambiarModo(boolean mes) {
        if (!botonSemana.isSelected() && !botonMes.isSelected()) {
            (mes ? botonMes : botonSemana).setSelected(true);
        }
        mensual = mes;
        inicio = normalizar(mes ? inicio.plusDays(3) : inicio);
        etiquetasNavegacion();
        dibujar();
    }

    private void etiquetasNavegacion() {
        anterior.setText(mensual ? "◀  Mes anterior" : "◀  Semana anterior");
        siguiente.setText(mensual ? "Mes siguiente  ▶" : "Semana siguiente  ▶");
    }

    private void mover(int pasos) {
        inicio = mensual ? inicio.plusMonths(pasos) : inicio.plusWeeks(pasos);
        dibujar();
    }

    /** Recarga la lista de hoteles (conservando el elegido) y dibuja el plano. */
    void refrescar() {
        Ui.intentar(() -> {
            Hotel elegido = selectorHotel.getValue();
            List<Hotel> lista = new ArrayList<>();
            for (String linea : hoteles.listarHoteles()) {
                int id = Ui.id(linea, Ui.ID_ENTRE_PARENTESIS);
                lista.add(new Hotel(id, linea.substring(0, linea.indexOf(" (id")).trim()));
            }
            selectorHotel.setOnAction(null);
            selectorHotel.getItems().setAll(lista);
            Hotel nuevo = lista.stream().filter(h -> elegido != null && h.id() == elegido.id()).findFirst()
                    .orElse(lista.isEmpty() ? null : lista.get(0));
            selectorHotel.setValue(nuevo);
            selectorHotel.setOnAction(e -> {
                if (selectorHotel.getValue() != null) {
                    primeraCarga = true;
                    dibujar();
                }
            });
            dibujar();
        });
    }

    private record Reg(int id, String cliente, LocalDate entrada, LocalDate salida, String estado,
                       List<String> numeros) {
    }

    private void dibujar() {
        plano.getChildren().clear();
        dias = mensual ? inicio.lengthOfMonth() : 7;
        anchoDia = mensual ? 36 : 122;
        Hotel hotel = selectorHotel.getValue();
        if (hotel == null) {
            Label vacio = new Label("Todavía no hay hoteles. Añade uno en la sección Hoteles.");
            vacio.setPadding(new Insets(20));
            plano.getChildren().add(vacio);
            llegadas.setText("-");
            salidas.setText("-");
            ocupacion.setText("-");
            pendientes.setText("-");
            rango.setText("");
            return;
        }
        Ui.intentar(() -> {
            // Habitaciones del hotel: numero -> categoria (en el orden del controlador)
            Map<String, String> filas = new LinkedHashMap<>();
            for (String linea : habitaciones.listarHabitaciones(hotel.id())) {
                Matcher m = NUMERO_HABITACION.matcher(linea);
                if (m.find()) {
                    String[] partes = linea.split(" \\| ");
                    filas.put(m.group(1), partes.length > 1 ? partes[1] : "");
                }
            }
            // Reservas del hotel, con las habitaciones de cada una
            List<Reg> regs = new ArrayList<>();
            for (String linea : reservas.consultarReservas(null, null, null, null, hotel.id())) {
                Matcher id = Ui.ID_RESERVA.matcher(linea);
                Matcher f = FECHAS.matcher(linea);
                if (!id.find() || !f.find()) {
                    continue;
                }
                String[] partes = linea.split(" \\| ");
                String estado = "";
                for (String p : partes) {
                    if (p.equals("PENDIENTE") || p.equals("CONFIRMADA") || p.equals("CANCELADA")) {
                        estado = p;
                    }
                }
                int idReserva = Integer.parseInt(id.group(1));
                List<String> numeros = new ArrayList<>();
                for (String d : reservas.detallesReserva(idReserva)) {
                    Matcher n = NUMERO_HABITACION.matcher(d);
                    if (n.find()) {
                        numeros.add(n.group(1));
                    }
                }
                regs.add(new Reg(idReserva, partes[1], LocalDate.parse(f.group(1), FECHA),
                        LocalDate.parse(f.group(2), FECHA), estado, numeros));
            }
            if (primeraCarga) {
                primeraCarga = false;
                irALaReservaMasReciente(regs);
            }
            pintar(filas, regs);
            resumen(filas.size(), regs);
        });
    }

    /** Si no hay reservas en las dos semanas que se ven, se empieza en la reserva más reciente. */
    private void irALaReservaMasReciente(List<Reg> regs) {
        LocalDate fin = inicio.plusDays(dias);
        boolean hayEnPantalla = regs.stream().anyMatch(r -> r.entrada().isBefore(fin) && r.salida().isAfter(inicio));
        if (!hayEnPantalla && !regs.isEmpty()) {
            LocalDate ultima = regs.stream().map(Reg::entrada).max(LocalDate::compareTo).get();
            inicio = normalizar(ultima);
            dias = mensual ? inicio.lengthOfMonth() : 7;
        }
    }

    private void pintar(Map<String, String> filas, List<Reg> regs) {
        int n = filas.size();
        double ancho = ANCHO_ETIQUETA + dias * anchoDia;
        double alto = ALTO_CABECERA + Math.max(n, 1) * ALTO_FILA;
        plano.setMinSize(ancho, alto);
        plano.setPrefSize(ancho, alto);
        LocalDate hoy = LocalDate.now();
        LocalDate ultimo = inicio.plusDays(dias - 1);
        if (mensual) {
            String mes = inicio.format(DateTimeFormatter.ofPattern("MMMM yyyy", ES));
            rango.setText(mes.substring(0, 1).toUpperCase() + mes.substring(1));
        } else {
            rango.setText(inicio.format(DateTimeFormatter.ofPattern("d MMM", ES)) + " – "
                    + ultimo.format(DateTimeFormatter.ofPattern("d MMM yyyy", ES)));
        }

        // Columnas de días: fondo (fin de semana / hoy) y cabecera
        for (int d = 0; d < dias; d++) {
            LocalDate dia = inicio.plusDays(d);
            double x = ANCHO_ETIQUETA + d * anchoDia;
            boolean finSemana = dia.getDayOfWeek() == DayOfWeek.SATURDAY || dia.getDayOfWeek() == DayOfWeek.SUNDAY;
            Region fondo = rect(x, ALTO_CABECERA, anchoDia, alto - ALTO_CABECERA,
                    dia.equals(hoy) ? "celda-hoy" : finSemana ? "celda-finsemana" : "celda");
            plano.getChildren().add(fondo);
            String nombreDia = dia.getDayOfWeek().getDisplayName(TextStyle.SHORT, ES).replace(".", "");
            Label cab = new Label(mensual
                    ? nombreDia.substring(0, 1).toUpperCase() + "\n" + dia.getDayOfMonth()
                    : nombreDia + "\n" + dia.getDayOfMonth() + " "
                            + dia.getMonth().getDisplayName(TextStyle.SHORT, ES).replace(".", ""));
            cab.setAlignment(Pos.CENTER);
            cab.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
            cab.setMinSize(anchoDia, ALTO_CABECERA);
            cab.setPrefSize(anchoDia, ALTO_CABECERA);
            cab.setLayoutX(x);
            cab.getStyleClass().addAll("plano-dia", dia.equals(hoy) ? "plano-dia-hoy" : finSemana ? "plano-dia-fin" : "plano-dia-norm");
            plano.getChildren().add(cab);
        }
        Label esquina = new Label("Habitación");
        esquina.setMinSize(ANCHO_ETIQUETA, ALTO_CABECERA);
        esquina.setPrefSize(ANCHO_ETIQUETA, ALTO_CABECERA);
        esquina.getStyleClass().add("plano-esquina");
        plano.getChildren().add(esquina);

        // Filas de habitaciones
        Map<String, Integer> posicion = new LinkedHashMap<>();
        int i = 0;
        for (Map.Entry<String, String> e : filas.entrySet()) {
            double y = ALTO_CABECERA + i * ALTO_FILA;
            Label etiqueta = new Label(e.getKey() + "   " + e.getValue());
            etiqueta.setMinSize(ANCHO_ETIQUETA, ALTO_FILA);
            etiqueta.setPrefSize(ANCHO_ETIQUETA, ALTO_FILA);
            etiqueta.setLayoutY(y);
            etiqueta.getStyleClass().add("plano-habitacion");
            plano.getChildren().add(etiqueta);
            Region linea = rect(ANCHO_ETIQUETA, y + ALTO_FILA - 1, dias * anchoDia, 1, "linea");
            plano.getChildren().add(linea);
            posicion.put(e.getKey(), i++);
        }
        for (int d = 1; d <= dias; d++) {
            plano.getChildren().add(rect(ANCHO_ETIQUETA + d * anchoDia - 1, ALTO_CABECERA, 1, alto - ALTO_CABECERA, "linea"));
        }
        if (n == 0) {
            Label vacio = new Label("Este hotel todavía no tiene habitaciones.");
            vacio.setLayoutX(ANCHO_ETIQUETA + 12);
            vacio.setLayoutY(ALTO_CABECERA + 6);
            plano.getChildren().add(vacio);
        }

        // Barras de reservas
        for (Reg r : regs) {
            double x0 = Math.max(0, (double) java.time.temporal.ChronoUnit.DAYS.between(inicio, r.entrada()) + 0.5);
            double x1 = Math.min(dias, (double) java.time.temporal.ChronoUnit.DAYS.between(inicio, r.salida()) + 0.5);
            if (x1 <= x0) {
                continue;
            }
            for (String numero : r.numeros()) {
                Integer fila = posicion.get(numero);
                if (fila == null) {
                    continue;
                }
                Label barra = new Label(r.cliente());
                barra.setMinSize(0, ALTO_FILA - 8);
                barra.setPrefSize(Math.max(8, (x1 - x0) * anchoDia - 3), ALTO_FILA - 8);
                barra.setMaxWidth((x1 - x0) * anchoDia - 3);
                barra.setLayoutX(ANCHO_ETIQUETA + x0 * anchoDia + 1);
                barra.setLayoutY(ALTO_CABECERA + fila * ALTO_FILA + 4);
                barra.getStyleClass().addAll("barra", "barra-" + r.estado().toLowerCase());
                barra.setTooltip(new Tooltip("Reserva " + r.id() + " · " + r.cliente() + "\n"
                        + r.entrada().format(FECHA) + " → " + r.salida().format(FECHA) + "\n" + r.estado()));
                barra.setOnMouseClicked(ev -> Ui.intentar(() -> Ui.mostrarLista("Reserva " + r.id(),
                        reservas.buscarReserva(r.id()), reservas.detallesReserva(r.id()), "Sin habitaciones.")));
                plano.getChildren().add(barra);
            }
        }
    }

    private void resumen(int totalHabitaciones, List<Reg> regs) {
        LocalDate hoy = LocalDate.now();
        long llegan = regs.stream().filter(r -> !r.estado().equals("CANCELADA") && r.entrada().equals(hoy)).count();
        long salen = regs.stream().filter(r -> !r.estado().equals("CANCELADA") && r.salida().equals(hoy)).count();
        long ocupadas = regs.stream().filter(r -> !r.estado().equals("CANCELADA")
                && !hoy.isBefore(r.entrada()) && hoy.isBefore(r.salida())).mapToLong(r -> r.numeros().size()).sum();
        long pend = regs.stream().filter(r -> r.estado().equals("PENDIENTE")).count();
        llegadas.setText(String.valueOf(llegan));
        salidas.setText(String.valueOf(salen));
        ocupacion.setText(totalHabitaciones == 0 ? "-" : Math.round(100.0 * ocupadas / totalHabitaciones) + " %  ("
                + ocupadas + "/" + totalHabitaciones + ")");
        pendientes.setText(String.valueOf(pend));
    }

    private static Region rect(double x, double y, double ancho, double alto, String clase) {
        Region r = new Region();
        r.setLayoutX(x);
        r.setLayoutY(y);
        r.setMinSize(ancho, alto);
        r.setPrefSize(ancho, alto);
        r.setMaxSize(ancho, alto);
        r.getStyleClass().add(clase);
        return r;
    }
}
