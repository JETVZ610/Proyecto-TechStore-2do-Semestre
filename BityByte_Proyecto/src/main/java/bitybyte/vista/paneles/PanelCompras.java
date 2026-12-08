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
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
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

public class PanelCompras extends JPanel {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String TODOS = "Todos los proveedores";

    record Entrada(Proveedor proveedor, CompraRegistrada compra) {}
    private record Historial(List<Proveedor> proveedores, List<Entrada> compras) {}

    private final Sesion sesion;
    private boolean oscuro;
    private Tema.PaletaAcceso paleta;
    private final JComboBox<Object> cmbProveedor = new JComboBox<>();
    private final JTextField txtDesde = new JTextField(10);
    private final JTextField txtHasta = new JTextField(10);
    private final JButton actualizar = new BotonVisual("Actualizar");
    private final JButton detalle = new BotonDegradado("Ver detalle", true, 16);
    private final JLabel mensaje = new JLabel(" ");
    private final DefaultTableModel modelo = modelo("Compra", "Fecha", "Proveedor", "Empleado", "Total USD");
    private final JTable tabla = new JTable(modelo);
    private List<Entrada> compras = List.of();
    private List<Entrada> visibles = List.of();
    private boolean cargando;

    public PanelCompras(Sesion sesion, boolean oscuro) {
        super(new BorderLayout(0, 16));
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.oscuro = oscuro;
        paleta = Tema.paletaAcceso(oscuro);
        setBackground(paleta.fondo());
        setBorder(BorderFactory.createEmptyBorder(22, 32, 24, 32));

        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 5, gap 10",
                "[grow,fill][125!,fill][125!,fill][][]"));
        encabezado.setOpaque(false);
        JLabel titulo = etiqueta("Historial de Compras", Tema.TAMANO_TITULO_TIENDA, true);
        JPanel cabecera = new JPanel(new BorderLayout(10, 0));
        cabecera.setOpaque(false);
        cabecera.add(titulo, BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        acciones.setOpaque(false);
        acciones.add(actualizar);
        cabecera.add(acciones, BorderLayout.EAST);
        encabezado.add(cabecera, "span 5, growx");
        JLabel proveedor = etiqueta("Proveedor", 14, false);
        proveedor.setLabelFor(cmbProveedor);
        encabezado.add(proveedor);
        JLabel desde = etiqueta("Desde", 14, false);
        desde.setLabelFor(txtDesde);
        encabezado.add(desde);
        JLabel hasta = etiqueta("Hasta", 14, false);
        hasta.setLabelFor(txtHasta);
        encabezado.add(hasta, "span 3");
        cmbProveedor.addItem(TODOS);
        cmbProveedor.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> lista, Object valor,
                    int indice, boolean seleccionado, boolean foco) {
                Object texto = valor instanceof Proveedor proveedor
                        ? proveedor.getRazonSocial() + " · " + proveedor.getRuc() : valor;
                return super.getListCellRendererComponent(lista, texto, indice, seleccionado, foco);
            }
        });
        txtDesde.putClientProperty("JTextField.placeholderText", "AAAA-MM-DD");
        txtHasta.putClientProperty("JTextField.placeholderText", "AAAA-MM-DD");
        encabezado.add(cmbProveedor);
        encabezado.add(txtDesde);
        encabezado.add(txtHasta);
        JButton aplicar = new BotonVisual("Filtrar");
        JButton limpiar = new BotonVisual("Limpiar");
        encabezado.add(aplicar);
        encabezado.add(limpiar);
        add(encabezado, BorderLayout.NORTH);

        prepararTabla(tabla, oscuro);
        tabla.setAutoCreateRowSorter(true);
        tabla.getColumnModel().getColumn(1).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object valor) {
                setText(valor instanceof LocalDateTime fecha ? fecha.format(FECHA) : "");
            }
        });
        tabla.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override protected void setValue(Object valor) {
                setHorizontalAlignment(RIGHT);
                setText(valor instanceof BigDecimal monto ? moneda(monto) : "");
            }
        });
        add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(12, 0));
        pie.setOpaque(false);
        mensaje.setForeground(paleta.textoSecundario());
        pie.add(mensaje, BorderLayout.CENTER);
        pie.add(detalle, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);
        detalle.setEnabled(false);

        actualizar.addActionListener(e -> cargar());
        aplicar.addActionListener(e -> filtrar());
        limpiar.addActionListener(e -> {
            txtDesde.setText("");
            txtHasta.setText("");
            cmbProveedor.setSelectedIndex(0);
            filtrar();
        });
        cmbProveedor.addActionListener(e -> filtrar());
        txtDesde.addActionListener(e -> filtrar());
        txtHasta.addActionListener(e -> filtrar());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarDetalle());
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    mostrarDetalle();
                }
            }
        });
        detalle.addActionListener(e -> mostrarDetalle());
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso anterior = paleta;
        paleta = Tema.paletaAcceso(oscuro);
        PanelResumenEmpleado.recolorear(this, java.util.Map.of(anterior.texto(), paleta.texto(),
                anterior.textoSecundario(), paleta.textoSecundario(), anterior.fondo(), paleta.fondo()));
        prepararTabla(tabla, oscuro);
        repaint();
    }

    public void aplicarPeriodo(LocalDate desde, LocalDate hasta) {
        cmbProveedor.setSelectedIndex(0);
        txtDesde.setText(desde.toString());
        txtHasta.setText(hasta.toString());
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
                return new Historial(proveedores, listarCompras(sesion, proveedores));
            }

            @Override protected void done() {
                try {
                    Historial historial = get();
                    Object seleccion = cmbProveedor.getSelectedItem();
                    cmbProveedor.removeAllItems();
                    cmbProveedor.addItem(TODOS);
                    for (Proveedor proveedor : historial.proveedores()) {
                        cmbProveedor.addItem(proveedor);
                        if (seleccion instanceof Proveedor anterior && anterior.getRuc().equals(proveedor.getRuc())) {
                            cmbProveedor.setSelectedItem(proveedor);
                        }
                    }
                    compras = historial.compras();
                    cargando = false;
                    filtrar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje.setText("Se interrumpió la consulta.");
                } catch (ExecutionException e) {
                    compras = List.of();
                    visibles = List.of();
                    modelo.setRowCount(0);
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
        LocalDate desde;
        LocalDate hasta;
        try {
            desde = fechaOpcional(txtDesde);
            hasta = fechaOpcional(txtHasta);
        } catch (DateTimeParseException e) {
            mensaje.setText("Ingresa las fechas en formato AAAA-MM-DD y pulsa Enter.");
            return;
        }
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            mensaje.setText("La fecha inicial debe ser anterior o igual a la final.");
            return;
        }
        Object seleccionado = cmbProveedor.getSelectedItem();
        visibles = compras.stream().filter(entrada -> {
            LocalDate fecha = entrada.compra().fecha().toLocalDate();
            return (!(seleccionado instanceof Proveedor proveedor) || proveedor.getRuc().equals(entrada.proveedor().getRuc()))
                    && (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
        }).toList();
        tabla.clearSelection();
        modelo.setRowCount(0);
        for (Entrada entrada : visibles) {
            CompraRegistrada compra = entrada.compra();
            modelo.addRow(new Object[]{compra.id(), compra.fecha(), entrada.proveedor().getRazonSocial(),
                    compra.empleado(), compra.totales().total()});
        }
        mensaje.setText(visibles.isEmpty() ? "No hay compras para estos filtros." : visibles.size() + " compras");
        actualizarDetalle();
    }

    private static LocalDate fechaOpcional(JTextField campo) {
        String valor = campo.getText().trim();
        return valor.isEmpty() ? null : LocalDate.parse(valor);
    }

    private void actualizarDetalle() {
        detalle.setEnabled(!cargando && tabla.getSelectedRow() >= 0);
    }

    private void mostrarDetalle() {
        int fila = tabla.getSelectedRow();
        if (cargando || fila < 0) {
            return;
        }
        Entrada entrada = visibles.get(tabla.convertRowIndexToModel(fila));
        CompraRegistrada compra = entrada.compra();
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Detalle de Compra",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(paleta.fondo());
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 20, 20, 20));
        contenido.add(etiqueta("Detalle de Compra", 38, true), BorderLayout.NORTH);

        JPanel ficha = new JPanel(new BorderLayout(0, 15));
        ficha.setBackground(oscuro ? Color.decode("#172238") : Color.WHITE);
        ficha.setBorder(BorderFactory.createEmptyBorder(19, 22, 19, 22));
        JPanel datos = new JPanel(new GridLayout(0, 1, 0, 6));
        datos.setOpaque(false);
        datos.add(etiqueta("Compra #" + compra.id(), 26, true));
        datos.add(etiqueta("Fecha  " + compra.fecha().format(FECHA), 14, false));
        datos.add(etiqueta("Proveedor  " + entrada.proveedor().getRazonSocial()
                + " · " + entrada.proveedor().getRuc(), 14, false));
        datos.add(etiqueta("Empleado  " + compra.empleado(), 14, false));
        ficha.add(datos, BorderLayout.NORTH);

        DefaultTableModel lineas = modelo("Producto", "Cantidad", "Precio unitario", "Subtotal");
        for (var linea : compra.detalles()) {
            lineas.addRow(new Object[]{linea.producto(), linea.cantidad(),
                    moneda(linea.precioUnitario()), moneda(linea.subtotal())});
        }
        JTable tablaLineas = new JTable(lineas);
        prepararTabla(tablaLineas, oscuro);
        ficha.add(new JScrollPane(tablaLineas), BorderLayout.CENTER);
        JPanel totales = new JPanel(new GridLayout(0, 1, 0, 6));
        totales.setOpaque(false);
        Compra.Totales importes = compra.totales();
        for (String texto : List.of("Subtotal   " + moneda(importes.subtotal()),
                "IVA (" + compra.porcentajeIVA().stripTrailingZeros().toPlainString() + "%)   " + moneda(importes.iva()),
                "Total   " + moneda(importes.total()))) {
            JLabel linea = etiqueta(texto, 15, false);
            linea.setHorizontalAlignment(SwingConstants.RIGHT);
            totales.add(linea);
        }
        ficha.add(totales, BorderLayout.SOUTH);
        contenido.add(ficha, BorderLayout.CENTER);
        dialogo.setContentPane(contenido);
        dialogo.setSize(690, 520);
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private JLabel etiqueta(String texto, int tamano, boolean technoma) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(technoma ? Tema.fuenteTechnoma(tamano) : Tema.fuenteInter(tamano));
        etiqueta.setForeground(paleta.texto());
        return etiqueta;
    }

    private static void prepararTabla(JTable tabla, boolean oscuro) {
        var paleta = Tema.paletaAcceso(oscuro);
        tabla.setRowHeight(33);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setBackground(oscuro ? Color.decode("#172238") : Color.WHITE);
        tabla.setForeground(paleta.texto());
        tabla.setSelectionBackground(oscuro ? Color.decode("#283C57") : Color.decode("#DCEAF6"));
        tabla.setSelectionForeground(paleta.texto());
        tabla.getTableHeader().setBackground(Color.decode("#151F35"));
        tabla.getTableHeader().setForeground(Color.WHITE);
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
            @Override public Class<?> getColumnClass(int columna) {
                if (columnas.length == 5) {
                    return switch (columna) {
                        case 0 -> Integer.class;
                        case 1 -> LocalDateTime.class;
                        case 4 -> BigDecimal.class;
                        default -> Object.class;
                    };
                }
                return Object.class;
            }
        };
    }

    static String moneda(BigDecimal monto) {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-EC"));
        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);
        return "$" + formato.format(monto);
    }
}
