package interfaz;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JPanel;

public class LienzoBarras extends JPanel {

    private String titulo = "";
    private String unidad = "";
    private final List<String> categorias = new ArrayList<>();
    private final List<Double> valores = new ArrayList<>();
    private Color colorBarra = new Color(37, 99, 235);

    public LienzoBarras() {
        setBackground(Color.WHITE);
    }

    public void actualizarDatos(String titulo, String unidad, List<String> nuevasCategorias,
                                List<Double> nuevosValores, Color color) {
        this.titulo = titulo;
        this.unidad = unidad;
        categorias.clear();
        valores.clear();
        categorias.addAll(nuevasCategorias);
        valores.addAll(nuevosValores);
        if (color != null) {
            this.colorBarra = color;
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

        if (categorias.isEmpty()) {
            g2.setColor(Color.GRAY);
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.drawString("No hay registros para mostrar con los filtros actuales.", 24, 70);
            g2.dispose();
            return;
        }

        double maximo = 0;
        for (double v : valores) {
            if (v > maximo) {
                maximo = v;
            }
        }
        if (maximo <= 0) {
            maximo = 1;
        }

        int margenIzq = 75;
        int margenDer = 30;
        int margenSup = 55;
        int margenInf = 65;
        int areaAncho = Math.max(100, ancho - margenIzq - margenDer);
        int areaAlto = Math.max(100, alto - margenSup - margenInf);

        g2.setFont(getFont().deriveFont(Font.PLAIN, 11f));
        int divisiones = 5;
        for (int i = 0; i <= divisiones; i++) {
            int y = margenSup + areaAlto - (i * areaAlto / divisiones);
            double valorMarca = (maximo * i) / divisiones;
            g2.setColor(new Color(226, 232, 240));
            g2.drawLine(margenIzq, y, margenIzq + areaAncho, y);
            g2.setColor(new Color(71, 85, 105));
            g2.drawString(formatear(valorMarca), 12, y + 4);
        }

        g2.setColor(new Color(100, 116, 139));
        g2.drawLine(margenIzq, margenSup, margenIzq, margenSup + areaAlto);
        g2.drawLine(margenIzq, margenSup + areaAlto, margenIzq + areaAncho, margenSup + areaAlto);

        int n = categorias.size();
        int paso = areaAncho / n;
        int anchoBarra = Math.max(18, Math.min(70, paso - 20));

        for (int i = 0; i < n; i++) {
            double val = valores.get(i);
            int altoBarra = (int) Math.round((val / maximo) * areaAlto);
            int x = margenIzq + i * paso + (paso - anchoBarra) / 2;
            int y = margenSup + areaAlto - altoBarra;

            g2.setColor(colorBarra);
            g2.fillRect(x, y, anchoBarra, altoBarra);

            g2.setColor(new Color(30, 41, 59));
            String textoVal = formatear(val) + (unidad.isEmpty() ? "" : " " + unidad);
            g2.drawString(textoVal, x, Math.max(margenSup - 5, y - 5));

            String etiqueta = categorias.get(i);
            if (etiqueta.length() > 14) {
                etiqueta = etiqueta.substring(0, 13) + "…";
            }
            g2.drawString(etiqueta, x, margenSup + areaAlto + 18);
        }

        g2.dispose();
    }

    private String formatear(double valor) {
        if (Math.abs(valor - Math.rint(valor)) < 0.005) {
            return String.format("%.0f", valor);
        }
        return String.format("%.1f", valor);
    }
}