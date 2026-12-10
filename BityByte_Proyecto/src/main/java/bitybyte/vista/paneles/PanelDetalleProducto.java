package bitybyte.vista.paneles;

import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.Path2D;
import java.text.BreakIterator;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.IntConsumer;

public class PanelDetalleProducto extends JPanel {
    private static final int ANCHO_REFERENCIA = 1180;
    private static final int MARGEN_PAGINA = 12;
    private static final int MARGEN_FICHA = 32;
    private static final int SEPARACION_COLUMNAS = 26;
    private static final float PROPORCION_FOTO = .9f;

    private final JButton btnVolver = new BotonVisual("");
    private final JButton btnAgregar = new BotonDegradado("Agregar al Carrito", false);
    private final JButton btnComprar = new BotonDegradado("Comprar Ahora", true);
    private final JButton btnPolitica = new BotonVisual("Política de Reembolsos");
    private final JButton btnMas = new BotonVisual("Ver más");
    private final JLabel lblMensaje = new JLabel(" ");
    private final TextoFicha marca;
    private final JLabel precio;
    private final JLabel stock;
    private final JLabel envio = new JLabel("Envío Gratis y Seguro");
    private final TextoFicha nombre;
    private final TextoFicha descripcion;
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
        marca = new TextoFicha(producto.getMarca().getNombre() + " | " + producto.getCategoria().getNombre(),
                Tema.fuenteInter(22));
        precio = etiqueta(producto.getPrecioVenta() == null ? "Sin precio"
                : String.format(Locale.forLanguageTag("es-EC"), "$%.2f", producto.getPrecioVenta()), 56, true);
        stock = etiqueta(producto.getStock() > 0 ? producto.getStock() + " unidades disponibles" : "Agotado", 18, false);
        nombre = new TextoFicha(producto.getNombre(), Tema.fuenteTechnoma(59));
        descripcion = new TextoFicha(producto.getDescripcionTecnica(), Tema.fuenteInter(22));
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
        pagina.setBorder(BorderFactory.createEmptyBorder(4, MARGEN_PAGINA, 10, MARGEN_PAGINA));
        tarjeta.setOpaque(false);
        tarjeta.setLayout(new MigLayout("insets 12px " + MARGEN_FICHA + "px 16px " + MARGEN_FICHA
                + "px, fillx, wrap 1, gapy 3px, hidemode 3",
                "[0:pref,grow,fill]"));
        btnVolver.setMargin(new Insets(0, 1, 0, 1));
        tarjeta.add(btnVolver, "w 47px!, h 38px!, al left");
        JPanel ficha = new JPanel(new BorderLayout(SEPARACION_COLUMNAS, 0));
        ficha.setOpaque(false);
        JPanel imagen = new JPanel(new BorderLayout());
        imagen.setOpaque(false);
        foto.setPreferredSize(new Dimension(420, 378));
        imagen.add(foto, BorderLayout.NORTH);
        ficha.add(imagen, BorderLayout.WEST);
        MigLayout distribucionInfo = new MigLayout("insets 5px 0 0 0, fillx, wrap 1, gapy 4px, hidemode 3",
                "[0:360px,grow,fill]");
        JPanel informacion = new JPanel(distribucionInfo);
        informacion.setOpaque(false);
        informacion.add(nombre, "wmin 0, growx");
        informacion.add(marca, "wmin 0, growx");
        informacion.add(precio, "gaptop 16px");
        informacion.add(stock);
        informacion.add(descripcion, "w 0:390px:410px, al right, gaptop 20px");
        btnMas.setVisible(false);
        informacion.add(btnMas, "w pref!, al right");
        ficha.add(informacion, BorderLayout.CENTER);
        tarjeta.add(ficha, "growx, wmin 0, gaptop 4px");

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
        scroll.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                // El ajuste de líneas se mantiene cuando aparece o desaparece el scroll vertical.
                int ancho = scroll.getWidth() - scroll.getVerticalScrollBar().getPreferredSize().width;
                int alto = scroll.getHeight();
                if (ancho <= 0 || alto <= 0) {
                    return;
                }
                boolean compacto = alto < 680;
                int extra = Math.max(0, ancho - ANCHO_REFERENCIA);
                int anchoInterior = ancho - 2 * (MARGEN_PAGINA + MARGEN_FICHA) - SEPARACION_COLUMNAS;
                int anchoIdeal = Math.max(1, Math.round(anchoInterior * .445f));
                int altoMaximo = Math.max(220, alto - (compacto ? 245 : 272)) + Math.round(extra * .22f);
                int altoFoto = Math.max(1, Math.min(Math.round(anchoIdeal * PROPORCION_FOTO), altoMaximo));
                int anchoFoto = Math.min(anchoIdeal, Math.round(altoFoto / PROPORCION_FOTO));
                foto.setPreferredSize(new Dimension(anchoFoto, altoFoto));

                int anchoInformacion = Math.max(1, anchoInterior - anchoFoto);
                float escalaTexto = 1f + Math.min(.55f, extra / 1500f);
                float tamanoNombre = Math.max(48, Math.min(70, 59 + (anchoInformacion - 370) * .12f));
                nombre.ajustar(Tema.fuenteTechnoma(Math.round(tamanoNombre * escalaTexto)), anchoInformacion, Integer.MAX_VALUE);
                marca.ajustar(Tema.fuenteInter(22 * escalaTexto), anchoInformacion, Integer.MAX_VALUE);
                precio.setFont(Tema.fuenteInter((compacto ? 44 : 56) * escalaTexto).deriveFont(Font.BOLD));
                stock.setFont(Tema.fuenteInter(18 * escalaTexto));
                int lineas = alto < 610 ? 1 : compacto ? 2 : 4;
                int anchoResumen = Math.min(Math.round(410 * escalaTexto), anchoInformacion);
                distribucionInfo.setComponentConstraints(precio, compacto ? "gaptop 6px" : "gaptop 16px");
                int margenResumen = compacto ? 8 : 20;
                distribucionInfo.setComponentConstraints(descripcion,
                        "w " + anchoResumen + "px!, al right, gaptop " + margenResumen + "px");
                btnMas.setVisible(descripcion.ajustar(Tema.fuenteInter(22 * escalaTexto), anchoResumen, lineas));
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

    private JTextPane textoInformativo(String texto, Font fuente) {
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
        return panel;
    }

    private void mostrarDescripcion() {
        JTextPane texto = textoInformativo(descripcion.texto, Tema.fuenteInter(16));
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
                return CargadorImagenes.cargar(ruta, 960, 864);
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

    private static final class TextoFicha extends JPanel {
        private final String texto;

        TextoFicha(String texto, Font fuente) {
            super(new GridLayout(0, 1));
            this.texto = texto == null ? "" : texto.strip();
            setOpaque(false);
            setVisible(!this.texto.isEmpty());
            ajustar(fuente, 360, Integer.MAX_VALUE);
        }

        boolean ajustar(Font fuente, int ancho, int maximoLineas) {
            removeAll();
            if (fuente.getFamily().equalsIgnoreCase("Technoma") && fuente.canDisplayUpTo(texto) >= 0) {
                fuente = Tema.fuenteInter(fuente.getSize2D()).deriveFont(Font.BOLD);
            }
            List<String> lineas = new ArrayList<>();
            if (!texto.isEmpty()) {
                FontMetrics medidas = getFontMetrics(fuente);
                for (String parrafo : texto.split("\\R")) {
                    agregarLineas(parrafo.strip(), medidas, Math.max(1, ancho - 8), lineas);
                }
            }
            for (String linea : lineas.subList(0, Math.min(lineas.size(), maximoLineas))) {
                JLabel etiqueta = new JLabel();
                etiqueta.putClientProperty("html.disable", true);
                etiqueta.setText(linea.isEmpty() ? " " : linea);
                etiqueta.setFont(fuente);
                etiqueta.setForeground(getForeground());
                etiqueta.setHorizontalAlignment(SwingConstants.RIGHT);
                etiqueta.setBorder(BorderFactory.createEmptyBorder(1, 2, 1, 2));
                add(etiqueta);
            }
            revalidate();
            repaint();
            return lineas.size() > maximoLineas;
        }

        private static void agregarLineas(String parrafo, FontMetrics medidas, int ancho, List<String> lineas) {
            if (parrafo.isEmpty()) {
                lineas.add("");
                return;
            }
            BreakIterator palabras = BreakIterator.getLineInstance();
            palabras.setText(parrafo);
            BreakIterator caracteres = BreakIterator.getCharacterInstance();
            caracteres.setText(parrafo);
            for (int inicio = 0; inicio < parrafo.length(); ) {
                int fin = ultimoCorte(palabras, parrafo, inicio, medidas, ancho);
                if (fin == inicio) {
                    // Un código o nombre largo sin espacios también debe seguir en la línea siguiente.
                    fin = ultimoCorte(caracteres, parrafo, inicio, medidas, ancho);
                    if (fin == inicio) {
                        fin = caracteres.following(inicio);
                    }
                }
                lineas.add(parrafo.substring(inicio, fin).stripTrailing());
                inicio = fin;
                while (inicio < parrafo.length() && Character.isWhitespace(parrafo.charAt(inicio))) {
                    inicio++;
                }
            }
        }

        private static int ultimoCorte(BreakIterator cortes, String texto, int inicio, FontMetrics medidas, int ancho) {
            int fin = inicio;
            for (int corte = cortes.following(inicio); corte != BreakIterator.DONE; corte = cortes.next()) {
                if (medidas.stringWidth(texto.substring(inicio, corte).stripTrailing()) > ancho) {
                    break;
                }
                fin = corte;
            }
            return fin;
        }

        @Override public void setForeground(Color color) {
            super.setForeground(color);
            for (Component linea : getComponents()) {
                linea.setForeground(color);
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
