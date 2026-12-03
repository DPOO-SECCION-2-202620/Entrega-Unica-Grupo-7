package interfaz;

import gestores.GestorAcceso.Perfil;
import java.awt.*;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.usuarios.Jugador;

/** Jugadores (1, 2), usuarios y empleados (16, 17, 47) y cuentas (48, 56, 57). Solo administrador. */
public class PanelAdministracion extends PanelModulo {

    private final DefaultTableModel modeloJugadores = crearModelo("ID", "Nombre", "Nacimiento");
    private final JTextField campoIdJugador = new JTextField(15);
    private final JTextField campoNombreJugador = new JTextField(15);
    private final JTextField campoNacimiento = new JTextField(15);

    private final DefaultTableModel modeloUsuarios = crearModelo("ID", "Nombre", "Estado");
    private final JTable tablaUsuarios = new JTable(modeloUsuarios);
    private final JTextField campoIdUsuario = new JTextField(15);
    private final JTextField campoNombreUsuario = new JTextField(15);

    private final DefaultTableModel modeloCuentas = crearModelo("ID", "Login", "Perfiles", "Activa");
    private final JTable tablaCuentas = new JTable(modeloCuentas);
    private final JTextField campoIdCuenta = new JTextField(15);
    private final JTextField campoLoginCuenta = new JTextField(15);
    private final JPasswordField campoClaveCuenta = new JPasswordField(15);
    private final Map<Perfil, JCheckBox> casillasPerfil = new EnumMap<>(Perfil.class);

    public PanelAdministracion(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Jugadores", crearPestanaJugadores());
        pestanas.addTab("Usuarios y empleados", crearPestanaUsuarios());
        pestanas.addTab("Cuentas", crearPestanaCuentas());
        add(pestanas, BorderLayout.CENTER);
    }

    private JPanel crearPestanaJugadores() {
        Formulario f = new Formulario("Registrar jugador");
        f.agregarCampo("ID", campoIdJugador);
        f.agregarCampo("Nombre", campoNombreJugador);
        f.agregarCampo("Nacimiento (AAAA-MM-DD)", campoNacimiento);
        f.agregarBotones(crearBoton("Registrar", this::registrarJugador));
        return crearPestana(new JScrollPane(new JTable(modeloJugadores)), f);
    }

    private JPanel crearPestanaUsuarios() {
        Formulario f = new Formulario("Registrar usuario o empleado");
        f.agregarCampo("ID", campoIdUsuario);
        f.agregarCampo("Nombre", campoNombreUsuario);
        f.agregarBotones(crearBoton("Registrar usuario", this::registrarUsuario),
                crearBoton("Registrar empleado", this::registrarEmpleado),
                crearBoton("Dar de baja seleccionado", () -> cambiarEstadoUsuario(false)),
                crearBoton("Reactivar seleccionado", () -> cambiarEstadoUsuario(true)));
        return crearPestana(new JScrollPane(tablaUsuarios), f);
    }

    private JPanel crearPestanaCuentas() {
        JPanel panelPerfiles = new JPanel(new FlowLayout(FlowLayout.LEFT));
        for (Perfil perfil : Perfil.values()) {
            JCheckBox casilla = new JCheckBox(perfil.name());
            casillasPerfil.put(perfil, casilla);
            panelPerfiles.add(casilla);
        }
        Formulario f = new Formulario("Cuenta");
        f.agregarCampo("ID del usuario", campoIdCuenta);
        f.agregarCampo("Login", campoLoginCuenta);
        f.agregarCampo("Clave (cuenta nueva o restablecer)", campoClaveCuenta);
        f.agregarCampo("Perfiles", panelPerfiles);
        f.agregarBotones(crearBoton("Habilitar cuenta", this::habilitarCuenta),
                crearBoton("Actualizar login y perfiles", this::actualizarCuenta),
                crearBoton("Restablecer clave", this::restablecerClave));
        return crearPestana(new JScrollPane(tablaCuentas), f);
    }

    @Override
    public void actualizar() {
        modeloJugadores.setRowCount(0);
        for (Jugador j : ventana.getClub().getJugadores()) {
            modeloJugadores.addRow(new Object[] { j.getId(), j.getUsuario().getNombre(), j.getFechaNacimiento() });
        }
        // TODO: llenar modeloUsuarios con club.getUsuarios().
        // TODO: llenar modeloCuentas con club.getAcceso().getCuentas(); nunca mostrar sal ni hash.
    }

    /** Ejemplo del patrón de los demás botones: leer campos, llamar al servicio y mostrar la respuesta. */
    private void registrarJugador() {
        String id = leer(campoIdJugador, "ID");
        String nombre = leer(campoNombreJugador, "Nombre");
        LocalDate nacimiento = LocalDate.parse(leer(campoNacimiento, "Nacimiento"));

        if (ventana.aplicar(ventana.getClub().getOperaciones().registrarJugador(ventana.getSesion(), id, nombre,
                nacimiento))) {
            campoIdJugador.setText("");
            campoNombreJugador.setText("");
            campoNacimiento.setText("");
        }
    }

    private void registrarUsuario() {
        // TODO 17: club.altaUsuario(sesion, id, nombre), devuelve boolean.
        porImplementar("registrar usuario");
    }

    private void registrarEmpleado() {
        // TODO 16: club.altaEmpleado(sesion, id, nombre), devuelve boolean. Su código es "EMP-" + id.
        porImplementar("registrar empleado");
    }

    private void cambiarEstadoUsuario(boolean activar) {
        // TODO 47: tomar el ID de la fila seleccionada en tablaUsuarios (getSelectedRow() es -1 si no hay).
        // club.getOperaciones().cambiarEstadoUsuario(sesion, id, activar)
        porImplementar("cambiar estado de usuario");
    }

    private void habilitarCuenta() {
        // TODO 57: si el usuario no tiene cuenta, club.habilitarCuenta(sesion, id, login, clave, perfiles);
        // si ya la tiene, club.actualizarCuenta(sesion, id, login, perfiles). Ambos devuelven boolean.
        porImplementar("habilitar cuenta");
    }

    private void actualizarCuenta() {
        // TODO 56: club.actualizarCuenta(sesion, id, login, perfiles), devuelve boolean.
        porImplementar("actualizar cuenta");
    }

    private void restablecerClave() {
        // TODO 48: club.getAcceso().restablecerClave(sesion, id, clave), devuelve boolean.
        porImplementar("restablecer clave");
    }
}
