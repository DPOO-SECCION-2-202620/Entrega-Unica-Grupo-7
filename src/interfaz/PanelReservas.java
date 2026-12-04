package interfaz;

import aplicacion.ResultadoOperacion;
import gestores.GestorAcceso.Perfil;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.reservas.ActividadAgenda;
import modelo.reservas.Instalacion;

public class PanelReservas extends PanelGestionDeportiva {

    private final DefaultTableModel instalaciones = crearModelo("ID", "Instalación", "Deporte", "Capacidad", "Techada");
    private final DefaultTableModel reservas = crearModelo("ID", "Socio", "Instalación", "Inicio", "Fin", "Modalidad",
            "Estado");
    private final DefaultTableModel agenda = crearModelo("Tipo", "ID", "Instalación", "Inicio", "Fin", "Estado", "Cambios");
    private final DefaultTableModel disponibles = crearModelo("ID", "Instalación", "Deporte", "Capacidad");
    private final JLabel periodo = new JLabel("Consulta un periodo para ver la agenda.");
    private LocalDate desde;
    private LocalDate hasta;
    private Runnable restaurarDisponibilidad;

    public PanelReservas(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Instalaciones", vista(instalaciones, accionesInstalaciones()));
        if (ventana.permite("5", "6", "25", "26")) {
            pestanas.addTab(caja ? "Reservas" : "Mis reservas", vista(reservas, accionesReservas()));
        }
        if (ventana.permite("67")) {
            JPanel agendaPanel = vista(agenda, accionesAgenda());
            agendaPanel.add(periodo, BorderLayout.NORTH);
            pestanas.addTab("Agenda", agendaPanel);
            if (caja || socio) {
                pestanas.addTab("Disponibilidad", vista(disponibles, List.of(consultarDisponibles())));
            }
        }
        add(pestanas, BorderLayout.CENTER);
    }

    private List<JButton> accionesInstalaciones() {
        if (!ventana.permite("3")) {
            return List.of();
        }
        var id = texto("ID de instalación");
        var nombre = texto("Nombre");
        var deporte = deporte(false, false);
        var capacidad = entero("Capacidad");
        var techada = siNo("Techada", false);
        return List.of(operacion("Registrar instalación", () -> {
            var disciplina = club.buscarDeporte(deporte.leer());
            int cupo = capacidad.leer();
            exigir(cupo > 0 && (disciplina.isColectivo()
                    || ((cupo == 2 || cupo == 4) && (!disciplina.es("PADEL") || cupo == 4))),
                    "La capacidad debe ser positiva. Los deportes individuales admiten 2 o 4 y pádel requiere 4.");
            return operaciones.registrarInstalacion(sesion,
                    new Instalacion(id.leer(), nombre.leer(), disciplina, cupo, techada.leer()));
        }, id, nombre, deporte, capacidad, techada));
    }

    private List<JButton> accionesReservas() {
        List<JButton> botones = new ArrayList<>();
        if (ventana.permite("5")) {
            var id = texto("ID de reserva");
            var jugador = usuario("ID de socio", caja);
            var instalacion = texto("ID de instalación");
            var inicio = momento("Inicio");
            var fin = momento("Fin");
            var modalidad = opciones("Modalidad", "Sencillos", "Dobles");
            botones.add(operacion(caja ? "Registrar reserva" : "Reservar", () -> operaciones.reservar(sesion, id.leer(),
                    jugador.leer(), instalacion.leer(), inicio.leer(), fin.leer(), cantidad(modalidad.leer()),
                    modalidad.leer()), id, jugador, instalacion, inicio, fin, modalidad));
        }
        boolean personal = club.getAcceso().tienePerfil(sesion, Perfil.EMPLEADO) || caja;
        if (ventana.permite("25")) {
            var id = texto("ID de reserva");
            var acompanante = opcional("ID de acompañante (vacío para el titular)");
            botones.add(operacion("Registrar ingreso", () -> {
                String persona = personal ? acompanante.leer() : null;
                boolean ingreso = persona == null ? club.getSeguridad().iniciarUso(sesion, id.leer())
                        : club.getSeguridad().iniciarUso(sesion, id.leer(), persona);
                return ingreso ? ResultadoOperacion.correcto("Ingreso registrado.")
                        : ResultadoOperacion.rechazo("Ingreso rechazado. Verifica horario, permisos y restricciones de la instalación.");
            }, personal ? new Campo<?>[] {id, acompanante} : new Campo<?>[] {id}));
        }
        if (ventana.permite("26")) {
            var usuario = usuario("ID del usuario que sale", personal);
            botones.add(operacion("Registrar salida", () -> club.getSeguridad().finalizarUso(sesion, usuario.leer())
                    ? ResultadoOperacion.correcto("Uso finalizado.")
                    : ResultadoOperacion.rechazo("Sin permiso o sin ingreso registrado."), usuario));
        }
        return botones;
    }

    private List<JButton> accionesAgenda() {
        List<JButton> botones = new ArrayList<>();
        var inicioPeriodo = fecha("Desde");
        var finPeriodo = fecha("Hasta");
        botones.add(consulta("Consultar agenda", () -> {
            var inicio = inicioPeriodo.leer();
            var fin = finPeriodo.leer();
            var actividades = club.getDeportivo().agenda(sesion, inicio, fin);
            desde = inicio;
            hasta = fin;
            mostrarAgenda(actividades);
        }, inicioPeriodo, finPeriodo));

        var tipo = opciones("Tipo de actividad", "Reserva", "Entrenamiento", "Partido");
        var id = texto("ID de actividad");
        var destino = opcional("ID de instalación (vacío para partido externo)");
        var inicio = momento("Nuevo inicio");
        var duracion = entero("Duración en minutos");
        var motivo = texto("Motivo");
        botones.add(operacion("Reprogramar actividad", () -> club.getDeportivo().reprogramar(sesion,
                actividad(tipo.leer(), id.leer()), destino.leer(), inicio.leer(), duracion.leer(), motivo.leer()),
                tipo, id, destino, inicio, duracion, motivo));

        var tipoCancelar = opciones("Tipo de actividad", "Reserva", "Entrenamiento", "Partido");
        var idCancelar = texto("ID de actividad");
        var motivoCancelar = texto("Motivo");
        botones.add(operacion("Cancelar actividad", () -> club.getDeportivo().cancelar(sesion,
                actividad(tipoCancelar.leer(), idCancelar.leer()), motivoCancelar.leer()),
                tipoCancelar, idCancelar, motivoCancelar));

        if (administrador) {
            var deporte = deporte(false, false);
            var maximo = entero("Máximo simultáneo");
            botones.add(operacion("Configurar máximo simultáneo",
                    () -> club.getAgenda().configurarMaximo(sesion, deporte.leer(), maximo.leer()), deporte, maximo));
        }
        return botones;
    }

    private ActividadAgenda actividad(String tipo, String id) {
        return switch (tipo) {
            case "Reserva" -> club.getReservas().buscarReserva(id);
            case "Entrenamiento" -> club.getEntrenamientos().buscarEntrenamiento(id);
            default -> club.getPartidos().buscarPartido(id);
        };
    }

    private JButton consultarDisponibles() {
        var jugador = usuario("ID de socio", caja);
        var deporte = deporte(false, false);
        var modalidad = opciones("Modalidad", "Sencillos", "Dobles");
        var inicio = momento("Inicio");
        var duracion = entero("Duración en minutos");
        return consulta("Buscar instalaciones disponibles", () -> {
            String id = jugador.leer();
            String disciplina = deporte.leer();
            String modo = modalidad.leer();
            var fecha = inicio.leer();
            int minutos = duracion.leer();
            exigir(minutos > 0, "La duración debe ser positiva.");
            restaurarDisponibilidad = () -> {
                disponibles.setRowCount(0);
                club.getDeportivo().disponibles(sesion, id, disciplina, fecha, fecha.plusMinutes(minutos),
                        cantidad(modo), modo).forEach(i -> disponibles.addRow(new Object[] {i.getId(), i.getNombre(),
                                i.getDeporte().getNombre(), i.getCapacidadMaxima()}));
            };
            restaurarDisponibilidad.run();
            ventana.mostrarMensaje(disponibles.getRowCount() + " instalaciones disponibles.");
        }, jugador, deporte, modalidad, inicio, duracion);
    }

    private static int cantidad(String modalidad) {
        return modalidad.equals("Dobles") ? 4 : 2;
    }

    private void mostrarAgenda(List<ActividadAgenda> actividades) {
        agenda.setRowCount(0);
        for (var a : actividades) {
            agenda.addRow(new Object[] {a.getClass().getSimpleName(), a.getId(),
                    a.getInstalacion() == null ? "Externa" : a.getInstalacion().getId(),
                    a.getInicio(), a.getFin(), a.estaCancelada() ? "Cancelada" : "Vigente", a.getCambiosAgenda().size()});
        }
        periodo.setText(desde + " a " + hasta + " · " + agenda.getRowCount() + " actividades");
    }

    @Override
    public void actualizar() {
        instalaciones.setRowCount(0);
        club.getReservas().getInstalaciones().forEach(i -> instalaciones.addRow(new Object[] {i.getId(), i.getNombre(),
                i.getDeporte().getNombre(), i.getCapacidadMaxima(), i.esTechada() ? "Sí" : "No"}));
        reservas.setRowCount(0);
        if (ventana.permite("6")) {
            operaciones.consultarReservas(sesion).forEach(r -> reservas.addRow(new Object[] {r.getId(),
                    r.getJugador().getNombre(), r.getInstalacion().getNombre(), r.getInicio(), r.getFin(),
                    r.getModalidad(), r.estaCancelada() ? "Cancelada" : "Vigente"}));
        }
        if (desde != null) {
            mostrarAgenda(club.getDeportivo().agenda(sesion, desde, hasta));
        }
        if (restaurarDisponibilidad != null) {
            restaurarDisponibilidad.run();
        }
    }
}
