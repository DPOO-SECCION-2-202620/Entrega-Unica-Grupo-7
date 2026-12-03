package interfaz;

import java.awt.*;
import javax.swing.*;

import gestores.GestorAcceso;

/** Acceso: iniciar sesión (13), crear perfil base (18) y crear el primer administrador (15). */
public class PanelLogin extends PanelModulo {

    private final JTabbedPane pestanas = new JTabbedPane();

    private final JTextField campoLogin = new JTextField(20);
    private final JPasswordField campoClave = new JPasswordField(20);

    private final JTextField campoIdPerfil = new JTextField(20);
    private final JTextField campoNombrePerfil = new JTextField(20);
    private final JTextField campoLoginPerfil = new JTextField(20);
    private final JPasswordField campoClavePerfil = new JPasswordField(20);

    private final JTextField campoIdAdmin = new JTextField(20);
    private final JTextField campoNombreAdmin = new JTextField(20);
    private final JPasswordField campoClaveAdmin = new JPasswordField(20);
    private final JPanel pestanaAdmin = crearFormularioAdmin();

    public PanelLogin(VentanaPrincipal ventana) {
        super(ventana);
        pestanas.addTab("Iniciar sesión", crearFormularioLogin());
        pestanas.addTab("Crear perfil", crearFormularioPerfil());

        JPanel centro = new JPanel(new GridBagLayout());
        centro.add(pestanas);
        add(centro, BorderLayout.CENTER);
    }

    private JPanel crearFormularioLogin() {
        Formulario f = new Formulario("Club Deportivo Séneca");
        f.agregarCampo("Login", campoLogin);
        f.agregarCampo("Clave", campoClave);
        JButton botonEntrar = crearBoton("Entrar", this::iniciarSesion);
        campoClave.addActionListener(e -> botonEntrar.doClick());
        f.agregarBotones(botonEntrar);
        return f;
    }

    private JPanel crearFormularioPerfil() {
        Formulario f = new Formulario("Perfil base");
        f.agregarCampo("ID", campoIdPerfil);
        f.agregarCampo("Nombre", campoNombrePerfil);
        f.agregarCampo("Login", campoLoginPerfil);
        f.agregarCampo("Clave (mínimo 8 caracteres)", campoClavePerfil);
        f.agregarBotones(crearBoton("Crear perfil", this::crearPerfil));
        return f;
    }

    private JPanel crearFormularioAdmin() {
        Formulario f = new Formulario("Primer administrador");
        f.agregarCampo("ID", campoIdAdmin);
        f.agregarCampo("Nombre", campoNombreAdmin);
        f.agregarCampo("Clave (mínimo 8 caracteres)", campoClaveAdmin);
        f.agregarBotones(crearBoton("Crear administrador", this::crearAdministrador));
        return f;
    }

    @Override
    public void actualizar() {
        campoClave.setText("");
        pestanas.remove(pestanaAdmin);
        if (ventana.getClub().getAcceso().puedeCrearAdministradorInicial()) {
            pestanas.addTab("Primer administrador", pestanaAdmin);
        }
    }

    private void iniciarSesion() {
        String login = leer(campoLogin, "Login");
        String clave = new String(campoClave.getPassword());

        GestorAcceso.Sesion acceso = ventana.getClub().getAcceso().autenticar(login, clave);
        if (acceso ==  null) {
            ventana.mostrarError("Credenciales incorrectas.");
        } else {
            ventana.iniciarSesion(acceso);
        }
    }

    private void crearPerfil() {
        String id = leer(campoIdPerfil, "ID");
        String nombre = leer(campoNombrePerfil, "Nombre");
        String login = leer(campoLoginPerfil, "Login");
        String clave = new String(campoClavePerfil.getPassword());

        boolean creado = ventana.getClub().registrarCuentaBase(id, nombre, login, clave);
        ventana.aplicar(creado, "El perfil ha sido creado exitosamente!", "Error al crear el perfil");

        if (creado) {
            campoIdPerfil.setText("");
            campoNombrePerfil.setText("");
            campoLoginPerfil.setText("");
            campoClavePerfil.setText("");
        }
    }

    private void crearAdministrador() {
        String id = leer(campoIdAdmin, "ID");
        String nombre = leer(campoNombreAdmin, "Nombre");
        String clave = new String(campoClaveAdmin.getPassword());

        boolean creado = ventana.getClub().crearAdministradorInicial(id, nombre, clave);
        ventana.aplicar(creado, "El perfil de Administrador ha sido creado exitosamente!", "Error al crear el perfil de Administrador");
        if (creado) {
            campoIdAdmin.setText("");
            campoNombreAdmin.setText("");
            campoClaveAdmin.setText("");
        }
    }
}
