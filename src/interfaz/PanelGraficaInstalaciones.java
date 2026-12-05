package interfaz;

import aplicacion.EstadoClub;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import modelo.entrenamientos.Entrenamiento;
import modelo.partidos.Partido;
import modelo.reservas.*;

public class PanelGraficaInstalaciones extends JPanel {

    private final VentanaPrincipal ventana;
    private final JComboBox<String> comboDeporte = new JComboBox<>();
    private final JComboBox<String> comboActividad = new JComboBox<>(
            new String[] { "Todas las actividades", "Reservas de socios", "Entrenamientos", "Partidos" });
    private final JTextField campoInicio = new JTextField("2026-01-01", 9);
    private final JTextField campoFin = new JTextField("2026-12-31", 9);
    private final LienzoBarras lienzo = new LienzoBarras();

    public PanelGraficaInstalaciones(VentanaPrincipal ventana) {
        super(new BorderLayout(8, 8));
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JButton botonFiltrar = new JButton("Actualizar gráfica");
        botonFiltrar.addActionListener(e -> recalcular());
        comboDeporte.addActionListener(e -> recalcular());
        comboActividad.addActionListener(e -> recalcular());

        JPanel filtros = PanelModulo.crearFila(new JLabel("Deporte:"), comboDeporte, new JLabel("Tipo de actividad:"),
                comboActividad, new JLabel("Desde:"), campoInicio, new JLabel("Hasta:"), campoFin, botonFiltrar);

        add(filtros, BorderLayout.NORTH);
        add(lienzo, BorderLayout.CENTER);
    }

    public void actualizarFiltros() {
        Set<String> deportes = new LinkedHashSet<>();
        for (Instalacion inst : ventana.getClub().getReservas().getInstalaciones()) {
            if (inst.getDeporte() != null) {
                deportes.add(inst.getDeporte().getId());
            }
        }
        comboDeporte.removeAllItems();
        comboDeporte.addItem("TODOS");
        for (String d : deportes) {
            comboDeporte.addItem(d);
        }
        recalcular();
    }

    public void recalcular() {
        try {
            EstadoClub club = ventana.getClub();
            LocalDate inicio = LocalDate.parse(campoInicio.getText().trim());
            LocalDate fin = LocalDate.parse(campoFin.getText().trim());
            String deporteSel = (String) comboDeporte.getSelectedItem();
            String tipoActividad = (String) comboActividad.getSelectedItem();

            Map<String, String> nombres = new LinkedHashMap<>();
            Map<String, Double> horas = new LinkedHashMap<>();

            for (Instalacion inst : club.getReservas().getInstalaciones()) {
                if (deporteSel == null || "TODOS".equals(deporteSel) || inst.getDeporte().es(deporteSel)) {
                    nombres.put(inst.getId(), inst.getNombre());
                    horas.put(inst.getId(), 0.0);
                }
            }

            for (ActividadAgenda act : club.getAgenda().getActividades()) {
                if (act.getInstalacion() == null || !horas.containsKey(act.getInstalacion().getId())) {
                    continue;
                }
                LocalDate fecha = act.getInicio().toLocalDate();
                if (fecha.isBefore(inicio) || fecha.isAfter(fin)) {
                    continue;
                }
                if ("Reservas de socios".equals(tipoActividad) && !(act instanceof Reserva)) {
                    continue;
                }
                if ("Entrenamientos".equals(tipoActividad) && !(act instanceof Entrenamiento)) {
                    continue;
                }
                if ("Partidos".equals(tipoActividad) && !(act instanceof Partido)) {
                    continue;
                }

                double duracionHoras = Duration.between(act.getInicio(), act.getFin()).toMinutes() / 60.0;
                if (duracionHoras > 0) {
                    horas.merge(act.getInstalacion().getId(), duracionHoras, Double::sum);
                }
            }

            List<String> etiquetas = new ArrayList<>();
            List<Double> valores = new ArrayList<>();
            for (String id : horas.keySet()) {
                etiquetas.add(nombres.get(id));
                valores.add(horas.get(id));
            }

            lienzo.actualizarDatos("Ocupación acumulada por instalación (" + tipoActividad + ")", "h", etiquetas,
                    valores, new Color(217, 119, 6));
        } catch (Exception ex) {
            ventana.mostrarError("Revisa las fechas del filtro de Instalaciones (AAAA-MM-DD).");
        }
    }
}