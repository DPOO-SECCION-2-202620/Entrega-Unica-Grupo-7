package interfaz;

import gestores.GestorPersonal.Deficit;
import java.awt.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import aplicacion.ResultadoOperacion;
import modelo.administracion.HorarioAtencion;
import modelo.administracion.SolicitudCambioTurno;
import modelo.administracion.Turno;
import aplicacion.ResultadoOperacion;
import modelo.administracion.SolicitudCambioTurno;

/** Turnos (41, 42), solicitudes de cambio (43, 44, 45), horario de atención (40) y cobertura (46). */
public class PanelPersonal extends PanelModulo {

    private final DefaultTableModel modeloTurnos = crearModelo("ID", "Empleado", "Día", "Inicio", "Fin");
    private final JTable tablaTurnos = new JTable(modeloTurnos);
    private final JTextField campoIdTurno = new JTextField(15);
    private final JTextField campoEmpleado = new JTextField(15);
    private final JComboBox<DayOfWeek> comboDiaTurno = new JComboBox<>(DayOfWeek.values());
    private final JTextField campoInicioTurno = new JTextField(15);
    private final JTextField campoFinTurno = new JTextField(15);

    private final DefaultTableModel modeloSolicitudes = crearModelo("ID", "Turno", "Empleado", "Propuesta", "Estado",
            "Motivo");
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
        mostrarTurnos();
        mostrarSolicitudes();
        if (ventana.permite("40")) {
            mostrarHorarios();
        }
        if (ventana.permite("46")) {
            mostrarCobertura();
        }
    }

    /** El administrador ve todos los turnos; los demás, los suyos. Solo se puede pedir cambio de un turno propio. */
    private void mostrarTurnos() {
        boolean administrador = ventana.getClub().getOperaciones().esAdministrador(ventana.getSesion());
        Object seleccionado = comboTurnoActual.getSelectedItem();
        modeloTurnos.setRowCount(0);
        comboTurnoActual.removeAllItems();
        for (Turno turno : ventana.getClub().getPersonal().getTurnos()) {
            boolean propio = turno.empleadoId().equals(ventana.getSesion().getUsuarioId());
            if (administrador || propio) {
                modeloTurnos.addRow(new Object[] { turno.id(), turno.empleadoId(), turno.dia(), turno.inicio(),
                        turno.fin() });
            }
            if (propio) {
                comboTurnoActual.addItem(turno.id());
            }
        }
        if (seleccionado != null) {
            comboTurnoActual.setSelectedItem(seleccionado);
        }
    }

    private void mostrarSolicitudes() {
        modeloSolicitudes.setRowCount(0);
        for (SolicitudCambioTurno solicitud : ventana.getClub().getPersonal()
                .consultarSolicitudes(ventana.getSesion())) {
            Turno propuesto = solicitud.propuesto();
            String propuesta = propuesto.dia() + " " + propuesto.inicio() + "-" + propuesto.fin();
            modeloSolicitudes.addRow(new Object[] { solicitud.id(), solicitud.anterior().id(), solicitud.empleadoId(),
                    propuesta, solicitud.estado(), solicitud.motivo() });
        }
    }

    private void mostrarHorarios() {
        modeloHorarios.setRowCount(0);
        for (HorarioAtencion horario : ventana.getClub().getPersonal().getHorarios()) {
            modeloHorarios.addRow(new Object[] { horario.dia(), horario.inicio(), horario.fin() });
        }
    }

    private void mostrarCobertura() {
        List<Deficit> faltantes = ventana.getClub().getPersonal().consultarCobertura(ventana.getSesion());
        modeloCobertura.setRowCount(0);
        for (Deficit deficit : faltantes) {
            modeloCobertura.addRow(new Object[] { deficit.dia(), deficit.inicio(), deficit.fin(),
                    deficit.entrenadoresFaltantes(), deficit.fisioterapeutasFaltantes() });
        }

        if (ventana.getClub().getPersonal().getHorarios().isEmpty()) {
            etiquetaCobertura.setText("Horario de atención aún no configurado.");
        } else if (faltantes.isEmpty()) {
            etiquetaCobertura.setText("Cobertura completa: 2 entrenadores y 1 fisioterapeuta en todo el horario.");
        } else {
            etiquetaCobertura.setText("Intervalos sin personal suficiente: " + faltantes.size());
        }
    }

    private void registrarTurno() {
        String id = leer(campoIdTurno, "ID del turno");
        String empleado = leer(campoEmpleado, "ID del empleado");
        DayOfWeek dia = (DayOfWeek) comboDiaTurno.getSelectedItem();
        LocalTime inicio = LocalTime.parse(leer(campoInicioTurno, "Inicio"));
        LocalTime fin = LocalTime.parse(leer(campoFinTurno, "Fin"));

        Turno turno = new Turno(id, empleado, dia, inicio, fin);
        boolean completado = ventana.aplicar(
                ventana.getClub().getPersonal().registrarTurno(ventana.getSesion(), turno));

        if (completado) {
            campoIdTurno.setText("");
            campoEmpleado.setText("");
            campoInicioTurno.setText("");
            campoFinTurno.setText("");
        }
    }

    /** La propuesta conserva el ID del turno actual y solo cambia el día y las horas. */
    private void solicitarCambio() {
        String id = leer(campoIdSolicitud, "ID de la solicitud");
        String turnoActual = (String) comboTurnoActual.getSelectedItem();
        if (turnoActual == null) {
            throw new IllegalArgumentException("No tienes turnos para cambiar");
        }
        DayOfWeek dia = (DayOfWeek) comboDiaPropuesto.getSelectedItem();
        LocalTime inicio = LocalTime.parse(leer(campoInicioPropuesto, "Nuevo inicio"));
        LocalTime fin = LocalTime.parse(leer(campoFinPropuesto, "Nuevo fin"));

        Turno propuesto = new Turno(turnoActual, ventana.getSesion().getUsuarioId(), dia, inicio, fin);
        boolean completado = ventana.aplicar(
                ventana.getClub().getPersonal().solicitarCambio(ventana.getSesion(), id, propuesto));

        if (completado) {
            campoIdSolicitud.setText("");
            campoInicioPropuesto.setText("");
            campoFinPropuesto.setText("");
        }
    }

    private void resolverCambio(boolean aprobar) {
        int pos = tablaSolicitudes.getSelectedRow();
        if (pos == -1) {
            throw new IllegalArgumentException("Fila seleccionada invalida");
        }

        String id = (String) modeloSolicitudes.getValueAt(pos, 0);
        Object estado = modeloSolicitudes.getValueAt(pos, 4);
        if (!(estado.equals(SolicitudCambioTurno.Estado.PENDIENTE))) {
            throw new IllegalArgumentException("La solicitud ya ha sido resuelta");
        }

        ResultadoOperacion result = ventana.getClub().getPersonal().resolverCambio(ventana.getSesion(), id, aprobar);
        ventana.registrarCambio(result.mensaje());

        if (!result.exito()) {
            ventana.mostrarError(result.mensaje());
        }


    }

    private void configurarHorario() {
        DayOfWeek dia = (DayOfWeek) comboDiaHorario.getSelectedItem();
        LocalTime apertura = LocalTime.parse(leer(campoApertura, "Apertura"));
        LocalTime cierre = LocalTime.parse(leer(campoCierre, "Cierre"));

        HorarioAtencion horario = new HorarioAtencion(dia, apertura, cierre);
        boolean completado = ventana.aplicar(
                ventana.getClub().getPersonal().configurarHorario(ventana.getSesion(), horario));

        if (completado) {
            campoApertura.setText("");
            campoCierre.setText("");
        }
    }
}
