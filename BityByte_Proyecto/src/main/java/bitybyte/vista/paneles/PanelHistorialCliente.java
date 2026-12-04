package bitybyte.vista.paneles;

import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.PedidoDAO.Repeticion;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.enums.EstadoPedido;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.FacturaPDF.Datos;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class PanelHistorialCliente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String PEDIDO = "Pedido online";
    private static final String PRESENCIAL = "Compra presencial";

    private final Sesion sesion;
    private final Runnable alAbrirCarrito;
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnCancelarPedido = new JButton("Cancelar pedido");
    private final JButton btnRepetir = new JButton("Repetir pedido");
    private final JButton btnFactura = ExportarFactura.crearBoton(this::facturaSeleccionada);
    private final JLabel lblMensaje = new JLabel(" ");
    private final JTextArea detalle = new JTextArea();
    private final JComboBox<String> cmbModalidad = new JComboBox<>(new String[]{"Todas las compras", PEDIDO, PRESENCIAL});
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Venta", "Fecha", "Modalidad", "Estado del pedido", "Pago", "Total USD"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) { return false; }

        @Override
        public Class<?> getColumnClass(int columna) {
            return switch (columna) {
                case 0 -> Integer.class;
                case 5 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private List<VentaHistorica> ventas = List.of();
    private boolean cargando;
    private boolean cargado;
    private boolean cancelando;
    private boolean repitiendo;

    public PanelHistorialCliente(Sesion sesion, Runnable alAbrirCarrito) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        this.alAbrirCarrito = alAbrirCarrito;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        configurarVista();
    }

    private void configurarVista() {
        JPanel encabezado = new JPanel(new BorderLayout(8, 0));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Mis compras");
        titulo.setFont(Tema.FUENTE_TITULO);
        encabezado.add(titulo, BorderLayout.WEST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(cmbModalidad);
        acciones.add(btnActualizar);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        tabla.setRowSorter(filtros);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(115);

        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane lista = new JScrollPane(tabla);
        JScrollPane factura = new JScrollPane(detalle);
        factura.setBorder(BorderFactory.createTitledBorder("Detalle y factura"));
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, lista, factura);
        division.setResizeWeight(0.45);
        add(division, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setOpaque(false);
        pie.add(lblMensaje, BorderLayout.CENTER);
        JPanel opciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        opciones.setOpaque(false);
        opciones.add(btnCancelarPedido);
        opciones.add(btnRepetir);
        opciones.add(btnFactura);
        pie.add(opciones, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
        cmbModalidad.addActionListener(e -> filtrar());
        btnActualizar.addActionListener(e -> cargar());
        btnCancelarPedido.addActionListener(e -> cancelarPedido());
        btnRepetir.addActionListener(e -> repetirPedido());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });
        actualizarControles();
    }

    public void cargar() {
        VentaHistorica venta = ventaSeleccionada();
        cargar(venta == null ? 0 : venta.comprobante().venta(), null, Tema.TEXTO_SECUNDARIO);
    }

    private void cargar(int idVenta, String resultado, Color color) {
        if (cargando || estaGuardando()) {
            return;
        }
        cargando = true;
        cargado = false;
        mostrarVentas(List.of());
        actualizarControles();
        mensaje("Cargando historial...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<List<VentaHistorica>, Void>() {
            @Override
            protected List<VentaHistorica> doInBackground() throws Exception {
                return new ClienteOnlineDAO().consultarHistorial(sesion.getIdPersona());
            }

            @Override
            protected void done() {
                try {
                    mostrarVentas(get());
                    seleccionarVenta(idVenta);
                    cargado = true;
                    if (resultado == null) {
                        mostrarCantidad();
                    } else {
                        mensaje(resultado, color);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta de compras.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String error = causa instanceof SecurityException ? causa.getMessage()
                            : "No fue posible cargar el historial. Pulsa Actualizar para reintentar.";
                    mensaje(resultado == null ? error : resultado + " " + error, Tema.ERROR);
                } finally {
                    cargando = false;
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void seleccionarVenta(int idVenta) {
        for (int i = 0; i < ventas.size(); i++) {
            if (ventas.get(i).comprobante().venta() == idVenta) {
                int fila = tabla.convertRowIndexToView(i);
                if (fila >= 0) {
                    tabla.setRowSelectionInterval(fila, fila);
                    tabla.scrollRectToVisible(tabla.getCellRect(fila, 0, true));
                }
                return;
            }
        }
    }

    private void cancelarPedido() {
        VentaHistorica venta = ventaSeleccionada();
        if (cargando || estaGuardando() || !esCancelable(venta)) {
            return;
        }

        int idVenta = venta.comprobante().venta();
        if (JOptionPane.showConfirmDialog(this, "¿Cancelar el pedido #" + idVenta
                + "?\nSe registrará el reembolso simulado del pago.",
                "Cancelar pedido", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        cancelando = true;
        actualizarControles();
        mensaje("Cancelando pedido...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                new PedidoDAO().cancelar(sesion.getIdPersona(), idVenta);
                return null;
            }

            @Override
            protected void done() {
                cancelando = false;
                try {
                    get();
                    cargar(idVenta, "Pedido #" + idVenta + " cancelado. Reembolso registrado.", Tema.EXITO);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    cargar(idVenta, "No se pudo confirmar el resultado de la cancelación.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String error = causa instanceof IllegalStateException || causa instanceof SecurityException
                            ? causa.getMessage() : "No se pudo confirmar el resultado de la cancelación.";
                    cargar(idVenta, error, Tema.ERROR);
                }
            }
        }.execute();
    }

    private void repetirPedido() {
        VentaHistorica venta = ventaSeleccionada();
        if (cargando || estaGuardando() || venta == null || !venta.esPedido()) {
            return;
        }

        int idVenta = venta.comprobante().venta();
        if (JOptionPane.showConfirmDialog(this, "¿Agregar al carrito los productos del pedido #" + idVenta
                + "?\nSe comprobarán la disponibilidad y los precios vigentes.",
                "Repetir pedido", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        repitiendo = true;
        actualizarControles();
        mensaje("Comprobando disponibilidad...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Repeticion, Void>() {
            @Override
            protected Repeticion doInBackground() throws Exception {
                return new PedidoDAO().repetirEnCarrito(sesion.getIdPersona(), sesion.getIdCarrito(), idVenta);
            }

            @Override
            protected void done() {
                try {
                    mostrarRepeticion(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("No se pudo confirmar el resultado. Revisa el carrito antes de reintentar.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    String error = causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage()
                            : "No se pudo confirmar el resultado. Revisa el carrito antes de reintentar.";
                    mensaje(error, Tema.ERROR);
                } finally {
                    repitiendo = false;
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarRepeticion(Repeticion resultado) {
        String resumen = resultado.lineasAgregadas() == 0 ? "No se agregó ningún producto al carrito."
                : "Productos agregados al carrito: " + resultado.lineasAgregadas() + ".";
        mensaje(resumen, resultado.lineasAgregadas() == 0 ? Tema.ADVERTENCIA : Tema.EXITO);
        StringBuilder texto = new StringBuilder(resumen);
        if (!resultado.omitidos().isEmpty()) {
            texto.append("\n\nProductos sin disponibilidad para sumar la cantidad solicitada:");
            for (var producto : resultado.omitidos()) {
                texto.append("\n").append(producto.nombre()).append(" · ").append(producto.cantidad());
            }
        }
        if (resultado.lineasAgregadas() > 0) {
            texto.append("\n\nRevisa las cantidades y los precios vigentes en el carrito.");
        }
        JTextArea detalleResultado = new JTextArea(texto.toString(), 8, 42);
        detalleResultado.setEditable(false);
        detalleResultado.setLineWrap(true);
        detalleResultado.setWrapStyleWord(true);
        detalleResultado.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(detalleResultado);
        if (resultado.lineasAgregadas() == 0) {
            JOptionPane.showMessageDialog(this, scroll, "Repetir pedido", JOptionPane.INFORMATION_MESSAGE);
        } else {
            Object[] opciones = {"Ir al carrito", "Seguir en Mis compras"};
            int respuesta = JOptionPane.showOptionDialog(this, scroll, "Repetir pedido",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.INFORMATION_MESSAGE, null, opciones, opciones[0]);
            if (respuesta == 0) {
                alAbrirCarrito.run();
            }
        }
    }

    private void mostrarVentas(List<VentaHistorica> datos) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        ventas = datos;
        for (VentaHistorica venta : ventas) {
            Comprobante comprobante = venta.comprobante();
            modelo.addRow(new Object[]{comprobante.venta(), venta.fechaVenta().format(FECHA),
                    venta.esPedido() ? PEDIDO : PRESENCIAL,
                    venta.esPedido() ? venta.estadoPedido() : "—", venta.estadoPago(), comprobante.importes().total()});
        }
        seleccionarPrimera();
    }

    private void filtrar() {
        if (cmbModalidad.getSelectedIndex() == 0) {
            filtros.setRowFilter(null);
        } else {
            String modalidad = (String) cmbModalidad.getSelectedItem();
            filtros.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(modalidad) + "$", 2));
        }
        seleccionarPrimera();
        if (cargado) {
            mostrarCantidad();
        }
    }

    private void seleccionarPrimera() {
        if (tabla.getRowCount() > 0) {
            tabla.setRowSelectionInterval(0, 0);
        } else {
            detalle.setText("");
        }
    }

    private void mostrarCantidad() {
        int cantidad = tabla.getRowCount();
        mensaje(cantidad == 0 ? "No hay compras para mostrar."
                : (cantidad == 1 ? "1 compra" : cantidad + " compras"), Tema.TEXTO_SECUNDARIO);
    }

    private void mostrarDetalle() {
        VentaHistorica venta = ventaSeleccionada();
        detalle.setText(venta == null ? "" : DetalleComprobante.formatear(venta));
        detalle.setCaretPosition(0);
        actualizarControles();
    }

    private VentaHistorica ventaSeleccionada() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : ventas.get(tabla.convertRowIndexToModel(fila));
    }

    private Datos facturaSeleccionada() {
        VentaHistorica venta = cargado && !estaGuardando() ? ventaSeleccionada() : null;
        return venta == null ? null : new Datos(venta.comprobante(), venta.cliente(), venta.cedula(),
                venta.esPedido() ? PEDIDO : PRESENCIAL, venta.entrega(), venta.estadoPago());
    }

    private boolean esCancelable(VentaHistorica venta) {
        return venta != null && EstadoPedido.EMPAQUETANDOSE.getEtiqueta().equalsIgnoreCase(venta.estadoPedido());
    }

    private void actualizarControles() {
        boolean disponible = !cargando && !estaGuardando();
        btnActualizar.setEnabled(disponible);
        cmbModalidad.setEnabled(disponible);
        tabla.setEnabled(disponible);
        VentaHistorica venta = ventaSeleccionada();
        btnCancelarPedido.setEnabled(disponible && cargado && esCancelable(venta));
        btnRepetir.setEnabled(disponible && cargado && venta != null && venta.esPedido());
        btnFactura.setEnabled(disponible && cargado && venta != null);
    }

    public boolean estaGuardando() {
        return cancelando || repitiendo;
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setForeground(color);
        lblMensaje.setText(texto);
        lblMensaje.setToolTipText(texto);
    }
}
