package interfaz;

import gestores.GestorAcademias.Configuracion;
import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.deportes.Deporte;
import modelo.deportes.NivelAcademia;
import modelo.partidos.PartidoAcademia;

public class PanelAcademia extends PanelGestionDeportiva {

    private final DefaultTableModel inscripciones = crearModelo("ID", "Jugador", "Disciplina", "Nivel", "ELO", "Estado");
    private final DefaultTableModel partidos = crearModelo("ID", "Disciplina", "Inicio", "Instalación", "Estado");
    private final JComboBox<String> filtro = new JComboBox<>();

    public PanelAcademia(VentanaPrincipal ventana) {
        super(ventana);
        filtro.addItem("Todas");
        club.getDeportes().stream().filter(d -> !d.isColectivo()).map(Deporte::getId).forEach(filtro::addItem);
        filtro.addActionListener(e -> actualizar());
        JLabel etiqueta = new JLabel("Disciplina");
        etiqueta.setLabelFor(filtro);

        JPanel niveles = vista(inscripciones, accionesInscripciones());
        niveles.add(crearFila(etiqueta, filtro), BorderLayout.NORTH);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Inscripciones y niveles", niveles);
        pestanas.addTab("Partidos de academia", vista(partidos, accionesPartidos()));
        add(pestanas, BorderLayout.CENTER);
    }

    private List<JButton> accionesInscripciones() {
        List<JButton> botones = new ArrayList<>();
        var jugador = usuario("ID de jugador", docente);
        var disciplina = deporte(false, true);
        var nivel = opciones("Nivel", NivelAcademia.values());
        botones.add(operacion(docente ? "Inscribir jugador" : "Inscribirme", () -> club.getAcademias().inscribir(sesion,
                jugador.leer(), disciplina.leer(), docente ? nivel.leer() : NivelAcademia.PRINCIPIANTE),
                docente ? new Campo<?>[] {jugador, disciplina, nivel} : new Campo<?>[] {disciplina}));

        if (docente) {
            var jugadorActual = texto("ID de jugador");
            var disciplinaActual = deporte(false, true);
            var nivelNuevo = opciones("Nivel", NivelAcademia.values());
            var activa = siNo("Inscripción activa", true);
            botones.add(operacion("Actualizar nivel y estado", () -> club.getAcademias().actualizar(sesion,
                    jugadorActual.leer(), disciplinaActual.leer(), nivelNuevo.leer(), activa.leer()),
                    jugadorActual, disciplinaActual, nivelNuevo, activa));

            var id = texto("ID de entrenamiento");
            var deporte = deporte(false, true);
            var grupo = opciones("Nivel", NivelAcademia.values());
            var entrenador = usuario("ID de entrenador", administrador);
            var instalacion = texto("ID de instalación");
            var inicio = momento("Inicio");
            var minutos = entero("Duración en minutos");
            botones.add(operacion("Programar entrenamiento de grupo", () -> club.getDeportivo().programarGrupo(sesion,
                    id.leer(), deporte.leer(), grupo.leer(), entrenador.leer(), instalacion.leer(), inicio.leer(),
                    minutos.leer()), id, deporte, grupo, entrenador, instalacion, inicio, minutos));
        }
        if (administrador) {
            var diferencia = opciones("Máxima diferencia entre niveles", 0, 1);
            var excepcion = siNo("Permitir excepción entrenador-jugador", false);
            var factor = entero("Factor K (1 a 100)");
            var ranking = decimal("Ranking inicial");
            botones.add(operacion("Configurar academia", () -> club.getAcademias().configurar(sesion,
                    new Configuracion(diferencia.leer(), excepcion.leer(), factor.leer(), ranking.leer())),
                    diferencia, excepcion, factor, ranking));
        }
        return botones;
    }

    private List<JButton> accionesPartidos() {
        if (!docente) {
            return List.of();
        }
        var id = texto("ID de partido");
        var deporte = deporte(false, true);
        var modalidad = opciones("Modalidad", "Sencillos", "Dobles");
        var ladoA = identificadores("IDs del lado A");
        var ladoB = identificadores("IDs del lado B");
        var instalacion = texto("ID de instalación");
        var inicio = momento("Inicio");
        var minutos = entero("Duración en minutos");
        var sets = opciones("Sets para ganar", 2, 3);
        return List.of(operacion("Programar partido de academia", () -> club.getDeportivo().programarAcademia(sesion,
                id.leer(), deporte.leer(), modalidad.leer(), ladoA.leer(), ladoB.leer(), instalacion.leer(),
                inicio.leer(), minutos.leer(), sets.leer()),
                id, deporte, modalidad, ladoA, ladoB, instalacion, inicio, minutos, sets));
    }

    @Override
    public void actualizar() {
        String disciplina = (String) filtro.getSelectedItem();
        inscripciones.setRowCount(0);
        club.getAcademias().getInscripciones().stream()
                .filter(i -> docente || i.getJugador().getId().equals(sesion.getUsuarioId()))
                .filter(i -> "Todas".equals(disciplina) || i.getDisciplina().es(disciplina))
                .forEach(i -> inscripciones.addRow(new Object[] {i.getJugador().getId(), i.getJugador().getNombre(),
                        i.getDisciplina().getNombre(), i.getNivel(), i.getRanking(), i.estaActiva() ? "Activa" : "Inactiva"}));
        partidos.setRowCount(0);
        for (var p : club.getPartidos().getPartidos()) {
            if (p instanceof PartidoAcademia && (docente || p.getUsuariosAgenda().contains(sesion.getUsuarioId()))) {
                String estado = p.estaCancelada() ? "Cancelado" : p.tieneResultado() ? "Con resultado" : "Programado";
                partidos.addRow(new Object[] {p.getId(), p.getDeporte().getNombre(), p.getInicio(),
                        p.getInstalacion() == null ? "Externa" : p.getInstalacion().getNombre(), estado});
            }
        }
    }
}
