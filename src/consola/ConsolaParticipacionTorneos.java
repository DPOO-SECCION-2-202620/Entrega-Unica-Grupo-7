package consola;

import aplicacion.EstadoClub;
import aplicacion.ResultadoOperacion;
import gestores.GestorAcceso.Sesion;
import gestores.GestorTorneos;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import modelo.competencias.EncuentroTorneo;
import modelo.competencias.FormatoLiga;
import modelo.torneos.HistorialTorneo;
import modelo.torneos.ModalidadTorneo;
import modelo.torneos.TipoCupo;
import modelo.torneos.TorneoInterno;
import modelo.ventas.BonoDescuento;

/** Opciones de torneos internos para socios y organizadores; los permisos los valida GestorTorneos. */
public class ConsolaParticipacionTorneos {

    private final EstadoClub club;
    private final Sesion sesion;
    private final Scanner entrada;
    private final GestorTorneos gestor;

    public ConsolaParticipacionTorneos(EstadoClub club, Sesion sesion, Scanner entrada) {
        this.club = club;
        this.sesion = sesion;
        this.entrada = entrada;
        this.gestor = club.getTorneos();
    }

    private String leer(String mensaje) {
        System.out.print(mensaje + ": ");
        if (!entrada.hasNextLine()) {
            throw new NoSuchElementException();
        }
        String valor = entrada.nextLine().trim();
        if (valor.isBlank()) {
            throw new IllegalArgumentException("El campo es obligatorio.");
        }
        return valor;
    }

    private int leerMarcador(String mensaje) {
        try {
            return Integer.parseInt(leer(mensaje));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El marcador debe ser un número entero.");
        }
    }

    /** Retorna true si hubo un cambio que se deba guardar. */
    public boolean ejecutar() {
        System.out.println("1 Ver torneos | 2 Inscribirme | 3 Retirarme | 4 Historial de un torneo | 5 Mis bonos");
        System.out.println("Organización: 6 Iniciar encuentros | 7 Registrar resultado | 8 Finalizar torneo");
        ResultadoOperacion resultado;
        switch (leer("Acción")) {
        case "1" -> {
            listar();
            return false;
        }
        case "2" -> resultado = inscribirme();
        case "3" -> resultado = gestor.retirarPropio(sesion, leer("ID del torneo"));
        case "4" -> {
            mostrarHistorial(gestor.consultarHistorial(sesion, leer("ID del torneo")));
            return false;
        }
        case "5" -> {
            listarBonos();
            return false;
        }
        case "6" -> resultado = iniciar();
        case "7" -> resultado = registrarResultado();
        case "8" -> resultado = gestor.finalizar(sesion, leer("ID del torneo"));
        default -> throw new IllegalArgumentException("Acción desconocida.");
        }
        System.out.println(resultado.mensaje());
        return resultado.exito();
    }

    private void listar() {
        List<TorneoInterno> torneos = gestor.consultarDisponibles(sesion);
        if (torneos.isEmpty()) {
            System.out.println("No hay torneos internos registrados.");
        }
        for (TorneoInterno t : torneos) {
            System.out.println(t.getId() + " | " + t.getNombre() + " | " + t.getDeporte().getNombre() + " | "
                    + t.getModalidad() + " | " + t.getTipo() + " | " + t.estado(LocalDateTime.now(club.getReloj()))
                    + " | inicio: " + t.getInicio() + " | cupos regulares libres: "
                    + t.getDisponibilidad().regularesDisponibles());
        }
    }

    private ResultadoOperacion inscribirme() {
        TorneoInterno torneo = gestor.buscar(leer("ID del torneo"));
        if (torneo == null) {
            throw new IllegalArgumentException("El torneo no existe.");
        }
        String companero = null;
        String equipo = null;
        if (torneo.getModalidad() == ModalidadTorneo.EQUIPOS) {
            equipo = leer("ID de su equipo");
        } else if (torneo.getModalidad() == ModalidadTorneo.DOBLES) {
            companero = leer("ID de su compañero");
        }
        String cupo = leer("Cupo REGULAR/PREFERENCIAL").toUpperCase(Locale.ROOT);
        if (!cupo.equals("REGULAR") && !cupo.equals("PREFERENCIAL")) {
            throw new IllegalArgumentException("Tipo de cupo desconocido.");
        }
        return gestor.inscribirPropio(sesion, torneo.getId(), companero, equipo, TipoCupo.valueOf(cupo));
    }

    private ResultadoOperacion iniciar() {
        String id = leer("ID del torneo");
        String formato = leer("Formato: 1 todos contra todos, 2 eliminación");
        if (!formato.equals("1") && !formato.equals("2")) {
            throw new IllegalArgumentException("Formato desconocido.");
        }
        return gestor.iniciarCompetencia(sesion, id, formato.equals("2"));
    }

    private ResultadoOperacion registrarResultado() {
        String id = leer("ID del torneo");
        String encuentro = leer("ID del encuentro");
        int local = leerMarcador("Marcador local");
        int visitante = leerMarcador("Marcador visitante");
        String desempate = leer("ID del ganador del desempate (0 si no aplica)");
        if (desempate.equals("0")) {
            desempate = null;
        }
        return gestor.registrarResultado(sesion, id, encuentro, local, visitante, desempate);
    }

    private void mostrarHistorial(HistorialTorneo h) {
        System.out.println(h.torneoId() + " | " + h.nombre() + " | " + h.estado() + " | " + h.mensaje());
        System.out.println("Participantes:");
        h.participantes().forEach(p -> System.out.println("  " + p.id() + " | " + p.nombre()));
        System.out.println("Encuentros:");
        for (EncuentroTorneo e : h.encuentros()) {
            String marcador;
            if (e.completo()) {
                marcador = e.local() + " - " + e.visitante();
            } else {
                marcador = "pendiente";
            }
            System.out.println(
                    "  " + e.id() + " | " + e.fase() + " | " + e.localId() + " vs " + e.visitanteId() + " | " + marcador);
        }
        System.out.println("Posiciones:");
        for (FormatoLiga.Fila f : h.posiciones()) {
            System.out.println("  " + f.nombre() + " | PJ " + f.jugados() + " | G " + f.ganados() + " | E "
                    + f.empatados() + " | P " + f.perdidos() + " | puntos " + f.puntos());
        }
        if (h.ganadorId() != null) {
            System.out.println("Ganador: " + h.ganadorId());
        }
    }

    private void listarBonos() {
        List<BonoDescuento> bonos = club.getBonos().consultarPropios(sesion);
        if (bonos.isEmpty()) {
            System.out.println("No tiene bonos.");
        }
        for (BonoDescuento b : bonos) {
            String uso;
            if (b.isUsado()) {
                uso = "usado en la venta " + b.getVentaUso();
            } else {
                uso = "disponible";
            }
            System.out.println(b.getId() + " | " + b.getPorcentaje().movePointRight(2) + " % | torneo " + b.getTorneoId()
                    + " | " + uso);
        }
    }
}
