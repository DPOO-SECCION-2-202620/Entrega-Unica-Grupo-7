package pruebas;

import aplicacion.EstadoClub;
import aplicacion.ResultadoOperacion;
import aplicacion.ServicioClub;
import gestores.GestorAcceso.Perfil;
import gestores.GestorAcceso.Sesion;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import modelo.competencias.Competencia;
import modelo.competencias.FormatoLiga;
import modelo.deportes.Equipo;
import modelo.deportes.NivelAcademia;
import modelo.entrenamientos.Entrenamiento;
import modelo.entrenamientos.EstadoAsistencia;
import modelo.partidos.PartidoCompetencia;
import modelo.partidos.PartidoInterno;
import modelo.partidos.TipoEstadistica;
import modelo.partidos.TipoTarjeta;
import modelo.reservas.Instalacion;
import modelo.socios.PagoMensualidad;
import modelo.torneos.ModalidadTorneo;
import modelo.torneos.TipoCupo;
import modelo.torneos.TipoTorneo;
import modelo.ventas.Articulo;
import modelo.ventas.Bebida;
import modelo.ventas.DetalleVenta;
import modelo.ventas.Inventario;
import modelo.ventas.Producto;
import modelo.ventas.Snack;
import persistencia.PersistenciaClubJson;

/**
 * Crea datos ficticios (19 de octubre a 2 de diciembre de 2026) para demostrar la interfaz y las gráficas.
 * Todo se registra con los servicios del sistema. Uso: GeneradorDatosDemo [archivo], por defecto datos/demo.json.
 */
public class GeneradorDatosDemo {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final String CLAVE = "ClubSeneca2026";
    private static final LocalDate INICIO = LocalDate.of(2026, 10, 19);
    private static final LocalDate HOY = LocalDate.of(2026, 12, 2);
    private static final int SEMANAS = 6;
    private static final String[] NOMBRES = { "Ana Torres", "Luis Rojas", "Camila Díaz", "Mateo Ruiz", "Sara Gómez",
            "Daniel Peña", "Laura Vega", "Nicolás Mora", "Valeria Cruz", "Andrés Gil", "Paula Ríos", "Tomás León",
            "Juana Soto", "Felipe Luna", "Marta Silva", "Iván Cano", "Elena Pardo", "Óscar Niño", "Lucía Reyes",
            "Simón Duarte", "Carla Mesa", "Hugo Parra", "Inés Lara", "Pablo Cely" };

    /** Reloj que se puede mover para simular que pasan las semanas. */
    private static class RelojSimulado extends Clock {
        private Instant instante;

        void mover(LocalDateTime momento) {
            instante = momento.atZone(BOGOTA).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return BOGOTA;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }

    private final RelojSimulado reloj = new RelojSimulado();
    private final Random azar = new Random(7);
    private final EstadoClub club;
    private final ServicioClub servicio;
    private Sesion admin;

    private GeneradorDatosDemo() {
        reloj.mover(INICIO.atTime(7, 0));
        club = new EstadoClub(reloj);
        servicio = club.getOperaciones();
    }

    public static void main(String[] args) throws IOException {
        Path archivo;
        if (args.length > 0) {
            archivo = Path.of(args[0]);
        } else {
            archivo = Path.of("datos", "demo.json");
        }
        if (Files.exists(archivo)) {
            System.out.println("Ya existe " + archivo + "; bórrelo si quiere generarlo de nuevo.");
            return;
        }
        GeneradorDatosDemo generador = new GeneradorDatosDemo();
        generador.generar();
        new PersistenciaClubJson().salvar(archivo, generador.club);
        new PersistenciaClubJson().cargar(archivo);
        System.out.println("Datos de ejemplo guardados en " + archivo.toAbsolutePath());
        System.out.println("Clave de todas las cuentas: " + CLAVE);
        System.out.println("Usuarios: admin, entrenador, entrenador2, fisio, caja, j1 ... j24");
    }

    private static void exito(ResultadoOperacion r) {
        exigir(r.exito(), r.mensaje());
    }

    private static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalStateException(mensaje);
        }
    }

    private void generar() {
        crearUsuarios();
        crearInstalacionesYEquipos();
        crearProductos();
        for (int semana = 0; semana < SEMANAS; semana++) {
            LocalDate lunes = INICIO.plusWeeks(semana);
            reloj.mover(lunes.atTime(7, 0));
            entrenar(semana, lunes, "FUT-A", "FUTBOL-1", "C1", 1);
            entrenar(semana, lunes, "BAL-A", "BALONCESTO-1", "C2", 15);
            jugarFutbol(semana, lunes.plusDays(5));
            jugarBaloncesto(semana, lunes.plusDays(6));
            jugarTenis(semana, lunes);
        }
        jugarTorneo();
        registrarVentas();
        registrarMensualidades();
        reloj.mover(HOY.atTime(8, 0));
        exito(club.getTorneos().crear(admin, "COPA-NAVIDAD", "Copa Navidad de tenis", "TENIS", null,
                NivelAcademia.PRINCIPIANTE, ModalidadTorneo.SENCILLOS, 10, LocalDateTime.of(2026, 12, 18, 9, 0), null,
                TipoTorneo.COMPETITIVO, new BigDecimal("30000")));
        exito(club.getTorneos().clasificarJugadores(admin, "COPA-NAVIDAD"));
        exito(servicio.reservar(admin, "RES-1", "J5", "TENIS-1", LocalDateTime.of(2026, 12, 10, 10, 0),
                LocalDateTime.of(2026, 12, 10, 11, 0), 2, "Sencillos"));
    }

    private void crearUsuarios() {
        exigir(club.crearAdministradorInicial("ADMIN", "Administración del club", CLAVE), "Administrador inválido.");
        admin = club.getAcceso().autenticar("ADMIN", CLAVE);
        crearEmpleado("C1", "Diana Castro", "entrenador", Perfil.ENTRENADOR);
        crearEmpleado("C2", "Jorge Salas", "entrenador2", Perfil.ENTRENADOR);
        crearEmpleado("F1", "Rosa Medina", "fisio", Perfil.FISIOTERAPEUTA);
        crearEmpleado("E1", "Carlos Ortiz", "caja", Perfil.EMPLEADO);
        for (int i = 1; i <= NOMBRES.length; i++) {
            exito(servicio.registrarJugador(admin, "J" + i, NOMBRES[i - 1], LocalDate.of(2000, 1, 1).plusDays(i * 40)));
            exigir(club.habilitarCuenta(admin, "J" + i, "j" + i, CLAVE, Set.of(Perfil.SOCIO)), "Cuenta J" + i);
        }
        for (int i = 1; i <= 8; i++) {
            exito(club.getAcademias().inscribir(admin, "J" + i, "TENIS", NivelAcademia.PRINCIPIANTE));
        }
    }

    private void crearEmpleado(String id, String nombre, String login, Perfil perfil) {
        exigir(club.altaEmpleado(admin, id, nombre), "Empleado " + id);
        exigir(club.habilitarCuenta(admin, id, login, CLAVE, Set.of(perfil)), "Cuenta " + id);
    }

    private void crearInstalacionesYEquipos() {
        crearInstalacion("FUTBOL-1", "Cancha de fútbol", "FUTBOL", 22);
        crearInstalacion("BALONCESTO-1", "Coliseo", "BALONCESTO", 20);
        crearInstalacion("TENIS-1", "Cancha de tenis 1", "TENIS", 4);
        crearInstalacion("TENIS-2", "Cancha de tenis 2", "TENIS", 4);
        crearEquipo("FUT-A", "Halcones", "FUTBOL", 1, 7);
        crearEquipo("FUT-B", "Jaguares", "FUTBOL", 8, 14);
        crearEquipo("BAL-A", "Cóndores", "BALONCESTO", 15, 19);
        crearEquipo("BAL-B", "Pumas", "BALONCESTO", 20, 24);
        FormatoLiga liga = new FormatoLiga();
        exito(servicio.registrarCompetencia(admin, new Competencia("ASCUN", "Liga ASCUN", "ASCUN", 2026,
                club.buscarDeporte("FUTBOL"), "Mayores", liga)));
        exito(servicio.registrarNomina(admin, "ASCUN", "FUT-A", jugadores(1, 7)));
        exito(club.getDeportivo().registrarExterno(admin, "ASCUN", "VISITANTE", "Universidad Visitante"));
    }

    private void crearInstalacion(String id, String nombre, String deporte, int capacidad) {
        exito(servicio.registrarInstalacion(admin,
                new Instalacion(id, nombre, club.buscarDeporte(deporte), capacidad, false)));
    }

    private void crearEquipo(String id, String nombre, String deporte, int desde, int hasta) {
        exito(servicio.registrarEquipo(admin, new Equipo(id, nombre, club.buscarDeporte(deporte), "Mayores", 12)));
        for (int i = desde; i <= hasta; i++) {
            exito(servicio.inscribir(admin, "J" + i, id, "Jugador", i - desde + 1));
        }
    }

    private List<String> jugadores(int desde, int hasta) {
        List<String> ids = new ArrayList<>();
        for (int i = desde; i <= hasta; i++) {
            ids.add("J" + i);
        }
        return ids;
    }

    private void crearProductos() {
        List<Producto> productos = List.of(new Articulo("CAMISETA", "Camiseta del club", "Ropa", 60000),
                new Articulo("BALON", "Balón de fútbol", "Deportes", 90000),
                new Articulo("PELOTAS", "Tarro de pelotas de tenis", "Deportes", 25000),
                new Bebida("CAFE", "Café", "Bebidas", 5000, true), new Bebida("AGUA", "Agua", "Bebidas", 3000, false),
                new Snack("GALLETA", "Galleta de avena", "Snacks", 4000, List.of("Gluten")),
                new Snack("FRUTA", "Vaso de fruta", "Snacks", 7000, List.of()));
        for (Producto p : productos) {
            exigir(club.getVentas().registrarProducto(admin, Inventario.PRINCIPAL, p, 500), "Producto " + p.getId());
        }
    }

    private void entrenar(int semana, LocalDate lunes, String equipoId, String instalacion, String entrenador,
            int primerJugador) {
        Equipo equipo = club.getEquipos().buscarEquipo(equipoId);
        int cantidad = equipo.getInscripciones().size();
        for (int dia : new int[] { 1, 3 }) {
            String id = "ENT-" + equipoId + "-" + (semana + 1) + "-" + dia;
            exito(servicio.registrarEntrenamiento(admin,
                    new Entrenamiento(id, lunes.plusDays(dia).atTime(16, 0), 90,
                            club.getVentas().buscarEmpleadoPorCodigo("EMP-" + entrenador),
                            club.getReservas().buscarInstalacion(instalacion), equipo)));
            for (String jugador : jugadores(primerJugador, primerJugador + cantidad - 1)) {
                exito(servicio.convocar(admin, id, jugador));
                int suerte = azar.nextInt(100);
                EstadoAsistencia estado = EstadoAsistencia.FALTO;
                Double nota = null;
                if (suerte < 55 + semana * 6) {
                    estado = EstadoAsistencia.ASISTIO;
                    nota = 3 + azar.nextInt(5) / 2.0;
                } else if (suerte < 70 + semana * 5) {
                    estado = EstadoAsistencia.LLEGO_TARDE;
                    nota = 3.0;
                }
                exito(servicio.registrarAsistencia(admin, id, jugador, estado, nota, "Entrenamiento semanal"));
            }
        }
    }

    private void jugarFutbol(int semana, LocalDate sabado) {
        int[][] internos = { { 2, 1 }, { 1, 1 }, { 0, 2 }, { 3, 1 }, { 2, 2 }, { 1, 0 } };
        int[][] externos = { { 1, 0 }, { 0, 2 }, { 2, 2 }, { 3, 0 }, { 1, 1 }, { 2, 0 } };
        String id = "FUT-" + (semana + 1);
        PartidoInterno interno = new PartidoInterno(id, sabado.atTime(9, 0), club.buscarDeporte("FUTBOL"),
                club.getEquipos().buscarEquipo("FUT-A"), club.getEquipos().buscarEquipo("FUT-B"));
        exigir(interno.configurarOcupacion(club.getReservas().buscarInstalacion("FUTBOL-1"), 90), id);
        exito(servicio.registrarPartido(admin, interno));
        exito(servicio.registrarResultado(admin, id, internos[semana][0], internos[semana][1]));
        repartir(id, TipoEstadistica.GOLES, internos[semana][0], 1, 7);
        repartir(id, TipoEstadistica.GOLES, internos[semana][1], 8, 14);
        if (semana % 2 == 0) {
            exito(servicio.registrarTarjeta(admin, id, "J" + (3 + semana), TipoTarjeta.AMARILLA));
        }
        exito(servicio.cerrarActa(admin, id));

        id = "ASCUN-" + (semana + 1);
        PartidoCompetencia externo = new PartidoCompetencia(id, sabado.atTime(15, 0), club.buscarDeporte("FUTBOL"),
                club.getCompetencias().buscarCompetencia("ASCUN"), club.getEquipos().buscarEquipo("FUT-A"),
                "Universidad Visitante", "Estadio externo");
        exigir(externo.vincularEncuentro(id, "VISITANTE", "Universidad Visitante", null)
                && externo.configurarOcupacion(null, 90), id);
        exito(servicio.registrarPartido(admin, externo));
        exito(servicio.alinear(admin, id, "FUT-A", jugadores(1, 7)));
        exito(servicio.registrarResultado(admin, id, externos[semana][0], externos[semana][1]));
        repartir(id, TipoEstadistica.GOLES, externos[semana][0], 1, 7);
        exito(servicio.cerrarActa(admin, id));
        exito(servicio.procesarTablaLiga(admin, id));
    }

    private void jugarBaloncesto(int semana, LocalDate domingo) {
        int[][] marcadores = { { 62, 58 }, { 55, 60 }, { 71, 64 }, { 66, 59 }, { 58, 63 }, { 74, 70 } };
        String id = "BAL-" + (semana + 1);
        PartidoInterno p = new PartidoInterno(id, domingo.atTime(10, 0), club.buscarDeporte("BALONCESTO"),
                club.getEquipos().buscarEquipo("BAL-A"), club.getEquipos().buscarEquipo("BAL-B"));
        exigir(p.configurarOcupacion(club.getReservas().buscarInstalacion("BALONCESTO-1"), 90), id);
        exito(servicio.registrarPartido(admin, p));
        exito(servicio.registrarResultado(admin, id, marcadores[semana][0], marcadores[semana][1]));
        repartir(id, TipoEstadistica.PUNTOS, marcadores[semana][0], 15, 19);
        repartir(id, TipoEstadistica.PUNTOS, marcadores[semana][1], 20, 24);
        exito(servicio.cerrarActa(admin, id));
    }

    /** Reparte el marcador entre los jugadores para que las estadísticas sumen el resultado del partido. */
    private void repartir(String partido, TipoEstadistica tipo, int total, int desde, int hasta) {
        int[] valores = new int[hasta - desde + 1];
        for (int i = 0; i < total; i++) {
            valores[Math.min(azar.nextInt(valores.length), azar.nextInt(valores.length))]++;
        }
        for (int i = 0; i < valores.length; i++) {
            exito(servicio.registrarMetrica(admin, partido, "J" + (desde + i), tipo, valores[i]));
        }
    }

    private void jugarTenis(int semana, LocalDate lunes) {
        for (int i = 0; i < 4; i++) {
            int a = 1 + i;
            int b = 5 + (i + semana) % 4;
            String id = "TEN-" + (semana + 1) + "-" + (i + 1);
            exito(club.getDeportivo().programarAcademia(admin, id, "TENIS", "Sencillos", List.of("J" + a),
                    List.of("J" + b), "TENIS-1", lunes.plusDays(2).atTime(8 + i, 0), 60, 2));
            exito(servicio.registrarMetrica(admin, id, "J" + a, TipoEstadistica.ACES, azar.nextInt(8)));
            exito(servicio.registrarMetrica(admin, id, "J" + b, TipoEstadistica.ACES, azar.nextInt(8)));
            if (azar.nextInt(100) < 75 - a * 8) {
                exito(servicio.registrarResultado(admin, id, 2, azar.nextInt(2)));
            } else {
                exito(servicio.registrarResultado(admin, id, azar.nextInt(2), 2));
            }
        }
    }

    private void jugarTorneo() {
        reloj.mover(LocalDateTime.of(2026, 11, 23, 8, 0));
        exito(club.getTorneos().crear(admin, "COPA-OTONO", "Copa de otoño de tenis", "TENIS", null,
                NivelAcademia.PRINCIPIANTE, ModalidadTorneo.SENCILLOS, 10, LocalDateTime.of(2026, 11, 30, 9, 0), null,
                TipoTorneo.RECREATIVO, null));
        exito(club.getTorneos().clasificarJugadores(admin, "COPA-OTONO"));
        for (String id : jugadores(1, 4)) {
            exito(club.getTorneos().inscribir(admin, "COPA-OTONO", List.of(id), null, TipoCupo.REGULAR));
        }
        reloj.mover(LocalDateTime.of(2026, 11, 30, 10, 0));
        exito(club.getTorneos().iniciarCompetencia(admin, "COPA-OTONO", false));
        for (var e : club.getTorneos().buscar("COPA-OTONO").getFormato().getEncuentros()) {
            exito(club.getTorneos().registrarResultado(admin, "COPA-OTONO", e.id(), 2, azar.nextInt(2), null));
        }
        exito(club.getTorneos().finalizar(admin, "COPA-OTONO"));
    }

    private void registrarVentas() {
        String[] tienda = { "CAMISETA", "BALON", "PELOTAS" };
        String[] cafeteria = { "AGUA", "GALLETA", "FRUTA" };
        int numero = 1;
        for (LocalDate dia = INICIO; !dia.isAfter(HOY); dia = dia.plusDays(1)) {
            if (dia.getDayOfWeek() == DayOfWeek.SUNDAY) {
                continue;
            }
            for (int i = 0; i < 1 + azar.nextInt(2); i++) {
                vender("V-" + numero++, dia, "TIENDA", tienda[azar.nextInt(tienda.length)], 1 + azar.nextInt(2));
            }
            for (int i = 0; i < 3 + azar.nextInt(4); i++) {
                vender("V-" + numero++, dia, "CAFETERIA", cafeteria[azar.nextInt(cafeteria.length)],
                        1 + azar.nextInt(4));
            }
        }
    }

    private void vender(String id, LocalDate fecha, String rubro, String producto, int cantidad) {
        double propina = 0;
        if (rubro.equals("CAFETERIA")) {
            propina = 500;
        }
        Producto p = club.getInventario().buscarProductoCatalogo(producto);
        exigir(club.getVentas().procesarVenta(admin, id, club.buscarUsuario("J" + (1 + azar.nextInt(24))), rubro, fecha,
                List.of(new DetalleVenta(p, cantidad)), null, propina), "Venta " + id);
    }

    private void registrarMensualidades() {
        int numero = 1;
        for (LocalDate mes : List.of(LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 1))) {
            for (int i = 1; i <= NOMBRES.length; i++) {
                LocalDate fecha = mes.plusDays(azar.nextInt(20));
                if (!fecha.isAfter(HOY)) {
                    exito(servicio.registrarPago(admin, new PagoMensualidad("M-" + numero++, club.buscarJugador("J" + i),
                            120000, fecha, mes.toString().substring(0, 7))));
                }
            }
        }
    }
}
