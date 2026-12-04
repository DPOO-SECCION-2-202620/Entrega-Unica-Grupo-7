package interfaz;

import gestores.GestorAcceso;
import gestores.GestorAcceso.Cuenta;
import gestores.GestorAcceso.Perfil;
import java.awt.*;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.usuarios.Jugador;
import modelo.usuarios.Usuario;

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
        mostrarUsuarios();
        mostrarCuentas();
    }

    private void mostrarUsuarios() {
        modeloUsuarios.setRowCount(0);
        for (Usuario usuario : ventana.getClub().getUsuarios()) {
            String estado = "Inactivo";
            if (usuario.estaActivo()) {
                estado = "Activo";
            }
            modeloUsuarios.addRow(new Object[] { usuario.getId(), usuario.getNombre(), estado });
        }
    }

    /** La sal y el hash de la clave nunca se muestran. */
    private void mostrarCuentas() {
        modeloCuentas.setRowCount(0);
        for (Cuenta cuenta : ventana.getClub().getAcceso().getCuentas()) {
            String activa = "No";
            if (cuenta.activa()) {
                activa = "Sí";
            }
            modeloCuentas.addRow(new Object[] { cuenta.usuarioId(), cuenta.login(), cuenta.perfiles(), activa });
        }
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
        String id = leer(campoIdUsuario, "ID");
        String nombre = leer(campoNombreUsuario, "Nombre");

        boolean completado = ventana.getClub().altaUsuario(ventana.getSesion(), id, nombre);

        ventana.aplicar(completado, "Usuario registrado", "ID repetido o datos inválidos");

        if (completado) {
            limpiarUsuario();
        }
    }

    private void registrarEmpleado() {
        String id = leer(campoIdUsuario, "ID");
        String nombre = leer(campoNombreUsuario, "Nombre");

        boolean completado = ventana.getClub().altaEmpleado(ventana.getSesion(), id, nombre);

        ventana.aplicar(completado, "Empleado registrado con el código EMP-" + id, "ID repetido o datos inválidos");

        if (completado) {
            limpiarUsuario();
        }
    }

    private void limpiarUsuario() {
        campoIdUsuario.setText("");
        campoNombreUsuario.setText("");
    }

    private void cambiarEstadoUsuario(boolean activar) {
        int fila = tablaUsuarios.getSelectedRow();
        if (fila == -1) {
            throw new IllegalArgumentException("Selecciona un usuario de la tabla");
        }
        String id = (String) modeloUsuarios.getValueAt(fila, 0);

        ventana.aplicar(
                ventana.getClub().getOperaciones().cambiarEstadoUsuario(ventana.getSesion(), id, activar));
    }

    private Set<Perfil> leerPerfiles() {
        Set<Perfil> perfiles = EnumSet.noneOf(Perfil.class);
        for (Perfil perfil : casillasPerfil.keySet()) {
            if (casillasPerfil.get(perfil).isSelected()) {
                perfiles.add(perfil);
            }
        }
        return perfiles;
    }

    private void habilitarCuenta() {
        String id = leer(campoIdCuenta, "Id cuenta");
        Set<Perfil> perfiles = leerPerfiles();

        Cuenta existe = null;
        for (Cuenta c : ventana.getClub().getAcceso().getCuentas()) {
            if (c.usuarioId().equals(id)) {
                existe = c;
            }
        }

        boolean completado = false;
        if (existe != null) {
            completado = ventana.getClub().actualizarCuenta(ventana.getSesion(), id, existe.login(), perfiles);
        } else {
            String login = leer(campoLoginCuenta, "Login");
            String clave = new String(campoClaveCuenta.getPassword());

            completado = ventana.getClub().habilitarCuenta(ventana.getSesion(), id, login, clave, perfiles);
        }

        campoClaveCuenta.setText("");
        ventana.aplicar(completado, "Cuenta habilitada", "Usuario no valido, perfiles no compatibles, empleado sin registrar o clave corta");



    }

    private void actualizarCuenta() {
        String id = leer(campoIdCuenta, "Id cuenta");
        String login = leer(campoLoginCuenta, "Login");

        Set<Perfil> perfiles = leerPerfiles();
        boolean completado = ventana.getClub().actualizarCuenta(ventana.getSesion(), id, login, perfiles);

        ventana.aplicar(completado, "Cuenta actualizada", "Login no disponible, perfiles no compatibles, empleado sin registrar o ultimo administrador");
    }

    private void restablecerClave() {
        String id = leer(campoIdCuenta, "Id cuenta");
        String clave = new String(campoClaveCuenta.getPassword());

        boolean completado = ventana.getClub().getAcceso().restablecerClave(ventana.getSesion(), id, clave);
        campoClaveCuenta.setText("");

        ventana.aplicar(completado, "Clave restablecida", "La cuenta no existe o la clave es invalida (menos de 8 caracteres)");
    }
}
