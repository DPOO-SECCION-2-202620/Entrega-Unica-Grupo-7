package interfaz;

import gestores.GestorAcceso;
import gestores.GestorAcceso.Perfil;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import modelo.ventas.DetalleVenta;

/**
 * Inventario (8, 9, 10, 19, 20), venta (11), historial (12), sugerencias (21 a 24), bebidas (27), códigos (28) y
 * mensualidades (29, 30).
 */
public class PanelVentas extends PanelModulo {

    // Inventario
    private final JComboBox<String> comboUbicacion = new JComboBox<>();
    private final DefaultTableModel modeloInventario = crearModelo("ID", "Nombre", "Rubro", "Precio", "Existencias");
    private final JTable tablaInventario = new JTable(modeloInventario);
    private final JSpinner campoReabastecer = crearCantidad();
    private final JComboBox<String> comboDestino = new JComboBox<>();
    private final JTextField campoNuevaUbicacion = new JTextField(12);

    // Datos de producto, usados para registrar o para sugerir
    private final JTextField campoIdSugerencia = new JTextField(15);
    private final JTextField campoIdProducto = new JTextField(15);
    private final JTextField campoNombreProducto = new JTextField(15);
    private final JTextField campoCategoria = new JTextField(15);
    private final JTextField campoPrecio = new JTextField(15);
    private final JComboBox<String> comboTipo = new JComboBox<>(new String[] { "Artículo", "Bebida", "Snack" });
    private final JCheckBox casillaCaliente = new JCheckBox("Bebida caliente");
    private final JTextField campoAlergenos = new JTextField(15);
    private final JComboBox<String> comboUbicacionProducto = new JComboBox<>();
    private final JSpinner campoExistencias = crearCantidad();

    // Venta
    private final List<DetalleVenta> carrito = new ArrayList<>();
    private final DefaultTableModel modeloCarrito = crearModelo("Producto", "Cantidad", "Unitario", "Subtotal");
    private final JTable tablaCarrito = new JTable(modeloCarrito);
    private final JTextField campoIdVenta = new JTextField(15);
    private final JTextField campoComprador = new JTextField(15);
    private final JComboBox<String> comboRubro = new JComboBox<>(new String[] { "TIENDA", "CAFETERIA" });
    private final JComboBox<String> comboUbicacionVenta = new JComboBox<>();
    private final JComboBox<String> comboProducto = new JComboBox<>();
    private final JSpinner campoCantidad = crearCantidad();
    private final JTextField campoCodigo = new JTextField(15);
    private final JComboBox<String> comboBono = new JComboBox<>();
    private final JTextField campoPropina = new JTextField("0", 15);
    private final JTextField campoPuntos = new JTextField("0", 15);
    private final JLabel etiquetaResumen = new JLabel("Subtotal: $0.00");

    // Historial
    private final DefaultTableModel modeloVentas = crearModelo("ID", "Fecha", "Rubro", "Total", "Propina");
    private final JTable tablaVentas = new JTable(modeloVentas);
    private final DefaultTableModel modeloDetalles = crearModelo("Producto", "Cantidad", "Unitario", "Subtotal");
    private final JLabel etiquetaTotal = new JLabel(" ");

    // Sugerencias
    private final JTextField campoAutor = new JTextField(12);
    private final DefaultTableModel modeloSugerencias = crearModelo("ID", "Producto", "Ubicación", "Precio", "Cantidad",
            "Alérgenos", "Estado");
    private final JTable tablaSugerencias = new JTable(modeloSugerencias);
    private final JTextField campoAlergenosPendientes = new JTextField(20);

    // Mensualidades, códigos y bebidas
    private final DefaultTableModel modeloPagos = crearModelo("ID", "Socio", "Periodo", "Fecha de pago", "Importe");
    private final JTextField campoIdPago = new JTextField(15);
    private final JTextField campoSocio = new JTextField(15);
    private final JTextField campoImporte = new JTextField(15);
    private final JTextField campoFechaPago = new JTextField(15);
    private final JTextField campoPeriodo = new JTextField(15);
    private final DefaultTableModel modeloCodigos = crearModelo("Empleado", "Nombre", "Código");
    private final JTextField campoUsuarioBebida = new JTextField(15);

    public PanelVentas(VentanaPrincipal ventana) {
        super(ventana);
        JTabbedPane pestanas = new JTabbedPane();
        if (ventana.permite("9")) {
            pestanas.addTab("Inventario", crearPestanaInventario());
        }

        if (ventana.permite("8", "21")) {
            pestanas.addTab("Nuevo producto", crearPestanaProducto());
        }

        if (ventana.permite("11")) {
            pestanas.addTab("Vender", crearPestanaVenta());
        }

        if (ventana.permite("12")) {
            pestanas.addTab("Historial", crearPestanaHistorial());
        }

        if (ventana.permite("23")) {
            pestanas.addTab("Sugerencias", crearPestanaSugerencias());
        }

        if (ventana.permite("29", "30")) {
            pestanas.addTab("Mensualidades", crearPestanaMensualidades());
        }

        if (ventana.permite("28")) {
            pestanas.addTab("Códigos", crearPestana(new JScrollPane(new JTable(modeloCodigos)), null));
        }

        if (ventana.permite("27")) {
            pestanas.addTab("Bebidas", crearPestanaBebidas());
        }
        add(pestanas, BorderLayout.CENTER);
    }

    private static JSpinner crearCantidad() {
        return new JSpinner(new SpinnerNumberModel(1, 1, 100000, 1));
    }

    private static JPanel ubicarArriba(JComponent formulario) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(formulario, BorderLayout.NORTH);
        return panel;
    }

    private JPanel crearPestanaInventario() {
        JPanel acciones = new JPanel(new GridLayout(0, 1, 0, 6));
        if (ventana.permite("10")) {
            acciones.add(crearFila(new JLabel("Cantidad que ingresa"), campoReabastecer,
                    crearBoton("Reabastecer seleccionado", this::reabastecer)));
        }

        if (ventana.permite("20")) {
            acciones.add(crearFila(new JLabel("Destino"), comboDestino,
                    crearBoton("Trasladar seleccionado", this::trasladar)));
        }

        if (ventana.permite("19")) {
            acciones.add(crearFila(new JLabel("Nueva ubicación"), campoNuevaUbicacion,
                    crearBoton("Registrar ubicación", this::registrarUbicacion)));
        }
        JPanel pestana = crearPestana(new JScrollPane(tablaInventario), acciones);
        pestana.add(crearFila(new JLabel("Ubicación"), comboUbicacion,
                crearBoton("Consultar", this::mostrarInventario)), BorderLayout.NORTH);
        return pestana;
    }

    private JPanel crearPestanaProducto() {
        Formulario f = new Formulario("Datos del producto");
        f.agregarCampo("ID", campoIdProducto);
        f.agregarCampo("Nombre", campoNombreProducto);
        f.agregarCampo("Categoría", campoCategoria);
        f.agregarCampo("Precio", campoPrecio);
        f.agregarCampo("Tipo", comboTipo);
        f.agregarCampo("", casillaCaliente);
        f.agregarCampo("Alérgenos del snack (por coma, ninguno o pendiente)", campoAlergenos);
        f.agregarCampo("Ubicación", comboUbicacionProducto);
        f.agregarCampo("Existencias iniciales", campoExistencias);
        if (ventana.permite("8")) {
            f.agregarBotones(crearBoton("Registrar producto", this::registrarProducto));
        }

        if (ventana.permite("21")) {
            f.agregarCampo("ID de la sugerencia", campoIdSugerencia);
            f.agregarBotones(crearBoton("Enviar como sugerencia", this::sugerirProducto));
        }
        return crearPestana(ubicarArriba(f), null);
    }

    private JPanel crearPestanaVenta() {
        Formulario f = new Formulario("Venta");
        f.agregarCampo("ID de la venta", campoIdVenta);
        f.agregarCampo("ID del comprador", campoComprador);
        f.agregarCampo("Rubro", comboRubro);
        f.agregarCampo("Ubicación", comboUbicacionVenta);
        f.agregarCampo("Producto", comboProducto);
        f.agregarCampo("Cantidad", campoCantidad);
        f.agregarBotones(crearBoton("Agregar", this::agregarAlCarrito),
                crearBoton("Quitar seleccionado", this::quitarDelCarrito));

        Formulario pago = new Formulario("Pago");
        pago.agregarCampo("Código de descuento (opcional)", campoCodigo);
        pago.agregarCampo("Bono del comprador", comboBono);
        pago.agregarCampo("Propina", campoPropina);
        pago.agregarCampo("Puntos a redimir", campoPuntos);
        pago.agregarBotones(crearBoton("Consultar comprador", this::consultarComprador),
                crearBoton("Registrar venta", this::registrarVenta));

        JPanel izquierda = new JPanel();
        izquierda.setLayout(new BoxLayout(izquierda, BoxLayout.Y_AXIS));
        izquierda.add(f);
        izquierda.add(pago);

        JPanel pestana = crearPestana(new JScrollPane(tablaCarrito), etiquetaResumen);
        pestana.add(ubicarArriba(izquierda), BorderLayout.WEST);
        return pestana;
    }

    private JPanel crearPestanaHistorial() {
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(tablaVentas),
                new JScrollPane(new JTable(modeloDetalles)));
        division.setResizeWeight(0.6);
        tablaVentas.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalles();
            }
        });
        return crearPestana(division, etiquetaTotal);
    }

    private JPanel crearPestanaSugerencias() {
        JPanel acciones = new JPanel(new GridLayout(0, 1, 0, 6));
        if (ventana.permite("22")) {
            acciones.add(crearFila(crearBoton("Aprobar seleccionada", () -> resolverSugerencia(true)),
                    crearBoton("Rechazar seleccionada", () -> resolverSugerencia(false))));
        }

        if (ventana.permite("24")) {
            acciones.add(crearFila(new JLabel("Alérgenos"), campoAlergenosPendientes,
                    crearBoton("Completar en la seleccionada", this::completarAlergenos)));
        }
        JPanel pestana = crearPestana(new JScrollPane(tablaSugerencias), acciones);
        if (ventana.getClub().getOperaciones().esAdministrador(ventana.getSesion())) {
            pestana.add(crearFila(new JLabel("ID del empleado autor"), campoAutor,
                    crearBoton("Consultar", this::mostrarSugerencias)), BorderLayout.NORTH);
        }
        return pestana;
    }

    private JPanel crearPestanaMensualidades() {
        Formulario f = null;
        if (ventana.permite("29")) {
            f = new Formulario("Registrar mensualidad");
            f.agregarCampo("ID del pago", campoIdPago);
            f.agregarCampo("ID del socio", campoSocio);
            f.agregarCampo("Importe", campoImporte);
            f.agregarCampo("Fecha de pago (AAAA-MM-DD)", campoFechaPago);
            f.agregarCampo("Mensualidad (AAAA-MM)", campoPeriodo);
            f.agregarBotones(crearBoton("Registrar pago", this::registrarMensualidad));
        }
        return crearPestana(new JScrollPane(new JTable(modeloPagos)), f);
    }

    private JPanel crearPestanaBebidas() {
        Formulario f = new Formulario("Confirmar consumo o entrega de bebida caliente");
        if (puedeElegirUsuario()) {
            f.agregarCampo("ID del usuario", campoUsuarioBebida);
        }
        f.agregarBotones(crearBoton("Confirmar", this::terminarBebida));
        return crearPestana(ubicarArriba(f), null);
    }

    private void llenarUbicaciones(JComboBox<String> combo){
        Object seleccionado = combo.getSelectedItem();
        combo.removeAllItems();
        for (String ubi : ventana.getClub().getInventario().getUbicaciones()) {
            combo.addItem(ubi);
        }
        if (seleccionado != null) {
            combo.setSelectedItem(seleccionado);
        }

    }

    @Override
    public void actualizar() {
        llenarUbicaciones(comboDestino);
        llenarUbicaciones(comboUbicacion);
        llenarUbicaciones(comboUbicacionProducto);
        llenarUbicaciones(comboUbicacionVenta);
        
        // TODO 12: club.getVentas().getVentasRegistradas(), solo si ventana.permite("12"), y el total.
        // TODO 28: club.getVentas().getEmpleados(), solo si ventana.permite("28").
        // TODO 30: club.getOperaciones().consultarPagos(sesion), solo si ventana.permite("30").
        mostrarInventario();
        mostrarSugerencias();
    }

    private void mostrarInventario() {
        // TODO 9: club.getInventario().getProductos(ubicacion) y consultarStock(ubicacion, producto).
    }

    private void reabastecer() {
        // TODO 10: club.getVentas().reabastecer(sesion, ubicacion, producto, cantidad), devuelve boolean.
        // El producto sale de club.getInventario().buscarProducto(ubicacion, idDeLaFila).
        porImplementar("reabastecer");
    }

    private void trasladar() {
        // TODO 20: club.getVentas().trasladarProducto(sesion, id, origen, destino), devuelve boolean.
        porImplementar("trasladar producto");
    }

    private void registrarUbicacion() {
        // TODO 19: club.getVentas().registrarUbicacion(sesion, ubicacion), devuelve boolean.
        porImplementar("registrar ubicación");
    }

    private void registrarProducto() {
        // TODO 8: crear Articulo, Bebida o Snack según comboTipo (ver leerProducto y leerAlergenos en ConsolaClub)
        // y llamar a club.getVentas().registrarProducto(sesion, ubicacion, producto, existencias).
        // El ID 0 no se admite y el ID no puede repetirse. Conviene un método leerProducto() para usarlo también
        // en sugerirProducto.
        porImplementar("registrar producto");
    }

    private void sugerirProducto() {
        // TODO 21: club.getVentas().sugerirProducto(sesion, id, autor, producto, ubicacion, cantidad).
        // El autor es club.getVentas().buscarEmpleadoPorCodigo("EMP-" + sesion.getUsuarioId()).
        porImplementar("sugerir producto");
    }

    private void agregarAlCarrito() {
        // TODO 11: crear new DetalleVenta(producto, cantidad), guardarlo en carrito y en modeloCarrito.
        // Todos los productos deben ser del rubro y la ubicación elegidos: decidir qué pasa si cambian con el
        // carrito lleno. Si el producto es un Snack, mostrar sus alérgenos.
        porImplementar("agregar al carrito");
    }

    private void quitarDelCarrito() {
        // TODO 11: quitar la fila seleccionada de carrito y de modeloCarrito.
        porImplementar("quitar del carrito");
    }

    private void consultarComprador() {
        // TODO 11: con club.buscarUsuario(id), mostrar los puntos (club.getVentas().consultarPuntos(id)) y llenar
        // comboBono con club.getBonos().consultarSinUsar(sesion, id), dejando una opción sin bono.
        porImplementar("consultar comprador");
    }

    private void registrarVenta() {
        // TODO 11: confirmar y llamar a club.getVentas().procesarVenta(sesion, id, comprador, rubro, fecha, carrito,
        // codigo, propina, puntos, ubicacion, bonoId), que devuelve boolean. Código y bono van en null si no se usan.
        // Antes, validarBono(comprador, bonoId, codigo) devuelve el motivo del rechazo o null.
        // Al terminar, vaciar el carrito y mostrar el recibo con club.getVentas().buscarVenta(id).
        porImplementar("registrar venta");
    }

    private void mostrarDetalles() {
        // TODO 12: llenar modeloDetalles con los detalles de la venta seleccionada (o vaciarlo si no hay).
    }

    private void mostrarSugerencias() {
        // TODO 23: club.getVentas().consultarSugerencias(sesion, autor). El administrador escribe el autor;
        // los demás consultan las suyas con sesion.getUsuarioId().
    }

    private void resolverSugerencia(boolean aprobar) {
        // TODO 22: club.getVentas().resolverSugerencia(sesion, id, aprobar), devuelve boolean.
        porImplementar("resolver sugerencia");
    }

    private void completarAlergenos() {
        // TODO 24: club.getVentas().completarAlergenosSugerencia(sesion, id, autor, alergenos), devuelve boolean.
        porImplementar("completar alérgenos");
    }

    private void registrarMensualidad() {
        // TODO 29: club.getOperaciones().registrarPago(sesion, new PagoMensualidad(id, jugador, importe, fecha,
        // periodo)). El jugador sale de club.buscarJugador(id).
        porImplementar("registrar mensualidad");
    }

    /** El personal confirma la bebida de cualquier usuario; un socio, solo la suya. */
    private boolean puedeElegirUsuario() {
        GestorAcceso acceso = ventana.getClub().getAcceso();
        return acceso.tienePerfil(ventana.getSesion(), Perfil.ADMINISTRADOR)
                || acceso.tienePerfil(ventana.getSesion(), Perfil.EMPLEADO);
    }

    private void terminarBebida() {
        // TODO 27: club.getSeguridad().finalizarBebida(sesion, usuarioId), devuelve boolean.
        porImplementar("confirmar bebida");
    }
}
