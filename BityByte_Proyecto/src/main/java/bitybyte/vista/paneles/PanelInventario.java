package bitybyte.vista.paneles;

import bitybyte.DAO.ProductoDAO;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;

public class PanelInventario extends JPanel {
    private static final String[] COLUMNAS = {
            "ID", "Producto", "Marca", "Categoría", "Precio", "Stock", "Stock mínimo", "Estado"
    };

    private final Sesion sesion;
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final CardLayout layoutVistas = new CardLayout();
    private final JPanel listado = new JPanel(new BorderLayout(0, 11));
    private final JTextField txtBuscar = new JTextField();
    private final JCheckBox chkReabastecimiento = new JCheckBox("Requieren reabastecimiento");
    private final JComboBox<String> cmbCategoria = new JComboBox<>();
    private final JComboBox<String> cmbEstado = new JComboBox<>(new String[]{
            "Todos los estados", "Activo", "Descontinuado"
    });
    private final JButton btnActualizar = new BotonVisual("Actualizar");
    private final JButton btnEditar = new BotonDegradado("Editar Producto", true, 23);
    private final JLabel lblResultados = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo = new DefaultTableModel(COLUMNAS, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final JScrollPane scroll = new JScrollPane(tabla);
    private final Superficie superficie = tablaAjustable(tabla, scroll);

    static Superficie tablaAjustable(JTable tabla, JScrollPane scroll) {
        return tablaAjustable(tabla, scroll, Integer.MAX_VALUE);
    }

    static Superficie tablaAjustable(JTable tabla, JScrollPane scroll, int maximoFilas) {
        Superficie tarjeta = new Superficie() {
            @Override public Dimension getPreferredSize() {
                int filas = Math.max(1, Math.min(maximoFilas, tabla.getRowCount()));
                return new Dimension(0, tabla.getTableHeader().getPreferredSize().height + filas * tabla.getRowHeight() + 5);
            }

            @Override public Dimension getMinimumSize() {
                return new Dimension(0, tabla.getTableHeader().getPreferredSize().height + 30);
            }

            @Override public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(tabla.getRowHeight());
        tarjeta.setLayout(new BorderLayout());
        tarjeta.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 4));
        tarjeta.setAlignmentX(Component.LEFT_ALIGNMENT);
        tarjeta.add(scroll);
        return tarjeta;
    }
    private List<Producto> productos = List.of();
    private final List<Producto> productosFiltrados = new ArrayList<>();
    private PanelEdicionProducto editor;
    private String mensajeEdicion;
    private boolean oscuro;
    private boolean cargando;
    private boolean actualizandoFiltros;

    public PanelInventario(Sesion sesion, boolean oscuro) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setLayout(layoutVistas);
        listado.setOpaque(false);
        listado.setBorder(BorderFactory.createEmptyBorder(20, 30, 18, 30));
        listado.add(crearEncabezado(), BorderLayout.NORTH);
        configurarTabla();
        listado.add(crearContenido(), BorderLayout.CENTER);
        add(listado, "listado");
        configurarEventos();
        aplicarTema(oscuro);
    }

    private JPanel crearEncabezado() {
        JPanel panel = new JPanel(new MigLayout("insets 0, fillx, wrap 4, gap 9",
                "[grow,fill][155!,fill][153!,fill][]"));
        panel.setOpaque(false);
        JPanel encabezado = new JPanel(new BorderLayout(10, 0));
        encabezado.setOpaque(false);
        encabezado.add(titulo("Gestion de Inventario"), BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        acciones.setOpaque(false);
        acciones.add(btnActualizar);
        encabezado.add(acciones, BorderLayout.EAST);
        panel.add(encabezado, "span 4, growx");
        JLabel subtitulo = new JLabel("Consulta y selecciona los productos registrados en Bit&Byte.");
        subtitulo.setFont(Tema.fuenteInter(16));
        panel.add(subtitulo, "span 4, growx");

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por ID, nombre o marca...");
        txtBuscar.getAccessibleContext().setAccessibleName("Buscar por ID, nombre o marca");
        cmbCategoria.addItem("Todas las categorías");
        cmbCategoria.getAccessibleContext().setAccessibleName("Categoría");
        cmbEstado.getAccessibleContext().setAccessibleName("Estado");
        chkReabastecimiento.setOpaque(false);
        panel.add(txtBuscar, "wmin 0, h 40!");
        panel.add(cmbCategoria, "h 40!");
        panel.add(cmbEstado, "h 40!");
        panel.add(chkReabastecimiento);
        panel.add(lblResultados, "span 4, growx");
        return panel;
    }

    private JPanel crearContenido() {
        JPanel cuerpo = new JPanel();
        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        scroll.getVerticalScrollBar().setUnitIncrement(tabla.getRowHeight());
        cuerpo.add(superficie);
        cuerpo.add(Box.createVerticalStrut(12));

        JPanel pie = new JPanel(new BorderLayout(12, 0));
        pie.setOpaque(false);
        pie.setAlignmentX(Component.LEFT_ALIGNMENT);
        pie.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        btnEditar.setPreferredSize(new Dimension(248, 64));
        btnEditar.setEnabled(false);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(btnEditar, BorderLayout.EAST);
        cuerpo.add(pie);
        cuerpo.add(Box.createVerticalGlue());
        return cuerpo;
    }

    private void configurarTabla() {
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(39);
        tabla.setFillsViewportHeight(true);
        tabla.setShowGrid(false);
        tabla.setIntercellSpacing(new Dimension(0, 0));
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tabla.setTableHeader(encabezadoTabla(tabla, PanelInventario::alineacion));
        int[] preferidos = {48, 220, 125, 135, 102, 73, 112, 130};
        int[] minimos = {36, 104, 67, 81, 70, 51, 96, 75};
        for (int i = 0; i < preferidos.length; i++) {
            var columna = tabla.getColumnModel().getColumn(i);
            columna.setMinWidth(minimos[i]);
            columna.setPreferredWidth(preferidos[i]);
        }
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionado,
                                                                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, seleccionado, foco, fila, columna);
                if (!seleccionado) {
                    setBackground(fila % 2 == 0 ? tabla.getBackground() : fondoCampo(oscuro));
                }
                setHorizontalAlignment(alineacion(columna));
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                setToolTipText(valor == null ? null : valor.toString());
                return this;
            }
        });
    }

    static JTableHeader encabezadoTabla(JTable tabla, java.util.function.IntUnaryOperator alineacion) {
        JTableHeader cabecera = new JTableHeader(tabla.getColumnModel()) {
            @Override protected void paintComponent(Graphics g) {
                pintarDegradadoTabla(g, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        cabecera.setOpaque(false);
        cabecera.setReorderingAllowed(false);
        cabecera.setPreferredSize(new Dimension(0, 45));
        cabecera.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tabla, Object valor, boolean seleccionado,
                                                                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(tabla, valor, seleccionado, foco, fila, columna);
                setOpaque(false);
                setForeground(Color.WHITE);
                setFont(Tema.fuenteInter(13).deriveFont(Font.BOLD));
                setHorizontalAlignment(alineacion.applyAsInt(columna));
                setBorder(BorderFactory.createEmptyBorder(0, 7, 0, 7));
                return this;
            }
        });
        return cabecera;
    }

    static void pintarDegradadoTabla(Graphics g, int ancho, int alto) {
        if (ancho <= 0) {
            return;
        }
        Graphics2D dibujo = (Graphics2D) g.create();
        dibujo.setPaint(new LinearGradientPaint(0, 0, ancho, 0, new float[]{0f, .34f, .68f, 1f},
                new Color[]{Color.decode("#080F20"), Color.decode("#101936"),
                        Color.decode("#682655"), Color.decode("#151933")}));
        dibujo.fillRect(0, 0, ancho, alto);
        dibujo.dispose();
    }

    private static int alineacion(int columna) {
        return switch (columna) {
            case 0, 5, 6 -> SwingConstants.CENTER;
            case 4 -> SwingConstants.RIGHT;
            default -> SwingConstants.LEFT;
        };
    }

    private void configurarEventos() {
        btnActualizar.addActionListener(e -> cargarInventario());
        btnEditar.addActionListener(e -> editarSeleccionado());
        cmbEstado.addActionListener(e -> filtrarProductos());
        cmbCategoria.addActionListener(e -> filtrarProductos());
        chkReabastecimiento.addActionListener(e -> filtrarProductos());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                btnEditar.setEnabled(!cargando && obtenerSeleccionado() != null);
            }
        });
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrarProductos(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrarProductos(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrarProductos(); }
        });
    }

    private void cargarInventario() {
        if (cargando) {
            return;
        }
        cargando = true;
        btnActualizar.setEnabled(false);
        btnEditar.setEnabled(false);
        tabla.setEnabled(false);
        lblResultados.setText("Cargando inventario…");
        new SwingWorker<List<Producto>, Void>() {
            @Override protected List<Producto> doInBackground() throws Exception {
                return productoDAO.listar(sesion.getIdPersona()).stream()
                        .filter(producto -> producto.getEstado() != EstadoProducto.PENDIENTE)
                        .toList();
            }

            @Override protected void done() {
                try {
                    productos = get();
                    cargarCategorias();
                    lblMensaje.setForeground(mensajeEdicion == null ? Tema.paletaAcceso(oscuro).textoSecundario() : Tema.EXITO);
                    lblMensaje.setText(mensajeEdicion != null ? mensajeEdicion : " ");
                    mensajeEdicion = null;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError("Se interrumpió la consulta del inventario.");
                } catch (ExecutionException e) {
                    mostrarError(e.getCause() instanceof SecurityException ? e.getCause().getMessage()
                            : "No fue posible cargar el inventario. Pulsa Actualizar para reintentar.");
                } finally {
                    cargando = false;
                    btnActualizar.setEnabled(true);
                    tabla.setEnabled(true);
                    filtrarProductos();
                }
            }
        }.execute();
    }

    private void cargarCategorias() {
        Object anterior = cmbCategoria.getSelectedItem();
        TreeSet<String> categorias = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Producto producto : productos) {
            categorias.add(producto.getCategoria().getNombre());
        }
        actualizandoFiltros = true;
        try {
            cmbCategoria.removeAllItems();
            cmbCategoria.addItem("Todas las categorías");
            for (String categoria : categorias) {
                cmbCategoria.addItem(categoria);
            }
            if (anterior instanceof String categoria && categorias.contains(categoria)) {
                cmbCategoria.setSelectedItem(categoria);
            }
        } finally {
            actualizandoFiltros = false;
        }
    }

    private void filtrarProductos() {
        if (cargando || actualizandoFiltros) {
            return;
        }
        Producto seleccionado = obtenerSeleccionado();
        tabla.clearSelection();
        modelo.setRowCount(0);
        productosFiltrados.clear();
        int nuevaSeleccion = -1;
        String busqueda = txtBuscar.getText().trim().toLowerCase(Locale.ROOT);
        for (Producto producto : productos) {
            String categoria = producto.getCategoria().getNombre();
            String marca = producto.getMarca().getNombre();
            String estado = switch (producto.getEstado()) {
                case ACTIVO -> "Activo";
                case PENDIENTE -> "Pendiente";
                case DESCONTINUADO -> "Descontinuado";
            };
            boolean coincide = String.valueOf(producto.getIdProducto()).contains(busqueda)
                    || producto.getNombre().toLowerCase(Locale.ROOT).contains(busqueda)
                    || marca.toLowerCase(Locale.ROOT).contains(busqueda);
            if (coincide && (cmbCategoria.getSelectedIndex() <= 0 || categoria.equals(cmbCategoria.getSelectedItem()))
                    && (cmbEstado.getSelectedIndex() <= 0 || estado.equals(cmbEstado.getSelectedItem()))
                    && (!chkReabastecimiento.isSelected() || requiereReabastecimiento(producto))) {
                if (seleccionado != null && seleccionado.getIdProducto() == producto.getIdProducto()) {
                    nuevaSeleccion = productosFiltrados.size();
                }
                productosFiltrados.add(producto);
                modelo.addRow(new Object[]{producto.getIdProducto(), producto.getNombre(), marca, categoria,
                        producto.getPrecioVenta() == null ? "—" : PanelCompras.moneda(BigDecimal.valueOf(producto.getPrecioVenta())),
                        producto.getStock(), producto.getStockMinimo() == null ? "—" : producto.getStockMinimo(), estado});
            }
        }
        if (nuevaSeleccion >= 0) {
            tabla.setRowSelectionInterval(nuevaSeleccion, nuevaSeleccion);
        }
        lblResultados.setText(productosFiltrados.size() + " productos encontrados.");
        superficie.revalidate();
        superficie.repaint();
    }

    static boolean requiereReabastecimiento(Producto producto) {
        return producto.estaActivo() && (producto.getStock() == 0 || producto.necesitaReabastecimiento());
    }

    public void aplicarReabastecimiento(boolean marcado) {
        txtBuscar.setText("");
        cmbCategoria.setSelectedIndex(0);
        cmbEstado.setSelectedIndex(0);
        chkReabastecimiento.setSelected(marcado);
        filtrarProductos();
    }

    public void abrirInventario() {
        if (!estaGuardando()) {
            volverAlListado();
            cargarInventario();
        }
    }

    public boolean estaGuardando() {
        return editor != null && editor.estaGuardando();
    }

    private Producto obtenerSeleccionado() {
        int fila = tabla.getSelectedRow();
        return fila >= 0 && fila < productosFiltrados.size() ? productosFiltrados.get(fila) : null;
    }

    private void editarSeleccionado() {
        Producto producto = obtenerSeleccionado();
        if (producto == null || cargando) {
            return;
        }
        editor = new PanelEdicionProducto(sesion, producto, oscuro, this::volverAlListado, () -> {
            mensajeEdicion = "Cambios guardados en el producto #" + producto.getIdProducto() + ".";
            volverAlListado();
            cargarInventario();
        });
        add(editor, "editar");
        layoutVistas.show(this, "editar");
        editor.cargarClasificaciones();
    }

    private void volverAlListado() {
        layoutVistas.show(this, "listado");
        if (editor != null) {
            remove(editor);
            editor = null;
        }
        revalidate();
        repaint();
    }

    private void mostrarError(String mensaje) {
        productos = List.of();
        cargarCategorias();
        lblMensaje.setForeground(Tema.ERROR);
        lblMensaje.setText(mensaje);
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        aplicarColores(listado, paleta, fondoCampo(oscuro));
        setBackground(paleta.fondo());
        superficie.setBackground(fondoTarjeta(oscuro));
        tabla.setBackground(fondoTarjeta(oscuro));
        tabla.setForeground(paleta.texto());
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304A67" : "#DCEAF6"));
        tabla.setSelectionForeground(paleta.texto());
        scroll.getViewport().setBackground(fondoTarjeta(oscuro));
        lblMensaje.setForeground(paleta.textoSecundario());
        lblResultados.setForeground(paleta.textoSecundario());
        if (editor != null) {
            editor.aplicarTema(oscuro);
        }
        repaint();
    }

    static Color fondoCampo(boolean oscuro) {
        return Color.decode(oscuro ? "#202E47" : "#F2F5F8");
    }

    static Color fondoTarjeta(boolean oscuro) {
        return Color.decode(oscuro ? "#172238" : "#FFFFFF");
    }

    static void aplicarColores(Component componente, Tema.PaletaAcceso paleta, Color campo) {
        if (componente instanceof JLabel || componente instanceof JCheckBox) {
            componente.setForeground(paleta.texto());
        } else if (componente instanceof JTextComponent texto) {
            texto.setBackground(campo);
            texto.setForeground(paleta.texto());
            texto.setCaretColor(paleta.texto());
        } else if (componente instanceof JComboBox<?> combo) {
            combo.setBackground(campo);
            combo.setForeground(paleta.texto());
        } else if (componente instanceof BotonVisual && !(componente instanceof BotonDegradado)) {
            componente.setBackground(campo);
            componente.setForeground(paleta.texto());
        }
        if (componente instanceof Container contenedor) {
            for (Component hijo : contenedor.getComponents()) {
                aplicarColores(hijo, paleta, campo);
            }
        }
    }

    static JPanel titulo(String texto) {
        return titulo(texto, Tema.TAMANO_TITULO_TIENDA);
    }

    static JPanel titulo(String texto, int tamanoMinimo) {
        JPanel encabezado = new JPanel(new BorderLayout(14, 0));
        encabezado.setOpaque(false);
        JComponent acento = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setPaint(new GradientPaint(0, 0, Color.decode("#101A39"), 0, getHeight(), Color.decode("#EE3B8C")));
                dibujo.fillRect(0, 0, getWidth(), getHeight());
                dibujo.dispose();
            }
        };
        acento.setPreferredSize(new Dimension(5, 1));
        encabezado.add(acento, BorderLayout.WEST);
        JLabel titulo = new JLabel(texto);
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        if (tamanoMinimo < Tema.TAMANO_TITULO_TIENDA) {
            titulo.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) {
                    int tamano = Tema.TAMANO_TITULO_TIENDA;
                    Font fuente = Tema.fuenteTechnoma(tamano);
                    while (tamano > tamanoMinimo && titulo.getFontMetrics(fuente).stringWidth(texto) > titulo.getWidth()) {
                        fuente = fuente.deriveFont((float) --tamano);
                    }
                    titulo.setFont(fuente);
                }
            });
        }
        encabezado.add(titulo);
        return encabezado;
    }

    static class Superficie extends JPanel {
        Superficie() {
            setOpaque(false);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujo.setColor(new Color(0, 0, 0, 28));
            dibujo.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 18, 18);
            dibujo.setColor(getBackground());
            dibujo.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 4, 18, 18);
            dibujo.dispose();
        }

        @Override protected void paintChildren(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.clip(new RoundRectangle2D.Float(0f, 0f, getWidth() - 4f, getHeight() - 4f, 18f, 18f));
            super.paintChildren(dibujo);
            dibujo.dispose();
        }
    }
}
