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
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;

import static bitybyte.vista.paneles.EstiloGestionEmpleado.ALTO_ACCION_TABLA;
import static bitybyte.vista.paneles.EstiloGestionEmpleado.ALTO_FILTRO;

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
    private final JButton btnDescontinuar = new BotonDegradado("Descontinuar", false, 23, true);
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
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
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
    private boolean descontinuando;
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
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.add(EstiloGestionEmpleado.encabezado("Gestion de Inventario", btnActualizar), BorderLayout.NORTH);
        JPanel filtros = new JPanel(new MigLayout("insets 0, fillx, wrap 4, gap 10",
                "[0:340,grow 65,fill][155:185,grow 23,fill][153,grow 12,fill][]"));
        filtros.setOpaque(false);

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por ID, nombre o marca...");
        txtBuscar.getAccessibleContext().setAccessibleName("Buscar por ID, nombre o marca");
        cmbCategoria.addItem("Todas las categorías");
        cmbCategoria.setPrototypeDisplayValue("Todas las categorías");
        cmbCategoria.getAccessibleContext().setAccessibleName("Categoría");
        cmbEstado.getAccessibleContext().setAccessibleName("Estado");
        chkReabastecimiento.setOpaque(false);
        filtros.add(txtBuscar, "wmin 0, " + ALTO_FILTRO);
        filtros.add(cmbCategoria, "wmin 0, " + ALTO_FILTRO);
        filtros.add(cmbEstado, "wmin 0, " + ALTO_FILTRO);
        filtros.add(chkReabastecimiento);
        panel.add(filtros, BorderLayout.CENTER);
        return panel;
    }

    private JPanel crearContenido() {
        scroll.getVerticalScrollBar().setUnitIncrement(tabla.getRowHeight());
        lblMensaje.addPropertyChangeListener("text", e -> {
            String mensaje = lblMensaje.getText().strip();
            lblMensaje.setToolTipText(mensaje.isEmpty() ? null : mensaje);
        });
        JPanel informacion = new JPanel(new GridLayout(0, 1, 0, 3));
        informacion.setOpaque(false);
        lblResultados.setFont(Tema.FUENTE_PEQUENA);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        informacion.add(lblResultados);
        informacion.add(lblMensaje);
        btnEditar.setPreferredSize(new Dimension(248, ALTO_ACCION_TABLA));
        btnDescontinuar.setPreferredSize(new Dimension(210, ALTO_ACCION_TABLA));
        actualizarAcciones();
        return EstiloGestionEmpleado.listado(superficie, informacion, btnDescontinuar, btnEditar);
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
        btnDescontinuar.addActionListener(e -> confirmarDescontinuacion());
        cmbEstado.addActionListener(e -> filtrarProductos());
        cmbCategoria.addActionListener(e -> filtrarProductos());
        chkReabastecimiento.addActionListener(e -> filtrarProductos());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                actualizarAcciones();
            }
        });
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrarProductos(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrarProductos(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrarProductos(); }
        });
    }

    private void cargarInventario() {
        if (cargando || descontinuando) {
            return;
        }
        cargando = true;
        btnActualizar.setEnabled(false);
        actualizarAcciones();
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
                    actualizarAcciones();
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
        return descontinuando || (editor != null && editor.estaGuardando());
    }

    private Producto obtenerSeleccionado() {
        int fila = tabla.getSelectedRow();
        return fila >= 0 && fila < productosFiltrados.size() ? productosFiltrados.get(fila) : null;
    }

    private void actualizarAcciones() {
        Producto producto = obtenerSeleccionado();
        boolean disponible = !cargando && !descontinuando && producto != null;
        btnEditar.setEnabled(disponible);
        btnDescontinuar.setEnabled(disponible && producto.estaActivo());
    }

    private void confirmarDescontinuacion() {
        Producto producto = obtenerSeleccionado();
        if (cargando || descontinuando || producto == null || !producto.estaActivo()) {
            return;
        }
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this), "Descontinuar producto",
                Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        dialogo.setResizable(false);
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        JPanel contenido = new JPanel(new BorderLayout(0, 14));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
        contenido.setBackground(paleta.fondo());
        JLabel titulo = new JLabel("Descontinuar producto");
        titulo.setFont(Tema.fuenteTechnoma(30));
        titulo.setForeground(paleta.texto());
        contenido.add(titulo, BorderLayout.NORTH);

        JTextArea aviso = new JTextArea("¿Quieres descontinuar «" + producto.getNombre() + "»?\n\n"
                + "Esta acción es definitiva. El producto quedará fuera de nuevas ventas y compras. "
                + "Se conservará su historial.");
        aviso.setColumns(36);
        aviso.setLineWrap(true);
        aviso.setWrapStyleWord(true);
        aviso.setEditable(false);
        aviso.setFocusable(false);
        aviso.setOpaque(false);
        aviso.setForeground(paleta.texto());
        aviso.setFont(Tema.FUENTE_NORMAL);
        aviso.setSize(aviso.getPreferredSize().width, Short.MAX_VALUE);
        contenido.add(aviso, BorderLayout.CENTER);

        JButton cancelar = new BotonDegradado("Cancelar", false, 18);
        JButton confirmar = new BotonDegradado("Confirmar", true, 18);
        cancelar.setPreferredSize(new Dimension(150, 54));
        confirmar.setPreferredSize(new Dimension(150, 54));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.setOpaque(false);
        acciones.add(cancelar);
        acciones.add(confirmar);
        contenido.add(acciones, BorderLayout.SOUTH);
        cancelar.addActionListener(e -> dialogo.dispose());
        confirmar.addActionListener(e -> {
            dialogo.dispose();
            descontinuar(producto);
        });
        dialogo.getRootPane().setDefaultButton(cancelar);
        dialogo.getRootPane().registerKeyboardAction(e -> dialogo.dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialogo.setContentPane(contenido);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void descontinuar(Producto producto) {
        descontinuando = true;
        btnActualizar.setEnabled(false);
        actualizarAcciones();
        lblMensaje.setForeground(Tema.paletaAcceso(oscuro).textoSecundario());
        lblMensaje.setText("Descontinuando producto…");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                productoDAO.actualizarDatos(producto, producto.getNombre(), producto.getDescripcionTecnica(),
                        null, false, producto.getCategoria().getIdCategoria(), producto.getMarca().getIdMarca(),
                        BigDecimal.valueOf(producto.getPrecioVenta()), producto.getStockMinimo(), true,
                        sesion.getIdPersona());
                return null;
            }

            @Override protected void done() {
                boolean exito = false;
                try {
                    get();
                    exito = true;
                    mensajeEdicion = "Producto #" + producto.getIdProducto() + " descontinuado.";
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    lblMensaje.setText("Se interrumpió la confirmación. Actualiza el inventario para comprobar el estado.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    lblMensaje.setText(causa instanceof IllegalStateException || causa instanceof SecurityException
                            ? causa.getMessage() : "No se pudo descontinuar el producto. Actualiza antes de reintentar.");
                } finally {
                    descontinuando = false;
                }
                if (exito) {
                    cargarInventario();
                } else {
                    lblMensaje.setForeground(Tema.ERROR);
                    btnActualizar.setEnabled(true);
                    actualizarAcciones();
                }
            }
        }.execute();
    }

    private void editarSeleccionado() {
        Producto producto = obtenerSeleccionado();
        if (producto == null || cargando || descontinuando) {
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
        Font fuenteBase = Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA);
        boolean necesitaAcentos = fuenteBase.canDisplayUpTo(texto) != -1;
        JLabel titulo = necesitaAcentos ? new TituloConAcentos(texto) : new JLabel(texto);
        titulo.setFont(fuenteBase);
        if (tamanoMinimo < Tema.TAMANO_TITULO_TIENDA) {
            titulo.addComponentListener(new java.awt.event.ComponentAdapter() {
                @Override public void componentResized(java.awt.event.ComponentEvent e) {
                    int tamano = Tema.TAMANO_TITULO_TIENDA;
                    Font fuente = fuenteBase;
                    while (tamano > tamanoMinimo && anchoTitulo(titulo, fuente) > titulo.getWidth()) {
                        fuente = fuente.deriveFont((float) --tamano);
                    }
                    titulo.setFont(fuente);
                }
            });
        }
        encabezado.add(titulo);
        return encabezado;
    }

    private static int anchoTitulo(JLabel titulo, Font fuente) {
        FontMetrics medidas = titulo.getFontMetrics(fuente);
        if (titulo instanceof TituloConAcentos) {
            return (int) Math.ceil(trazarTitulo(titulo.getText(), fuente, medidas.getFontRenderContext()).getAdvance());
        }
        return medidas.stringWidth(titulo.getText());
    }

    private static TextLayout trazarTitulo(String texto, Font principal, FontRenderContext contexto) {
        AttributedString titulo = new AttributedString(texto);
        titulo.addAttribute(TextAttribute.FONT, principal);
        Font respaldo = Tema.fuenteInter(principal.getSize2D()).deriveFont(Font.BOLD);
        for (int i = 0; i < texto.length(); ) {
            int caracter = texto.codePointAt(i);
            int fin = i + Character.charCount(caracter);
            if (!principal.canDisplay(caracter)) {
                titulo.addAttribute(TextAttribute.FONT, respaldo, i, fin);
            }
            i = fin;
        }
        return new TextLayout(titulo.getIterator(), contexto);
    }

    private static final class TituloConAcentos extends JLabel {
        TituloConAcentos(String texto) {
            super(texto);
        }

        @Override public Dimension getPreferredSize() {
            TextLayout linea = trazarTitulo(getText(), getFont(), getFontMetrics(getFont()).getFontRenderContext());
            return new Dimension((int) Math.ceil(linea.getAdvance()), (int) Math.ceil(linea.getAscent() + linea.getDescent()));
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            dibujo.setColor(getForeground());
            TextLayout linea = trazarTitulo(getText(), getFont(), dibujo.getFontRenderContext());
            float base = (getHeight() + linea.getAscent() - linea.getDescent()) / 2f;
            linea.draw(dibujo, 0, base);
            dibujo.dispose();
        }
    }

    static class Superficie extends JPanel {
        Superficie() {
            setOpaque(false);
        }

        @Override protected boolean isPaintingOrigin() {
            // Los repintados de los hijos también deben pasar por el recorte redondeado.
            return true;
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
