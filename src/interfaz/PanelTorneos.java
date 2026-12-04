package interfaz;

import gestores.GestorTorneos;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.competencias.*;
import modelo.deportes.NivelAcademia;
import modelo.partidos.*;
import modelo.torneos.*;

public class PanelTorneos extends PanelGestionDeportiva {

    private final GestorTorneos gestor = club.getTorneos();
    private final DefaultTableModel internos = crearModelo("ID", "Torneo", "Deporte", "Modalidad", "Inicio", "Estado",
            "Regulares libres", "Preferenciales libres");
    private final DefaultTableModel competencias = crearModelo("ID", "Competencia", "Deporte", "Categoría",
            "Temporada", "Formato");
    private final DefaultTableModel partidos = crearModelo("ID", "Tipo", "Deporte", "Inicio", "Instalación",
            "Marcador", "Estado");

    public PanelTorneos(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Torneos internos", vista(internos, participacion()));
        if (ventana.permite("69")) {
            pestanas.addTab("Cupos y clasificación", vista(internos, gestionarInternos()));
        }
        pestanas.addTab("Competencias", vista(competencias, gestionarCompetencias()));
        if (docente) {
            pestanas.addTab("Partidos y actas", vista(partidos, gestionarPartidos()));
        }
        add(pestanas, BorderLayout.CENTER);
    }

    private List<JButton> participacion() {
        List<JButton> botones = new ArrayList<>();
        var idHistorial = texto("ID de torneo");
        botones.add(consulta("Consultar historial", () -> {
            var h = gestor.consultarHistorial(sesion, idHistorial.leer());
            List<String> lineas = new ArrayList<>();
            lineas.add(h.nombre() + " · " + h.estado() + " · " + h.mensaje());
            if (h.ganadorId() != null) {
                lineas.add("Ganador: " + h.ganadorId());
            }
            h.participantes().forEach(p -> lineas.add(p.id() + " · " + p.nombre()));
            agregarResultados(lineas, h.posiciones(), h.encuentros());
            mostrarDetalle("Historial del torneo", lineas);
        }, idHistorial));
        botones.add(crearBoton("Mis bonos", () -> mostrarDetalle("Mis bonos", club.getBonos().consultarPropios(sesion)
                .stream().map(b -> b.getId() + " · Torneo " + b.getTorneoId() + " · " + b.getPorcentaje()
                        + " % · " + (b.isUsado() ? "Usado en " + b.getVentaUso() : "Disponible")).toList())));

        if (socio && !administrador) {
            var id = texto("ID de torneo");
            var companero = opcional("ID de compañero (dobles)");
            var equipo = opcional("ID de equipo (por equipos)");
            var cupo = opciones("Cupo", TipoCupo.values());
            botones.add(operacion("Inscribirme", () -> {
                var torneo = torneo(id.leer());
                return gestor.inscribirPropio(sesion, torneo.getId(),
                        torneo.getModalidad() == ModalidadTorneo.DOBLES ? companero.leer() : null,
                        torneo.getModalidad() == ModalidadTorneo.EQUIPOS ? equipo.leer() : null, cupo.leer());
            }, id, companero, equipo, cupo));
            var retiro = texto("ID de torneo");
            botones.add(operacion("Retirarme", () -> gestor.retirarPropio(sesion, retiro.leer()), retiro));
        }
        if (docente) {
            var id = texto("ID de torneo");
            var formato = opciones("Formato", "Todos contra todos", "Eliminación");
            botones.add(operacion("Iniciar encuentros", () -> gestor.iniciarCompetencia(sesion, id.leer(),
                    formato.leer().equals("Eliminación")), id, formato));

            var resultado = texto("ID de torneo");
            var encuentro = texto("ID de encuentro");
            var local = entero("Marcador local");
            var visitante = entero("Marcador visitante");
            var ganador = opcional("ID del ganador del desempate (opcional)");
            botones.add(operacion("Registrar resultado interno", () -> gestor.registrarResultado(sesion,
                    resultado.leer(), encuentro.leer(), local.leer(), visitante.leer(), ganador.leer()),
                    resultado, encuentro, local, visitante, ganador));

            var finalizado = texto("ID de torneo");
            botones.add(operacion("Finalizar torneo", () -> gestor.finalizar(sesion, finalizado.leer()), finalizado));
        }
        return botones;
    }

    private List<JButton> gestionarInternos() {
        var id = texto("ID de torneo");
        var nombre = texto("Nombre");
        var deporte = deporte(false, false);
        var categoria = opciones("Categoría (deportes colectivos)", "Sub-13", "Sub-15", "Sub-17", "Mayores");
        var nivel = opciones("Nivel (deportes individuales)", NivelAcademia.values());
        var modalidad = opciones("Modalidad (deportes individuales)", ModalidadTorneo.SENCILLOS, ModalidadTorneo.DOBLES);
        var cupos = entero("Cupos totales");
        var inicio = momento("Inicio");
        var liberar = opcional("Liberación (AAAA-MM-DDTHH:MM, vacío desde ahora)");
        var tipo = opciones("Tipo", TipoTorneo.values());
        var tarifa = importe("Tarifa (torneo competitivo)");
        JButton crear = operacion("Crear torneo", () -> {
            String disciplina = deporte.leer();
            boolean colectivo = club.buscarDeporte(disciplina).isColectivo();
            String liberacion = liberar.leer();
            BigDecimal importe = tipo.leer() == TipoTorneo.COMPETITIVO ? tarifa.leer() : BigDecimal.ZERO;
            exigir(importe != null, "Completa la tarifa de inscripción.");
            return gestor.crear(sesion, id.leer(), nombre.leer(), disciplina, colectivo ? categoria.leer() : null,
                    colectivo ? null : nivel.leer(), colectivo ? ModalidadTorneo.EQUIPOS : modalidad.leer(), cupos.leer(),
                    inicio.leer(), liberacion == null ? null : LocalDateTime.parse(liberacion), tipo.leer(), importe);
        }, id, nombre, deporte, categoria, nivel, modalidad, cupos, inicio, liberar, tipo, tarifa);

        var detalle = texto("ID de torneo");
        JButton consultar = consulta("Ver cupos y participantes", () -> detalleInterno(torneo(detalle.leer())), detalle);

        var idLiberar = texto("ID de torneo");
        JButton liberarCupos = operacion("Liberar preferenciales",
                () -> gestor.liberarPreferenciales(sesion, idLiberar.leer()), idLiberar);

        var idInscribir = texto("ID de torneo");
        var participantes = opcional("IDs de jugadores (separados por coma)");
        var equipo = opcional("ID de equipo (solo por equipos)");
        var cupo = opciones("Cupo", TipoCupo.values());
        JButton inscribir = operacion("Registrar inscripción", () -> {
            var t = torneo(idInscribir.leer());
            if (t.getModalidad() == ModalidadTorneo.EQUIPOS) {
                return gestor.inscribir(sesion, t.getId(), null, equipo.leer(), cupo.leer());
            }
            String ids = participantes.leer();
            exigir(ids != null, "Completa los IDs de jugadores.");
            return gestor.inscribir(sesion, t.getId(), separarIds(ids), null, cupo.leer());
        }, idInscribir, participantes, equipo, cupo);

        var idEmpleado = texto("ID de torneo");
        var empleado = texto("ID de empleado");
        JButton inscribirEmpleado = operacion("Inscribir empleado", () -> gestor.inscribirEmpleado(sesion,
                idEmpleado.leer(), List.of(empleado.leer()), null, TipoCupo.REGULAR), idEmpleado, empleado);

        var idRetiro = texto("ID de torneo");
        var participante = texto("ID del participante inscrito");
        JButton retirar = operacion("Retirar inscripción",
                () -> gestor.retirar(sesion, idRetiro.leer(), participante.leer()), idRetiro, participante);

        var idSencillos = texto("ID de torneo de sencillos");
        JButton sencillos = operacion("Clasificar por ranking individual",
                () -> gestor.clasificarJugadores(sesion, idSencillos.leer()), idSencillos);

        var idDobles = texto("ID de torneo de dobles");
        var parejas = texto("Parejas (J1,J2;J3,J4)");
        JButton dobles = operacion("Clasificar parejas", () -> gestor.clasificarParejas(sesion, idDobles.leer(),
                Arrays.stream(parejas.leer().split(";", -1)).map(PanelTorneos::separarIds).toList()),
                idDobles, parejas);

        var idColectivo = texto("ID de torneo por equipos");
        var criterio = texto("Criterio y origen del desempeño");
        var puntaje = texto("Puntajes (EQ1=20,EQ2=15)");
        JButton colectivos = operacion("Clasificar equipos", () -> gestor.clasificarEquipos(sesion, idColectivo.leer(),
                criterio.leer(), puntajes(puntaje.leer())), idColectivo, criterio, puntaje);

        var idExterno = texto("ID de torneo");
        var puntajeExterno = texto("Puntajes (ID1=20,ID2=15)");
        JButton externos = operacion("Clasificar participantes externos", () -> gestor.clasificarParticipantesExternos(
                sesion, idExterno.leer(), puntajes(puntajeExterno.leer())), idExterno, puntajeExterno);
        return List.of(crear, consultar, liberarCupos, inscribir, inscribirEmpleado, retirar, sencillos, dobles,
                colectivos, externos);
    }

    private void detalleInterno(TorneoInterno torneo) {
        var cupos = torneo.getDisponibilidad();
        List<String> lineas = new ArrayList<>();
        lineas.add(torneo.getNombre() + " · " + torneo.getTipo() + " · Tarifa " + torneo.getTarifa());
        lineas.add("Regulares ocupados: " + cupos.regularesOcupados() + " / " + cupos.regulares());
        lineas.add("Preferenciales ocupados: " + cupos.preferencialesOcupados() + " / " + cupos.preferenciales());
        lineas.add("Liberación desde " + torneo.getFechaLiberacion()
                + (torneo.estanPreferencialesLiberados() ? " · Aplicada" : " · Pendiente"));
        lineas.add("Criterio: " + torneo.getCriterio());
        lineas.add("Elegibles: " + torneo.getElegiblesPreferenciales().stream().map(CandidatoTorneo::id).toList());
        torneo.getClasificacion().forEach(c -> lineas.add(c.id() + " · " + c.nombre() + " · " + c.puntaje()));
        torneo.getInscripciones().forEach(i -> lineas.add(i.participante().id() + " · " + i.cupo()
                + (i.activa() ? " · Inscrito" : " · Retirado")));
        mostrarDetalle("Cupos y participantes", lineas);
    }

    private TorneoInterno torneo(String id) {
        TorneoInterno torneo = gestor.buscar(id);
        exigir(torneo != null, "El torneo no existe.");
        return torneo;
    }

    private List<JButton> gestionarCompetencias() {
        var deportivo = club.getDeportivo();
        List<JButton> botones = new ArrayList<>();
        var idConsultar = texto("ID de competencia");
        var grupo = opcional("Nombre de grupo (opcional)");
        botones.add(consulta("Consultar posiciones y cruces", () -> {
            String id = idConsultar.leer();
            List<String> lineas = new ArrayList<>();
            agregarResultados(lineas, deportivo.tabla(sesion, id, grupo.leer()), deportivo.encuentros(sesion, id));
            if (club.getCompetencias().buscarCompetencia(id).getFormato() instanceof FormatoFases fases) {
                lineas.add("Ronda: " + fases.getRonda());
                if (fases.getCampeon() != null) {
                    lineas.add("Campeón: " + fases.getCampeon());
                }
            }
            mostrarDetalle("Posiciones y cruces", lineas);
        }, idConsultar, grupo));

        if (docente) {
            var competencia = texto("ID de competencia");
            var equipo = texto("ID de equipo");
            var jugadores = identificadores("IDs de jugadores");
            var tipo = opciones("Operación", "Registrar", "Actualizar");
            botones.add(operacion("Gestionar nómina", () -> tipo.leer().equals("Registrar")
                    ? operaciones.registrarNomina(sesion, competencia.leer(), equipo.leer(), jugadores.leer())
                    : deportivo.actualizarNomina(sesion, competencia.leer(), equipo.leer(), jugadores.leer()),
                    competencia, equipo, jugadores, tipo));

            var co = texto("ID de competencia");
            var id = texto("ID de encuentro");
            var local = texto("ID del participante local");
            var visitante = texto("ID del participante visitante");
            botones.add(operacion("Registrar encuentro", () -> deportivo.registrarEncuentro(sesion, co.leer(), id.leer(),
                    local.leer(), visitante.leer()), co, id, local, visitante));

            var coResultado = texto("ID de competencia");
            var resultado = texto("ID de encuentro");
            var puntosLocal = entero("Marcador local");
            var puntosVisitante = entero("Marcador visitante");
            var desempate = opcional("ID del ganador del desempate (opcional)");
            botones.add(operacion("Registrar resultado externo", () -> deportivo.resultadoExterno(sesion,
                    coResultado.leer(), resultado.leer(), puntosLocal.leer(), puntosVisitante.leer(), desempate.leer()),
                    coResultado, resultado, puntosLocal, puntosVisitante, desempate));

            var fase = texto("ID de competencia");
            botones.add(operacion("Avanzar fase", () -> deportivo.avanzar(sesion, fase.leer()), fase));
            var eliminacion = texto("ID de partido oficial");
            var ganador = texto("ID del ganador");
            botones.add(operacion("Definir desempate eliminatorio", () -> deportivo.definirDesempate(sesion,
                    eliminacion.leer(), ganador.leer()), eliminacion, ganador));
        }
        if (administrador) {
            agregarAccionesAdministrativas(botones);
        }
        return botones;
    }

    private void agregarAccionesAdministrativas(List<JButton> botones) {
        var deportivo = club.getDeportivo();
        var id = texto("ID de competencia");
        var nombre = texto("Nombre");
        var organizador = texto("Organizador");
        var temporada = entero("Temporada (año)");
        var deporte = deporte(false, false);
        var categoria = texto("Categoría");
        var formato = opciones("Formato", "Liga", "Fases");
        var sets = opciones("Sets para ganar (voleibol)", 2, 3);
        botones.add(operacion("Registrar competencia", () -> {
            var disciplina = club.buscarDeporte(deporte.leer());
            var competencia = new Competencia(id.leer(), nombre.leer(), organizador.leer(), temporada.leer(),
                    disciplina, categoria.leer(), formato.leer().equals("Liga") ? new FormatoLiga() : new FormatoFases());
            if (disciplina.es("VOLEIBOL")) {
                exigir(competencia.configurarSetsParaGanar(sets.leer()), "Formato de sets inválido.");
            }
            return operaciones.registrarCompetencia(sesion, competencia);
        }, id, nombre, organizador, temporada, deporte, categoria, formato, sets));

        var coExterno = texto("ID de competencia");
        var externo = texto("ID de participante");
        var nombreExterno = texto("Nombre o institución");
        botones.add(operacion("Registrar participante externo", () -> deportivo.registrarExterno(sesion,
                coExterno.leer(), externo.leer(), nombreExterno.leer()), coExterno, externo, nombreExterno));

        var coGrupos = texto("ID de competencia");
        var grupo = texto("Grupos (A=ID1,ID2;B=ID3,ID4)");
        var clasificados = entero("Clasificados por grupo");
        botones.add(operacion("Configurar grupos", () -> deportivo.configurarGrupos(sesion, coGrupos.leer(),
                grupos(grupo.leer()), clasificados.leer()), coGrupos, grupo, clasificados));

        var coEstado = texto("ID de competencia");
        var participante = texto("ID de participante");
        var activo = opciones("Estado", "Activo", "Retirado");
        botones.add(operacion("Cambiar estado del participante", () -> deportivo.estadoParticipante(sesion,
                coEstado.leer(), participante.leer(), activo.leer().equals("Activo")), coEstado, participante, activo));

        var coVictoria = texto("ID de competencia");
        var encuentro = texto("ID de encuentro");
        var ganador = texto("ID del ganador");
        botones.add(operacion("Registrar victoria administrativa", () -> deportivo.victoriaAdministrativa(sesion,
                coVictoria.leer(), encuentro.leer(), ganador.leer()), coVictoria, encuentro, ganador));

        var coPuntos = texto("ID de competencia");
        var victoria = entero("Puntos por victoria");
        var empate = entero("Puntos por empate");
        var derrota = entero("Puntos por derrota");
        var decisivo = siNo("Ajustar 3/0 directo y 2/1 en set decisivo (voleibol)", false);
        var setsPuntos = opciones("Sets para ganar", 2, 3);
        botones.add(operacion("Configurar puntuación", () -> deportivo.configurarPuntuacion(sesion, coPuntos.leer(),
                new ReglasPuntuacion(victoria.leer(), empate.leer(), derrota.leer(), decisivo.leer()), setsPuntos.leer()),
                coPuntos, victoria, empate, derrota, decisivo, setsPuntos));
    }

    private static Map<String, List<String>> grupos(String entrada) {
        Map<String, List<String>> grupos = new LinkedHashMap<>();
        for (String dato : entrada.split(";", -1)) {
            String[] par = dato.split("=", -1);
            exigir(par.length == 2 && !par[0].isBlank(), "Usa el formato A=ID1,ID2;B=ID3,ID4.");
            exigir(grupos.putIfAbsent(par[0].trim(), separarIds(par[1])) == null, "Hay un grupo repetido.");
        }
        exigir(grupos.size() <= 100, "Usa un máximo de 100 grupos.");
        return grupos;
    }

    private static Map<String, Double> puntajes(String entrada) {
        Map<String, Double> puntajes = new LinkedHashMap<>();
        for (String dato : entrada.split(",", -1)) {
            String[] par = dato.split("=", -1);
            exigir(par.length == 2 && !par[0].isBlank(), "Usa el formato ID1=20,ID2=15.");
            double puntaje = Double.parseDouble(par[1].trim());
            exigir(Double.isFinite(puntaje), "Escribe un puntaje finito por participante.");
            exigir(puntajes.putIfAbsent(par[0].trim(), puntaje) == null, "Hay un ID de participante repetido.");
        }
        return puntajes;
    }

    private static void agregarResultados(List<String> lineas, List<FormatoLiga.Fila> tabla,
            List<EncuentroTorneo> encuentros) {
        for (var f : tabla) {
            lineas.add(f.nombre() + " (" + f.participanteId() + ") · " + f.puntos() + " pts · "
                    + f.jugados() + " PJ · " + f.ganados() + " PG · " + f.empatados() + " PE · " + f.perdidos()
                    + " PP · Diferencia " + f.diferencia());
        }
        for (var e : encuentros) {
            lineas.add(e.id() + " · " + e.fase() + " " + e.grupo() + " · " + e.localId() + " vs " + e.visitanteId()
                    + " · " + (e.completo() ? e.local() + "–" + e.visitante() : "Pendiente"));
        }
    }

    private List<JButton> gestionarPartidos() {
        List<JButton> botones = new ArrayList<>();
        botones.add(programarInterno());
        botones.add(programarOficial());

        var idResultado = texto("ID de partido");
        var local = entero("Marcador local");
        var visitante = entero("Marcador visitante");
        botones.add(operacion("Registrar resultado", () -> operaciones.registrarResultado(sesion, idResultado.leer(),
                local.leer(), visitante.leer()), idResultado, local, visitante));

        var idLiga = texto("ID de partido oficial");
        botones.add(operacion("Integrar resultado a la liga", () -> operaciones.procesarTablaLiga(sesion, idLiga.leer()),
                idLiga));

        var idMetrica = texto("ID de partido");
        var jugador = texto("ID de jugador");
        var tipo = opciones("Métrica", TipoEstadistica.values());
        var valor = entero("Valor");
        botones.add(operacion("Registrar métrica", () -> operaciones.registrarMetrica(sesion, idMetrica.leer(),
                jugador.leer(), tipo.leer(), valor.leer()), idMetrica, jugador, tipo, valor));

        var idTarjeta = texto("ID de partido");
        var sancionado = texto("ID de jugador");
        var tarjeta = opciones("Tarjeta", TipoTarjeta.values());
        botones.add(operacion("Registrar tarjeta", () -> operaciones.registrarTarjeta(sesion, idTarjeta.leer(),
                sancionado.leer(), tarjeta.leer()), idTarjeta, sancionado, tarjeta));

        var partido = texto("ID de partido");
        var equipo = texto("ID de equipo del club");
        botones.add(consulta("Consultar jugadores habilitados", () -> {
            var d = club.getHabilitacion().consultar(sesion, partido.leer(), equipo.leer());
            List<String> lineas = new ArrayList<>();
            lineas.add("Habilitados: " + d.cantidad() + " · Mínimo: " + d.minimo()
                    + " · Puede jugar: " + (d.puedeJugar() ? "sí" : "no"));
            d.habilitados().forEach(j -> lineas.add(j.getId() + " · " + j.getNombre()));
            d.excluidos().forEach(j -> lineas.add(j.jugadorId() + " · " + j.nombre() + " · " + j.motivo()));
            mostrarDetalle("Jugadores habilitados", lineas);
        }, partido, equipo));

        var partidoAlinear = texto("ID de partido");
        var equipoAlinear = texto("ID de equipo del club");
        var alineacion = identificadores("IDs de jugadores");
        botones.add(operacion("Confirmar alineación", () -> operaciones.alinear(sesion, partidoAlinear.leer(),
                equipoAlinear.leer(), alineacion.leer()), partidoAlinear, equipoAlinear, alineacion));

        var acta = texto("ID de partido");
        botones.add(operacion("Cerrar acta", () -> operaciones.cerrarActa(sesion, acta.leer()), acta));
        var cancelar = texto("ID de partido");
        botones.add(operacion("Cancelar partido", () -> operaciones.cancelarPartido(sesion, cancelar.leer()), cancelar));

        botones.add(crearBoton("Historial disciplinario", () -> {
            List<String> lineas = new ArrayList<>();
            club.getHabilitacion().getSuspensiones().forEach(s -> lineas.add(s.jugadorId() + " · " + s.ambito()
                    + " · Origen: " + s.partidoOrigenId() + " · "
                    + (s.partidoCumplimientoId() == null ? "Pendiente" : "Cumplida en " + s.partidoCumplimientoId())));
            club.getHabilitacion().getAmarillas().forEach((clave, cantidad) -> lineas.add(clave.jugadorId() + " · "
                    + clave.ambito() + " · Amarillas acumuladas: " + cantidad));
            mostrarDetalle("Historial disciplinario", lineas);
        }));
        return botones;
    }

    private JButton programarInterno() {
        var id = texto("ID de partido");
        var inicio = momento("Inicio");
        var deporte = deporte(true, false);
        var local = texto("ID del equipo local");
        var visitante = texto("ID del equipo visitante");
        var cancha = opcional("ID de instalación (vacío si es externa)");
        var minutos = entero("Duración en minutos");
        var sets = opciones("Sets para ganar (voleibol)", 2, 3);
        return operacion("Programar partido entre equipos del club", () -> {
            var equipoLocal = club.getEquipos().buscarEquipo(local.leer());
            var equipoVisitante = club.getEquipos().buscarEquipo(visitante.leer());
            exigir(equipoLocal != null && equipoVisitante != null, "Verifica los IDs de los equipos.");
            var disciplina = club.buscarDeporte(deporte.leer());
            PartidoInterno partido = new PartidoInterno(id.leer(), inicio.leer(), disciplina, equipoLocal, equipoVisitante);
            if (disciplina.es("VOLEIBOL")) {
                exigir(partido.configurarSetsParaGanar(sets.leer()), "Formato de sets inválido.");
            }
            ocupar(partido, cancha.leer(), minutos.leer());
            return operaciones.registrarPartido(sesion, partido);
        }, id, inicio, deporte, local, visitante, cancha, minutos, sets);
    }

    private JButton programarOficial() {
        var id = texto("ID de partido");
        var inicio = momento("Inicio");
        var competencia = texto("ID de competencia");
        var equipo = texto("ID del equipo del club");
        var rival = texto("ID del participante rival");
        var encuentro = texto("ID de encuentro");
        var escenario = texto("Escenario");
        var cancha = opcional("ID de instalación (vacío si es externa)");
        var minutos = entero("Duración en minutos");
        return operacion("Programar partido oficial", () -> {
            var torneo = club.getCompetencias().buscarCompetencia(competencia.leer());
            var equipoClub = club.getEquipos().buscarEquipo(equipo.leer());
            exigir(torneo != null && torneo.getFormato() instanceof FormatoLiga && equipoClub != null,
                    "Verifica la competencia y el equipo del club.");
            var participante = ((FormatoLiga) torneo.getFormato()).buscarParticipante(rival.leer());
            exigir(participante != null, "Registra primero al participante rival.");
            var rivalClub = participante.equipoClubId() == null ? null
                    : club.getEquipos().buscarEquipo(participante.equipoClubId());
            var partido = new PartidoCompetencia(id.leer(), inicio.leer(), torneo.getDeporte(), torneo, equipoClub,
                    participante.nombre(), escenario.leer());
            exigir(partido.vincularEncuentro(encuentro.leer(), participante.id(), participante.nombre(), rivalClub),
                    "El rival o el encuentro son incompatibles.");
            ocupar(partido, cancha.leer(), minutos.leer());
            return operaciones.registrarPartido(sesion, partido);
        }, id, inicio, competencia, equipo, rival, encuentro, escenario, cancha, minutos);
    }

    private void ocupar(Partido partido, String id, int minutos) {
        var instalacion = id == null ? null : club.getReservas().buscarInstalacion(id);
        exigir(id == null || instalacion != null, "La instalación no existe.");
        exigir(partido.configurarOcupacion(instalacion, minutos), "La duración o instalación son inválidas.");
    }

    @Override
    public void actualizar() {
        internos.setRowCount(0);
        var ahora = LocalDateTime.now(club.getReloj());
        gestor.consultarDisponibles(sesion).forEach(t -> {
            var cupos = t.getDisponibilidad();
            internos.addRow(new Object[] {t.getId(), t.getNombre(), t.getDeporte().getNombre(), t.getModalidad(),
                    t.getInicio(), t.estado(ahora), cupos.regularesDisponibles(), cupos.preferencialesDisponibles()});
        });
        competencias.setRowCount(0);
        club.getCompetencias().getCompetencias().forEach(c -> competencias.addRow(new Object[] {c.getId(), c.getNombre(),
                c.getDeporte().getNombre(), c.getCategoria(), c.getTemporada(),
                c.getFormato() instanceof FormatoFases ? "Fases" : "Liga"}));
        if (docente) {
            partidos.setRowCount(0);
            club.getPartidos().getPartidos().forEach(p -> partidos.addRow(new Object[] {p.getId(),
                    tipoPartido(p), p.getDeporte().getNombre(), p.getInicio(),
                    p.getInstalacion() == null ? "Externa" : p.getInstalacion().getNombre(), marcador(p),
                    p.estaCancelado() ? "Cancelado" : p.estaCerrado() ? "Acta cerrada" : "Abierto"}));
        }
    }

    private static String tipoPartido(Partido partido) {
        return switch (partido) {
            case PartidoAcademia academia -> "Academia";
            case PartidoCompetencia competencia -> "Oficial";
            default -> "Entre equipos del club";
        };
    }

    private static String marcador(Partido partido) {
        if (!partido.tieneResultado()) {
            return "Pendiente";
        }
        return switch (partido) {
            case PartidoAcademia p -> p.getMarcadorA() + "–" + p.getMarcadorB();
            case PartidoCompetencia p -> p.getMarcadorClub() + "–" + p.getMarcadorRival();
            case PartidoInterno p -> p.getMarcadorLocal() + "–" + p.getMarcadorVisitante();
            default -> "Registrado";
        };
    }
}
