package pruebas;

import static org.junit.jupiter.api.Assertions.*;

import aplicacion.EstadoClub;
import aplicacion.ResultadoOperacion;
import consola.ConsolaParticipacionTorneos;
import consola.MenuPorRol;
import gestores.GestorAcceso.Perfil;
import gestores.GestorAcceso.Sesion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Scanner;
import modelo.deportes.NivelAcademia;
import modelo.reservas.Instalacion;
import modelo.torneos.*;
import modelo.usuarios.Usuario;
import modelo.ventas.*;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import persistencia.PersistenciaClubJson;

public class BonosYResultadosTorneoTest {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final LocalDate DIA_TORNEO = LocalDate.of(2026, 11, 11);

    @TempDir
    Path carpeta;

    private Instant instante;
    private Clock reloj;
    private EstadoClub club;
    private Sesion admin;

    @BeforeEach
    void setUp() {
        instante = Instant.parse("2026-11-07T15:00:00Z");
        reloj = new Clock() {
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
        };
        club = new EstadoClub(reloj);
        admin = SoporteComercial.administrador(club);
        for (int i = 0; i < 4; i++) {
            club.registrarJugador("J" + i, "Jugador " + i, LocalDate.of(2000, 1, 1));
            SoporteComercial.habilitar(club, admin, "J" + i, Perfil.SOCIO);
            exito(club.getAcademias().inscribir(admin, "J" + i, "TENIS", NivelAcademia.PRINCIPIANTE));
        }
        crear("T", ModalidadTorneo.SENCILLOS);
        club.getInventario().registrarProducto(new Articulo("BALON", "Balón", "Deportes", 100000), 10);
    }

    private void exito(ResultadoOperacion r) {
        assertTrue(r.exito(), r.mensaje());
    }

    private void crear(String id, ModalidadTorneo modalidad) {
        exito(club.getTorneos().crear(admin, id, "Copa " + id, "TENIS", null, NivelAcademia.PRINCIPIANTE, modalidad, 10,
                LocalDateTime.of(2026, 11, 10, 10, 0), null, TipoTorneo.RECREATIVO, null));
    }

    private Sesion socio(String id) {
        return club.getAcceso().autenticar(id, "ClavePrueba2026");
    }

    private void iniciar(boolean eliminacion) {
        for (int i = 0; i < 4; i++) {
            exito(club.getTorneos().inscribirPropio(socio("J" + i), "T", null, null, TipoCupo.REGULAR));
        }
        instante = DIA_TORNEO.atTime(8, 0).atZone(BOGOTA).toInstant();
        exito(club.getTorneos().iniciarCompetencia(admin, "T", eliminacion));
    }

    private void jugarPendientes() {
        while (true) {
            var pendiente = club.getTorneos().buscar("T").getFormato().getEncuentros().stream()
                    .filter(e -> !e.completo()).findFirst().orElse(null);
            if (pendiente == null) {
                return;
            }
            int local = 0;
            int visitante = 2;
            if (pendiente.localId().compareTo(pendiente.visitanteId()) < 0) {
                local = 2;
                visitante = 0;
            }
            exito(club.getTorneos().registrarResultado(admin, "T", pendiente.id(), local, visitante, null));
        }
    }

    private void recargar() throws IOException {
        Path archivo = carpeta.resolve("club.json");
        PersistenciaClubJson persistencia = new PersistenciaClubJson(reloj);
        persistencia.salvar(archivo, club);
        club = persistencia.cargar(archivo);
        admin = SoporteComercial.administrador(club);
    }

    private boolean vender(String id, String compradorId, String codigo, String bono) {
        Usuario comprador = club.buscarUsuario(compradorId);
        Producto balon = club.getInventario().buscarProductoCatalogo("BALON");
        return club.getVentas().procesarVenta(admin, id, comprador, "TIENDA", DIA_TORNEO,
                List.of(new DetalleVenta(balon, 1)), codigo, 0, 0, Inventario.PRINCIPAL, bono);
    }

    @Test
    void testEliminacionSeConservaEnCadaRecarga() throws IOException {
        iniciar(true);
        recargar();
        assertEquals(EstadoTorneo.EN_CURSO, club.getTorneos().buscar("T").estado(LocalDateTime.now(reloj)));
        assertFalse(club.getTorneos().iniciarCompetencia(admin, "T", true).exito(), "No debe poder iniciarse otra vez");

        var primero = club.getTorneos().buscar("T").getFormato().getEncuentros().get(0);
        exito(club.getTorneos().registrarResultado(admin, "T", primero.id(), 2, 1, null));
        recargar();
        assertEquals(2, club.getTorneos().buscar("T").getFormato().buscarEncuentro(primero.id()).local());
        assertFalse(club.getTorneos().finalizar(admin, "T").exito(), "Aún faltan encuentros");

        jugarPendientes();
        exito(club.getTorneos().finalizar(admin, "T"));
        HistorialTorneo antes = club.getTorneos().consultarHistorial(admin, "T");
        List<String> posiciones = club.getTorneos().buscar("T").getPosicionesFinales();
        recargar();

        assertEquals(antes, club.getTorneos().consultarHistorial(admin, "T"), "El historial debe ser idéntico");
        assertEquals(posiciones, club.getTorneos().buscar("T").getPosicionesFinales());
        assertEquals("J0", antes.ganadorId());
        assertFalse(club.getTorneos().finalizar(admin, "T").exito(), "No debe entregar el premio dos veces");
    }

    @Test
    void testBonoSeUsaUnaSolaVezAunqueSeRecargue() throws IOException {
        iniciar(false);
        jugarPendientes();
        exito(club.getTorneos().finalizar(admin, "T"));
        recargar();

        assertEquals(1, club.getBonos().consultarSinUsar(admin, "J0").size(), "El bono debe sobrevivir la recarga");
        assertThrows(IllegalArgumentException.class, () -> club.getBonos().consultarSinUsar(socio("J1"), "J0"));
        assertFalse(vender("V1", "J1", null, "BONO-T-J0"), "El bono es personal");
        club.registrarEmpleado("E1", "Empleado");
        assertFalse(vender("V1", "J0", "EMP-E1", "BONO-T-J0"), "El bono no es acumulable");
        assertEquals(10, club.getInventario().consultarStock(club.getInventario().buscarProductoCatalogo("BALON")));

        assertTrue(vender("V1", "J0", null, "BONO-T-J0"));
        assertEquals(10000, club.getVentas().buscarVenta("V1").getDescuento());
        assertEquals(107100, club.getVentas().buscarVenta("V1").getValorFinalPagado());
        recargar();

        assertEquals("BONO-T-J0", club.getVentas().buscarVenta("V1").getBonoId());
        assertEquals("V1", club.getBonos().buscar("BONO-T-J0").getVentaUso());
        assertFalse(vender("V2", "J0", null, "BONO-T-J0"), "Recargar no debe reactivar el bono");
    }

    @Test
    void testArchivoConBonoAlteradoSeRechaza() throws IOException {
        iniciar(false);
        jugarPendientes();
        exito(club.getTorneos().finalizar(admin, "T"));
        assertTrue(vender("V1", "J0", null, "BONO-T-J0"));
        recargar();
        Path archivo = carpeta.resolve("club.json");
        JSONObject datos = new JSONObject(Files.readString(archivo));
        datos.getJSONArray("bonos").getJSONObject(0).put("ventaUso", JSONObject.NULL);
        Files.writeString(archivo, datos.toString());

        assertThrows(IOException.class, () -> new PersistenciaClubJson(reloj).cargar(archivo),
                "No se puede liberar un bono usado editando el archivo");
    }

    @Test
    void testArchivoVersionSieteSigueCargando() throws IOException {
        recargar();
        Path archivo = carpeta.resolve("club.json");
        JSONObject datos = new JSONObject(Files.readString(archivo)).put("version", 7);
        datos.remove("bonos");
        for (String campo : List.of("competencia", "finalizado", "ganadorId", "posicionesFinales")) {
            datos.getJSONArray("torneosInternos").getJSONObject(0).remove(campo);
        }
        Files.writeString(archivo, datos.toString());

        EstadoClub cargado = new PersistenciaClubJson(reloj).cargar(archivo);
        assertNull(cargado.getTorneos().buscar("T").getFormato());
        assertTrue(cargado.getBonos().consultarParaPersistencia().isEmpty());
    }

    @Test
    void testSocioSeInscribeYSeRetiraSoloAntesDelInicio() {
        crear("D", ModalidadTorneo.DOBLES);
        exito(club.getTorneos().inscribirPropio(socio("J0"), "T", null, null, TipoCupo.REGULAR));
        assertFalse(club.getTorneos().inscribirPropio(socio("J0"), "T", null, null, TipoCupo.REGULAR).exito());
        assertFalse(club.getTorneos().retirarPropio(socio("J1"), "T").exito(), "No puede retirar a otro");
        exito(club.getTorneos().retirarPropio(socio("J0"), "T"));
        assertEquals(8, club.getTorneos().buscar("T").getDisponibilidad().regularesDisponibles());

        assertFalse(club.getTorneos().inscribirPropio(socio("J0"), "D", null, null, TipoCupo.REGULAR).exito());
        exito(club.getTorneos().inscribirPropio(socio("J0"), "D", "J1", null, TipoCupo.REGULAR));
        exito(club.getTorneos().retirarPropio(socio("J1"), "D"));

        exito(club.getTorneos().inscribirPropio(socio("J0"), "T", null, null, TipoCupo.REGULAR));
        instante = DIA_TORNEO.atTime(8, 0).atZone(BOGOTA).toInstant();
        assertFalse(club.getTorneos().retirarPropio(socio("J0"), "T").exito(), "El torneo ya empezó");
        assertFalse(club.getTorneos().inscribirPropio(socio("J1"), "T", null, null, TipoCupo.REGULAR).exito());
        assertFalse(club.getTorneos().inscribirPropio(null, "T", null, null, TipoCupo.REGULAR).exito());
    }

    @Test
    void testConsolaDeParticipacion() {
        assertTrue(MenuPorRol.opciones(club, socio("J0")).containsKey("70"));
        assertFalse(MenuPorRol.opciones(club, null).containsKey("70"));
        assertTrue(consola(socio("J0"), "2\nT\nREGULAR\n"));
        assertTrue(consola(socio("J1"), "2\nT\nREGULAR\n"));
        instante = DIA_TORNEO.atTime(8, 0).atZone(BOGOTA).toInstant();
        assertFalse(consola(socio("J0"), "6\nT\n1\n"), "Un socio no organiza encuentros");
        assertTrue(consola(admin, "6\nT\n1\n"));
        assertTrue(consola(admin, "7\nT\nE-1\n2\n0\n0\n"));
        assertTrue(consola(admin, "8\nT\n"));
        assertFalse(consola(socio("J1"), "4\nT\n"), "Consultar no genera cambios");
        assertFalse(consola(socio("J0"), "5\n"));
        assertEquals(1, club.getBonos().consultarPropios(socio("J0")).size());
    }

    private boolean consola(Sesion sesion, String datos) {
        return new ConsolaParticipacionTorneos(club, sesion, new Scanner(datos)).ejecutar();
    }

    @Test
    void testReporteIncluyePartidosDeAcademia() {
        exito(club.getOperaciones().registrarInstalacion(admin,
                new Instalacion("TEN", "Cancha", club.buscarDeporte("TENIS"), 4, false)));
        exito(club.getDeportivo().programarAcademia(admin, "PA", "TENIS", "Sencillos", List.of("J0"), List.of("J1"),
                "TEN", LocalDateTime.of(2026, 11, 8, 9, 0), 60, 2));
        exito(club.getOperaciones().registrarResultado(admin, "PA", 2, 1));

        var resultados = club.getReportes().consultarResultados("TENIS", LocalDate.of(2026, 11, 8),
                LocalDate.of(2026, 11, 8));
        assertEquals(1, resultados.size());
        assertEquals("J0", resultados.get(0).local());
        assertEquals("J1", resultados.get(0).visitante());
        assertEquals(2, resultados.get(0).puntosLocal());
        assertEquals(1, resultados.get(0).puntosVisitante());
    }
}
