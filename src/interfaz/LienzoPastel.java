package interfaz;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

public class LienzoPastel extends JPanel {

    private String titulo = "";
    private final List<String> etiquetas = new ArrayList<>();
    private final List<Double> valores = new ArrayList<>();
    private final List<Color> colores = new ArrayList<>();

    public LienzoPastel() {
        setBackground(Color.WHITE);
    }

    public void actualizarDatos(String titulo, List<String> nuevasEtiquetas, List<Double> nuevosValores,
                                List<Color> nuevosColores) {
        this.titulo = titulo;
        etiquetas.clear();
        valores.clear();
        colores.clear();
        etiquetas.addAll(nuevasEtiquetas);
        valores.addAll(nuevosValores);
        colores.addAll(nuevosColores);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int ancho = getWidth();
        int alto = getHeight();

        g2.setColor(new Color(30, 41, 59));
        g2.setFont(getFont().deriveFont(Font.BOLD, 15f));
        g2.drawString(titulo, 24, 30);

        double total = 0;
        for (double v : valores) {
            if (v > 0) {
                total += v;
            }
        }

        if (total <= 0) {
            g2.setColor(Color.GRAY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No hay datos disponibles para los filtros seleccionados.", 24, 70);
            g2.dispose();
            return;
        }

        int diametro = Math.min(ancho - 320, alto - 90);
        if (diametro < 140) {
            diametro = 140;
        }
        int xPastel = 40;
        int yPastel = 55;

        double anguloInicio = 0;
        for (int i = 0; i < valores.size(); i++) {
            double valor = valores.get(i);
            if (valor <= 0) {
                continue;
            }
            double barrido = (valor / total) * 360.0;
            g2.setColor(colores.get(i % colores.size()));
            g2.fillArc(xPastel, yPastel, diametro, diametro, (int) Math.round(anguloInicio),
                    (int) Math.ceil(barrido));
            g2.setColor(Color.WHITE);
            g2.drawArc(xPastel, yPastel, diametro, diametro, (int) Math.round(anguloInicio),
                    (int) Math.ceil(barrido));
            anguloInicio += barrido;
        }

        int xLeyenda = xPastel + diametro + 40;
        int yLeyenda = yPastel + 25;
        g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
        for (int i = 0; i < etiquetas.size(); i++) {
            double valor = valores.get(i);
            double porcentaje = (valor / total) * 100.0;
            g2.setColor(colores.get(i % colores.size()));
            g2.fillRect(xLeyenda, yLeyenda - 12, 16, 16);
            g2.setColor(new Color(30, 41, 59));
            String texto = String.format("%s: %.0f (%.1f%%)", etiquetas.get(i), valor, porcentaje);
            g2.drawString(texto, xLeyenda + 24, yLeyenda);
            yLeyenda += 28;
        }

        g2.dispose();
    }
}