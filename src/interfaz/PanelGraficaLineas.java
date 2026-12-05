package interfaz;

import aplicacion.EstadoClub;
import gestores.GestorReportes.DetalleAsistencia;
import gestores.GestorReportes.EvolucionRanking;
import java.awt.*;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.List;
import javax.swing.*;
import modelo.deportes.Equipo;
import modelo.usuarios.Jugador;

public class PanelGraficaLineas extends JPanel {

    private final VentanaPrincipal ventana;
    private final JComboBox<String> comboModo = new JComboBox<>(
            new String[] { "Ranking de jugador", "Asistencia semanal de equipo" });
    private final JComboBox<OpcionFiltro> comboObjetivo = new JComboBox<>();
    private final JComboBox<String> comboDisciplina = new JComboBox<>();
    private final JTextField campoInicio = new JTextField("2026-01-01", 9);
    private final JTextField campoFin = new JTextField("2026-12-31", 9);
    private final LienzoLineas lienzo = new LienzoLineas();

    public PanelGraficaLineas(VentanaPrincipal ventana) {
        super(new BorderLayout(8, 8));
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton botonFiltrar = new JButton("Actualizar gráfica");
        botonFiltrar.addActionListener(e -> recalcular());
        comboModo.addActionListener(e -> {
            cargarObjetivos();
            recalcular();
        });
        comboObjetivo.addActionListener(e -> recalcular());
        comboDisciplina.addActionListener(e -> recalcular());

        JPanel filtros = PanelModulo.crearFila(new JLabel("Serie:"), comboModo, new JLabel("Jugador / Equipo:"),
                comboObjetivo, new JLabel("Disciplina:"), comboDisciplina, new JLabel("Desde:"), campoInicio,
                new JLabel("Hasta:"), campoFin, botonFiltrar);

        add(filtros, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
    }

    public void actualizarFiltros() {
        EstadoClub club = ventana.getClub();
        Set<String> disciplinas = new LinkedHashSet<>();
        for (Jugador j : club.getSocios().getJugadoresRegistrados()) {
            for (Jugador.MovimientoRanking m : j.getMovimientosRanking()) {
                disciplinas.add(m.disciplina());
            }
        }
        comboDisciplina.removeAllItems();
        comboDisciplina.addItem("TODAS");
        for (String d : disciplinas) {
            comboDisciplina.addItem(d);
        }
        cargarObjetivos();
        recalcular();
    }

    private void cargarObjetivos() {
        EstadoClub club = ventana.getClub();
        boolean esRanking = "Ranking de jugador".equals(comboModo.getSelectedItem());
        comboDisciplina.setEnabled(esRanking);
        comboObjetivo.removeAllItems();

        if (esRanking) {
            for (Jugador j : club.getSocios().getJugadoresRegistrados()) {
                comboObjetivo.addItem(new OpcionFiltro(j.getId(), j.getId() + " - " + j.getNombre()));
            }
        } else {
            for (Equipo eq : club.getEquipos().getEquipos()) {
                comboObjetivo.addItem(new OpcionFiltro(eq.getId(), eq.getId() + " - " + eq.getNombre()));
            }
        }
    }

    public void recalcular() {
        try {
            EstadoClub club = ventana.getClub();
            LocalDate inicio = LocalDate.parse(campoInicio.getText().trim());
            LocalDate fin = LocalDate.parse(campoFin.getText().trim());
            OpcionFiltro objetivo = (OpcionFiltro) comboObjetivo.getSelectedItem();
            if (objetivo == null) {
                return;
            }

            List<String> etiquetas = new ArrayList<>();
            List<Double> valores = new ArrayList<>();

            if ("Ranking de jugador".equals(comboModo.getSelectedItem())) {
                String disc = (String) comboDisciplina.getSelectedItem();
                String filtroDisc = (disc == null || "TODAS".equals(disc)) ? null : disc;
                List<EvolucionRanking> historial = club.getReportes().consultarEvolucion(filtroDisc, inicio, fin);

                boolean primero = true;
                for (EvolucionRanking ev : historial) {
                    if (ev.jugadorId().equals(objetivo.id())) {
                        if (primero) {
                            etiquetas.add(ev.fecha() + " (Base)");
                            valores.add(ev.anterior());
                            primero = false;
                        }
                        etiquetas.add(ev.fecha().toString());
                        valores.add(ev.nuevo());
                    }
                }
                lienzo.actualizarDatos("Evolución de Ranking - " + objetivo.etiqueta(), " pts", etiquetas, valores,
                        new Color(16, 185, 129));
            } else {
                List<DetalleAsistencia> asistencias = club.getReportes().consultarDetalleAsistencia(objetivo.id(),
                        inicio, fin);
                Map<String, int[]> porSemana = new LinkedHashMap<>();
                for (DetalleAsistencia d : asistencias) {
                    LocalDate fecha = d.fecha().toLocalDate();
                    int semana = fecha.get(WeekFields.ISO.weekOfWeekBasedYear());
                    String clave = "Sem " + semana + "-" + fecha.getYear();
                    int[] conteo = porSemana.computeIfAbsent(clave, k -> new int[2]);
                    conteo[1]++;
                    if (d.estado() != null && (d.estado().name().equalsIgnoreCase("PRESENTE")
                            || d.estado().name().equalsIgnoreCase("ASISTIO"))) {
                        conteo[0]++;
                    }
                }
                for (Map.Entry<String, int[]> entrada : porSemana.entrySet()) {
                    etiquetas.add(entrada.getKey());
                    double porcentaje = (entrada.getValue()[0] * 100.0) / entrada.getValue()[1];
                    valores.add(porcentaje);
                }
                lienzo.actualizarDatos("Asistencia semanal a entrenamientos - " + objetivo.etiqueta(), "%",
                        etiquetas, valores, new Color(124, 58, 237));
            }
        } catch (Exception ex) {
            ventana.mostrarError("Revisa las fechas del filtro de Líneas (AAAA-MM-DD).");
        }
    }
}