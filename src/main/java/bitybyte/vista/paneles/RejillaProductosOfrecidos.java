package bitybyte.vista.paneles;

import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

final class RejillaProductosOfrecidos extends JPanel implements Scrollable {
    private static final int ANCHO_TARJETA = 132;
    private static final int ALTO_TARJETA = 139;
    private static final int ESPACIO = 10;

    record ControlCompra(String precio, JComponent cantidad, boolean seleccionado) {}

    private final GridLayout cuadricula = new GridLayout(0, 3, ESPACIO, ESPACIO);
    private final Consumer<Producto> alSeleccionar;
    private final Function<Producto, ControlCompra> prepararCompra;
    private final Map<Integer, Tarjeta> tarjetas = new HashMap<>();
    private final MiniaturasVisibles miniaturas = new MiniaturasVisibles(this);
    private List<Producto> fichas = List.of();
    private Producto seleccionado;
    private String aviso = "No hay productos.";
    private boolean oscuro;

    RejillaProductosOfrecidos(boolean oscuro, Consumer<Producto> alSeleccionar) {
        this(oscuro, alSeleccionar, null);
    }

    RejillaProductosOfrecidos(boolean oscuro, Consumer<Producto> alSeleccionar,
            Function<Producto, ControlCompra> prepararCompra) {
        this.oscuro = oscuro;
        this.alSeleccionar = alSeleccionar;
        this.prepararCompra = prepararCompra;
        setLayout(cuadricula);
        setBorder(BorderFactory.createEmptyBorder(10, 10, 12, 10));
        setBackground(PanelInventario.fondoTarjeta(oscuro));
        addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int anchoTarjeta = prepararCompra == null ? ANCHO_TARJETA : 158;
                int columnas = Math.max(1, (getWidth() - getInsets().left - getInsets().right + ESPACIO)
                        / (anchoTarjeta + ESPACIO));
                if (columnas != cuadricula.getColumns()) {
                    cuadricula.setColumns(columnas);
                    revalidate();
                }
            }
        });
    }

    void mostrar(List<Producto> fichas, String aviso) {
        this.fichas = fichas;
        this.aviso = aviso;
        int id = seleccionado == null ? 0 : seleccionado.getIdProducto();
        seleccionado = fichas.stream()
                .filter(producto -> producto.getIdProducto() == id).findFirst().orElse(null);
        reconstruir();
        if (prepararCompra == null) {
            alSeleccionar.accept(seleccionado);
        }
    }

    void marcarCompra(int id, boolean marcada) {
        Tarjeta tarjeta = tarjetas.get(id);
        if (tarjeta != null) {
            tarjeta.setSelected(marcada);
        }
    }

    void habilitarCompra(boolean habilitada) {
        tarjetas.values().forEach(tarjeta -> tarjeta.setEnabled(habilitada));
    }

    void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        setBackground(PanelInventario.fondoTarjeta(oscuro));
        reconstruir();
    }

    private void reconstruir() {
        miniaturas.limpiar();
        removeAll();
        tarjetas.clear();
        ButtonGroup grupo = new ButtonGroup();
        for (Producto producto : fichas) {
            ControlCompra compra = prepararCompra == null ? null : prepararCompra.apply(producto);
            Tarjeta tarjeta = new Tarjeta(producto, compra);
            if (compra == null) {
                grupo.add(tarjeta);
                tarjeta.setSelected(producto == seleccionado);
            } else {
                tarjeta.setSelected(compra.seleccionado());
                tarjetas.put(producto.getIdProducto(), tarjeta);
            }
            tarjeta.addActionListener(e -> {
                seleccionado = producto;
                alSeleccionar.accept(seleccionado);
            });
            add(tarjeta);
            miniaturas.registrar(tarjeta, producto.getImagenProducto(), 100, 77, tarjeta::mostrarImagen);
        }
        revalidate();
        repaint();
        miniaturas.programar();
    }

    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (fichas.isEmpty()) {
            g.setColor(Tema.paletaAcceso(oscuro).textoSecundario());
            g.setFont(Tema.FUENTE_NORMAL);
            g.drawString(aviso, 14, 31);
        }
    }

    @Override public Dimension getPreferredSize() {
        if (fichas.isEmpty()) {
            return new Dimension(0, 54);
        }
        int columnas = cuadricula.getColumns();
        int filas = (fichas.size() + columnas - 1) / columnas;
        int alto = prepararCompra == null ? ALTO_TARJETA : 193;
        return new Dimension(0, filas * (alto + ESPACIO) + getInsets().top + getInsets().bottom - ESPACIO);
    }

    @Override public Dimension getPreferredScrollableViewportSize() {
        return new Dimension(0, Math.min(455, getPreferredSize().height));
    }
    @Override public int getScrollableUnitIncrement(Rectangle visible, int eje, int direccion) { return 22; }
    @Override public int getScrollableBlockIncrement(Rectangle visible, int eje, int direccion) {
        return Math.max(22, visible.height - 22);
    }
    @Override public boolean getScrollableTracksViewportWidth() { return true; }
    @Override public boolean getScrollableTracksViewportHeight() { return false; }

    private final class Tarjeta extends JToggleButton {
        private final JLabel imagen = new JLabel("Sin imagen", SwingConstants.CENTER);

        Tarjeta(Producto producto, ControlCompra compra) {
            setLayout(new BorderLayout(0, 2));
            setContentAreaFilled(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setBorder(BorderFactory.createEmptyBorder(9, 8, 10, 8));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            String nombre = producto.getNombre();
            String estado = compra == null ? etiquetaEstado(producto) : producto.getCategoria().getNombre();
            setToolTipText(nombre);
            getAccessibleContext().setAccessibleName(nombre + " · " + estado);
            Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
            imagen.setFont(Tema.FUENTE_PEQUENA);
            imagen.setForeground(paleta.textoSecundario());
            add(imagen, BorderLayout.CENTER);
            JPanel datos = new JPanel(new GridLayout(0, 1));
            datos.setOpaque(false);
            JLabel nombreVisible = new JLabel(nombre, SwingConstants.CENTER);
            nombreVisible.setFont(Tema.FUENTE_NEGRITA);
            nombreVisible.setForeground(paleta.texto());
            datos.add(nombreVisible);
            JLabel estadoVisible = new JLabel(estado, SwingConstants.CENTER);
            estadoVisible.setFont(Tema.FUENTE_PEQUENA);
            estadoVisible.setForeground(paleta.textoSecundario());
            datos.add(estadoVisible);
            if (compra != null) {
                JLabel precio = new JLabel(compra.precio(), SwingConstants.CENTER);
                precio.setFont(Tema.FUENTE_NEGRITA);
                precio.setForeground(paleta.texto());
                datos.add(precio);
                JPanel pie = new JPanel(new BorderLayout(0, 3));
                pie.setOpaque(false);
                pie.add(datos, BorderLayout.NORTH);
                pie.add(compra.cantidad(), BorderLayout.SOUTH);
                add(pie, BorderLayout.SOUTH);
            } else {
                add(datos, BorderLayout.SOUTH);
            }
            addFocusListener(new java.awt.event.FocusAdapter() {
                @Override public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
                @Override public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
            });
        }

        void mostrarImagen(ImageIcon foto) {
            imagen.setIcon(foto);
            imagen.setText(foto == null ? "Sin imagen" : "");
        }

        @Override public void paint(Graphics g) {
            BotonVisual.pintarConEscala(this, g, super::paint);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujo.setColor(new Color(0, 0, 0, getModel().isRollover() ? 36 : 18));
            dibujo.fillRoundRect(4, 5, getWidth() - 7, getHeight() - 7, 13, 13);
            dibujo.setColor(PanelInventario.fondoCampo(oscuro));
            dibujo.fillRoundRect(2, 2, getWidth() - 7, getHeight() - 7, 13, 13);
            if (isSelected() || isFocusOwner()) {
                dibujo.setColor(Tema.paletaAcceso(oscuro).textoHover());
                dibujo.drawRoundRect(2, 2, getWidth() - 7, getHeight() - 7, 13, 13);
            }
            dibujo.dispose();
            super.paintComponent(g);
        }
    }

    static String etiquetaEstado(Producto producto) {
        return switch (producto.getEstado()) {
            case ACTIVO -> "Activo";
            case PENDIENTE -> "Pendiente";
            case DESCONTINUADO -> "Descontinuado";
        };
    }
}
