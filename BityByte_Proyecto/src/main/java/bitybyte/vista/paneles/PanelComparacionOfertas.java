package bitybyte.vista.paneles;

import bitybyte.DAO.ProductoDAO;
import bitybyte.DAO.SuministraDAO;
import bitybyte.DAO.SuministraDAO.Oferta;
import bitybyte.enums.EstadoProducto;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.paneles.RejillaProductosOfrecidos.Ficha;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class PanelComparacionOfertas extends JPanel {
    private final Sesion sesion;
    private final RejillaProductosOfrecidos rejilla;
    private final JTextField buscar = new JTextField();
    private final JComboBox<String> categorias = new JComboBox<>();
    private final JComboBox<String> estados = new JComboBox<>(new String[]{"Todos los estados", "Activo", "Pendiente"});
    private final DefaultTableModel modelo = new DefaultTableModel(new String[]{"Proveedor", "Precio Oferta"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final JLabel estadoOfertas = new JLabel("Selecciona un producto para comparar ofertas.");
    private final JScrollPane scrollProductos;
    private final JScrollPane scrollOfertas;
    private final PanelInventario.Superficie productos;
    private final PanelInventario.Superficie proveedores;
    private final JLabel tituloProductos;
    private final JButton editar = new BotonDegradado("Editar producto ofrecido", true, 19);
    private Producto seleccionado;
    private List<Ficha> fichas = List.of();
    private Map<Integer, List<Oferta>> ofertas = Map.of();
    private boolean oscuro;
    private boolean actualizandoCategorias;
    private boolean cargando;
    private int version;

    private record Datos(List<Ficha> fichas, Map<Integer, List<Oferta>> ofertas) {}

    PanelComparacionOfertas(Sesion sesion, boolean oscuro, Consumer<Producto> editarPendiente) {
        super(new MigLayout("insets 0, fillx, wrap 2, gapx 18, gapy 9", "[50%,grow,fill][50%,grow,fill]"));
        this.sesion = sesion;
        setOpaque(false);
        buscar.putClientProperty("JTextField.placeholderText", "Buscar por ID, nombre o marca…");
        buscar.getAccessibleContext().setAccessibleName("Buscar producto");
        categorias.addItem("Todas las categorías");
        categorias.setPrototypeDisplayValue("Todas las categorías");
        categorias.getAccessibleContext().setAccessibleName("Categoría del producto");
        estados.getAccessibleContext().setAccessibleName("Estado del producto");
        JPanel filtros = new JPanel(new MigLayout("insets 0, fillx, gap 8", "[grow,fill][156!,fill][148!,fill]"));
        filtros.setOpaque(false);
        filtros.add(buscar, "wmin 0, h 36!");
        filtros.add(categorias, "wmin 0, h 36!");
        filtros.add(estados, "wmin 0, h 36!");
        add(filtros, "span 2");

        rejilla = new RejillaProductosOfrecidos(oscuro, this::mostrarOfertas);
        scrollProductos = new JScrollPane(rejilla, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override public Dimension getPreferredSize() { return rejilla.getPreferredScrollableViewportSize(); }
        };
        scrollProductos.getVerticalScrollBar().setUnitIncrement(22);
        scrollProductos.setBorder(BorderFactory.createEmptyBorder());
        productos = new PanelInventario.Superficie();
        productos.setLayout(new BorderLayout());
        productos.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 4));
        tituloProductos = new JLabel("Productos") {
            @Override protected void paintComponent(Graphics g) {
                PanelInventario.pintarDegradadoTabla(g, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        tituloProductos.setPreferredSize(new Dimension(0, 45));
        tituloProductos.setForeground(Color.WHITE);
        tituloProductos.setFont(Tema.FUENTE_NEGRITA);
        tituloProductos.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 0));
        productos.add(tituloProductos, BorderLayout.NORTH);
        productos.add(scrollProductos);
        rejilla.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { productos.revalidate(); }
        });
        JPanel columnaProductos = new JPanel(new BorderLayout(0, 7));
        columnaProductos.setOpaque(false);
        columnaProductos.add(productos, BorderLayout.NORTH);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        acciones.setOpaque(false);
        editar.setPreferredSize(new Dimension(277, 54));
        editar.setEnabled(false);
        editar.addActionListener(e -> editarPendiente.accept(seleccionado));
        acciones.add(editar);
        columnaProductos.add(acciones, BorderLayout.SOUTH);
        add(columnaProductos, "wmin 0, aligny top");

        tabla.setRowHeight(36);
        tabla.setShowGrid(false);
        tabla.setFillsViewportHeight(true);
        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla,
                columna -> columna == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT));
        tabla.getColumnModel().getColumn(0).setPreferredWidth(270);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object valor, boolean seleccionado,
                    boolean foco, int fila, int columna) {
                super.getTableCellRendererComponent(t, valor, false, false, fila, columna);
                setBackground(fila % 2 == 0 ? t.getBackground() : PanelInventario.fondoCampo(PanelComparacionOfertas.this.oscuro));
                setHorizontalAlignment(columna == 0 ? LEFT : RIGHT);
                setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 9));
                setToolTipText(valor == null ? null : valor.toString());
                return this;
            }
        });
        tabla.setRowSelectionAllowed(false);
        tabla.setFocusable(false);
        scrollOfertas = new JScrollPane(tabla);
        proveedores = PanelInventario.tablaAjustable(tabla, scrollOfertas, 9);
        JPanel comparacion = new JPanel(new BorderLayout(0, 6));
        comparacion.setOpaque(false);
        estadoOfertas.setFont(Tema.FUENTE_PEQUENA);
        comparacion.add(proveedores, BorderLayout.NORTH);
        comparacion.add(estadoOfertas, BorderLayout.CENTER);
        add(comparacion, "wmin 0, aligny top");
        PanelProveedores.alEscribir(buscar, this::filtrar);
        estados.addActionListener(e -> filtrar());
        categorias.addActionListener(e -> filtrar());
        aplicarTema(oscuro);
    }

    void cargar() {
        int actual = ++version;
        cargando = true;
        editar.setEnabled(false);
        if (fichas.isEmpty()) {
            rejilla.mostrar(List.of(), "Cargando productos…");
        }
        estadoOfertas.setText("Cargando ofertas…");
        new SwingWorker<Datos, Void>() {
            @Override protected Datos doInBackground() throws Exception {
                int empleado = sesion.getIdPersona();
                List<Oferta> lista = new SuministraDAO().listar(empleado);
                List<Ficha> productos = new ProductoDAO().listar(empleado).stream()
                        .filter(producto -> producto.getEstado() != EstadoProducto.DESCONTINUADO)
                        .map(Ficha::de).toList();
                return new Datos(productos, lista.stream().collect(Collectors.groupingBy(Oferta::idProducto)));
            }

            @Override protected void done() {
                if (actual != version) {
                    return;
                }
                cargando = false;
                try {
                    Datos datos = get();
                    fichas = datos.fichas();
                    ofertas = datos.ofertas();
                    cargarCategorias();
                    filtrar();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError();
                } catch (ExecutionException e) {
                    mostrarError();
                }
            }
        }.execute();
    }

    private void mostrarError() {
        fichas = List.of();
        ofertas = Map.of();
        cargarCategorias();
        rejilla.mostrar(List.of(), "No se pudieron cargar los productos. Pulsa Actualizar.");
        productos.revalidate();
    }

    private void cargarCategorias() {
        Object seleccion = categorias.getSelectedItem();
        TreeSet<String> nombres = new TreeSet<>();
        for (Ficha ficha : fichas) {
            nombres.add(ficha.producto().getCategoria().getNombre());
        }
        actualizandoCategorias = true;
        categorias.removeAllItems();
        categorias.addItem("Todas las categorías");
        nombres.forEach(categorias::addItem);
        if (nombres.contains(seleccion instanceof String nombre ? nombre : "")) {
            categorias.setSelectedItem(seleccion);
        }
        actualizandoCategorias = false;
    }

    private void filtrar() {
        if (actualizandoCategorias) {
            return;
        }
        String texto = buscar.getText().trim().toLowerCase(Locale.ROOT);
        List<Ficha> visibles = fichas.stream().filter(ficha -> {
            Producto producto = ficha.producto();
            boolean coincide = String.valueOf(producto.getIdProducto()).contains(texto)
                    || producto.getNombre().toLowerCase(Locale.ROOT).contains(texto)
                    || producto.getMarca().getNombre().toLowerCase(Locale.ROOT).contains(texto);
            return coincide && (categorias.getSelectedIndex() <= 0 ||
                    producto.getCategoria().getNombre().equals(categorias.getSelectedItem()))
                    && (estados.getSelectedIndex() <= 0 || RejillaProductosOfrecidos.etiquetaEstado(producto)
                    .equals(estados.getSelectedItem()));
        }).toList();
        rejilla.mostrar(visibles, cargando ? "Cargando productos…" : "No hay productos para estos filtros.");
        productos.revalidate();
    }

    private void mostrarOfertas(Producto producto) {
        seleccionado = producto;
        editar.setEnabled(!cargando && producto != null && producto.getEstado() == EstadoProducto.PENDIENTE);
        modelo.setRowCount(0);
        List<Oferta> lista = producto == null ? List.of() : ofertas.getOrDefault(producto.getIdProducto(), List.of());
        lista.stream().sorted(Comparator.comparing(Oferta::precio).thenComparing(Oferta::proveedor))
                .forEach(oferta -> modelo.addRow(new Object[]{
                        oferta.proveedor() + (oferta.proveedorActivo() ? "" : " (inactivo)"),
                        PanelCompras.moneda(oferta.precio())}));
        estadoOfertas.setText(cargando ? "Cargando ofertas…" : producto == null ? "Selecciona un producto para comparar ofertas."
                : lista.isEmpty() ? "Este producto no tiene ofertas registradas." : " ");
        proveedores.revalidate();
    }

    void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        var paleta = Tema.paletaAcceso(oscuro);
        PanelInventario.aplicarColores(this, paleta, PanelInventario.fondoCampo(oscuro));
        tituloProductos.setForeground(Color.WHITE);
        Color superficie = PanelInventario.fondoTarjeta(oscuro);
        productos.setBackground(superficie);
        proveedores.setBackground(superficie);
        scrollProductos.getViewport().setBackground(superficie);
        scrollOfertas.getViewport().setBackground(superficie);
        tabla.setBackground(superficie);
        tabla.setForeground(paleta.texto());
        rejilla.aplicarTema(oscuro);
    }
}
