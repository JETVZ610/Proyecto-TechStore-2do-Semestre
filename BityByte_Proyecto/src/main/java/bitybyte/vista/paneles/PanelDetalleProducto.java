package bitybyte.vista.paneles;

import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.text.BadLocationException;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import java.awt.*;
import java.text.ParseException;
import java.util.Locale;
import java.util.function.IntConsumer;

public class PanelDetalleProducto extends JPanel {

    private final JButton btnVolver =
            new JButton("← Volver al catálogo");

    private final JButton btnAgregar =
            new JButton("Agregar al carrito");

    private final JLabel lblMensaje = new JLabel(" ");

    private final JSpinner spCantidad;

    private final boolean disponible;

    public PanelDetalleProducto(
            Producto producto,
            ImageIcon imagen,
            Runnable alVolver,
            IntConsumer alAgregar) {

        disponible = producto.puedeVenderse(1);

        spCantidad = new JSpinner(
                new SpinnerNumberModel(
                        1, 1,
                        Math.max(1, producto.getStock()), 1)
        );

        setLayout(new BorderLayout(0, 18));
        setBackground(Tema.FONDO);

        // Navegación
        JPanel navegacion = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 0, 0));

        navegacion.setOpaque(false);

        btnVolver.addActionListener(e -> alVolver.run());

        navegacion.add(btnVolver);

        add(navegacion, BorderLayout.NORTH);

        // Contenedor del producto
        JPanel tarjeta = new JPanel(
                new BorderLayout(24, 18));

        tarjeta.setBackground(Tema.BLANCO);

        tarjeta.setBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Tema.BORDE),
                        BorderFactory.createEmptyBorder(
                                20, 20, 20, 20)
                )
        );

        JLabel lblImagen = new JLabel(
                imagen == null ? "Sin imagen" : "",
                imagen,
                SwingConstants.CENTER
        );

        lblImagen.setOpaque(true);
        lblImagen.setBackground(Tema.FONDO);
        lblImagen.setForeground(Tema.TEXTO_SECUNDARIO);
        lblImagen.setPreferredSize(new Dimension(160, 0));

        tarjeta.add(lblImagen, BorderLayout.WEST);

        tarjeta.add(crearFicha(producto), BorderLayout.CENTER);

        // Acciones
        JPanel acciones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 10, 0));

        acciones.setOpaque(false);

        spCantidad.setPreferredSize(new Dimension(75, 36));

        Tema.aplicarBotonPrincipal(btnAgregar);

        spCantidad.setEnabled(disponible);
        btnAgregar.setEnabled(disponible);

        acciones.add(new JLabel("Cantidad:"));
        acciones.add(spCantidad);
        acciones.add(btnAgregar);

        btnAgregar.addActionListener(e -> {

            try {

                spCantidad.commitEdit();

                int cantidad =
                        (Integer) spCantidad.getValue();

                if (!producto.puedeVenderse(cantidad)) {

                    mostrarResultado(
                            "La cantidad supera el stock disponible.",
                            false);

                    return;
                }

                alAgregar.accept(cantidad);

            } catch (ParseException | IllegalArgumentException ex) {

                mostrarResultado(
                        "Ingresa una cantidad válida.",
                        false);
            }
        });

        JPanel pie = new JPanel(new BorderLayout(0, 10));

        pie.setOpaque(false);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);

        pie.add(acciones, BorderLayout.NORTH);
        pie.add(lblMensaje, BorderLayout.SOUTH);

        tarjeta.add(pie, BorderLayout.SOUTH);

        add(tarjeta, BorderLayout.CENTER);
    }

    private JScrollPane crearFicha(Producto producto) {
        JTextPane texto = new JTextPane();
        texto.setEditable(false);
        texto.setBackground(Tema.BLANCO);
        texto.setMargin(new Insets(0, 0, 0, 8));
        StyledDocument documento = texto.getStyledDocument();

        agregarTexto(documento, producto.getNombre() + "\n", Tema.FUENTE_TITULO, Tema.PRINCIPAL);
        agregarTexto(documento, producto.getMarca().getNombre() + " · "
                + producto.getCategoria().getNombre() + "\n\n", Tema.FUENTE_NORMAL, Tema.TEXTO_SECUNDARIO);
        String precio = producto.getPrecioVenta() == null ? "Sin precio"
                : String.format(Locale.US, "$%.2f", producto.getPrecioVenta());
        agregarTexto(documento, precio + "\n", Tema.FUENTE_TITULO, Tema.TEXTO_PRINCIPAL);
        String stock = producto.getStock() > 0 ? producto.getStock() + " unidades disponibles" : "Producto agotado";
        agregarTexto(documento, stock + "\n\n", Tema.FUENTE_NORMAL, disponible ? Tema.EXITO : Tema.ADVERTENCIA);
        agregarTexto(documento, "Descripción técnica\n", Tema.FUENTE_NEGRITA, Tema.TEXTO_PRINCIPAL);
        agregarTexto(documento, producto.getDescripcionTecnica(), Tema.FUENTE_NORMAL, Tema.TEXTO_PRINCIPAL);
        texto.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(texto);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private void agregarTexto(StyledDocument documento, String texto, Font fuente, Color color) {
        SimpleAttributeSet estilo = new SimpleAttributeSet();
        StyleConstants.setFontFamily(estilo, fuente.getFamily());
        StyleConstants.setFontSize(estilo, fuente.getSize());
        StyleConstants.setBold(estilo, fuente.isBold());
        StyleConstants.setForeground(estilo, color);
        try {
            documento.insertString(documento.getLength(), texto, estilo);
        } catch (BadLocationException e) {
            throw new IllegalStateException("No se pudo preparar la ficha del producto.", e);
        }
    }

    public void establecerProcesando(boolean procesando) {

        btnAgregar.setEnabled(!procesando && disponible);
        spCantidad.setEnabled(!procesando && disponible);
        btnVolver.setEnabled(!procesando);

        btnAgregar.setText(
                procesando
                        ? "Agregando..."
                        : "Agregar al carrito");

        if (procesando) {

            lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO);
            lblMensaje.setText("Procesando solicitud...");
            lblMensaje.setToolTipText(null);
        }
    }

    public void mostrarResultado(String mensaje, boolean exito) {

        lblMensaje.setForeground(
                exito ? Tema.EXITO : Tema.ERROR);

        lblMensaje.setText(mensaje);
        lblMensaje.setToolTipText(mensaje);
    }
}
