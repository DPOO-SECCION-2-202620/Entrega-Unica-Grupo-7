package interfaz;

import java.awt.BorderLayout;
import java.time.DateTimeException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Base de los paneles de trabajo. Los paneles leen campos, llaman al servicio y muestran la respuesta. */
public abstract class PanelModulo extends JPanel {

    protected final VentanaPrincipal ventana;

    protected PanelModulo(VentanaPrincipal ventana) {
        super(new BorderLayout());
        this.ventana = ventana;
    }

    /** Vuelve a leer los datos del club; se llama al mostrar el panel y después de cada cambio. */
    public abstract void actualizar();

    /** Crea un botón que muestra como mensaje los datos mal escritos. */
    protected JButton crearBoton(String texto, Runnable accion) {
        JButton boton = new JButton(texto);
        boton.addActionListener(e -> {
            try {
                accion.run();
            } catch (NumberFormatException error) {
                ventana.mostrarError("Escribe un número válido.");
            } catch (DateTimeException error) {
                ventana.mostrarError("Fecha u hora no válida. Usa AAAA-MM-DD para fechas y HH:MM para horas.");
            } catch (IllegalArgumentException error) {
                ventana.mostrarError(error.getMessage());
            }
        });
        return boton;
    }

    /** Devuelve el texto del campo o rechaza la operación si está vacío. */
    protected String leer(JTextField campo, String nombre) {
        String texto = campo.getText().trim();
        if (texto.isEmpty()) {
            throw new IllegalArgumentException("Falta completar: " + nombre + ".");
        }
        return texto;
    }

    /** Modelo de tabla que el usuario no puede editar directamente. */
    protected static DefaultTableModel crearModelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }

    /** Pestaña con el contenido principal en el centro y el formulario debajo. */
    protected static JPanel crearPestana(JComponent centro, JComponent abajo) {
        JPanel pestana = new JPanel(new BorderLayout(8, 8));
        pestana.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        pestana.add(centro, BorderLayout.CENTER);
        if (abajo != null) {
            pestana.add(abajo, BorderLayout.SOUTH);
        }
        return pestana;
    }

    protected static JPanel crearFila(JComponent... componentes) {
        JPanel fila = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 0));
        for (JComponent componente : componentes) {
            fila.add(componente);
        }
        return fila;
    }

    /** Aviso temporal de los botones sin lógica. Se borra cuando no quede ninguno. */
    protected void porImplementar(String accion) {
        ventana.mostrarMensaje("Por implementar: " + accion);
    }
}
