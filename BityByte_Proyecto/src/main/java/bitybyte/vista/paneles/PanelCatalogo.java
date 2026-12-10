package bitybyte.vista.paneles;

import bitybyte.DAO.CarritoDAO;
import bitybyte.DAO.ProductoDAO;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.TarjetaProducto;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;

public class PanelCatalogo extends JPanel {
    private static final int FILAS_POR_PAGINA = 10;
    private final JPanel paginaCatalogo = new PaginaCatalogo();
    private final JLabel titulo = new JLabel();
    private final JLabel lblAviso = new JLabel(" ");
    private final JLabel lblPagina = new JLabel();
    private final JButton anterior = new BotonVisual("‹");
    private final JButton siguiente = new BotonVisual("›");
    private final Timer ocultarAviso = new Timer(3200, e -> lblAviso.setText(" "));
    private JScrollPane scroll;
    private List<Producto> filtrados = List.of();
    private int pagina;
    private boolean oscuro;
    private Color superficie;

    private Runnable alCambiarCarrito = () -> {};
    private Runnable alComprar = () -> {};

    private final CardLayout layoutVistas = new CardLayout();

    private final JPanel vistas = new JPanel(layoutVistas);

    private final JPanel listado =
            new JPanel(new BorderLayout(0, 16));

    private final JPanel contenedorDetalle =
            new JPanel(new BorderLayout());

    private PanelDetalleProducto detalleActual;

    private final Sesion sesion;

    private final ProductoDAO productoDAO =
            new ProductoDAO();

    private final CarritoDAO carritoDAO =
            new CarritoDAO();

    private final JTextField txtBuscar =
            new JTextField();

    private final JComboBox<String> cmbCategoria =
            new JComboBox<>();

    private final JButton btnActualizar =
            new JButton("Actualizar");

    private final JLabel lblResultados =
            new JLabel("Cargando productos...");

    private final GridLayout distribucionTarjetas = new GridLayout(0, 3, 12, 14);
    private final JPanel tarjetas = new JPanel(distribucionTarjetas);

    private List<Producto> productos = List.of();

    private Map<Integer, ImageIcon> imagenes =
            new HashMap<>();

    private boolean cargando;
    private boolean agregando;
    private boolean actualizandoFiltros;

    private record DatosCatalogo(
            List<Producto> productos,
            Map<Integer, ImageIcon> imagenes) {
    }

    public PanelCatalogo(Sesion sesion) {

        if (sesion == null || !sesion.esClienteOnline()) {

            throw new IllegalArgumentException(
                    "Se requiere una sesión de cliente online.");
        }

        this.sesion = sesion;

        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);

        inicializarComponentes();
        ocultarAviso.setRepeats(false);
        aplicarTema(Tema.leerModoOscuro());

        listado.setOpaque(false);
        vistas.setOpaque(false);
        contenedorDetalle.setOpaque(false);
        contenedorDetalle.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));

        vistas.add(listado, "listado");
        vistas.add(contenedorDetalle, "detalle");

        add(vistas, BorderLayout.CENTER);

        layoutVistas.show(vistas, "listado");
    }

    private void inicializarComponentes() {
        paginaCatalogo.setLayout(new BorderLayout(0, 18));
        paginaCatalogo.setBorder(BorderFactory.createEmptyBorder(24, 26, 24, 26));
        JPanel encabezado = new JPanel(new MigLayout("insets 0, wrap 2, fillx",
                "[grow 65,fill][0:230:360,grow 35,fill]"));
        encabezado.setOpaque(false);
        configurarTitulo();
        encabezado.add(titulo, "span 2, gapbottom 12px");
        txtBuscar.setFont(Tema.fuenteInter(17));
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar producto o marca");
        txtBuscar.getAccessibleContext().setAccessibleName("Buscar producto o marca");
        cmbCategoria.setFont(Tema.fuenteInter(17));
        cmbCategoria.getAccessibleContext().setAccessibleName("Filtrar por categoría");
        cmbCategoria.addItem("Todas las categorías");
        cmbCategoria.setPrototypeDisplayValue("Todas las categorías");
        encabezado.add(txtBuscar, "wmin 0, h 49px!");
        encabezado.add(cmbCategoria, "wmin 0, h 49px!");
        encabezado.add(btnActualizar, "span 2, w pref!, al right");
        paginaCatalogo.add(encabezado, BorderLayout.NORTH);

        JPanel cuadro = new JPanel(new BorderLayout(0, 14)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(new Color(0, 0, 0, 22));
                dibujo.fillRoundRect(4, 5, getWidth() - 4, getHeight() - 5, 20, 20);
                dibujo.setColor(superficie);
                dibujo.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 20, 20);
                dibujo.dispose();
            }
        };
        cuadro.setOpaque(false);
        cuadro.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        tarjetas.setOpaque(false);
        tarjetas.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                ajustarColumnas();
            }
        });
        JPanel productosPagina = new JPanel(new BorderLayout());
        productosPagina.setOpaque(false);
        productosPagina.add(tarjetas, BorderLayout.NORTH);
        cuadro.add(productosPagina, BorderLayout.CENTER);
        cuadro.add(lblResultados, BorderLayout.NORTH);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        controles.setOpaque(false);
        anterior.getAccessibleContext().setAccessibleName("Página anterior");
        siguiente.getAccessibleContext().setAccessibleName("Página siguiente");
        controles.add(anterior);
        controles.add(lblPagina);
        controles.add(siguiente);
        cuadro.add(controles, BorderLayout.SOUTH);
        paginaCatalogo.add(cuadro, BorderLayout.CENTER);

        scroll = new JScrollPane(paginaCatalogo);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        listado.add(scroll, BorderLayout.CENTER);
        lblAviso.setBorder(BorderFactory.createEmptyBorder(4, 27, 5, 27));
        listado.add(lblAviso, BorderLayout.SOUTH);

        anterior.addActionListener(e -> cambiarPagina(-1));
        siguiente.addActionListener(e -> cambiarPagina(1));
        configurarEventos();
    }

    private void configurarTitulo() {
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        titulo.setText("<html>Encuentra tu pr<font face='Inter'><b>ó</b></font>xima tecnolog"
                + "<font face='Inter'><b>í</b></font>a</html>");
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        superficie = Color.decode(oscuro ? "#18243D" : "#FFFFFF");
        Color fondo = Color.decode(oscuro ? "#0F1624" : "#F5F7FA");
        Color texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        Color secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");
        paginaCatalogo.setBackground(fondo);
        scroll.setBackground(fondo);
        scroll.getViewport().setBackground(fondo);
        setBackground(fondo);
        titulo.setForeground(texto);
        lblResultados.setForeground(secundario);
        lblPagina.setForeground(texto);
        for (JButton flecha : List.of(anterior, siguiente)) {
            flecha.putClientProperty("FlatLaf.style", Map.of("background", superficie,
                    "foreground", texto, "disabledBackground", superficie, "disabledText", secundario,
                    "hoverBackground", Color.decode(oscuro ? "#263B57" : "#E7EEF6")));
        }
        String colorSuperficie = oscuro ? "#18243D" : "#FFFFFF";
        btnActualizar.putClientProperty("FlatLaf.style",
                Map.of("background", superficie, "foreground", texto, "hoverBackground",
                        Color.decode(oscuro ? "#263B57" : "#E7EEF6")));
        txtBuscar.setBackground(superficie);
        txtBuscar.setForeground(texto);
        txtBuscar.setCaretColor(texto);
        txtBuscar.putClientProperty("FlatLaf.style", Map.of("placeholderForeground", secundario));
        cmbCategoria.setBackground(superficie);
        cmbCategoria.setForeground(texto);
        cmbCategoria.putClientProperty("FlatLaf.style",
                "buttonBackground: " + colorSuperficie + "; buttonArrowColor: "
                        + (oscuro ? "#CBD5E1" : "#526078") + ";");
        mostrarPagina();
        if (detalleActual != null) {
            detalleActual.aplicarTema(oscuro);
        }
        repaint();
    }

    private void cambiarPagina(int paso) {
        pagina += paso;
        mostrarPagina();
        scroll.getVerticalScrollBar().setValue(0);
    }

    private static class PaginaCatalogo extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int eje, int direccion) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int eje, int direccion) { return Math.max(20, area.height - 20); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }


    private void configurarEventos() {

        btnActualizar.addActionListener(
                e -> cargarProductos());

        cmbCategoria.addActionListener(e -> {

            if (!actualizandoFiltros) {
                filtrarProductos();
            }
        });

        txtBuscar.getDocument().addDocumentListener(
                new DocumentListener() {

                    @Override
                    public void insertUpdate(DocumentEvent e) {
                        filtrarProductos();
                    }

                    @Override
                    public void removeUpdate(DocumentEvent e) {
                        filtrarProductos();
                    }

                    @Override
                    public void changedUpdate(DocumentEvent e) {
                        filtrarProductos();
                    }
                });
    }

    public void setAlCambiarCarrito(Runnable alCambiarCarrito) {

        this.alCambiarCarrito =
                java.util.Objects.requireNonNull(alCambiarCarrito);
    }

    public void setAlComprar(Runnable alComprar) {
        this.alComprar = java.util.Objects.requireNonNull(alComprar);
    }

    public void cargarProductos() {

        if (cargando || agregando) {
            return;
        }

        cargando = true;
        habilitarCompras(false);

        btnActualizar.setEnabled(false);

        lblResultados.setText("Cargando productos...");

        SwingWorker<DatosCatalogo, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected DatosCatalogo doInBackground()
                            throws Exception {

                        List<Producto> lista =
                                productoDAO.listarActivos();

                        Map<Integer, ImageIcon> nuevasImagenes =
                                new HashMap<>();

                        for (Producto producto : lista) {

                            nuevasImagenes.put(
                                    producto.getIdProducto(),
                                    CargadorImagenes.cargar(
                                            producto.getImagenProducto(),
                                            100,
                                            120
                                    )
                            );
                        }

                        return new DatosCatalogo(
                                lista, nuevasImagenes);
                    }

                    @Override
                    protected void done() {

                        cargando = false;

                        btnActualizar.setEnabled(true);

                        try {

                            DatosCatalogo datos = get();

                            productos = datos.productos();
                            imagenes = datos.imagenes();

                            cargarCategorias();
                            filtrarProductos();

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarErrorCarga();

                        } catch (ExecutionException e) {

                            mostrarErrorCarga();
                        }
                    }
                };

        worker.execute();
    }

    private void cargarCategorias() {

        Object seleccionAnterior =
                cmbCategoria.getSelectedItem();

        actualizandoFiltros = true;

        try {

            cmbCategoria.removeAllItems();

            cmbCategoria.addItem(
                    "Todas las categorías");

            TreeSet<String> categorias =
                    new TreeSet<>(
                            String.CASE_INSENSITIVE_ORDER);

            for (Producto producto : productos) {

                categorias.add(
                        producto.getCategoria().getNombre());
            }
            if (seleccionAnterior != null && !"Todas las categorías".equals(seleccionAnterior)) {
                categorias.add(seleccionAnterior.toString());
            }

            for (String categoria : categorias) {
                cmbCategoria.addItem(categoria);
            }

            cmbCategoria.setSelectedIndex(0);

            if (seleccionAnterior != null
                    && categorias.contains(
                    seleccionAnterior.toString())) {

                cmbCategoria.setSelectedItem(
                        seleccionAnterior);
            }

        } finally {

            actualizandoFiltros = false;
        }
    }

    public void abrirDesdeInicio(String categoria, String busqueda) {
        volverAlCatalogo();
        txtBuscar.setText(busqueda);
        if (categoria == null) {
            cmbCategoria.setSelectedIndex(cmbCategoria.getItemCount() == 0 ? -1 : 0);
        } else {
            boolean existe = false;
            for (int i = 0; i < cmbCategoria.getItemCount(); i++) {
                existe |= categoria.equalsIgnoreCase(cmbCategoria.getItemAt(i));
            }
            if (!existe) {
                cmbCategoria.addItem(categoria);
            }
            cmbCategoria.setSelectedItem(categoria);
        }
        cargarProductos();
    }

    public boolean abrirDestacado(Producto producto, ImageIcon imagen) {
        return abrirDetalle(producto, imagen, () -> abrirDesdeInicio(null, ""));
    }

    public boolean abrirDetalle(Producto producto, ImageIcon imagen, Runnable volver) {
        if (agregando) {
            return false;
        }
        mostrarDetalle(producto, imagen, volver);
        return true;
    }

    private void filtrarProductos() {

        if (cargando) {
            return;
        }

        List<Producto> coincidencias = new ArrayList<>();

        String busqueda = txtBuscar.getText()
                .trim()
                .toLowerCase(Locale.ROOT);

        String categoriaSeleccionada =
                (String) cmbCategoria.getSelectedItem();

        for (Producto producto : productos) {

            String nombre = producto.getNombre()
                    .toLowerCase(Locale.ROOT);

            String marca = producto.getMarca()
                    .getNombre()
                    .toLowerCase(Locale.ROOT);

            boolean coincideBusqueda =
                    nombre.contains(busqueda)
                            || marca.contains(busqueda);

            boolean coincideCategoria =
                    cmbCategoria.getSelectedIndex() <= 0
                            || producto.getCategoria()
                            .getNombre()
                            .equalsIgnoreCase(
                                    categoriaSeleccionada);

            if (coincideBusqueda && coincideCategoria) {

                coincidencias.add(producto);
            }
        }

        filtrados = coincidencias;
        pagina = 0;
        lblResultados.setText(
                filtrados.isEmpty()
                        ? "No se encontraron productos."
                        : filtrados.size() + " productos encontrados."
        );
        mostrarPagina();
        scroll.getVerticalScrollBar().setValue(0);
    }

    private int productosPorPagina() {
        return FILAS_POR_PAGINA * distribucionTarjetas.getColumns();
    }

    private void ajustarColumnas() {
        if (tarjetas.getWidth() <= 0) {
            return;
        }
        int columnas = tarjetas.getWidth() < 780 ? 2 : 3;
        if (columnas != distribucionTarjetas.getColumns()) {
            int primerProducto = pagina * productosPorPagina();
            distribucionTarjetas.setColumns(columnas);
            pagina = primerProducto / productosPorPagina();
            mostrarPagina();
        }
    }

    private void mostrarPagina() {
        int tamanoPagina = productosPorPagina();
        int totalPaginas = Math.max(1, (filtrados.size() + tamanoPagina - 1) / tamanoPagina);
        pagina = Math.max(0, Math.min(pagina, totalPaginas - 1));
        tarjetas.removeAll();
        int inicio = pagina * tamanoPagina;
        for (Producto producto : filtrados.subList(inicio, Math.min(inicio + tamanoPagina, filtrados.size()))) {
            tarjetas.add(new TarjetaProducto(producto, imagenes.get(producto.getIdProducto()), oscuro,
                    !agregando && !cargando, this::mostrarDetalle, p -> agregarAlCarrito(p, 1, null, true)));
        }
        lblPagina.setText(filtrados.isEmpty() ? " " : (pagina + 1) + " / " + totalPaginas);
        anterior.setEnabled(pagina > 0);
        siguiente.setEnabled(pagina + 1 < totalPaginas);
        tarjetas.revalidate();
        tarjetas.repaint();
    }

    private void mostrarDetalle(Producto producto) {

        if (cargando || agregando) {
            return;
        }

        mostrarDetalle(producto, imagenes.get(producto.getIdProducto()), this::volverAlCatalogo);
    }

    private void mostrarDetalle(Producto producto, ImageIcon imagen, Runnable volver) {
        detalleActual = new PanelDetalleProducto(
                producto, imagen, volver,
                cantidad -> agregarAlCarrito(producto, cantidad, detalleActual, false),
                () -> agregarAlCarrito(producto, 1, detalleActual, true), oscuro
        );

        contenedorDetalle.removeAll();

        contenedorDetalle.add(
                detalleActual, BorderLayout.CENTER);

        contenedorDetalle.revalidate();
        contenedorDetalle.repaint();

        layoutVistas.show(vistas, "detalle");
    }

    public void volverAlCatalogo() {

        layoutVistas.show(vistas, "listado");
    }

    private void agregarAlCarrito(Producto producto,
                                  int cantidad, PanelDetalleProducto detalle, boolean abrirCarrito) {

        if (agregando || cargando) {
            return;
        }

        agregando = true;

        btnActualizar.setEnabled(false);

        if (detalle != null) {
            detalle.establecerProcesando(true);
        } else {
            ocultarAviso.stop();
            lblAviso.setText("Agregando al carrito…");
        }
        habilitarCompras(false);

        SwingWorker<Boolean, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected Boolean doInBackground()
                            throws Exception {

                        return carritoDAO.agregarProducto(
                                sesion.getIdCarrito(),
                                producto.getIdProducto(),
                                cantidad
                        );
                    }

                    @Override
                    protected void done() {

                        agregando = false;

                        btnActualizar.setEnabled(true);

                        if (detalle != null) {
                            detalle.establecerProcesando(false);
                        }
                        habilitarCompras(true);
                        try {

                            if (get()) {

                                mostrarResultado(detalle,
                                        "Producto agregado correctamente al carrito.",
                                        true);
                                if (abrirCarrito && isShowing()) {
                                    alComprar.run();
                                } else {
                                    alCambiarCarrito.run();
                                }

                            } else {

                                mostrarResultado(detalle,
                                        "Cantidad no disponible o stock insuficiente.",
                                        false);
                            }

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarResultado(detalle,
                                    "La operación fue interrumpida.",
                                    false);

                        } catch (ExecutionException e) {

                            mostrarResultado(detalle,
                                    "No fue posible agregar el producto al carrito.",
                                    false);
                        }

                    }
                };

        worker.execute();
    }

    private void habilitarCompras(boolean habilitadas) {
        for (Component componente : tarjetas.getComponents()) {
            if (componente instanceof TarjetaProducto tarjeta) {
                tarjeta.habilitarCompra(habilitadas);
            }
        }
    }

    private void mostrarResultado(PanelDetalleProducto detalle, String mensaje, boolean exito) {
        if (detalle != null) {
            detalle.mostrarResultado(mensaje, exito);
        } else {
            lblAviso.setForeground(Color.decode(exito ? (oscuro ? "#86E6AC" : "#18713F")
                    : (oscuro ? "#FF9EA3" : "#B42332")));
            lblAviso.setText(mensaje);
            ocultarAviso.restart();
        }
    }

    private void mostrarErrorCarga() {

        productos = List.of();
        imagenes.clear();

        filtrados = List.of();
        mostrarPagina();

        lblResultados.setText(
                "Error al cargar el catálogo. " +
                        "Presiona Actualizar para reintentar.");
    }

}
