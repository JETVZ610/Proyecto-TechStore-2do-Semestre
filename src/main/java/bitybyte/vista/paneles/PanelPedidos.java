package bitybyte.vista.paneles;

import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.DAO.VentaLocalDAO;
import bitybyte.enums.EstadoPedido;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.utilidades.FacturaPDF.Datos;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.boton;

public class PanelPedidos extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final Sesion sesion;
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final VentaLocalDAO ventaLocalDAO = new VentaLocalDAO();
    private final JTextField txtBuscar = new JTextField();
    private final JComboBox<Tipo> cmbTipo = new JComboBox<>();
    private final JComboBox<String> cmbEstado = new JComboBox<>();
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnDetalle = boton("Ver Detalle", false, 170);
    private final JButton btnAvanzar = boton("Avanzar Estado", true, 275);
    private final JLabel lblMensaje = new JLabel(" ");
    private final EstiloGestionEmpleado.ModeloTabla modelo =
            new EstiloGestionEmpleado.ModeloTabla("Venta", "Fecha", "Cliente", "Cédula", "Tipo", "Estado");
    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<EstiloGestionEmpleado.ModeloTabla> filtros = new TableRowSorter<>(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final JPanel superficie = PanelInventario.tablaAjustable(tabla, scroll);
    private List<Operacion> operaciones = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean oscuro;
    private String cedulaCliente;
    private Color tipoMensaje = Tema.TEXTO_SECUNDARIO;

    private enum Tipo {
        TODOS("Todos los tipos"), EN_LINEA("En línea"), LOCAL("Local");

        private final String texto;

        Tipo(String texto) {
            this.texto = texto;
        }

        @Override public String toString() { return texto; }
    }

    private record Operacion(int id, LocalDateTime fecha, String cliente, String cedula, EstadoPedido estado) {
        Tipo tipo() { return estado == null ? Tipo.LOCAL : Tipo.EN_LINEA; }
        EstadoPedido siguienteEstado() { return estado == null ? null : estado.siguienteEntrega(); }
    }

    public PanelPedidos(Sesion sesion, boolean oscuro) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PEDIDOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setLayout(new BorderLayout(0, 12));
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        configurarVista();
        aplicarTema(oscuro);
        actualizarControles();
    }

    private void configurarVista() {
        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 3, gap 10", "[grow,fill][150!,fill][175!,fill]"));
        encabezado.setOpaque(false);
        encabezado.add(EstiloGestionEmpleado.encabezado("Gestion de Ventas y Pedidos", btnActualizar), "span 3, growx");

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por venta, cliente o cédula...");
        encabezado.add(txtBuscar, "wmin 0, " + EstiloGestionEmpleado.ALTO_FILTRO);
        cmbTipo.addItem(Tipo.TODOS);
        cmbTipo.addItem(Tipo.EN_LINEA);
        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL)) {
            cmbTipo.addItem(Tipo.LOCAL);
        }
        cmbTipo.getAccessibleContext().setAccessibleName("Tipo de venta");
        encabezado.add(cmbTipo, EstiloGestionEmpleado.ALTO_FILTRO);
        cmbEstado.addItem("Todos los estados");
        for (EstadoPedido estado : EstadoPedido.values()) {
            cmbEstado.addItem(estado.getEtiqueta());
        }
        cmbEstado.getAccessibleContext().setAccessibleName("Estado del pedido");
        encabezado.add(cmbEstado, EstiloGestionEmpleado.ALTO_FILTRO);
        add(encabezado, BorderLayout.NORTH);

        EstiloGestionEmpleado.configurarTabla(tabla, () -> oscuro, new int[]{76, 159, 255, 130, 104, 150},
                columna -> columna >= 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
        tabla.setRowSorter(filtros);
        filtros.addRowSorterListener(e -> superficie.revalidate());
        add(EstiloGestionEmpleado.listado(superficie, lblMensaje, btnDetalle, btnAvanzar), BorderLayout.CENTER);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { actualizarBusqueda(); }
            @Override
            public void removeUpdate(DocumentEvent e) { actualizarBusqueda(); }
            @Override
            public void changedUpdate(DocumentEvent e) { actualizarBusqueda(); }
        });
        cmbEstado.addActionListener(e -> filtrar());
        cmbTipo.addActionListener(e -> {
            boolean local = cmbTipo.getSelectedItem() == Tipo.LOCAL;
            cmbEstado.setEnabled(!local);
            if (local) {
                cmbEstado.setSelectedIndex(0);
            }
            filtrar();
        });
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargar());
        btnAvanzar.addActionListener(e -> avanzar());
        btnDetalle.addActionListener(e -> consultarDetalle());
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        EstiloGestionEmpleado.aplicarTema(this, oscuro);
        EstiloGestionEmpleado.aplicarTemaTabla(tabla, scroll, superficie, oscuro);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(tipoMensaje, oscuro));
        repaint();
    }

    public void aplicarEstado(EstadoPedido estado) {
        cedulaCliente = null;
        txtBuscar.setText("");
        cmbTipo.setSelectedItem(Tipo.EN_LINEA);
        if (estado == null) {
            cmbEstado.setSelectedIndex(0);
        } else {
            cmbEstado.setSelectedItem(estado.getEtiqueta());
        }
    }

    public void aplicarCedulaCliente(String cedula) {
        txtBuscar.setText(cedula);
        cedulaCliente = cedula;
        cmbTipo.setSelectedItem(Tipo.TODOS);
        cmbEstado.setSelectedIndex(0);
        filtrar();
    }

    private void actualizarBusqueda() {
        cedulaCliente = null;
        filtrar();
    }

    public void cargar() {
        Operacion operacion = seleccionado();
        cargar(operacion == null ? 0 : operacion.id(), null, Tema.TEXTO_SECUNDARIO);
    }

    private void cargar(int ventaSeleccionada, String resultado, Color color) {
        if (ocupado) {
            return;
        }
        mostrarMensaje("Cargando ventas y pedidos…", Tema.TEXTO_SECUNDARIO);
        ejecutar(this::listarOperaciones, lista -> {
            mostrarOperaciones(lista, ventaSeleccionada);
            mostrarMensaje(resultado != null ? resultado
                    : lista.isEmpty() ? "Aún no hay ventas ni pedidos registrados."
                    : " ", color);
        }, error -> {
            mostrarOperaciones(List.of(), 0);
            mostrarError(resultado != null ? resultado + " Pulsa Actualizar para recargar." : error);
        }, "No fue posible cargar las ventas y los pedidos.", false);
    }

    private List<Operacion> listarOperaciones() throws SQLException {
        int empleado = sesion.getIdPersona();
        List<Operacion> lista = new ArrayList<>();
        for (var pedido : pedidoDAO.listarParaGestion(empleado)) {
            lista.add(new Operacion(pedido.id(), pedido.fecha(), pedido.cliente(), pedido.cedula(), pedido.estado()));
        }
        if (sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL)) {
            for (var venta : ventaLocalDAO.listarParaGestion(empleado)) {
                lista.add(new Operacion(venta.id(), venta.fecha(), venta.cliente(), venta.cedula(), null));
            }
        }
        lista.sort(Comparator.comparing(Operacion::fecha).thenComparingInt(Operacion::id).reversed());
        return lista;
    }

    private void mostrarOperaciones(List<Operacion> lista, int ventaSeleccionada) {
        tabla.clearSelection();
        operaciones = lista;
        List<Object[]> filas = new ArrayList<>(lista.size());
        int indice = -1;
        for (Operacion operacion : lista) {
            if (operacion.id() == ventaSeleccionada) {
                indice = filas.size();
            }
            filas.add(new Object[]{operacion.id(), operacion.fecha().format(FECHA), operacion.cliente(),
                    operacion.cedula(), operacion.tipo().toString(),
                    operacion.estado() == null ? "—" : operacion.estado().getEtiqueta()});
        }
        modelo.mostrar(filas);
        if (indice >= 0) {
            int fila = tabla.convertRowIndexToView(indice);
            if (fila >= 0) {
                tabla.setRowSelectionInterval(fila, fila);
            }
        }
    }

    private void filtrar() {
        List<RowFilter<EstiloGestionEmpleado.ModeloTabla, Integer>> condiciones = new ArrayList<>();
        String busqueda = txtBuscar.getText().trim();
        if (cedulaCliente != null) {
            condiciones.add(RowFilter.regexFilter("^" + Pattern.quote(cedulaCliente) + "$", 3));
        } else if (!busqueda.isEmpty()) {
            condiciones.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(busqueda), 0, 2, 3));
        }
        Tipo tipo = (Tipo) cmbTipo.getSelectedItem();
        if (tipo != null && tipo != Tipo.TODOS) {
            condiciones.add(RowFilter.regexFilter("^" + Pattern.quote(tipo.toString()) + "$", 4));
        }
        if (tipo != Tipo.LOCAL && cmbEstado.getSelectedIndex() > 0) {
            String estado = (String) cmbEstado.getSelectedItem();
            condiciones.add(RowFilter.regexFilter("^" + Pattern.quote(estado) + "$", 5));
        }
        filtros.setRowFilter(condiciones.isEmpty() ? null : RowFilter.andFilter(condiciones));
    }

    private Operacion seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return operaciones.get(tabla.convertRowIndexToModel(fila));
    }

    private void consultarDetalle() {
        Operacion operacion = seleccionado();
        if (operacion == null) {
            return;
        }
        mostrarMensaje("Cargando detalle…", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> operacion.tipo() == Tipo.LOCAL
                ? ventaLocalDAO.consultarParaGestion(operacion.id(), sesion.getIdPersona())
                : pedidoDAO.consultarParaGestion(operacion.id(), sesion.getIdPersona()), detalle -> {
            mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
            mostrarDetalle(detalle);
        }, this::mostrarError, "No fue posible consultar el detalle de la operación.", false);
    }

    private void mostrarDetalle(VentaHistorica detalle) {
        var comprobante = detalle.comprobante();
        String datos = "Cliente: " + detalle.cliente() + " · " + detalle.cedula()
                + "\nFactura #" + comprobante.factura() + " · Venta #" + comprobante.venta()
                + " · " + comprobante.fecha().format(FECHA);
        if (detalle.esPedido()) {
            datos += "\nModalidad: Pedido en línea · " + detalle.estadoPedido()
                    + "\nDirección de entrega: " + detalle.entrega().formatearDireccion();
        } else {
            datos += "\nModalidad: Venta local";
            if (detalle.registradoPor() != null && !detalle.registradoPor().isBlank()) {
                datos += " · Registrada por: " + detalle.registradoPor();
            }
        }
        datos += "\nPago: " + comprobante.metodo() + " · " + detalle.estadoPago()
                + " · Cobrado: " + PanelCompras.moneda(comprobante.cobrado());
        if (detalle.fechaReembolso() != null) {
            datos += "\nFecha de reembolso: " + detalle.fechaReembolso().format(FECHA);
        }
        JTextArea ficha = EstiloGestionEmpleado.texto(datos, 57);
        JScrollPane scrollFicha = new JScrollPane(ficha);
        scrollFicha.setBorder(BorderFactory.createEmptyBorder());
        scrollFicha.setPreferredSize(new Dimension(660, Math.min(160, ficha.getPreferredSize().height + 8)));
        scrollFicha.getViewport().setBackground(Tema.paletaAcceso(oscuro).fondo());

        var lineas = new EstiloGestionEmpleado.ModeloTabla("Producto", "Cantidad", "Precio unitario", "Subtotal");
        lineas.mostrar(comprobante.lineas().stream().map(linea -> new Object[]{
                "#" + linea.idProducto() + "  " + linea.producto(), linea.cantidad(),
                PanelCompras.moneda(linea.precio()), PanelCompras.moneda(linea.subtotal())}).toList());
        JTable tablaLineas = new JTable(lineas);
        EstiloGestionEmpleado.configurarTabla(tablaLineas, () -> oscuro, new int[]{300, 92, 122, 110},
                columna -> switch (columna) {
                    case 0 -> SwingConstants.LEFT;
                    case 1 -> SwingConstants.CENTER;
                    default -> SwingConstants.RIGHT;
                });
        JScrollPane scrollLineas = new JScrollPane(tablaLineas);
        JPanel cuadro = PanelInventario.tablaAjustable(tablaLineas, scrollLineas);
        EstiloGestionEmpleado.aplicarTemaTabla(tablaLineas, scrollLineas, cuadro, oscuro);

        var importes = comprobante.importes();
        JPanel totales = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gap 10 4", "[grow,right][right]"));
        totales.setOpaque(false);
        totales.add(new JLabel("Subtotal"));
        totales.add(new JLabel(PanelCompras.moneda(importes.subtotal())));
        totales.add(new JLabel("IVA (" + comprobante.porcentaje().stripTrailingZeros().toPlainString() + " %)"));
        totales.add(new JLabel(PanelCompras.moneda(importes.iva())));
        JLabel total = new JLabel("Total factura");
        total.setFont(Tema.FUENTE_NEGRITA);
        JLabel valor = new JLabel(PanelCompras.moneda(importes.total()));
        valor.setFont(Tema.FUENTE_NEGRITA);
        totales.add(total);
        totales.add(valor);

        JPanel cuerpo = new JPanel(new BorderLayout(0, 12));
        cuerpo.setOpaque(false);
        cuerpo.add(scrollFicha, BorderLayout.NORTH);
        cuerpo.add(cuadro, BorderLayout.CENTER);
        cuerpo.add(totales, BorderLayout.SOUTH);
        JButton cerrar = boton("Cerrar", false, 136);
        JButton factura = boton("Guardar PDF", true, 180);
        ExportarFactura.configurarBoton(factura, () -> Datos.desdeVenta(detalle), () -> null);
        String titulo = detalle.esPedido() ? "Detalle del Pedido #" : "Detalle de la Venta #";
        JDialog dialogo = EstiloGestionEmpleado.dialogo(this, titulo + comprobante.venta(),
                cuerpo, oscuro, cerrar, factura);
        cerrar.addActionListener(e -> dialogo.dispose());
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        dialogo.setMinimumSize(new Dimension(Math.min(580, pantalla.width), Math.min(420, pantalla.height)));
        dialogo.pack();
        dialogo.setSize(Math.min(750, pantalla.width), Math.min(dialogo.getHeight(), Math.min(680, pantalla.height)));
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void avanzar() {
        Operacion pedido = seleccionado();
        EstadoPedido siguiente = pedido == null ? null : pedido.siguienteEstado();
        if (siguiente == null) {
            return;
        }
        JTextArea aviso = EstiloGestionEmpleado.texto(
                "¿Cambiar el pedido #" + pedido.id() + " a «" + siguiente.getEtiqueta() + "»?", 42);
        if (!EstiloGestionEmpleado.confirmar(this, "Avanzar Estado", aviso, "Confirmar", oscuro)) {
            return;
        }
        mostrarMensaje("Guardando estado...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            pedidoDAO.avanzarEstado(pedido.id(), pedido.estado(), sesion.getIdPersona());
            return null;
        }, resultado -> cargar(pedido.id(), "Pedido #" + pedido.id() + " · " + siguiente.getEtiqueta(), Tema.EXITO),
                error -> cargar(pedido.id(), error, Tema.ERROR),
                "No se pudo confirmar el cambio. Revisa el estado actual antes de reintentar.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar,
                              Consumer<String> alFallar, String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                ocupado = false;
                guardando = false;
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    alFallar.accept(causa instanceof SecurityException || causa instanceof IllegalArgumentException
                            || causa instanceof IllegalStateException ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, Tema.ERROR);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        tipoMensaje = color;
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(EstiloGestionEmpleado.colorMensaje(color, oscuro));
    }

    private void actualizarControles() {
        Operacion operacion = seleccionado();
        EstadoPedido siguiente = operacion == null ? null : operacion.siguienteEstado();
        btnActualizar.setEnabled(!ocupado);
        btnDetalle.setEnabled(!ocupado && operacion != null);
        btnAvanzar.setEnabled(!ocupado && siguiente != null);
        btnAvanzar.setText(siguiente == null ? "Avanzar estado" : "Marcar " + siguiente.getEtiqueta());
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
