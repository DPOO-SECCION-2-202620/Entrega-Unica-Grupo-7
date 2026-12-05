package interfaz;

import java.awt.BorderLayout;
import javax.swing.JTabbedPane;

public class PanelGraficas extends PanelModulo {

    private final PanelGraficaPastel panelPastel;
    private final PanelGraficaBarras panelBarras;
    private final PanelGraficaLineas panelLineas;
    private final PanelGraficaInstalaciones panelInstalaciones;

    public PanelGraficas(VentanaPrincipal ventana) {
        super(ventana);
        panelPastel = new PanelGraficaPastel(ventana);
        panelBarras = new PanelGraficaBarras(ventana);
        panelLineas = new PanelGraficaLineas(ventana);
        panelInstalaciones = new PanelGraficaInstalaciones(ventana);

        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Resultados (Pastel)", panelPastel);
        pestanas.addTab("Desempeño e Ingresos (Barras)", panelBarras);
        pestanas.addTab("Ranking y Asistencia (Líneas)", panelLineas);
        pestanas.addTab("Ocupación Instalaciones (Complementaria)", panelInstalaciones);

        add(pestanas, BorderLayout.CENTER);
    }

    @Override
    public void actualizar() {
        panelPastel.actualizarFiltros();
        panelBarras.actualizarFiltros();
        panelLineas.actualizarFiltros();
        panelInstalaciones.actualizarFiltros();
    }
}