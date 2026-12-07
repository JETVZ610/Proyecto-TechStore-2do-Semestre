package bitybyte.vista.paneles;

import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;
import java.text.ParseException;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;

public class PanelDetalleProducto extends JPanel {
    private final JButton btnVolver = new BotonVisual("");
    private final JButton btnAgregar = new BotonDegradado("Agregar al Carrito", false);
    private final JButton btnComprar = new BotonDegradado("Comprar Ahora", true);
    private final JButton btnPolitica = new BotonVisual("Política de Reembolsos");
    private final JButton btnMas = new BotonVisual("Ver más");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JLabel marca;
    private final JLabel precio;
    private final JLabel stock;
    private final JLabel envio = new JLabel("Envío Gratis y Seguro");
    private final JTextPane nombre;
    private final JTextPane descripcion;
    private final ImagenFicha foto;
    private final JPanel pagina = new Pagina();
    private final JScrollPane scroll = new JScrollPane(pagina);
    private final JPanel tarjeta = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            pintarSuperficie(g, getWidth(), getHeight(), superficie, 25);
        }
    };
    private final JSpinner spCantidad;
    private final boolean disponible;
    private Color fondo;
    private Color superficie;
    private boolean oscuro;
    private boolean mensajeExito;

    public PanelDetalleProducto(Producto producto, ImageIcon imagen, Runnable alVolver,
                                IntConsumer alAgregar, Runnable alComprar, boolean oscuro) {
        super(new BorderLayout());
        disponible = producto.puedeVenderse(1);
        spCantidad = new JSpinner(new SpinnerNumberModel(1, 1, Math.max(1, producto.getStock()), 1));
        spCantidad.getAccessibleContext().setAccessibleName("Cantidad");
        marca = etiqueta(producto.getMarca().getNombre() + " | " + producto.getCategoria().getNombre(), 22, false);
        precio = etiqueta(producto.getPrecioVenta() == null ? "Sin precio"
                : String.format(Locale.forLanguageTag("es-EC"), "$%.2f", producto.getPrecioVenta()), 56, true);
        stock = etiqueta(producto.getStock() > 0 ? producto.getStock() + " unidades disponibles" : "Agotado", 18, false);
        nombre = textoInformativo(producto.getNombre(), Tema.fuenteTechnoma(59), true);
        nombre.setPreferredSize(new Dimension(360, 68));
        nombre.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int ancho = nombre.getWidth();
                int tamano = ancho >= 460 ? 70 : ancho >= 370 ? 59 : 48;
                if (nombre.getFont().getSize() != tamano) {
                    nombre.setFont(Tema.fuenteTechnoma(tamano));
                }
                int alto = altoNecesario(nombre, ancho);
                if (alto != nombre.getPreferredSize().height) {
                    nombre.setPreferredSize(new Dimension(360, alto));
                }
            }
        });
        descripcion = textoInformativo(producto.getDescripcionTecnica(), Tema.fuenteInter(22), true);
        foto = new ImagenFicha(imagen);
        btnVolver.setIcon(IconoFicha.VOLVER);
        btnVolver.setToolTipText("Volver");
        btnVolver.getAccessibleContext().setAccessibleName("Volver");
        btnPolitica.setIcon(IconoFicha.REEMBOLSO);
        envio.setIcon(IconoFicha.ENVIO);
        btnVolver.addActionListener(e -> alVolver.run());
        btnComprar.addActionListener(e -> alComprar.run());
        btnAgregar.addActionListener(e -> agregarCantidad(producto, alAgregar));
        btnMas.addActionListener(e -> mostrarDescripcion());
        btnPolitica.addActionListener(e -> mostrarPolitica());

        construirFicha();
        aplicarTema(oscuro);
        establecerProcesando(false);
        cargarImagen(producto.getImagenProducto());
    }

    private void construirFicha() {
        pagina.setLayout(new BorderLayout());
        pagina.setBorder(BorderFactory.createEmptyBorder(4, 12, 10, 12));
        tarjeta.setOpaque(false);
        tarjeta.setLayout(new MigLayout("insets 12px 32px 16px, fillx, wrap 1, gapy 3px, hidemode 3",
                "[0:pref,grow,fill]"));
        btnVolver.setMargin(new Insets(0, 1, 0, 1));
        tarjeta.add(btnVolver, "w 47px!, h 38px!, al left");
        MigLayout distribucionFicha = new MigLayout("insets 0, fillx, gapx 26px",
                "[0:370px:440px,grow 45,fill][0:445px,grow 55,fill]");
        JPanel ficha = new JPanel(distribucionFicha);
        ficha.setOpaque(false);
        ficha.add(foto, "growx, aligny top, h 320px:400px:420px");
        MigLayout distribucionInfo = new MigLayout("insets 5px 0 0 0, fillx, wrap 1, gapy 4px, hidemode 3",
                "[0:360px,grow,fill]");
        JPanel informacion = new JPanel(distribucionInfo);
        informacion.setOpaque(false);
        informacion.add(nombre, "growx");
        informacion.add(marca);
        informacion.add(precio, "gaptop 16px");
        informacion.add(stock);
        JScrollPane resumen = new JScrollPane(descripcion, ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        resumen.setBorder(null);
        resumen.setWheelScrollingEnabled(false);
        resumen.setOpaque(false);
        resumen.getViewport().setOpaque(false);
        int altoLinea = descripcion.getFontMetrics(descripcion.getFont()).getHeight();
        int altoResumen = 4 * altoLinea;
        informacion.add(resumen, "h " + altoResumen + "px!, w 0:390px:410px, al right, gaptop 20px");
        btnMas.setVisible(false);
        resumen.getViewport().addChangeListener(e -> {
            Dimension espacio = resumen.getViewport().getExtentSize();
            if (espacio.width > 0 && espacio.height > 0) {
                btnMas.setVisible(altoNecesario(descripcion, espacio.width) > espacio.height);
            }
        });
        informacion.add(btnMas, "w pref!, al right");
        ficha.add(informacion, "growx, aligny top");
        tarjeta.add(ficha, "gaptop 4px");

        JPanel acciones = new JPanel(new GridBagLayout());
        acciones.setOpaque(false);
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = 0;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        posicion.insets = new Insets(0, 0, 0, 16);
        for (JButton accion : new JButton[]{btnComprar, btnAgregar}) {
            accion.setPreferredSize(new Dimension(0, 91));
            accion.setMinimumSize(new Dimension(0, 91));
            acciones.add(accion, posicion);
        }
        spCantidad.setPreferredSize(new Dimension(94, 48));
        posicion.weightx = 0;
        posicion.fill = GridBagConstraints.NONE;
        posicion.insets = new Insets(0, 0, 0, 0);
        acciones.add(spCantidad, posicion);
        tarjeta.add(acciones, "wmin 0, gaptop 12px");

        JPanel pie = new JPanel(new BorderLayout(12, 0));
        pie.setOpaque(false);
        envio.setFont(Tema.fuenteInter(23));
        envio.setIconTextGap(10);
        btnPolitica.setFont(Tema.fuenteInter(23));
        btnPolitica.setIconTextGap(10);
        btnPolitica.setMargin(new Insets(1, 0, 1, 3));
        pie.add(envio, BorderLayout.WEST);
        pie.add(btnPolitica, BorderLayout.EAST);
        tarjeta.add(pie, "gaptop 9px");
        lblMensaje.setVisible(false);
        tarjeta.add(lblMensaje);
        pagina.add(tarjeta, BorderLayout.NORTH);

        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            private int alturaAnterior;

            @Override public void componentResized(ComponentEvent e) {
                int alto = scroll.getViewport().getHeight();
                if (alto <= 0 || alto == alturaAnterior) {
                    return;
                }
                alturaAnterior = alto;
                boolean compacto = alto < 680;
                int altoFoto = Math.max(220, Math.min(400, alto - (compacto ? 245 : 272)));
                distribucionFicha.setComponentConstraints(foto, "growx, aligny top, h " + altoFoto + "px!");
                int lineas = alto < 610 ? 1 : compacto ? 2 : 4;
                precio.setFont(Tema.fuenteInter(compacto ? 44 : 56).deriveFont(Font.BOLD));
                distribucionInfo.setComponentConstraints(precio, compacto ? "gaptop 6px" : "gaptop 16px");
                int margenResumen = compacto ? 8 : 20;
                distribucionInfo.setComponentConstraints(resumen,
                        "h " + lineas * altoLinea + "px!, w 0:390px:410px, al right, gaptop "
                                + margenResumen + "px");
                Dimension boton = new Dimension(0, compacto ? 72 : 91);
                for (JButton accion : new JButton[]{btnComprar, btnAgregar}) {
                    accion.setPreferredSize(boton);
                    accion.setMinimumSize(boton);
                }
                ficha.revalidate();
                acciones.revalidate();
                pagina.revalidate();
            }
        });
        add(scroll);
    }

    private int altoNecesario(JTextComponent area, int ancho) {
        if (ancho <= 0) {
            return area.getPreferredSize().height;
        }
        View vista = area.getUI().getRootView(area);
        vista.setSize(ancho, Float.MAX_VALUE);
        return (int) Math.ceil(vista.getPreferredSpan(View.Y_AXIS)) + 3;
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        fondo = Color.decode(oscuro ? "#0F1624" : "#F5F7FA");
        superficie = Color.decode(oscuro ? "#18243D" : "#FFFFFF");
        Color texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        Color secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");
        pagina.setBackground(fondo);
        scroll.setBackground(fondo);
        scroll.getViewport().setBackground(fondo);
        nombre.setForeground(texto);
        descripcion.setForeground(texto);
        marca.setForeground(secundario);
        precio.setForeground(texto);
        stock.setForeground(Color.decode(disponible ? (oscuro ? "#86E6AC" : "#18713F")
                : (oscuro ? "#FFBD79" : "#9D490E")));
        envio.setForeground(texto);
        foto.setForeground(secundario);
        JFormattedTextField cantidad = ((JSpinner.DefaultEditor) spCantidad.getEditor()).getTextField();
        spCantidad.setBackground(superficie);
        cantidad.setBackground(superficie);
        cantidad.setForeground(texto);
        cantidad.setCaretColor(texto);
        for (JButton enlace : new JButton[]{btnVolver, btnMas, btnPolitica}) {
            enlace.setContentAreaFilled(false);
            enlace.setForeground(texto);
            enlace.putClientProperty("FlatLaf.style", "borderWidth: 0; hoverForeground: "
                    + (oscuro ? "#7CDDF0" : "#086A83") + "; focusColor: #0891B2;");
        }
        btnVolver.setForeground(secundario);
        lblMensaje.setForeground(colorAviso(mensajeExito));
        repaint();
    }

    private Color colorAviso(boolean exito) {
        return Color.decode(exito ? (oscuro ? "#86E6AC" : "#18713F")
                : (oscuro ? "#FF9EA3" : "#B42332"));
    }

    private JLabel etiqueta(String texto, int tamano, boolean negrita) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.putClientProperty("html.disable", true);
        etiqueta.setHorizontalAlignment(SwingConstants.RIGHT);
        etiqueta.setFont(Tema.fuenteInter(tamano).deriveFont(negrita ? Font.BOLD : Font.PLAIN));
        return etiqueta;
    }

    private JTextPane textoInformativo(String texto, Font fuente, boolean derecha) {
        JTextPane panel = new JTextPane() {
            @Override
            public boolean getScrollableTracksViewportWidth() {
                return true;
            }
        };
        panel.setText(texto);
        panel.setEditable(false);
        panel.setFocusable(false);
        panel.setHighlighter(null);
        panel.getCaret().setVisible(false);
        panel.setCursor(Cursor.getDefaultCursor());
        panel.setOpaque(false);
        panel.setBorder(BorderFactory.createEmptyBorder());
        panel.setMargin(new Insets(0, 0, 0, 0));
        panel.setFont(fuente);
        if (derecha) {
            SimpleAttributeSet alineacion = new SimpleAttributeSet();
            StyleConstants.setAlignment(alineacion, StyleConstants.ALIGN_RIGHT);
            panel.getStyledDocument().setParagraphAttributes(0, panel.getDocument().getLength(), alineacion, false);
        }
        return panel;
    }

    private void mostrarDescripcion() {
        JTextPane texto = textoInformativo(descripcion.getText(), Tema.fuenteInter(16), false);
        texto.setForeground(descripcion.getForeground());
        texto.setBackground(superficie);
        texto.setOpaque(true);
        texto.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(texto);
        scroll.setPreferredSize(new Dimension(480, 260));
        JOptionPane.showMessageDialog(this, scroll, "Descripción técnica", JOptionPane.PLAIN_MESSAGE);
    }

    private void mostrarPolitica() {
        JOptionPane.showMessageDialog(this,
                "Puedes cancelar tu pedido mientras esté Empaquetándose.\n"
                        + "Si confirmas la cancelación, se devuelve el 100 % del importe pagado.",
                "Política de reembolsos", JOptionPane.INFORMATION_MESSAGE);
    }

    private void agregarCantidad(Producto producto, IntConsumer alAgregar) {
        try {
            spCantidad.commitEdit();
            int cantidad = (Integer) spCantidad.getValue();
            if (producto.puedeVenderse(cantidad)) {
                alAgregar.accept(cantidad);
            } else {
                mostrarResultado("La cantidad supera el stock disponible.", false);
            }
        } catch (ParseException | IllegalArgumentException ex) {
            mostrarResultado("Ingresa una cantidad válida.", false);
        }
    }

    public void establecerProcesando(boolean procesando) {
        btnAgregar.setEnabled(!procesando && disponible);
        btnComprar.setEnabled(!procesando && disponible);
        spCantidad.setEnabled(!procesando && disponible);
        btnVolver.setEnabled(!procesando);
        if (procesando) {
            lblMensaje.setForeground(marca.getForeground());
            lblMensaje.setText("Agregando al carrito…");
            lblMensaje.setVisible(true);
        }
    }

    public void mostrarResultado(String mensaje, boolean exito) {
        mensajeExito = exito;
        lblMensaje.setForeground(colorAviso(exito));
        lblMensaje.setText(mensaje);
        lblMensaje.setVisible(!mensaje.isBlank());
    }

    private void cargarImagen(String ruta) {
        new SwingWorker<ImageIcon, Void>() {
            @Override
            protected ImageIcon doInBackground() {
                return CargadorImagenes.cargar(ruta, 460, 420);
            }

            @Override
            protected void done() {
                try {
                    ImageIcon imagen = get();
                    if (imagen != null) {
                        foto.imagen = imagen;
                        foto.repaint();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    foto.repaint();
                }
            }
        }.execute();
    }

    private static void pintarSuperficie(Graphics g, int ancho, int alto, Color color, int arco) {
        if (color == null || ancho < 12 || alto < 12) {
            return;
        }
        Graphics2D dibujo = (Graphics2D) g.create();
        try {
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            for (int margen = 5; margen >= 1; margen--) {
                dibujo.setColor(new Color(0, 0, 0, 9 + (5 - margen) * 3));
                dibujo.fillRoundRect(1 + margen, 2 + margen, ancho - 7, alto - 8, arco, arco);
            }
            dibujo.setColor(color);
            dibujo.fillRoundRect(0, 0, ancho - 7, alto - 8, arco, arco);
        } finally {
            dibujo.dispose();
        }
    }

    private enum IconoFicha implements Icon {
        VOLVER(35), ENVIO(47), REEMBOLSO(47);

        private final int lado;

        IconoFicha(int lado) {
            this.lado = lado;
        }

        @Override public int getIconWidth() { return lado; }
        @Override public int getIconHeight() { return lado; }

        @Override
        public void paintIcon(Component portador, Graphics g, int x, int y) {
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.translate(x, y);
                dibujo.scale(lado / 32.0, lado / 32.0);
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(portador.getForeground());
                dibujo.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                switch (this) {
                    case VOLVER -> {
                        dibujo.drawLine(4, 16, 28, 16);
                        dibujo.drawPolyline(new int[]{14, 4, 14}, new int[]{6, 16, 26}, 3);
                    }
                    case ENVIO -> {
                        dibujo.drawPolyline(new int[]{4, 2, 2, 19, 19, 10}, new int[]{23, 23, 7, 7, 23, 23}, 6);
                        dibujo.drawPolyline(new int[]{19, 26, 30, 30, 27}, new int[]{12, 12, 17, 23, 23}, 5);
                        dibujo.drawLine(20, 17, 29, 17);
                        dibujo.drawOval(4, 20, 6, 6);
                        dibujo.drawOval(21, 20, 6, 6);
                    }
                    case REEMBOLSO -> {
                        Path2D escudo = new Path2D.Float();
                        escudo.moveTo(16, 2);
                        escudo.quadTo(22, 6, 28, 7);
                        escudo.lineTo(28, 15);
                        escudo.quadTo(28, 24, 16, 30);
                        escudo.quadTo(4, 24, 4, 15);
                        escudo.lineTo(4, 7);
                        escudo.quadTo(10, 6, 16, 2);
                        escudo.closePath();
                        dibujo.draw(escudo);
                        dibujo.drawPolyline(new int[]{11, 15, 22}, new int[]{16, 20, 13}, 3);
                    }
                }
            } finally {
                dibujo.dispose();
            }
        }
    }

    private class ImagenFicha extends JComponent {
        private ImageIcon imagen;
        ImagenFicha(ImageIcon imagen) { this.imagen = imagen; }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pintarSuperficie(dibujo, getWidth(), getHeight(),
                        Color.decode(oscuro ? "#23324B" : "#FFFFFF"), 4);
                if (imagen == null) {
                    dibujo.setFont(Tema.fuenteInter(15));
                    dibujo.setColor(getForeground());
                    String mensaje = "Sin imagen";
                    dibujo.drawString(mensaje, (getWidth() - dibujo.getFontMetrics().stringWidth(mensaje)) / 2,
                            getHeight() / 2);
                } else {
                    double escala = Math.min((getWidth() - 18.0) / imagen.getIconWidth(),
                            (getHeight() - 18.0) / imagen.getIconHeight());
                    if (escala > 0) {
                        int ancho = (int) (imagen.getIconWidth() * escala);
                        int alto = (int) (imagen.getIconHeight() * escala);
                        dibujo.drawImage(imagen.getImage(), (getWidth() - ancho - 7) / 2,
                                (getHeight() - alto - 8) / 2,
                                ancho, alto, this);
                    }
                }
            } finally {
                dibujo.dispose();
            }
        }
    }

    private static class Pagina extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int eje, int direccion) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int eje, int direccion) { return Math.max(20, area.height - 20); }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport viewport && viewport.getHeight() > getPreferredSize().height;
        }
    }
}
