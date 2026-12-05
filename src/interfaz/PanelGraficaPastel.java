package interfaz;

import aplicacion.EstadoClub;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import modelo.competencias.Competencia;
import modelo.deportes.Equipo;
import modelo.partidos.*;
import modelo.usuarios.Jugador;

public class PanelGraficaPastel extends JPanel {

    private final VentanaPrincipal ventana;
    private final JComboBox<String> comboTipo = new JComboBox<>(new String[] { "Equipo", "Jugador individual" });
    private final JComboBox<OpcionFiltro> comboEntidad = new JComboBox<>();
    private final JComboBox<OpcionFiltro> comboCompetencia = new JComboBox<>();
    private final JTextField campoInicio = new JTextField("2026-01-01", 9);
    private final JTextField campoFin = new JTextField("2026-12-31", 9);
    private final LienzoPastel lienzo = new LienzoPastel();

    public PanelGraficaPastel(VentanaPrincipal ventana) {
        super(new BorderLayout(8, 8));
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel filtros = new JPanel(new GridLayout(2, 1, 4, 4));
        JButton botonFiltrar = new JButton("Actualizar gráfica");
        botonFiltrar.addActionListener(e -> recalcular());
        comboTipo.addActionListener(e -> {
            cargarEntidades();
            recalcular();
        });
        comboEntidad.addActionListener(e -> recalcular());
        comboCompetencia.addActionListener(e -> recalcular());

        filtros.add(PanelModulo.crearFila(new JLabel("Analizar:"), comboTipo, new JLabel("Selección:"), comboEntidad,
                new JLabel("Competencia:"), comboCompetencia));
        filtros.add(PanelModulo.crearFila(new JLabel("Desde (AAAA-MM-DD):"), campoInicio,
                new JLabel("Hasta (AAAA-MM-DD):"), campoFin, botonFiltrar));

        add(filtros, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
    }

    public void actualizarFiltros() {
        EstadoClub club = ventana.getClub();
        String compPrevia = obtenerIdSeleccionado(comboCompetencia);
        comboCompetencia.removeAllItems();
        comboCompetencia.addItem(new OpcionFiltro("TODAS", "Todas las competencias / partidos"));
        for (Competencia c : club.getCompetencias().getCompetencias()) {
            comboCompetencia.addItem(new OpcionFiltro(c.getId(), c.getId() + " (" + c.getDeporte().getId() + ")"));
        }
        restaurarSeleccion(comboCompetencia, compPrevia);
        cargarEntidades();
        recalcular();
    }

    private void cargarEntidades() {
        EstadoClub club = ventana.getClub();
        String previa = obtenerIdSeleccionado(comboEntidad);
        comboEntidad.removeAllItems();
        if ("Equipo".equals(comboTipo.getSelectedItem())) {
            for (Equipo eq : club.getEquipos().getEquipos()) {
                comboEntidad.addItem(new OpcionFiltro(eq.getId(), eq.getId() + " - " + eq.getNombre()));
            }
        } else {
            for (Jugador j : club.getSocios().getJugadoresRegistrados()) {
                comboEntidad.addItem(new OpcionFiltro(j.getId(), j.getId() + " - " + j.getNombre()));
            }
        }
        restaurarSeleccion(comboEntidad, previa);
    }

    public void recalcular() {
        try {
            LocalDate inicio = LocalDate.parse(campoInicio.getText().trim());
            LocalDate fin = LocalDate.parse(campoFin.getText().trim());
            OpcionFiltro entidad = (OpcionFiltro) comboEntidad.getSelectedItem();
            OpcionFiltro comp = (OpcionFiltro) comboCompetencia.getSelectedItem();
            if (entidad == null) {
                return;
            }

            int victorias = 0;
            int derrotas = 0;
            int empates = 0;
            boolean esEquipo = "Equipo".equals(comboTipo.getSelectedItem());

            for (Partido p : ventana.getClub().getPartidos().getPartidos()) {
                if (p.estaCancelado() || !p.tieneResultado()) {
                    continue;
                }
                LocalDate fecha = p.getFechaHora().toLocalDate();
                if (fecha.isBefore(inicio) || fecha.isAfter(fin)) {
                    continue;
                }
                if (comp != null && !"TODAS".equals(comp.id())) {
                    if (!(p instanceof PartidoCompetencia pc)
                            || !pc.getCompetencia().getId().equals(comp.id())) {
                        continue;
                    }
                }

                Integer resultado = evaluarResultado(p, esEquipo, entidad.id());
                if (resultado != null) {
                    if (resultado > 0) {
                        victorias++;
                    } else if (resultado < 0) {
                        derrotas++;
                    } else {
                        empates++;
                    }
                }
            }

            lienzo.actualizarDatos("Distribución de resultados: " + entidad.etiqueta(),
                    List.of("Victorias", "Derrotas", "Empates"),
                    List.of((double) victorias, (double) derrotas, (double) empates),
                    List.of(new Color(22, 163, 74), new Color(220, 38, 38), new Color(234, 179, 8)));
        } catch (Exception ex) {
            ventana.mostrarError("Revisa las fechas del filtro de Pastel (formato AAAA-MM-DD).");
        }
    }

    private Integer evaluarResultado(Partido p, boolean esEquipo, String id) {
        if (esEquipo) {
            if (p instanceof PartidoInterno pi) {
                if (pi.getLocal().getId().equals(id)) {
                    return Integer.compare(pi.getMarcadorLocal(), pi.getMarcadorVisitante());
                }
                if (pi.getVisitante().getId().equals(id)) {
                    return Integer.compare(pi.getMarcadorVisitante(), pi.getMarcadorLocal());
                }
            } else if (p instanceof PartidoCompetencia pc && pc.getEquipoClub().getId().equals(id)) {
                int cmp = Integer.compare(pc.getMarcadorClub(), pc.getMarcadorRival());
                if (cmp == 0 && pc.getGanadorDesempateId() != null) {
                    return pc.getGanadorDesempateId().equals(id) ? 1 : -1;
                }
                return cmp;
            }
        } else if (p instanceof PartidoAcademia pa) {
            boolean enA = pa.getLadoA().stream().anyMatch(j -> j.getId().equals(id));
            boolean enB = pa.getLadoB().stream().anyMatch(j -> j.getId().equals(id));
            if (enA) {
                return Integer.compare(pa.getMarcadorA(), pa.getMarcadorB());
            }
            if (enB) {
                return Integer.compare(pa.getMarcadorB(), pa.getMarcadorA());
            }
        }
        return null;
    }

    private String obtenerIdSeleccionado(JComboBox<OpcionFiltro> combo) {
        OpcionFiltro sel = (OpcionFiltro) combo.getSelectedItem();
        return sel == null ? null : sel.id();
    }

    private void restaurarSeleccion(JComboBox<OpcionFiltro> combo, String id) {
        if (id == null) {
            return;
        }
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id().equals(id)) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }
}