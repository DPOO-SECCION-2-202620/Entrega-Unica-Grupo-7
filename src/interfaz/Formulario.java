package interfaz;

import java.awt.*;
import javax.swing.*;

/** Filas de etiqueta y campo, con un título y los botones al final. */
public class Formulario extends JPanel {

    private int fila;

    public Formulario(String titulo) {
        super(new GridBagLayout());
        setBorder(BorderFactory.createTitledBorder(titulo));
    }

    public void agregarCampo(String etiqueta, JComponent campo) {
        JLabel texto = new JLabel(etiqueta);
        texto.setLabelFor(campo);
        add(texto, posicion(0, 1, 0));
        add(campo, posicion(1, 1, 1));
        fila++;
    }

    public void agregarBotones(JButton... botones) {
        add(PanelModulo.crearFila(botones), posicion(0, 2, 1));
        fila++;
    }

    private GridBagConstraints posicion(int columna, int ancho, double peso) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = columna;
        c.gridy = fila;
        c.gridwidth = ancho;
        c.weightx = peso;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 6, 3, 6);
        return c;
    }
}
