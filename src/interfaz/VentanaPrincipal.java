package interfaz;

import aplicacion.EstadoClub;
import aplicacion.ResultadoOperacion;
import consola.MenuPorRol;
import gestores.GestorAcceso.Sesion;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import persistencia.PersistenciaClubJson;

/** Ventana de la aplicación: guarda el club y la sesión, y cambia entre el acceso y los módulos. */
public class VentanaPrincipal extends JFrame {

    private static final String LOGIN = "login";
    private static final String TRABAJO = "trabajo";

    private final PersistenciaClubJson persistencia = new PersistenciaClubJson();
    private final Path archivo;
    private final EstadoClub club;
    private Sesion sesion;
    private boolean pendiente;

    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final CardLayout tarjetasModulos = new CardLayout();
    private final JPanel panelModulos = new JPanel(tarjetasModulos);
    private final Map<String, PanelModulo> modulos = new LinkedHashMap<>();
    private PanelModulo moduloActual;

    private final PanelLogin panelLogin;
    private final PanelMenu panelMenu;
    private final JLabel etiquetaUsuario = new JLabel();
    private final JLabel etiquetaMensaje = new JLabel(" ");
    private final JLabel etiquetaPendiente = new JLabel();

    /** Si el archivo no se puede leer, la ventana no se crea y así no se sobrescriben los datos. */
    public VentanaPrincipal(Path archivo) throws IOException {
        super("Club Deportivo Séneca");
        this.archivo = archivo;
        club = persistencia.cargar(archivo);
        panelLogin = new PanelLogin(this);
        panelMenu = new PanelMenu(this);

        contenido.add(panelLogin, LOGIN);
        contenido.add(crearPanelTrabajo(), TRABAJO);
        add(contenido, BorderLayout.CENTER);
        add(crearBarraEstado(), BorderLayout.SOUTH);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });
        setSize(1100, 720);
        setLocationRelativeTo(null);
        mostrarLogin();
    }

    private JPanel crearPanelTrabajo() {
        JPanel encabezado = new JPanel(new BorderLayout());
        encabezado.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel titulo = new JLabel("Club Deportivo Séneca");
        titulo.setFont(titulo.getFont().deriveFont(Font.BOLD, 18f));
        encabezado.add(titulo, BorderLayout.WEST);
        encabezado.add(etiquetaUsuario, BorderLayout.EAST);

        JPanel trabajo = new JPanel(new BorderLayout());
        trabajo.add(encabezado, BorderLayout.NORTH);
        trabajo.add(panelMenu, BorderLayout.WEST);
        trabajo.add(panelModulos, BorderLayout.CENTER);
        return trabajo;
    }

    private JPanel crearBarraEstado() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        barra.add(etiquetaMensaje, BorderLayout.CENTER);
        barra.add(etiquetaPendiente, BorderLayout.EAST);
        return barra;
    }

    /**
     * Los módulos se crean al iniciar sesión, según el perfil. Para conectar uno nuevo se agrega una línea aquí con
     * su nombre, su panel y las opciones de consola que reemplaza.
     */
    private void crearModulos() {
        if (permite("1", "2", "16", "17", "47", "48", "56", "57")) {
            agregarModulo("Administración", new PanelAdministracion(this));
        }

        if (permite("8", "9", "10", "11", "12", "19", "20", "21", "22", "23", "24", "27", "28", "29", "30")) {
            agregarModulo("Ventas", new PanelVentas(this));
        }

        if (permite("40", "41", "42", "43", "44", "45", "46")) {
            agregarModulo("Personal", new PanelPersonal(this));
        }
        if (permite("31", "32", "33", "34", "35", "36", "37", "38", "39", "62", "63", "68")) {
            agregarModulo("Deportes", new PanelDeportes(this));
        }

        if (permite("3", "4", "5", "6", "25", "26", "67")) {
            agregarModulo("Reservas", new PanelReservas(this));
        }

        if (permite("65")) {
            agregarModulo("Academia", new PanelAcademia(this));
        }

        if (permite("49", "50", "51", "52", "53", "54", "55", "58", "59", "60", "61", "64", "66", "69", "70")) {
            agregarModulo("Torneos", new PanelTorneos(this));
        }

        if (club.getAcceso().estaAutenticada(sesion)) {
            agregarModulo("Gráficas", new PanelGraficas(this));
        }
    }

    private void agregarModulo(String nombre, PanelModulo panel) {
        modulos.put(nombre, panel);
        panelModulos.add(panel, nombre);
    }

    public EstadoClub getClub() {
        return club;
    }

    public Sesion getSesion() {
        return sesion;
    }

    /** Indica si la sesión puede usar al menos una de las opciones, con las mismas reglas de la consola. */
    public boolean permite(String... opciones) {
        Map<String, MenuPorRol.Opcion> permitidas = MenuPorRol.opciones(club, sesion);
        for (String opcion : opciones) {
            if (permitidas.containsKey(opcion)) {
                return true;
            }
        }
        return false;
    }

    /** Abre el área de trabajo con una sesión ya autenticada. */
    public void iniciarSesion(Sesion nueva) {
        sesion = nueva;
        modulos.clear();
        panelModulos.removeAll();
        moduloActual = null;
        crearModulos();
        panelMenu.mostrarModulos(modulos.keySet());
        etiquetaUsuario.setText(
                club.buscarUsuario(sesion.getUsuarioId()).getNombre() + " " + club.getAcceso().getPerfiles(sesion));
        tarjetas.show(contenido, TRABAJO);

        if (modulos.isEmpty()) {
            mostrarMensaje("Tu cuenta no tiene módulos disponibles.");
        } else {
            mostrarModulo(modulos.keySet().iterator().next());
            mostrarMensaje("Sesión iniciada.");
        }
    }

    public void cerrarSesion() {
        club.getAcceso().cerrarSesion(sesion);
        sesion = null;
        mostrarLogin();
        mostrarMensaje("Sesión cerrada.");
    }

    private void mostrarLogin() {
        panelLogin.actualizar();
        tarjetas.show(contenido, LOGIN);
    }

    public void mostrarModulo(String nombre) {
        moduloActual = modulos.get(nombre);
        moduloActual.actualizar();
        tarjetasModulos.show(panelModulos, nombre);
        panelMenu.marcar(nombre);
    }

    /** Muestra la respuesta de un servicio. Devuelve true si la operación se realizó. */
    public boolean aplicar(ResultadoOperacion resultado) {
        if (resultado.exito()) {
            registrarCambio(resultado.mensaje());
        } else {
            mostrarError(resultado.mensaje());
        }
        return resultado.exito();
    }

    /** Igual que el anterior, para los servicios que solo devuelven un boolean. */
    public boolean aplicar(boolean exito, String mensajeExito, String mensajeRechazo) {
        if (exito) {
            return aplicar(ResultadoOperacion.correcto(mensajeExito));
        } else {
            return aplicar(ResultadoOperacion.rechazo(mensajeRechazo));
        }
    }

    /** Marca que hay datos sin guardar y refresca lo que se está viendo. */
    public void registrarCambio(String mensaje) {
        pendiente = true;
        etiquetaPendiente.setText("Cambios sin guardar");

        if (sesion == null) {
            panelLogin.actualizar();
        } else if (!club.getAcceso().estaAutenticada(sesion)) {
            // Cambiar los perfiles o la clave de la propia cuenta cierra su sesión.
            sesion = null;
            mostrarLogin();
        } else if (moduloActual != null) {
            moduloActual.actualizar();
        }
        mostrarMensaje(mensaje);
    }

    public void mostrarMensaje(String mensaje) {
        etiquetaMensaje.setText(mensaje);
    }

    public void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "No se realizó la operación", JOptionPane.WARNING_MESSAGE);
    }

    public boolean guardar() {
        try {
            persistencia.salvar(archivo, club);
            pendiente = false;
            etiquetaPendiente.setText("");
            mostrarMensaje("Datos guardados.");
            return true;
        } catch (IOException e) {
            mostrarError("No se pudo guardar: " + e.getMessage() + "\nLos cambios siguen en memoria.");
            return false;
        }
    }

    private void salir() {
        if (pendiente) {
            int respuesta = JOptionPane.showConfirmDialog(this, "Hay cambios sin guardar. ¿Guardar antes de salir?",
                    "Salir", JOptionPane.YES_NO_CANCEL_OPTION);
            if (respuesta == JOptionPane.CANCEL_OPTION || respuesta == JOptionPane.CLOSED_OPTION) {
                return;
            }

            if (respuesta == JOptionPane.YES_OPTION && !guardar()) {
                return;
            }
        }
        dispose();
    }

    public static void main(String[] args) {
        Path archivo;
        if (args.length > 0) {
            archivo = Path.of(args[0]);
        } else {
            archivo = Path.of("datos", "demo.json");
        }
        SwingUtilities.invokeLater(() -> {
            try {
                new VentanaPrincipal(archivo).setVisible(true);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, e.getMessage(), "No se pudo abrir el archivo",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
