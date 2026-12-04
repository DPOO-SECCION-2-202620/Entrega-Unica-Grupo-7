package interfaz;

import aplicacion.EstadoClub;
import aplicacion.ResultadoOperacion;
import aplicacion.ServicioClub;
import gestores.GestorAcceso.Perfil;
import gestores.GestorAcceso.Sesion;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.deportes.Deporte;

abstract class PanelGestionDeportiva extends PanelModulo {

    protected final EstadoClub club;
    protected final ServicioClub operaciones;
    protected final Sesion sesion;
    protected final boolean administrador;
    protected final boolean docente;
    protected final boolean socio;
    protected final boolean caja;

    protected PanelGestionDeportiva(VentanaPrincipal ventana) {
        super(ventana);
        club = ventana.getClub();
        operaciones = club.getOperaciones();
        sesion = ventana.getSesion();
        administrador = operaciones.esAdministrador(sesion);
        docente = administrador || operaciones.esEntrenador(sesion);
        socio = club.getAcceso().tienePerfil(sesion, Perfil.SOCIO);
        caja = operaciones.esCaja(sesion);
    }

    protected record Campo<T>(String etiqueta, JComponent componente, Supplier<T> valor) {
        T leer() {
            return valor.get();
        }
    }

    protected Campo<String> texto(String etiqueta) {
        JTextField campo = new JTextField(22);
        return new Campo<>(etiqueta, campo, () -> leer(campo, etiqueta));
    }

    protected Campo<String> opcional(String etiqueta) {
        JTextField campo = new JTextField(22);
        return new Campo<>(etiqueta, campo, () -> {
            String valor = campo.getText().trim();
            return valor.isEmpty() ? null : valor;
        });
    }

    protected Campo<String> usuario(String etiqueta, boolean puedeElegir) {
        if (puedeElegir) {
            return texto(etiqueta);
        }
        return new Campo<>(etiqueta, null, sesion::getUsuarioId);
    }

    protected Campo<Integer> entero(String etiqueta) {
        Campo<String> campo = texto(etiqueta);
        return new Campo<>(etiqueta, campo.componente(), () -> Integer.parseInt(campo.leer()));
    }

    protected Campo<Double> decimal(String etiqueta) {
        Campo<String> campo = texto(etiqueta);
        return new Campo<>(etiqueta, campo.componente(), () -> {
            double valor = Double.parseDouble(campo.leer());
            exigir(Double.isFinite(valor), "Escribe un número finito para " + etiqueta + ".");
            return valor;
        });
    }

    protected Campo<BigDecimal> importe(String etiqueta) {
        Campo<String> campo = opcional(etiqueta);
        return new Campo<>(etiqueta, campo.componente(), () -> {
            String valor = campo.leer();
            return valor == null ? null : new BigDecimal(valor);
        });
    }

    protected Campo<LocalDateTime> momento(String etiqueta) {
        Campo<String> campo = texto(etiqueta + " (AAAA-MM-DDTHH:MM)");
        return new Campo<>(campo.etiqueta(), campo.componente(), () -> LocalDateTime.parse(campo.leer()));
    }

    protected Campo<LocalDate> fecha(String etiqueta) {
        Campo<String> campo = texto(etiqueta + " (AAAA-MM-DD)");
        return new Campo<>(campo.etiqueta(), campo.componente(), () -> LocalDate.parse(campo.leer()));
    }

    protected Campo<List<String>> identificadores(String etiqueta) {
        Campo<String> campo = texto(etiqueta + " (separados por coma)");
        return new Campo<>(campo.etiqueta(), campo.componente(), () -> separarIds(campo.leer()));
    }

    protected static List<String> separarIds(String valor) {
        List<String> ids = Arrays.stream(valor.split(",", -1)).map(String::trim).toList();
        exigir(ids.stream().noneMatch(String::isEmpty), "Hay un ID vacío en la lista.");
        return ids;
    }

    @SafeVarargs
    protected final <T> Campo<T> opciones(String etiqueta, T... valores) {
        JComboBox<T> combo = new JComboBox<>();
        for (T valor : valores) {
            combo.addItem(valor);
        }
        return new Campo<>(etiqueta, combo, () -> {
            exigir(combo.getSelectedIndex() >= 0, "Selecciona " + etiqueta + ".");
            return combo.getItemAt(combo.getSelectedIndex());
        });
    }

    protected Campo<String> deporte(boolean soloColectivos, boolean soloIndividuales) {
        return opciones("Deporte", club.getDeportes().stream()
                .filter(d -> !soloColectivos || d.isColectivo())
                .filter(d -> !soloIndividuales || !d.isColectivo())
                .map(Deporte::getId).toArray(String[]::new));
    }

    protected Campo<Boolean> siNo(String etiqueta, boolean inicial) {
        JCheckBox casilla = new JCheckBox();
        casilla.setSelected(inicial);
        return new Campo<>(etiqueta, casilla, casilla::isSelected);
    }

    protected static void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    protected JButton operacion(String titulo, Supplier<ResultadoOperacion> accion, Campo<?>... campos) {
        return botonFormulario(titulo, "Confirmar", () -> ventana.aplicar(accion.get()), campos);
    }

    protected JButton consulta(String titulo, Runnable accion, Campo<?>... campos) {
        return botonFormulario(titulo, "Consultar", () -> {
            accion.run();
            return true;
        }, campos);
    }

    private JButton botonFormulario(String titulo, String confirmar, Supplier<Boolean> accion, Campo<?>... campos) {
        return crearBoton(titulo, () -> {
            Formulario formulario = new Formulario(titulo);
            for (Campo<?> campo : campos) {
                if (campo.componente() != null) {
                    formulario.agregarCampo(campo.etiqueta(), campo.componente());
                }
            }
            Object[] botones = { confirmar, "Volver" };
            while (JOptionPane.showOptionDialog(this, formulario, titulo, JOptionPane.DEFAULT_OPTION,
                    JOptionPane.PLAIN_MESSAGE, null, botones, botones[0]) == 0) {
                try {
                    if (accion.get()) {
                        return;
                    }
                } catch (NumberFormatException e) {
                    ventana.mostrarError("Escribe un número válido.");
                } catch (DateTimeException e) {
                    ventana.mostrarError("Usa AAAA-MM-DD para fechas y AAAA-MM-DDTHH:MM para fecha y hora.");
                } catch (IllegalArgumentException e) {
                    ventana.mostrarError(e.getMessage());
                }
            }
        });
    }

    protected static JScrollPane tabla(DefaultTableModel modelo) {
        JTable tabla = new JTable(modelo);
        tabla.setAutoCreateRowSorter(true);
        tabla.setFillsViewportHeight(true);
        return new JScrollPane(tabla);
    }

    protected JPanel vista(DefaultTableModel modelo, List<JButton> botones) {
        return crearPestana(tabla(modelo), acciones(botones));
    }

    protected static JPanel acciones(List<JButton> botones) {
        JPanel panel = new JPanel(new GridLayout(0, 2, 6, 6));
        botones.forEach(panel::add);
        return panel;
    }

    protected static JTextArea detalle() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setRows(8);
        area.setColumns(65);
        return area;
    }

    protected void mostrarDetalle(String titulo, List<String> lineas) {
        JTextArea area = detalle();
        area.setText(lineas.isEmpty() ? "La consulta no devolvió resultados." : String.join("\n", lineas));
        area.setCaretPosition(0);
        JScrollPane contenido = new JScrollPane(area);
        contenido.setPreferredSize(new Dimension(670, 340));
        JOptionPane.showMessageDialog(this, contenido, titulo, JOptionPane.PLAIN_MESSAGE);
    }
}
