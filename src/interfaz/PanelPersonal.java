package interfaz;

import java.awt.*;
import java.time.DayOfWeek;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

/** Turnos (41, 42), solicitudes de cambio (43, 44, 45), horario de atención (40) y cobertura (46). */
public class PanelPersonal extends PanelModulo {

    private final DefaultTableModel modeloTurnos = crearModelo("ID", "Empleado", "Día", "Inicio", "Fin");
    private final JTable tablaTurnos = new JTable(modeloTurnos);
    private final JTextField campoIdTurno = new JTextField(15);
    private final JTextField campoEmpleado = new JTextField(15);
    private final JComboBox<DayOfWeek> comboDiaTurno = new JComboBox<>(DayOfWeek.values());
    private final JTextField campoInicioTurno = new JTextField(15);
    private final JTextField campoFinTurno = new JTextField(15);

    private final DefaultTableModel modeloSolicitudes = crearModelo("ID", "Turno", "Empleado", "Propuesta", "Estado");
    private final JTable tablaSolicitudes = new JTable(modeloSolicitudes);
    private final JTextField campoIdSolicitud = new JTextField(15);
    private final JComboBox<String> comboTurnoActual = new JComboBox<>();
    private final JComboBox<DayOfWeek> comboDiaPropuesto = new JComboBox<>(DayOfWeek.values());
    private final JTextField campoInicioPropuesto = new JTextField(15);
    private final JTextField campoFinPropuesto = new JTextField(15);

    private final DefaultTableModel modeloHorarios = crearModelo("Día", "Apertura", "Cierre");
    private final JComboBox<DayOfWeek> comboDiaHorario = new JComboBox<>(DayOfWeek.values());
    private final JTextField campoApertura = new JTextField(15);
    private final JTextField campoCierre = new JTextField(15);

    private final DefaultTableModel modeloCobertura = crearModelo("Día", "Inicio", "Fin", "Faltan entrenadores",
            "Faltan fisioterapeutas");
    private final JLabel etiquetaCobertura = new JLabel(" ");

    public PanelPersonal(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        pestanas.addTab("Turnos", crearPestanaTurnos());
        pestanas.addTab("Solicitudes de cambio", crearPestanaSolicitudes());

        if (ventana.permite("40")) {
            pestanas.addTab("Horario de atención", crearPestanaHorario());
        }

        if (ventana.permite("46")) {
            pestanas.addTab("Cobertura", crearPestana(new JScrollPane(new JTable(modeloCobertura)), etiquetaCobertura));
        }
        add(pestanas, BorderLayout.CENTER);
    }

    private JPanel crearPestanaTurnos() {
        Formulario f = null;
        if (ventana.permite("41")) {
            f = new Formulario("Registrar turno");
            f.agregarCampo("ID del turno", campoIdTurno);
            f.agregarCampo("ID del empleado", campoEmpleado);
            f.agregarCampo("Día", comboDiaTurno);
            f.agregarCampo("Inicio (HH:MM)", campoInicioTurno);
            f.agregarCampo("Fin (HH:MM)", campoFinTurno);
            f.agregarBotones(crearBoton("Registrar turno", this::registrarTurno));
        }
        return crearPestana(new JScrollPane(tablaTurnos), f);
    }

    private JPanel crearPestanaSolicitudes() {
        JPanel abajo = new JPanel(new BorderLayout(8, 8));
        if (ventana.permite("43")) {
            Formulario f = new Formulario("Solicitar cambio de turno");
            f.agregarCampo("ID de la solicitud", campoIdSolicitud);
            f.agregarCampo("Turno actual", comboTurnoActual);
            f.agregarCampo("Nuevo día", comboDiaPropuesto);
            f.agregarCampo("Nuevo inicio (HH:MM)", campoInicioPropuesto);
            f.agregarCampo("Nuevo fin (HH:MM)", campoFinPropuesto);
            f.agregarBotones(crearBoton("Enviar solicitud", this::solicitarCambio));
            abajo.add(f, BorderLayout.CENTER);
        }

        if (ventana.permite("45")) {
            abajo.add(crearFila(crearBoton("Aprobar seleccionada", () -> resolverCambio(true)),
                    crearBoton("Rechazar seleccionada", () -> resolverCambio(false))), BorderLayout.NORTH);
        }
        return crearPestana(new JScrollPane(tablaSolicitudes), abajo);
    }

    private JPanel crearPestanaHorario() {
        Formulario f = new Formulario("Configurar día");
        f.agregarCampo("Día", comboDiaHorario);
        f.agregarCampo("Apertura (HH:MM)", campoApertura);
        f.agregarCampo("Cierre (HH:MM)", campoCierre);
        f.agregarBotones(crearBoton("Guardar horario", this::configurarHorario));
        return crearPestana(new JScrollPane(new JTable(modeloHorarios)), f);
    }

    @Override
    public void actualizar() {
        // TODO 42: club.getPersonal().getTurnos(). Quien no es administrador solo ve los suyos;
        // con esos mismos turnos se llena comboTurnoActual.
        // TODO 44: club.getPersonal().consultarSolicitudes(sesion), que ya filtra por sesión.
        // TODO 40: club.getPersonal().getHorarios(), solo si ventana.permite("40").
        // TODO 46: club.getPersonal().consultarCobertura(sesion), solo si ventana.permite("46").
        // Si no hay déficits, etiquetaCobertura distingue "cobertura completa" de "horario sin configurar".
    }

    private void registrarTurno() {
        // TODO 41: club.getPersonal().registrarTurno(sesion, new Turno(id, empleado, dia, inicio, fin))
        porImplementar("registrar turno");
    }

    private void solicitarCambio() {
        // TODO 43: club.getPersonal().solicitarCambio(sesion, idSolicitud, turnoPropuesto).
        // El turno propuesto lleva el ID del turno actual y el ID de usuario de la sesión.
        porImplementar("solicitar cambio de turno");
    }

    private void resolverCambio(boolean aprobar) {
        // TODO 45: club.getPersonal().resolverCambio(sesion, id, aprobar). La consola siempre registra el cambio,
        // porque un rechazo por cobertura también queda escrito. Revisar cuándo usar ventana.registrarCambio.
        porImplementar("resolver solicitud");
    }

    private void configurarHorario() {
        // TODO 40: club.getPersonal().configurarHorario(sesion, new HorarioAtencion(dia, apertura, cierre))
        porImplementar("configurar horario");
    }
}
