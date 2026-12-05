package interfaz;

import aplicacion.EstadoClub;
import gestores.GestorReportes.AcumuladoJugador;
import gestores.GestorReportes.ResumenFinanciero;
import java.awt.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import modelo.competencias.Competencia;
import modelo.deportes.Equipo;
import modelo.partidos.TipoEstadistica;
import modelo.usuarios.Jugador;
import modelo.ventas.Dinero;

public class PanelGraficaBarras extends JPanel {

    private final VentanaPrincipal ventana;
    private final JComboBox<String> comboModo = new JComboBox<>(
            new String[] { "Desempeño por equipo", "Ingresos netos (rango de 5 días)" });
    private final JComboBox<OpcionFiltro> comboEquipo = new JComboBox<>();
    private final JComboBox<TipoEstadistica> comboMetrica = new JComboBox<>(TipoEstadistica.values());
    private final JComboBox<OpcionFiltro> comboCompetencia = new JComboBox<>();
    private final JTextField campoInicio = new JTextField("2026-01-01", 9);
    private final JTextField campoFin = new JTextField("2026-12-31", 9);
    private final LienzoBarras lienzo = new LienzoBarras();

    public PanelGraficaBarras(VentanaPrincipal ventana) {
        super(new BorderLayout(8, 8));
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton botonFiltrar = new JButton("Actualizar gráfica");
        botonFiltrar.addActionListener(e -> recalcular());
        comboModo.addActionListener(e -> {
            actualizarEstadoControles();
            recalcular();
        });
        comboEquipo.addActionListener(e -> recalcular());
        comboMetrica.addActionListener(e -> recalcular());
        comboCompetencia.addActionListener(e -> recalcular());

        JPanel filtros = new JPanel(new GridLayout(2, 1, 4, 4));
        filtros.add(PanelModulo.crearFila(new JLabel("Modo:"), comboModo, new JLabel("Equipo:"), comboEquipo,
                new JLabel("Estadística:"), comboMetrica));
        filtros.add(PanelModulo.crearFila(new JLabel("Competencia:"), comboCompetencia,
                new JLabel("Inicio (AAAA-MM-DD):"), campoInicio, new JLabel("Fin:"), campoFin, botonFiltrar));

        add(filtros, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
        actualizarEstadoControles();
    }

    private void actualizarEstadoControles() {
        boolean esDeportivo = "Desempeño por equipo".equals(comboModo.getSelectedItem());
        comboEquipo.setEnabled(esDeportivo);
        comboMetrica.setEnabled(esDeportivo);
        comboCompetencia.setEnabled(esDeportivo);
        campoFin.setEditable(esDeportivo);
        if (!esDeportivo) {
            campoInicio.setText("2026-11-26");
            campoFin.setText("2026-11-30");
        } else {
            campoInicio.setText("2026-01-01");
            campoFin.setText("2026-12-31");
        }
    }

    public void actualizarFiltros() {
        EstadoClub club = ventana.getClub();
        comboEquipo.removeAllItems();
        for (Equipo eq : club.getEquipos().getEquipos()) {
            comboEquipo.addItem(new OpcionFiltro(eq.getId(), eq.getId() + " - " + eq.getNombre()));
        }
        comboCompetencia.removeAllItems();
        comboCompetencia.addItem(new OpcionFiltro("TODAS", "Todas"));
        for (Competencia c : club.getCompetencias().getCompetencias()) {
            comboCompetencia.addItem(new OpcionFiltro(c.getId(), c.getId()));
        }
        recalcular();
    }

    public void recalcular() {
        try {
            EstadoClub club = ventana.getClub();
            LocalDate inicio = LocalDate.parse(campoInicio.getText().trim());

            if ("Desempeño por equipo".equals(comboModo.getSelectedItem())) {
                LocalDate fin = LocalDate.parse(campoFin.getText().trim());
                OpcionFiltro selEquipo = (OpcionFiltro) comboEquipo.getSelectedItem();
                TipoEstadistica metrica = (TipoEstadistica) comboMetrica.getSelectedItem();
                OpcionFiltro selComp = (OpcionFiltro) comboCompetencia.getSelectedItem();
                if (selEquipo == null || metrica == null) {
                    return;
                }

                Equipo equipo = club.getEquipos().buscarEquipo(selEquipo.id());
                String compId = (selComp == null || "TODAS".equals(selComp.id())) ? null : selComp.id();
                List<AcumuladoJugador> acumulados = club.getReportes()
                        .acumularEstadisticas(equipo.getDeporte().getId(), compId, inicio, fin);

                List<String> nombres = new ArrayList<>();
                List<Double> valores = new ArrayList<>();
                for (AcumuladoJugador fila : acumulados) {
                    Jugador j = club.buscarJugador(fila.jugadorId());
                    if (j != null && equipo.contieneJugador(j)) {
                        nombres.add(fila.nombre());
                        valores.add((double) fila.metricas().getOrDefault(metrica, 0));
                    }
                }

                lienzo.actualizarDatos("Comparativo de " + metrica.name() + " - " + equipo.getNombre(), "", nombres,
                        valores, new Color(37, 99, 235));
            } else {
                LocalDate fin5Dias = inicio.plusDays(4);
                campoFin.setText(fin5Dias.toString());

                ResumenFinanciero rTienda = club.getReportes().consultarDesgloseFinanciero("TIENDA", inicio, fin5Dias);
                ResumenFinanciero rCaf = club.getReportes().consultarDesgloseFinanciero("CAFETERIA", inicio, fin5Dias);
                ResumenFinanciero rCafTilde = club.getReportes().consultarDesgloseFinanciero("CAFETERÍA", inicio,
                        fin5Dias);

                double netoTienda = Dinero.redondear(rTienda.comercialPagado() - rTienda.impuesto());
                double netoCafeteria = Dinero.redondear((rCaf.comercialPagado() - rCaf.impuesto())
                        + (rCafTilde.comercialPagado() - rCafTilde.impuesto()));
                double mensualidades = rTienda.mensualidades();

                lienzo.actualizarDatos(
                        "Ingresos netos sin impuestos (" + inicio + " a " + fin5Dias + ")", "$",
                        List.of("Tienda", "Cafetería", "Mensualidades"),
                        List.of(netoTienda, netoCafeteria, mensualidades), new Color(13, 148, 136));
            }
        } catch (Exception ex) {
            ventana.mostrarError("Verifica las fechas ingresadas (AAAA-MM-DD).");
        }
    }
}