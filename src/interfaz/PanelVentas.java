package interfaz;

import gestores.GestorAcceso;
import gestores.GestorAcceso.Perfil;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.time.LocalDate;
import java.time.ZoneId;

import modelo.ventas.Articulo;
import modelo.ventas.Bebida;
import modelo.ventas.DetalleVenta;
import modelo.ventas.Producto;
import modelo.ventas.Snack;
import modelo.ventas.Dinero;
import modelo.socios.PagoMensualidad;
import modelo.usuarios.Empleado;
import modelo.usuarios.Jugador;
import modelo.usuarios.Usuario;
import modelo.ventas.BonoDescuento;
import modelo.ventas.SugerenciaProducto;
import modelo.ventas.Venta;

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
    private final List<Producto> productosVenta = new ArrayList<>();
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

    private void llenarProductosVenta() {
        String ubi = (String) comboUbicacionVenta.getSelectedItem();
        String rubro = (String) comboRubro.getSelectedItem();
        productosVenta.clear();
        comboProducto.removeAllItems();
        if (ubi == null) {
            return;
        }
        for (Producto prod : ventana.getClub().getInventario().getProductos(ubi)) {
            if (prod.getRubro().equals(rubro)) {
                productosVenta.add(prod);
                comboProducto.addItem(prod.getNombre() + " ($" + prod.getPrecio() + ")");
            }
        }
    }

    private JPanel crearPestanaVenta() {
        comboRubro.addActionListener(e -> llenarProductosVenta());
        comboUbicacionVenta.addActionListener(e -> llenarProductosVenta());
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
        llenarProductosVenta();
        
        if (ventana.permite("12")) {
            mostrarVentas();
        }
        if (ventana.permite("28")) {
            mostrarCodigos();
        }
        if (ventana.permite("30")) {
            mostrarPagos();
        }

        mostrarInventario();
        mostrarSugerencias();
    }

    private void mostrarInventario() {
        String ubi = (String) comboUbicacion.getSelectedItem();
        modeloInventario.setRowCount(0);
        for (Producto prod : ventana.getClub().getInventario().getProductos(ubi)) {
            modeloInventario.addRow(new Object[]{
                prod.getId(),
                prod.getNombre(),
                prod.getRubro(),
                prod.getPrecio(),
                ventana.getClub().getInventario().consultarStock(ubi, prod)
            });
        }

    }

    private String leerProdSeleccionado(){
        int fila = tablaInventario.getSelectedRow();
        if (fila == -1) {
            throw new IllegalArgumentException("Selecciona un producto de la tabla");
        }
        return (String) modeloInventario.getValueAt(fila, 0);
    }

    private void reabastecer() {
        String ubi = (String) comboUbicacion.getSelectedItem();
        String id = leerProdSeleccionado();
        int cantidad = (Integer) campoReabastecer.getValue();

        Producto prod = ventana.getClub().getInventario().buscarProducto(ubi, id);
        boolean completado = ventana.getClub().getVentas().reabastecer(ventana.getSesion(), ubi, prod, cantidad);

        ventana.aplicar(completado, "Producto reabastecido", "Reabastecimiento invalido o sin permiso");
    }

    private void trasladar() {
        String id = leerProdSeleccionado();
        String ori = (String) comboUbicacion.getSelectedItem();
        String des = (String) comboDestino.getSelectedItem();

        boolean completado = ventana.getClub().getVentas().trasladarProducto(ventana.getSesion(), id, ori, des);

        
        ventana.aplicar(completado, "Producto trasladado", "Traslado invalido o sin permiso");
    }

    private void registrarUbicacion() {
        String ubi = leer(campoNuevaUbicacion, "Nueva ubicacion");

        boolean completado = ventana.getClub().getVentas().registrarUbicacion(ventana.getSesion(), ubi);

        ventana.aplicar(completado, "Ubicacion registrada", "Ubicacion no valida o repetida");

        if (completado) {
            campoNuevaUbicacion.setText("");
        }
    }



    private List<String> leerAlergenos(JTextField campo) {
        String texto = leer(campo, "Alergenos");
        if (texto.equalsIgnoreCase("pendiente")) {
            return null;
        }

        if (texto.equalsIgnoreCase("ninguno")) {
            return List.of();
        }

        List<String> resultado = new ArrayList<>();
        for (String alergeno : texto.split(",", -1)) {

            if (alergeno.isBlank()) {
                throw new IllegalArgumentException("Alérgeno vacío. Declara ninguno o pendiente explícitamente.");
            }

            resultado.add(alergeno.trim());
        }
        return resultado;
    }

    private Producto leerProducto() {
        String id = leer(campoIdProducto, "ID producto");
        if (id.equals("0") || ventana.getClub().getInventario().buscarProductoCatalogo(id) != null) {
            throw new IllegalArgumentException("Ese ID está reservado o ya existe");
        }

        String nombre = leer(campoNombreProducto, "Nombre producto");
        String categoria = leer(campoCategoria, "Categoria producto");
        Double precio = Double.parseDouble(leer(campoPrecio, "Precio"));
        
        String tipo = (String) comboTipo.getSelectedItem();
        if (tipo.equals("Artículo")) {
            return new Articulo(id, nombre, categoria, precio);
        } else if (tipo.equals("Bebida")) {
            return new Bebida(id, nombre, categoria, precio, casillaCaliente.isSelected());
        } else {
            return new Snack(id, nombre, categoria, precio, leerAlergenos(campoAlergenos));
        }
    }


    private void registrarProducto() {
        String ubi = (String) comboUbicacionProducto.getSelectedItem();
        int exist = (Integer) campoExistencias.getValue();
        Producto prod = leerProducto();

        boolean completado = ventana.getClub().getVentas().registrarProducto(ventana.getSesion(), ubi, prod, exist);
        
        ventana.aplicar(completado, "Producto registrado", "Producto invalido, repetido o sin alergenos declarados");

        if (completado) {
            campoIdProducto.setText("");
            campoNombreProducto.setText("");
            campoCategoria.setText("");
            campoPrecio.setText("");
            campoAlergenos.setText("");
            casillaCaliente.setSelected(false);
            campoExistencias.setValue(1);
        }
        
    }

    private void sugerirProducto() {
        String id = leer(campoIdSugerencia, "ID de la sugerencia");
        String ubi = (String) comboUbicacionProducto.getSelectedItem();
        int cantidad = (Integer) campoExistencias.getValue();
        Producto prod = leerProducto();
        Empleado autor = leerAutor();

        boolean completado = ventana.getClub().getVentas().sugerirProducto(ventana.getSesion(), id, autor, prod, ubi,
                cantidad);

        ventana.aplicar(completado, "Sugerencia enviada", "Sugerencia inválida o repetida");

        if (completado) {
            campoIdSugerencia.setText("");
        }
    }

    private Empleado leerAutor() {
        return ventana.getClub().getVentas().buscarEmpleadoPorCodigo("EMP-" + ventana.getSesion().getUsuarioId());
    }

    private void agregarAlCarrito() {
        int posicion = comboProducto.getSelectedIndex();
        if (posicion == -1) {
            throw new IllegalArgumentException("Selecciona un producto");
        }

        Producto prod = productosVenta.get(posicion);
        int cantidad = (Integer) campoCantidad.getValue();

        DetalleVenta detalle = new DetalleVenta(prod, cantidad);
        carrito.add(detalle);

        modeloCarrito.addRow(new Object[]{
            prod.getNombre(),
            detalle.getCantidad(),
            detalle.getPrecioUnitario(),
            detalle.getSubtotal()
        });

        actualizarCarrito();

        if (prod instanceof Snack) {
            mostrarAlergenos((Snack) prod);
        }

    }

    private void mostrarAlergenos(Snack snack) {
        ventana.mostrarMensaje(snack.getNombre() + " | Alérgenos: " + textoAlergenos(snack));
    }

    private String textoAlergenos(Producto prod) {
        if (!(prod instanceof Snack)) {
            return "No aplica";
        }
        Snack snack = (Snack) prod;
        if (!snack.tieneDeclaracionAlergenos()) {
            return "pendiente";
        } else if (snack.getAlergenos().isEmpty()) {
            return "ninguno declarado";
        } else {
            return String.join(", ", snack.getAlergenos());
        }
    }

    private void actualizarCarrito() {
        etiquetaResumen.setText("Subtotal: $" + Dinero.subtotal(carrito));
        comboRubro.setEnabled(carrito.isEmpty());
        comboUbicacionVenta.setEnabled(carrito.isEmpty());
    }

    private void quitarDelCarrito() {
        int posicion = tablaCarrito.getSelectedRow();
        if (posicion == -1) {
            throw new IllegalArgumentException("Selecciona un producto");
        }

        carrito.remove(posicion);
        modeloCarrito.removeRow(posicion);

        actualizarCarrito();
    }

    private void consultarComprador() {
        String id = leer(campoComprador, "ID comprador");
        Usuario comprador = ventana.getClub().buscarUsuario(id);
        if (comprador == null) {
            throw new IllegalArgumentException("El comprador no esta registrado");
        }

        comboBono.removeAllItems();

        comboBono.addItem("Sin bono");
        for (BonoDescuento b : ventana.getClub().getBonos().consultarSinUsar(ventana.getSesion(), id)) {
            comboBono.addItem(b.getId());
        }

        long puntos = ventana.getClub().getVentas().consultarPuntos(id);
        ventana.mostrarMensaje(comprador.getNombre() + " | Puntos: " + puntos);
    }

    private void registrarVenta() {
        String id = leer(campoIdVenta, "ID venta");
        
        String id_c = leer(campoComprador, "ID comprador");
        Usuario comprador = ventana.getClub().buscarUsuario(id_c);
        if (comprador == null) {
            throw new IllegalArgumentException("El comprador no esta registrado");
        }

        String rubro = (String) comboRubro.getSelectedItem();
        String ubi = (String) comboUbicacionVenta.getSelectedItem();

        Double propina = Double.parseDouble(leer(campoPropina, "Propina"));
        Long puntos = Long.parseLong(leer(campoPuntos, "Puntos"));

        String codigo = campoCodigo.getText().trim();
        if (codigo.isEmpty()) {
            codigo = null;
        }

        String bono = null;
        if (comboBono.getSelectedIndex() > 0) {
            bono = (String) comboBono.getSelectedItem();
        }

        String motivo = ventana.getClub().getVentas().validarBono(comprador, bono, codigo);
        if (motivo != null) {
            throw new IllegalArgumentException(motivo);
        }

        int conf = JOptionPane.showConfirmDialog(this, "Registrar esta venta?", "Confirmar", JOptionPane.YES_NO_OPTION);
        if (conf != JOptionPane.YES_OPTION) {
            return;
        }

        LocalDate fecha = LocalDate.now(ZoneId.of("America/Bogota"));
        boolean completado = ventana.getClub().getVentas().procesarVenta(ventana.getSesion(), id, comprador, rubro, fecha, carrito, codigo, propina, puntos, ubi, bono);

        ventana.aplicar(completado, "Venta registrada", "Venta rechazada");

        if (completado) {
            carrito.clear();
            modeloCarrito.setRowCount(0);
            actualizarCarrito();

            comboBono.removeAllItems();
            campoIdVenta.setText("");
            campoComprador.setText("");
            campoCodigo.setText("");
            campoPropina.setText("0");
            campoPuntos.setText("0");

             Double t_pagado = ventana.getClub().getVentas().buscarVenta(id).getValorFinalPagado();
            ventana.mostrarMensaje("Total pagado: $" + t_pagado);
        }
    }

    private void mostrarDetalles() {
        modeloDetalles.setRowCount(0);
        int fila = tablaVentas.getSelectedRow();
        if (fila == -1) {
            return;
        }
        String id = (String) modeloVentas.getValueAt(fila, 0);
        for (DetalleVenta detalle : ventana.getClub().getVentas().buscarVenta(id).getDetalles()) {
            modeloDetalles.addRow(new Object[]{
                detalle.getProducto().getNombre(),
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getSubtotal()
            });
        }
    }

    private void mostrarVentas() {
        modeloVentas.setRowCount(0);
        double total = 0;
        for (Venta venta : ventana.getClub().getVentas().getVentasRegistradas()) {
            modeloVentas.addRow(new Object[]{
                venta.getIdVenta(),
                venta.getFecha(),
                venta.getRubro(),
                venta.getValorFinalPagado(),
                venta.getPropina()
            });
            total += venta.getValorFinalPagado();
        }
        etiquetaTotal.setText("Total (incluye impuestos y propinas): $" + Dinero.redondear(total));
    }

    private void mostrarCodigos() {
        modeloCodigos.setRowCount(0);
        for (Empleado empleado : ventana.getClub().getVentas().getEmpleados()) {
            modeloCodigos.addRow(new Object[]{
                empleado.getId(),
                empleado.getUsuario().getNombre(),
                empleado.getCodigoDescuento()
            });
        }
    }

    private void mostrarPagos() {
        modeloPagos.setRowCount(0);
        for (PagoMensualidad pago : ventana.getClub().getOperaciones().consultarPagos(ventana.getSesion())) {
            modeloPagos.addRow(new Object[]{
                pago.getIdPago(),
                pago.getJugador().getId(),
                pago.getPeriodo(),
                pago.getFechaPago(),
                pago.getImporteRecibido()
            });
        }
    }
 
    private void mostrarSugerencias() {
        String autor = ventana.getSesion().getUsuarioId();
        if (ventana.getClub().getOperaciones().esAdministrador(ventana.getSesion())) {
            autor = campoAutor.getText().trim();
        }

        modeloSugerencias.setRowCount(0);
        for (SugerenciaProducto sug : ventana.getClub().getVentas().consultarSugerencias(ventana.getSesion(), autor)) {
            modeloSugerencias.addRow(new Object[]{
                sug.getId(),
                sug.getProducto().getNombre(),
                sug.getUbicacion(),
                sug.getProducto().getPrecio(),
                sug.getCantidadInicial(),
                textoAlergenos(sug.getProducto()),
                sug.getEstado()
            });
        }
    }

    private String leerSugerenciaSeleccionada() {
        int fila = tablaSugerencias.getSelectedRow();
        if (fila == -1) {
            throw new IllegalArgumentException("Selecciona una sugerencia de la tabla");
        }
        return (String) modeloSugerencias.getValueAt(fila, 0);
    }

    private void resolverSugerencia(boolean aprobar) {
        String id = leerSugerenciaSeleccionada();

        boolean completado = ventana.getClub().getVentas().resolverSugerencia(ventana.getSesion(), id, aprobar);

        ventana.aplicar(completado, "Decisión registrada",
                "Ya fue resuelta, faltan los alérgenos o el producto ya existe");
    }

    private void completarAlergenos() {
        String id = leerSugerenciaSeleccionada();
        List<String> alergenos = leerAlergenos(campoAlergenosPendientes);

        boolean completado = ventana.getClub().getVentas().completarAlergenosSugerencia(ventana.getSesion(), id,
                leerAutor(), alergenos);

        ventana.aplicar(completado, "Alérgenos completados", "No es un snack pendiente tuyo o falta la declaración");

        if (completado) {
            campoAlergenosPendientes.setText("");
        }


    }

    private void registrarMensualidad() {
        String id = leer(campoIdPago, "ID del pago");
        Jugador jugador = ventana.getClub().buscarJugador(leer(campoSocio, "ID del socio"));
        double importe = Double.parseDouble(leer(campoImporte, "Importe"));
        LocalDate fecha = LocalDate.parse(leer(campoFechaPago, "Fecha de pago"));
        String periodo = leer(campoPeriodo, "Mensualidad");

        PagoMensualidad pago = new PagoMensualidad(id, jugador, importe, fecha, periodo);
        boolean completado = ventana.aplicar(
                ventana.getClub().getOperaciones().registrarPago(ventana.getSesion(), pago));

        if (completado) {
            campoIdPago.setText("");
            campoSocio.setText("");
            campoImporte.setText("");
            campoFechaPago.setText("");
            campoPeriodo.setText("");
        }
    }

    /** El personal confirma la bebida de cualquier usuario; un socio, solo la suya. */
    private boolean puedeElegirUsuario() {
        GestorAcceso acceso = ventana.getClub().getAcceso();
        return acceso.tienePerfil(ventana.getSesion(), Perfil.ADMINISTRADOR)
                || acceso.tienePerfil(ventana.getSesion(), Perfil.EMPLEADO);
    }

    private void terminarBebida() {
        String usuarioId = ventana.getSesion().getUsuarioId();
        if (puedeElegirUsuario()) {
            usuarioId = leer(campoUsuarioBebida, "ID del usuario");
        }

        boolean completado = ventana.getClub().getSeguridad().finalizarBebida(ventana.getSesion(), usuarioId);

        ventana.aplicar(completado, "Bebida finalizada", "Sin permiso o sin bebida caliente registrada");
    }
}
