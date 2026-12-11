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
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.text.NumberFormat;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class PanelHistorialCliente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String PEDIDO = "Pedido online";
    private static final String PRESENCIAL = "Compra presencial";

    private final Sesion sesion;
    private final Runnable alAbrirCarrito;
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnCancelarPedido = new BotonDegradado("Cancelar Pedido", false, 20);
    private final JButton btnRepetir = new BotonDegradado("Repetir Pedido", false, 20);
    private final JButton btnFactura = new BotonDegradado("Ver Detalle y Factura", true, 20);
    private final JLabel titulo = new JLabel("Mi Historial de Compras");
    private final JLabel lblCantidad = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JComboBox<String> cmbModalidad = new JComboBox<>(new String[]{"Todas las compras", PEDIDO, PRESENCIAL});
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Venta", "Fecha", "Modalidad", "Estado", "Pago", "Total USD"}, 0) {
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
    private final JTable tabla = new JTable(modelo) {
        @Override public Dimension getPreferredScrollableViewportSize() {
            return new Dimension(0, Math.max(1, getRowCount()) * getRowHeight());
        }
    };
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private final JPanel pagina = new JPanel(new BorderLayout(0, 12));
    private Color superficie;
    private Color texto;
    private Color secundario;
    private Color colorMensaje = Tema.TEXTO_SECUNDARIO;
    private boolean oscuro;
    private List<VentaHistorica> ventas = List.of();
    private boolean cargando;
    private boolean cargado;
    private boolean cancelando;
    private boolean repitiendo;

    public PanelHistorialCliente(Sesion sesion, boolean oscuro, Runnable alAbrirCarrito) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        this.alAbrirCarrito = alAbrirCarrito;
        setLayout(new BorderLayout());
        configurarVista();
        aplicarTema(oscuro);
    }

    private void configurarVista() {
        pagina.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        JPanel encabezado = new JPanel(new BorderLayout(8, 0));
        encabezado.setOpaque(false);
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        encabezado.add(titulo, BorderLayout.WEST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 3));
        acciones.setOpaque(false);
        cmbModalidad.setFont(Tema.fuenteInter(15));
        cmbModalidad.setPreferredSize(new Dimension(205, 39));
        acciones.add(cmbModalidad);
        encabezado.add(acciones, BorderLayout.EAST);
        pagina.add(encabezado, BorderLayout.NORTH);

        tabla.setRowSorter(filtros);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(43);
        tabla.setFillsViewportHeight(true);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setFont(Tema.fuenteInter(15));
        configurarColumnas();

        JScrollPane lista = new JScrollPane(tabla);
        lista.setBorder(null);
        lista.setOpaque(false);
        lista.getViewport().setOpaque(false);
        lista.setColumnHeaderView(tabla.getTableHeader());
        lista.getColumnHeader().setOpaque(false);
        JPanel cuadro = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setColor(new Color(0, 0, 0, 28));
                    dibujo.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 5, 19, 19);
                    dibujo.setColor(superficie);
                    dibujo.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 6, 19, 19);
                } finally {
                    dibujo.dispose();
                }
            }
        };
        cuadro.setOpaque(false);
        cuadro.setBorder(BorderFactory.createEmptyBorder(0, 0, 9, 6));
        cuadro.add(lista);
        JPanel zonaTabla = new JPanel(new BorderLayout() {
            @Override public void layoutContainer(Container contenedor) {
                super.layoutContainer(contenedor);
                cuadro.setSize(cuadro.getWidth(), Math.min(cuadro.getHeight(), cuadro.getPreferredSize().height));
            }
        });
        zonaTabla.setOpaque(false);
        zonaTabla.add(cuadro);
        pagina.add(zonaTabla, BorderLayout.CENTER);
        filtros.addRowSorterListener(e -> {
            cuadro.revalidate();
            pagina.revalidate();
        });

        lblMensaje.setFont(Tema.fuenteInter(14));
        lblCantidad.setFont(Tema.fuenteInter(14));
        JPanel pie = new JPanel(new BorderLayout(8, 4));
        pie.setOpaque(false);
        JPanel estado = new JPanel(new BorderLayout(8, 0));
        estado.setOpaque(false);
        estado.add(lblCantidad, BorderLayout.WEST);
        estado.add(btnActualizar, BorderLayout.EAST);
        pie.add(estado, BorderLayout.NORTH);
        pie.add(lblMensaje, BorderLayout.CENTER);
        JPanel opciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        opciones.setOpaque(false);
        btnCancelarPedido.setPreferredSize(new Dimension(190, 54));
        btnRepetir.setPreferredSize(new Dimension(163, 54));
        btnFactura.setPreferredSize(new Dimension(237, 54));
        opciones.add(btnCancelarPedido);
        opciones.add(btnRepetir);
        opciones.add(btnFactura);
        pie.add(opciones, BorderLayout.SOUTH);
        pagina.add(pie, BorderLayout.SOUTH);
        add(pagina);
        cmbModalidad.addActionListener(e -> filtrar());
        btnActualizar.addActionListener(e -> cargar());
        btnCancelarPedido.addActionListener(e -> cancelarPedido());
        btnRepetir.addActionListener(e -> repetirPedido());
        btnFactura.addActionListener(e -> abrirFactura());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarControles();
            }
        });
        actualizarControles();
    }

    private void configurarColumnas() {
        JTableHeader encabezado = new JTableHeader(tabla.getColumnModel()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setPaint(new GradientPaint(0, 0, Color.decode("#070B12"),
                            Math.max(1, getWidth()), getHeight(), Color.decode("#17243B")));
                    dibujo.fillRoundRect(0, 0, getWidth(), getHeight(), 17, 17);
                } finally {
                    dibujo.dispose();
                }
                super.paintComponent(g);
            }
        };
        encabezado.setOpaque(false);
        encabezado.setReorderingAllowed(false);
        encabezado.setPreferredSize(new Dimension(0, 48));
        encabezado.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccion,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, seleccion, foco, fila, columna);
                setOpaque(false);
                setFont(Tema.fuenteInter(16));
                setForeground(Color.WHITE);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(columna == 5 ? RIGHT : LEFT);
                return this;
            }
        });
        tabla.setTableHeader(encabezado);
        NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-EC"));
        TableCellRenderer celdas = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccion,
                    boolean foco, int fila, int columna) {
                Object contenido = columna == 0 ? "#" + valor
                        : columna == 5 && valor instanceof BigDecimal total ? moneda.format(total) : valor;
                super.getTableCellRendererComponent(tabla, contenido, seleccion, foco, fila, columna);
                if (!seleccion) {
                    setBackground(fila % 2 == 0 ? superficie : Color.decode(oscuro ? "#202E47" : "#F4F7FB"));
                    setForeground(texto);
                }
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setHorizontalAlignment(columna == 5 ? RIGHT : LEFT);
                return this;
            }
        };
        int[] anchos = {73, 155, 155, 135, 100, 125};
        for (int i = 0; i < anchos.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
            tabla.getColumnModel().getColumn(i).setCellRenderer(celdas);
        }
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Color fondo = Color.decode(oscuro ? "#0F1624" : "#F5F7FA");
        superficie = Color.decode(oscuro ? "#18243D" : "#FFFFFF");
        texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");
        pagina.setBackground(fondo);
        titulo.setForeground(texto);
        lblCantidad.setForeground(secundario);
        tabla.setBackground(superficie);
        tabla.setForeground(texto);
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304866" : "#DCEBF9"));
        tabla.setSelectionForeground(texto);
        btnActualizar.putClientProperty("FlatLaf.style", Map.of("background", superficie, "foreground", texto,
                "hoverBackground", tabla.getSelectionBackground()));
        cmbModalidad.setBackground(superficie);
        cmbModalidad.setForeground(texto);
        cmbModalidad.putClientProperty("FlatLaf.style", Map.of("buttonBackground", superficie,
                "popupBackground", superficie, "buttonArrowColor", secundario));
        mensaje(lblMensaje.getText(), colorMensaje);
        repaint();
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
        actualizarCantidad();
        seleccionarPrimera();
    }

    private void filtrar() {
        if (cmbModalidad.getSelectedIndex() == 0) {
            filtros.setRowFilter(null);
        } else {
            String modalidad = (String) cmbModalidad.getSelectedItem();
            filtros.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(modalidad) + "$", 2));
        }
        actualizarCantidad();
        seleccionarPrimera();
        if (cargado) {
            mostrarCantidad();
        }
    }

    private void seleccionarPrimera() {
        if (tabla.getRowCount() > 0) {
            tabla.setRowSelectionInterval(0, 0);
        }
    }

    private void mostrarCantidad() {
        mensaje(tabla.getRowCount() == 0 ? "No hay compras para mostrar." : " ", Tema.TEXTO_SECUNDARIO);
    }

    private void actualizarCantidad() {
        int cantidad = tabla.getRowCount();
        lblCantidad.setText(cantidad == 1 ? "1 compra" : cantidad + " compras");
    }

    private VentaHistorica ventaSeleccionada() {
        int fila = tabla.getSelectedRow();
        return fila < 0 ? null : ventas.get(tabla.convertRowIndexToModel(fila));
    }

    private void abrirFactura() {
        VentaHistorica venta = cargado && !estaGuardando() ? ventaSeleccionada() : null;
        if (venta != null) {
            new DialogoFacturaCompra(SwingUtilities.getWindowAncestor(this), Datos.desdeVenta(venta), oscuro).abrir();
        }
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
        colorMensaje = color;
        lblMensaje.setForeground(oscuro ? Tema.ERROR.equals(color) ? Color.decode("#FFA7AD")
                : Tema.EXITO.equals(color) ? Color.decode("#86E6AC") : secundario : color);
        lblMensaje.setText(texto);
        lblMensaje.setToolTipText(texto);
    }
}
