package interfaz;

import java.awt.*;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;

/** Menú lateral: un botón por módulo disponible, más guardar y cerrar sesión. */
public class PanelMenu extends JPanel {

    private final VentanaPrincipal ventana;
    private final JPanel panelBotones = new JPanel(new GridLayout(0, 1, 0, 6));
    private final Map<String, JToggleButton> botones = new LinkedHashMap<>();

    public PanelMenu(VentanaPrincipal ventana) {
        super(new BorderLayout());
        this.ventana = ventana;
        setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        setPreferredSize(new Dimension(180, 0));

        JButton botonGuardar = new JButton("Guardar");
        botonGuardar.addActionListener(e -> ventana.guardar());
        JButton botonCerrar = new JButton("Cerrar sesión");
        botonCerrar.addActionListener(e -> ventana.cerrarSesion());
        JPanel panelSesion = new JPanel(new GridLayout(0, 1, 0, 6));
        panelSesion.add(botonGuardar);
        panelSesion.add(botonCerrar);

        add(panelBotones, BorderLayout.NORTH);
        add(panelSesion, BorderLayout.SOUTH);
    }

    public void mostrarModulos(Collection<String> nombres) {
        panelBotones.removeAll();
        botones.clear();
        ButtonGroup grupo = new ButtonGroup();
        for (String nombre : nombres) {
            JToggleButton boton = new JToggleButton(nombre);
            boton.addActionListener(e -> ventana.mostrarModulo(nombre));
            grupo.add(boton);
            botones.put(nombre, boton);
            panelBotones.add(boton);
        }
        revalidate();
        repaint();
    }

    public void marcar(String nombre) {
        botones.get(nombre).setSelected(true);
    }
}
