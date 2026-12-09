package bitybyte.vista.paneles;

import bitybyte.DAO.CompraDAO;
import bitybyte.DAO.CompraDAO.CompraRegistrada;
import bitybyte.DAO.ProveedorDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Compra;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.componentes.SelectorFecha;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.IntUnaryOperator;

public class PanelCompras extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String TODOS = "Todos los proveedores";

    record Entrada(Proveedor proveedor, CompraRegistrada compra) {}
    private record FilaCompra(Entrada entrada, BigDecimal total) {}
    private record Historial(List<Proveedor> proveedores, List<FilaCompra> compras) {}

    private static final class ModeloHistorial extends AbstractTableModel {
        private static final String[] COLUMNAS = {"Compra", "Fecha", "Proveedor", "Empleado", "Total USD"};
        private static final Class<?>[] TIPOS = {Integer.class, LocalDateTime.class, String.class,
                String.class, BigDecimal.class};
        private List<FilaCompra> filas = List.of();

        void mostrar(List<FilaCompra> filas) {
            this.filas = filas;
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return filas.size(); }
        @Override public int getColumnCount() { return COLUMNAS.length; }
        @Override public String getColumnName(int columna) { return COLUMNAS[columna]; }
        @Override public Class<?> getColumnClass(int columna) { return TIPOS[columna]; }

        @Override public Object getValueAt(int fila, int columna) {
            FilaCompra datos = filas.get(fila);
            CompraRegistrada compra = datos.entrada().compra();
            return switch (columna) {
                case 0 -> compra.id();
                case 1 -> compra.fecha();
                case 2 -> datos.entrada().proveedor().getRazonSocial();
                case 3 -> compra.empleado();
                case 4 -> datos.total();
                default -> throw new IndexOutOfBoundsException(columna);
            };
        }
    }

    private final Sesion sesion;
    private boolean oscuro;
    private Tema.PaletaAcceso paleta;
    private final JComboBox<Object> cmbProveedor = new JComboBox<>();
    private final SelectorFecha fechaDesde = new SelectorFecha("Desde", this::filtrar);
    private final SelectorFecha fechaHasta = new SelectorFecha("Hasta", this::filtrar);
    private final JButton actualizar = new BotonVisual("Actualizar");
    private final JButton detalle = new BotonDegradado("Ver Detalle", true, 20);
    private final JLabel mensaje = new JLabel(" ");
    private final ModeloHistorial modelo = new ModeloHistorial();
    private final JTable tabla = new JTable(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final PanelInventario.Superficie superficie = PanelInventario.tablaAjustable(tabla, scroll);
    private List<FilaCompra> compras = List.of();
    private boolean cargando;
    private boolean filtroPendiente;

    public PanelCompras(Sesion sesion, boolean oscuro) {
        super(new BorderLayout(0, 16));
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        paleta = Tema.paletaAcceso(oscuro);
        setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));

        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 4, gap 10",
                "[130:280,grow,fill][150:165:200,fill][150:165:200,fill][]"));
        encabezado.setOpaque(false);
        JPanel cabecera = PanelInventario.titulo("Historial de Compras", 32);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        acciones.setOpaque(false);
        acciones.add(actualizar);
        cabecera.add(acciones, BorderLayout.EAST);
        encabezado.add(cabecera, "span 4, growx");
        JLabel proveedor = etiqueta("Proveedor", 14);
        proveedor.setLabelFor(cmbProveedor);
        encabezado.add(proveedor);
        JLabel desde = etiqueta("Desde", 14);
        fechaDesde.asociarEtiqueta(desde);
        encabezado.add(desde);
        JLabel hasta = etiqueta("Hasta", 14);
        fechaHasta.asociarEtiqueta(hasta);
        encabezado.add(hasta, "span 2");
        cmbProveedor.addItem(TODOS);
        cmbProveedor.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                    int indice, boolean seleccionado, boolean foco) {
                Object texto = valor instanceof Proveedor proveedor
                        ? proveedor.getRazonSocial() + " · " + proveedor.getRuc() : valor;
                super.getListCellRendererComponent(lista, texto, indice, seleccionado, foco);
                setFont(Tema.FUENTE_NORMAL);
                setForeground(paleta.texto());
                setBackground(seleccionado ? fondoSeleccion() : PanelInventario.fondoCampo(PanelCompras.this.oscuro));
                return this;
            }
        });
        encabezado.add(cmbProveedor, "wmin 0, " + EstiloGestionEmpleado.ALTO_FILTRO);
        encabezado.add(fechaDesde, EstiloGestionEmpleado.ALTO_FILTRO);
        encabezado.add(fechaHasta, EstiloGestionEmpleado.ALTO_FILTRO);
        JButton limpiar = new BotonVisual("Limpiar");
        encabezado.add(limpiar, EstiloGestionEmpleado.ALTO_FILTRO);
        add(encabezado, BorderLayout.NORTH);

        configurarTabla(tabla, new int[]{77, 160, 310, 235, 124},
                columna -> columna == 4 ? SwingConstants.RIGHT : SwingConstants.LEFT);
        tabla.setAutoCreateRowSorter(true);
        modelo.addTableModelListener(e -> superficie.revalidate());
        detalle.setPreferredSize(new Dimension(180, EstiloGestionEmpleado.ALTO_ACCION_TABLA));
        add(EstiloGestionEmpleado.listado(superficie, mensaje, detalle), BorderLayout.CENTER);
        detalle.setEnabled(false);
        aplicarTema(oscuro);

        actualizar.addActionListener(e -> cargar());
        limpiar.addActionListener(e -> {
            fechaDesde.setFecha(null);
            fechaHasta.setFecha(null);
            cmbProveedor.setSelectedIndex(0);
            filtrar();
        });
        cmbProveedor.addActionListener(e -> filtrar());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarDetalle());
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && tabla.rowAtPoint(e.getPoint()) >= 0) {
                    mostrarDetalle();
                }
            }
        });
        detalle.addActionListener(e -> mostrarDetalle());
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && isShowing() && filtroPendiente) {
                filtrar();
            }
        });
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        paleta = Tema.paletaAcceso(oscuro);
        setBackground(paleta.fondo());
        PanelInventario.aplicarColores(this, paleta, PanelInventario.fondoCampo(oscuro));
        fechaDesde.aplicarTema(oscuro);
        fechaHasta.aplicarTema(oscuro);
        colorearTabla(tabla, scroll, superficie);
        mensaje.setForeground(paleta.textoSecundario());
        repaint();
    }

    public void aplicarPeriodo(LocalDate desde, LocalDate hasta) {
        fechaDesde.setFecha(desde);
        fechaHasta.setFecha(hasta);
        cmbProveedor.setSelectedIndex(0);
        filtrar();
    }

    public void cargar() {
        if (cargando) {
            return;
        }
        cargando = true;
        actualizar.setEnabled(false);
        actualizarDetalle();
        mensaje.setText("Cargando compras…");
        new SwingWorker<Historial, Void>() {
            @Override protected Historial doInBackground() throws SQLException {
                List<Proveedor> proveedores = new ProveedorDAO().listar(sesion.getIdPersona());
                List<FilaCompra> filas = listarCompras(sesion, proveedores).stream()
                        .map(entrada -> new FilaCompra(entrada, entrada.compra().totales().total()))
                        .toList();
                return new Historial(proveedores, filas);
            }

            @Override protected void done() {
                try {
                    Historial historial = get();
                    Object seleccion = cmbProveedor.getSelectedItem();
                    List<Object> opciones = new ArrayList<>(historial.proveedores().size() + 1);
                    opciones.add(TODOS);
                    opciones.addAll(historial.proveedores());
                    DefaultComboBoxModel<Object> proveedores = new DefaultComboBoxModel<>(opciones.toArray());
                    for (Proveedor proveedor : historial.proveedores()) {
                        if (seleccion instanceof Proveedor anterior && anterior.getRuc().equals(proveedor.getRuc())) {
                            proveedores.setSelectedItem(proveedor);
                            break;
                        }
                    }
                    cmbProveedor.setModel(proveedores);
                    compras = historial.compras();
                    cargando = false;
                    filtrar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje.setText("Se interrumpió la consulta.");
                } catch (ExecutionException e) {
                    compras = List.of();
                    filtroPendiente = false;
                    modelo.mostrar(List.of());
                    mensaje.setText(e.getCause() instanceof SecurityException
                            ? e.getCause().getMessage() : "No se pudo cargar el historial. Pulsa Actualizar para reintentar.");
                } finally {
                    cargando = false;
                    actualizar.setEnabled(true);
                    actualizarDetalle();
                }
            }
        }.execute();
    }

    static List<Entrada> listarCompras(Sesion sesion, List<Proveedor> proveedores) throws SQLException {
        CompraDAO dao = new CompraDAO();
        List<Entrada> compras = new ArrayList<>();
        for (Proveedor proveedor : proveedores) {
            for (CompraRegistrada compra : dao.listarHistorial(proveedor.getRuc(), sesion.getIdPersona())) {
                compras.add(new Entrada(proveedor, compra));
            }
        }
        compras.sort(Comparator.comparing((Entrada entrada) -> entrada.compra().fecha())
                .thenComparingInt(entrada -> entrada.compra().id()).reversed());
        return compras;
    }

    private void filtrar() {
        if (cargando) {
            return;
        }
        if (!isShowing()) {
            filtroPendiente = true;
            return;
        }
        filtroPendiente = false;
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = fechaDesde.getFecha();
            hasta = fechaHasta.getFecha();
        } catch (DateTimeParseException e) {
            mensaje.setText("Usa el calendario o ingresa las fechas en formato AAAA-MM-DD y pulsa Enter.");
            return;
        }
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            mensaje.setText("La fecha inicial debe ser anterior o igual a la final.");
            return;
        }
        Object seleccionado = cmbProveedor.getSelectedItem();
        List<FilaCompra> visibles = compras.stream().filter(fila -> {
            Entrada entrada = fila.entrada();
            LocalDate fecha = entrada.compra().fecha().toLocalDate();
            return (!(seleccionado instanceof Proveedor proveedor) || proveedor.getRuc().equals(entrada.proveedor().getRuc()))
                    && (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
        }).toList();
        tabla.clearSelection();
        modelo.mostrar(visibles);
        mensaje.setText(visibles.isEmpty() ? "No hay compras para estos filtros." : visibles.size() + " compras");
        actualizarDetalle();
    }

    private void actualizarDetalle() {
        detalle.setEnabled(!cargando && tabla.getSelectedRow() >= 0);
    }

    private void mostrarDetalle() {
        int fila = tabla.getSelectedRow();
        if (cargando || fila < 0) {
            return;
        }
        Entrada entrada = modelo.filas.get(tabla.convertRowIndexToModel(fila)).entrada();
        CompraRegistrada compra = entrada.compra();
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Detalle de Compra",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(paleta.fondo());
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));
        contenido.add(PanelInventario.titulo("Detalle de Compra", 30), BorderLayout.NORTH);

        JPanel ficha = new JPanel(new BorderLayout(0, 15));
        ficha.setOpaque(false);
        JPanel datos = new JPanel(new GridLayout(0, 1, 0, 6));
        datos.setOpaque(false);
        JLabel numero = etiqueta("Compra #" + compra.id(), 20);
        numero.setFont(numero.getFont().deriveFont(Font.BOLD));
        datos.add(numero);
        datos.add(etiqueta("Fecha  " + compra.fecha().format(FECHA), 14));
        datos.add(etiqueta("Proveedor  " + entrada.proveedor().getRazonSocial()
                + " · " + entrada.proveedor().getRuc(), 14));
        String empleado = compra.empleado();
        if (compra.nombreEmpleado() != null && !compra.nombreEmpleado().isBlank()) {
            empleado += " · " + compra.nombreEmpleado();
        }
        datos.add(etiqueta("Empleado  " + empleado, 14));
        ficha.add(datos, BorderLayout.NORTH);

        DefaultTableModel lineas = modelo("Producto", "Cantidad", "Precio unitario", "Subtotal");
        for (var linea : compra.detalles()) {
            lineas.addRow(new Object[]{linea.producto(), linea.cantidad(),
                    linea.precioUnitario(), linea.subtotal()});
        }
        JTable tablaLineas = new JTable(lineas);
        configurarTabla(tablaLineas, new int[]{298, 86, 115, 105}, columna -> switch (columna) {
            case 0 -> SwingConstants.LEFT;
            case 1 -> SwingConstants.CENTER;
            default -> SwingConstants.RIGHT;
        });
        JScrollPane scrollLineas = new JScrollPane(tablaLineas);
        PanelInventario.Superficie superficieLineas = PanelInventario.tablaAjustable(tablaLineas, scrollLineas);
        colorearTabla(tablaLineas, scrollLineas, superficieLineas);
        JPanel lineasYTotales = new JPanel();
        lineasYTotales.setOpaque(false);
        lineasYTotales.setLayout(new BoxLayout(lineasYTotales, BoxLayout.Y_AXIS));
        lineasYTotales.add(superficieLineas);
        lineasYTotales.add(Box.createVerticalStrut(12));
        JPanel totales = new JPanel(new MigLayout("insets 0 0 0 4, fillx, wrap 3", "[grow][][right]"));
        totales.setOpaque(false);
        totales.setAlignmentX(Component.LEFT_ALIGNMENT);
        Compra.Totales importes = compra.totales();
        String iva = "IVA (" + compra.porcentajeIVA().stripTrailingZeros().toPlainString() + "%)";
        agregarImporte(totales, "Subtotal", importes.subtotal(), false);
        agregarImporte(totales, iva, importes.iva(), false);
        agregarImporte(totales, "Total", importes.total(), true);
        totales.setMaximumSize(new Dimension(Integer.MAX_VALUE, totales.getPreferredSize().height));
        lineasYTotales.add(totales);
        lineasYTotales.add(Box.createVerticalGlue());
        ficha.add(lineasYTotales, BorderLayout.CENTER);
        contenido.add(ficha, BorderLayout.CENTER);
        PanelInventario.aplicarColores(contenido, paleta, PanelInventario.fondoCampo(oscuro));
        dialogo.setContentPane(contenido);
        Rectangle pantalla = getGraphicsConfiguration().getBounds();
        Insets margenes = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        int anchoDisponible = pantalla.width - margenes.left - margenes.right;
        int altoDisponible = pantalla.height - margenes.top - margenes.bottom;
        dialogo.setMinimumSize(new Dimension(Math.min(550, anchoDisponible), Math.min(400, altoDisponible)));
        dialogo.pack();
        dialogo.setSize(Math.min(735, anchoDisponible), Math.min(dialogo.getHeight(), Math.min(630, altoDisponible)));
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void agregarImporte(JPanel totales, String nombre, BigDecimal importe, boolean destacado) {
        JLabel concepto = etiqueta(nombre, 15);
        JLabel valor = etiqueta(moneda(importe), 15);
        if (destacado) {
            concepto.setFont(Tema.FUENTE_NEGRITA);
            valor.setFont(Tema.FUENTE_NEGRITA);
        }
        totales.add(concepto, "skip 1");
        totales.add(valor);
    }

    private JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.fuenteInter(tamano));
        etiqueta.setForeground(paleta.texto());
        return etiqueta;
    }

    private void configurarTabla(JTable tabla, int[] anchos, IntUnaryOperator alineacion) {
        tabla.setRowHeight(42);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setFont(Tema.FUENTE_NORMAL);
        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla, alineacion));
        var renderer = new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionada,
                    boolean foco, int fila, int columna) {
                Object texto = valor;
                if (valor instanceof LocalDateTime fecha) {
                    texto = fecha.format(FECHA);
                } else if (valor instanceof BigDecimal importe) {
                    texto = moneda(importe);
                }
                super.getTableCellRendererComponent(tabla, texto, seleccionada, foco, fila, columna);
                if (!seleccionada) {
                    setBackground(fila % 2 == 0 ? tabla.getBackground() : PanelInventario.fondoCampo(oscuro));
                }
                setHorizontalAlignment(alineacion.applyAsInt(columna));
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                return this;
            }
        };
        for (int i = 0; i < anchos.length; i++) {
            var columna = tabla.getColumnModel().getColumn(i);
            columna.setPreferredWidth(anchos[i]);
            columna.setCellRenderer(renderer);
        }
    }

    private void colorearTabla(JTable tabla, JScrollPane scroll, JPanel superficie) {
        superficie.setBackground(PanelInventario.fondoTarjeta(oscuro));
        scroll.getViewport().setBackground(superficie.getBackground());
        scroll.getVerticalScrollBar().setUnitIncrement(tabla.getRowHeight());
        tabla.setBackground(superficie.getBackground());
        tabla.setForeground(paleta.texto());
        tabla.setSelectionBackground(fondoSeleccion());
        tabla.setSelectionForeground(paleta.texto());
    }

    private Color fondoSeleccion() {
        return Color.decode(oscuro ? "#304A67" : "#DCEAF6");
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    static String moneda(BigDecimal monto) {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$" + formato.format(monto);
    }
}
