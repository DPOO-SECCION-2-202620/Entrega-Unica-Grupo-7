package interfaz;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

public class LienzoLineas extends JPanel {

    private String titulo = "";
    private String unidad = "";
    private final List<String> etiquetasEjeX = new ArrayList<>();
    private final List<Double> valores = new ArrayList<>();
    private Color colorLinea = new Color(16, 185, 129);

    public LienzoLineas() {
        setBackground(Color.WHITE);
    }

    public void actualizarDatos(String titulo, String unidad, List<String> nuevasEtiquetas,
                                List<Double> nuevosValores, Color color) {
        this.titulo = titulo;
        this.unidad = unidad;
        etiquetasEjeX.clear();
        valores.clear();
        etiquetasEjeX.addAll(nuevasEtiquetas);
        valores.addAll(nuevosValores);
        if (color != null) {
            this.colorLinea = color;
        }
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

        if (valores.isEmpty()) {
            g2.setColor(Color.GRAY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No hay serie histórica disponible para los filtros elegidos.", 24, 70);
            g2.dispose();
            return;
        }

        double min = valores.get(0);
        double max = valores.get(0);
        for (double v : valores) {
            if (v < min) {
                min = v;
            }
            if (v > max) {
                max = v;
            }
        }
        if (Math.abs(max - min) < 0.001) {
            min = Math.max(0, min - 10);
            max = max + 10;
        } else {
            double holgura = (max - min) * 0.12;
            min = Math.max(0, min - holgura);
            max = max + holgura;
        }

        int margenIzq = 75;
        int margenDer = 40;
        int margenSup = 55;
        int margenInf = 65;
        int areaAncho = Math.max(100, ancho - margenIzq - margenDer);
        int areaAlto = Math.max(100, alto - margenSup - margenInf);

        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        int divisiones = 5;
        for (int i = 0; i <= divisiones; i++) {
            int y = margenSup + areaAlto - (i * areaAlto / divisiones);
            double marca = min + ((max - min) * i) / divisiones;
            g2.setColor(new Color(226, 232, 240));
            g2.drawLine(margenIzq, y, margenIzq + areaAncho, y);
            g2.setColor(new Color(71, 85, 105));
            g2.drawString(String.format("%.1f", marca), 12, y + 4);
        }

        g2.setColor(new Color(100, 116, 139));
        g2.drawLine(margenIzq, margenSup, margenIzq, margenSup + areaAlto);
        g2.drawLine(margenIzq, margenSup + areaAlto, margenIzq + areaAncho, margenSup + areaAlto);

        int n = valores.size();
        int[] xs = new int[n];
        int[] ys = new int[n];
        for (int i = 0; i < n; i++) {
            if (n == 1) {
                xs[i] = margenIzq + areaAncho / 2;
            } else {
                xs[i] = margenIzq + (i * areaAncho) / (n - 1);
            }
            double proporcion = (valores.get(i) - min) / (max - min);
            ys[i] = margenSup + areaAlto - (int) Math.round(proporcion * areaAlto);
        }

        g2.setColor(colorLinea);
        g2.setStroke(new BasicStroke(2.5f));
        for (int i = 0; i < n - 1; i++) {
            g2.drawLine(xs[i], ys[i], xs[i + 1], ys[i + 1]);
        }

        for (int i = 0; i < n; i++) {
            g2.setColor(colorLinea);
            g2.fillOval(xs[i] - 4, ys[i] - 4, 8, 8);
            g2.setColor(new Color(30, 41, 59));
            String valTexto = String.format("%.1f%s", valores.get(i), unidad);
            g2.drawString(valTexto, xs[i] - 12, ys[i] - 8);

            if (n <= 10 || i % Math.max(1, n / 8) == 0) {
                g2.drawString(etiquetasEjeX.get(i), xs[i] - 20, margenSup + areaAlto + 18);
            }
        }

        g2.dispose();
    }
}