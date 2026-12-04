package interfaz;

import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.deportes.Equipo;
import modelo.entrenamientos.Entrenamiento;
import modelo.entrenamientos.EstadoAsistencia;
import modelo.partidos.TipoEstadistica;

public class PanelDeportes extends PanelGestionDeportiva {

    private final DefaultTableModel equipos = crearModelo("ID", "Equipo", "Deporte", "Categoría", "Inscritos", "Estado");
    private final DefaultTableModel entrenamientos = crearModelo("ID", "Inicio", "Instalación", "Equipo / Grupo",
            "Entrenador", "Estado");
    private final DefaultTableModel acumulados = crearModelo("ID", "Jugador", "Deporte", "Partidos", "Valor", "Métricas");
    private Runnable refrescarAcumulados;

    public PanelDeportes(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Equipos", vista(equipos, accionesEquipos()));
        pestanas.addTab(ventana.permite("34") ? "Entrenamientos" : "Mis entrenamientos",
                vista(entrenamientos, accionesEntrenamientos()));
        pestanas.addTab("Reportes", vista(acumulados, accionesReportes()));
        add(pestanas, BorderLayout.CENTER);
    }

    private List<JButton> accionesEquipos() {
        List<JButton> botones = new ArrayList<>();
        if (ventana.permite("31")) {
            var id = texto("ID de equipo");
            var nombre = texto("Nombre");
            var deporte = deporte(true, false);
            var categoria = opciones("Categoría", "Sub-13", "Sub-15", "Sub-17", "Mayores");
            var cupo = entero("Cupo máximo");
            botones.add(operacion("Registrar equipo", () -> operaciones.registrarEquipo(sesion,
                    new Equipo(id.leer(), nombre.leer(), club.buscarDeporte(deporte.leer()), categoria.leer(),
                            cupo.leer())), id, nombre, deporte, categoria, cupo));
        }

        if (ventana.permite("33")) {
            var jugador = usuario("ID de jugador", docente);
            var equipo = texto("ID de equipo");
            var posicion = texto("Posición");
            var dorsal = entero("Dorsal");
            botones.add(operacion(docente ? "Inscribir jugador" : "Inscribirme", () -> operaciones.inscribir(sesion,
                    jugador.leer(), equipo.leer(), posicion.leer(), dorsal.leer()), jugador, equipo, posicion, dorsal));
        }
        if (ventana.permite("62")) {
            var jugador = usuario("ID de jugador", docente);
            var equipo = texto("ID de equipo");
            var motivo = texto("Motivo");
            botones.add(operacion(docente ? "Retirar jugador" : "Retirarme", () -> operaciones.retirarJugador(sesion,
                    jugador.leer(), equipo.leer(), motivo.leer()), jugador, equipo, motivo));
        }
        if (ventana.permite("63")) {
            var id = texto("ID de equipo");
            var activo = opciones("Estado", "Activo", "Inactivo");
            botones.add(operacion("Cambiar estado de equipo", () -> operaciones.cambiarEstadoEquipo(sesion, id.leer(),
                    activo.leer().equals("Activo")), id, activo));
        }
        return botones;
    }

    private List<JButton> accionesEntrenamientos() {
        List<JButton> botones = new ArrayList<>();
        if (ventana.permite("34")) {
            var id = texto("ID de entrenamiento");
            var equipo = texto("ID de equipo");
            var instalacion = texto("ID de instalación");
            var entrenador = usuario("ID de entrenador", administrador);
            var inicio = momento("Inicio");
            var minutos = entero("Duración en minutos");
            botones.add(operacion("Programar entrenamiento", () -> {
                Equipo seleccionado = club.getEquipos().buscarEquipo(equipo.leer());
                exigir(seleccionado != null, "El equipo no existe.");
                return operaciones.registrarEntrenamiento(sesion, new Entrenamiento(id.leer(), inicio.leer(),
                        minutos.leer(), club.getVentas().buscarEmpleadoPorCodigo("EMP-" + entrenador.leer()),
                        club.getReservas().buscarInstalacion(instalacion.leer()), seleccionado));
            }, id, equipo, instalacion, entrenador, inicio, minutos));
        }
        if (ventana.permite("36")) {
            var id = texto("ID de entrenamiento");
            var jugador = texto("ID de jugador");
            botones.add(operacion("Convocar jugador", () -> operaciones.convocar(sesion, id.leer(), jugador.leer()),
                    id, jugador));
        }
        if (ventana.permite("37")) {
            var id = texto("ID de entrenamiento");
            var jugador = texto("ID de jugador");
            var estado = opciones("Asistencia", EstadoAsistencia.values());
            var nota = opcional("Nota de 1 a 5 (opcional)");
            var comentario = opcional("Comentario (opcional)");
            botones.add(operacion("Registrar asistencia y evaluación", () -> {
                String valor = nota.leer();
                Double calificacion = valor == null ? null : Double.valueOf(valor);
                exigir(calificacion == null || Double.isFinite(calificacion), "Escribe una nota válida.");
                String observacion = comentario.leer();
                return operaciones.registrarAsistencia(sesion, id.leer(), jugador.leer(), estado.leer(), calificacion,
                        observacion == null ? "" : observacion);
            }, id, jugador, estado, nota, comentario));
        }
        return botones;
    }

    private List<JButton> accionesReportes() {
        List<JButton> botones = new ArrayList<>();
        if (ventana.permite("38")) {
            var jugador = texto("ID de jugador");
            var deporte = deporte(false, false);
            var valor = decimal("Nuevo ranking");
            var fecha = fecha("Fecha");
            var referencia = texto("Referencia única");
            botones.add(operacion("Registrar cambio de ranking", () -> operaciones.actualizarRanking(sesion,
                    jugador.leer(), deporte.leer(), valor.leer(), fecha.leer(), referencia.leer()),
                    jugador, deporte, valor, fecha, referencia));
        }
        if (ventana.permite("39")) {
            botones.add(consultarReportes());
        }
        if (ventana.permite("68")) {
            var deporte = opcional("ID de deporte (vacío para todos)");
            var competencia = opcional("ID de competencia (vacío para todas)");
            var metrica = opciones("Métrica", TipoEstadistica.values());
            var inicio = fecha("Desde");
            var fin = fecha("Hasta");
            botones.add(consulta("Consultar estadísticas acumuladas", () -> {
                String disciplina = deporte.leer();
                String torneo = competencia.leer();
                var tipo = metrica.leer();
                var desde = inicio.leer();
                var hasta = fin.leer();
                mostrarAcumulados(disciplina, torneo, tipo, desde, hasta);
                refrescarAcumulados = () -> mostrarAcumulados(disciplina, torneo, tipo, desde, hasta);
                ventana.mostrarMensaje(acumulados.getRowCount() + " registros de estadísticas.");
            }, deporte, competencia, metrica, inicio, fin));
        }
        return botones;
    }

    private JButton consultarReportes() {
        var inicio = fecha("Desde");
        var fin = fecha("Hasta");
        if (!docente) {
            return crearBoton("Mi historial deportivo", () -> {
                var jugador = club.buscarJugador(sesion.getUsuarioId());
                exigir(jugador != null, "Tu perfil no tiene ficha de jugador.");
                List<String> lineas = new ArrayList<>();
                lineas.add("Rankings por disciplina: " + jugador.getRankingsPorDisciplina());
                jugador.getMovimientosRanking().forEach(m -> lineas.add(m.toString()));
                club.getReportes().consultarEstadisticasJugador(jugador.getId(), LocalDate.MIN, LocalDate.MAX)
                        .forEach(e -> lineas.add(e.toString()));
                mostrarDetalle("Mi historial deportivo", lineas);
            });
        }
        if (administrador) {
            return consulta("Consultar resultados y finanzas", () -> {
                var desde = inicio.leer();
                var hasta = fin.leer();
                var resumen = operaciones.consultarFinanzas(sesion, null, desde, hasta);
                List<String> lineas = new ArrayList<>();
                lineas.add("Ingresos sin propinas: " + resumen.ingresoSinPropinas());
                lineas.add(resumen.toString());
                club.getDeportes().forEach(d -> club.getReportes().consultarResultados(d.getId(), desde, hasta)
                        .forEach(r -> lineas.add(r.toString())));
                mostrarDetalle("Resultados y finanzas", lineas);
            }, inicio, fin);
        }
        var equipo = texto("ID de equipo");
        return consulta("Consultar reportes de equipo", () -> {
            Equipo seleccionado = club.getEquipos().buscarEquipo(equipo.leer());
            exigir(seleccionado != null, "El equipo no existe.");
            var desde = inicio.leer();
            var hasta = fin.leer();
            List<String> lineas = new ArrayList<>();
            club.getReportes().consultarDetalleAsistencia(seleccionado.getId(), desde, hasta)
                    .forEach(a -> lineas.add(a.toString()));
            club.getReportes().consultarEvolucion(null, desde, hasta).forEach(e -> lineas.add(e.toString()));
            club.getReportes().consultarResultados(seleccionado.getDeporte().getId(), desde, hasta)
                    .forEach(r -> lineas.add(r.toString()));
            seleccionado.getInscripciones().forEach(i -> club.getReportes()
                    .consultarEstadisticasJugador(i.getJugador().getId(), desde, hasta)
                    .forEach(e -> lineas.add(e.toString())));
            mostrarDetalle("Reportes de equipo", lineas);
        }, equipo, inicio, fin);
    }

    private void mostrarAcumulados(String deporte, String competencia, TipoEstadistica tipo, LocalDate desde,
            LocalDate hasta) {
        var filas = club.getDeportivo().clasificacion(sesion, deporte, competencia, tipo, desde, hasta);
        acumulados.setRowCount(0);
        filas.forEach(f -> acumulados.addRow(new Object[] {f.jugadorId(), f.nombre(), f.deporte(), f.partidos(),
                f.metricas().getOrDefault(tipo, 0), f.metricas()}));
    }

    @Override
    public void actualizar() {
        equipos.setRowCount(0);
        club.getEquipos().getEquipos().forEach(e -> equipos.addRow(new Object[] {e.getId(), e.getNombre(),
                e.getDeporte().getNombre(), e.getCategoria(), e.getCantidadInscritos() + " / " + e.getCupoMaximo(),
                e.estaActivo() ? "Activo" : "Inactivo"}));
        entrenamientos.setRowCount(0);
        String usuario = sesion.getUsuarioId();
        for (var e : club.getEntrenamientos().getEntrenamientos()) {
            boolean visible = administrador || (docente && e.getEntrenador().getId().equals(usuario))
                    || e.getConvocados().stream().anyMatch(j -> j.getId().equals(usuario));
            if (visible) {
                entrenamientos.addRow(new Object[] {e.getId(), e.getInicio(), e.getInstalacion().getNombre(),
                        e.getEquipo() == null ? "Academia" : e.getEquipo().getNombre(), e.getEntrenador().getId(),
                        e.estaCancelada() ? "Cancelado" : "Programado"});
            }
        }
        if (refrescarAcumulados != null) {
            refrescarAcumulados.run();
        }
    }
}
