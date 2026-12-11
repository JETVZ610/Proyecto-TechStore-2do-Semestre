package bitybyte.vista.componentes;

import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.Tema;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class TarjetaProducto extends JPanel {
    private final BotonVisual detalle = new BotonVisual("");
    private final Color fondo;
    private final JLabel foto;

    public TarjetaProducto(Producto producto, boolean oscuro, boolean puedeComprar,
                           BiConsumer<Producto, ImageIcon> alVerDetalle, Consumer<Producto> alComprar) {
        super(new BorderLayout());
        setOpaque(false);
        Color texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        Color secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");
        fondo = Color.decode(oscuro ? "#23324B" : "#FFFFFF");
        setBorder(BorderFactory.createEmptyBorder(6, 6, 9, 9));
        detalle.setContentAreaFilled(false);
        detalle.setLayout(new MigLayout("insets 8px 12px, wrap 2, fill, gapx 6px",
                "[0:100px:108px,grow,fill][0:pref,grow,fill]"));
        detalle.putClientProperty("FlatLaf.style", "arc: 14; borderWidth: 0; focusColor: #0891B2;");
        detalle.addChangeListener(e -> repaint());
        detalle.getAccessibleContext().setAccessibleName("Ver detalle de " + producto.getNombre());
        detalle.setToolTipText(producto.getNombre());
        foto = etiqueta("Sin imagen", 12, false, secundario);
        detalle.addActionListener(e -> alVerDetalle.accept(producto, (ImageIcon) foto.getIcon()));
        foto.setHorizontalAlignment(SwingConstants.CENTER);
        detalle.add(foto, "h 125px!, growx");
        JPanel importes = new JPanel(new MigLayout("insets 0, wrap 1, gapy 4", "[grow,fill]"));
        importes.setOpaque(false);
        String importe = producto.getPrecioVenta() == null ? "Sin precio"
                : String.format(Locale.US, "$%.2f", producto.getPrecioVenta());
        importes.add(etiqueta(importe, 21, true, texto));
        boolean disponible = producto.getStock() > 0;
        importes.add(etiqueta(disponible ? producto.getStock() + " unidades" : "Agotado",
                13, false, Color.decode(disponible ? (oscuro ? "#86E6AC" : "#18713F")
                        : (oscuro ? "#FFBD79" : "#9D490E"))));
        detalle.add(importes, "growx, al center");
        detalle.add(etiqueta(producto.getNombre(), 16, true, texto), "span 2, growx");
        detalle.add(etiqueta(producto.getMarca().getNombre() + " · " + producto.getCategoria().getNombre(),
                12, false, secundario), "span 2, growx");

        comprar = new BotonVisual("Comprar");
        comprar.setFont(Tema.fuenteInter(14).deriveFont(Font.BOLD));
        disponibleParaCompra = producto.puedeVenderse(1);
        habilitarCompra(puedeComprar);
        comprar.getAccessibleContext().setAccessibleName("Comprar una unidad de " + producto.getNombre());
        comprar.putClientProperty("FlatLaf.style", "arc: 9; borderWidth: 0; background: #A42663;"
                + " foreground: #FFFFFF; hoverBackground: #CF367E; hoverForeground: #FFFFFF;"
                + " focusedBackground: #A42663; focusedForeground: #FFFFFF; pressedBackground: #872051;");
        comprar.addActionListener(e -> alComprar.accept(producto));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 2));
        acciones.setOpaque(false);
        acciones.add(comprar);
        add(detalle, BorderLayout.CENTER);
        add(acciones, BorderLayout.SOUTH);
        setPreferredSize(new Dimension(245, 244));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D dibujo = (Graphics2D) g.create();
        try {
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hover = detalle.getModel().isRollover();
            int margen = hover ? 3 : 6;
            dibujo.setColor(new Color(0, 0, 0, hover ? 39 : 22));
            dibujo.fillRoundRect(margen + 2, margen + 3, getWidth() - 2 * margen - 2,
                    getHeight() - 2 * margen - 3, 14, 14);
            dibujo.setColor(fondo);
            dibujo.fillRoundRect(margen, margen, getWidth() - 2 * margen - 2,
                    getHeight() - 2 * margen - 3, 14, 14);
        } finally {
            dibujo.dispose();
        }
    }

    public void habilitarCompra(boolean habilitada) {
        comprar.setEnabled(habilitada && disponibleParaCompra);
    }

    public void mostrarImagen(ImageIcon imagen) {
        foto.setIcon(imagen);
        foto.setText(imagen == null ? "Sin imagen" : "");
    }

    private final BotonVisual comprar;
    private final boolean disponibleParaCompra;

    private JLabel etiqueta(String valor, int tamano, boolean negrita, Color color) {
        JLabel etiqueta = new JLabel(valor);
        etiqueta.putClientProperty("html.disable", true);
        etiqueta.setFont(Tema.fuenteInter(tamano).deriveFont(negrita ? Font.BOLD : Font.PLAIN));
        etiqueta.setForeground(color);
        return etiqueta;
    }
}
