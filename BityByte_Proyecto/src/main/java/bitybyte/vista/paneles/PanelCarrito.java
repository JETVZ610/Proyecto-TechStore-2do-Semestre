package bitybyte.vista.paneles;

import bitybyte.DAO.CarritoDAO;
import bitybyte.DAO.TasaIVADAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.ventas.Carrito;
import bitybyte.modelo.ventas.DetalleCarrito;
import bitybyte.modelo.ventas.TasaIVA;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.text.AttributedString;
import java.util.ArrayList;
import java.text.NumberFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.BiConsumer;

public class PanelCarrito extends JPanel {
    private static final String COLUMNAS = "[47%,fill][17%,center][17%,center][19%,center]";
    private static final String SIN_DATO = "—";

    private final Sesion sesion;
    private final BiConsumer<Producto, ImageIcon> alAbrirProducto;
    private final CarritoDAO carritoDAO = new CarritoDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();
    private final NumberFormat moneda = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-EC"));
    private final Pagina pagina = new Pagina();
    private final JLabel titulo = new JLabel("Mi Carrito");
    private final JLabel lblEstado = new JLabel("Cargando carrito…");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JLabel lblProductos = new JLabel(SIN_DATO);
    private final JLabel lblSubtotal = new JLabel(SIN_DATO);
    private final JLabel lblEnvio = new JLabel(SIN_DATO);
    private final JLabel lblTasa = new JLabel("IVA");
    private final JLabel lblIva = new JLabel(SIN_DATO);
    private final JLabel lblTotal = new JLabel(SIN_DATO);
    private final JSeparator separador = new JSeparator();
    private final BotonVisual btnActualizar = botonTexto("Actualizar");
    private final BotonVisual btnVaciar = botonTexto("Vaciar carrito");
    private final JButton btnPedido = new BotonDegradado("Proceder al Pago", true);
    private final JPanel filas = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 0", "[grow,fill]"));
    private final Papel lista = new Papel();
    private final Papel resumen = new Papel();
    private final JPanel columnaProductos = new JPanel(new MigLayout(
            "insets 0, fillx, wrap 1, gapy 3px", "[grow,fill]"));
    private final JPanel importesResumen = new JPanel(new MigLayout(
            "insets 18px 19px 15px, fillx, wrap 2, gapy 12px", "[grow,fill][right]"));
    private final JPanel cuerpo = new JPanel();
    private final JScrollPane scroll = new JScrollPane(pagina);
    private List<DetalleCarrito> detalles = List.of();
    private List<FilaProducto> filasProducto = List.of();
    private BigDecimal tasaVigente;
    private boolean oscuro;
    private boolean tarjetasApiladas;
    private boolean mensajeExito;
    private boolean ocupado;
    private boolean recargaPendiente;
    private long visita;

    private record DatosCarrito(Carrito carrito, Map<Integer, ImageIcon> imagenes, BigDecimal tasa) {}

    public PanelCarrito(Sesion sesion, boolean oscuro, BiConsumer<Producto, ImageIcon> alAbrirProducto) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        this.alAbrirProducto = alAbrirProducto;

        setLayout(new BorderLayout());
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        lblMensaje.setFont(Tema.fuenteInter(14));
        btnActualizar.addActionListener(e -> recargarDesdeVista());
        btnVaciar.setFont(Tema.fuenteInter(16));
        btnVaciar.addActionListener(e -> vaciarCarrito());
        btnPedido.addActionListener(e -> abrirPedido());
        lblEnvio.setToolTipText("El envío está incluido en el precio.");
        lblEstado.setFont(Tema.fuenteInter(16));
        lblEstado.setBorder(BorderFactory.createEmptyBorder(22, 20, 18, 20));

        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx", "[grow,fill][]"));
        encabezado.setOpaque(false);
        encabezado.add(titulo);
        encabezado.add(btnActualizar);

        configurarLista();
        configurarResumen();
        columnaProductos.setOpaque(false);
        columnaProductos.add(lista);
        columnaProductos.add(btnVaciar, "align right, gapright 6px");
        cuerpo.setOpaque(false);
        distribuirTarjetas(false);
        cuerpo.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean apiladas = cuerpo.getWidth() < 780;
                if (apiladas != tarjetasApiladas) {
                    distribuirTarjetas(apiladas);
                }
            }
        });

        pagina.add(encabezado);
        pagina.add(cuerpo);
        pagina.add(lblMensaje);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        aplicarTema(oscuro);
        actualizarControles();
    }

    private void distribuirTarjetas(boolean apiladas) {
        tarjetasApiladas = apiladas;
        cuerpo.setLayout(new MigLayout("insets 0, fillx, gap 16px, wrap " + (apiladas ? "1" : "2"),
                apiladas ? "[grow,fill]" : "[390:680,grow 67,fill][295:350,grow 33,fill]"));
        // MigLayout registra las restricciones de los componentes al incorporarlos.
        cuerpo.removeAll();
        cuerpo.add(columnaProductos, "top");
        cuerpo.add(resumen, "top");
        cuerpo.revalidate();
        cuerpo.repaint();
    }

    private void configurarLista() {
        JPanel encabezado = banda(new GridBagLayout());
        JPanel rotulos = new JPanel(new MigLayout("insets 0 14px, fillx, gap 0", COLUMNAS));
        rotulos.setOpaque(false);
        for (String nombre : List.of("Producto", "Precio", "Cantidad", "Subtotal")) {
            JLabel etiqueta = etiquetaBanda(nombre);
            rotulos.add(etiqueta, nombre.equals("Producto") ? "gapleft 4" : "");
        }
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.weightx = 1;
        posicion.weighty = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        posicion.anchor = GridBagConstraints.CENTER;
        encabezado.add(rotulos, posicion);

        filas.setOpaque(false);
        filas.add(lblEstado);
        filas.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        lista.add(encabezado, BorderLayout.NORTH);
        lista.add(filas, BorderLayout.CENTER);
    }

    private void configurarResumen() {
        JPanel encabezado = banda(new BorderLayout());
        JLabel etiqueta = etiquetaBanda("Resumen de Compra");
        etiqueta.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
        encabezado.add(etiqueta);
        resumen.add(encabezado, BorderLayout.NORTH);

        importesResumen.setOpaque(false);
        agregarImporte("Productos", lblProductos);
        agregarImporte("Subtotal", lblSubtotal);
        agregarImporte("Envío", lblEnvio);
        agregarImporte(lblTasa, lblIva);
        importesResumen.add(separador, "span 2, growx, gaptop 11px");
        agregarImporte("Total", lblTotal);
        lblTotal.setFont(Tema.fuenteInter(21).deriveFont(Font.BOLD));
        importesResumen.add(btnPedido, "span 2, growx, w 0:270:, h 80!, gapleft -5px, gapright -5px");
        resumen.add(importesResumen, BorderLayout.CENTER);
    }

    private static JPanel banda(LayoutManager layout) {
        PanelInicioCliente.Degradado banda = new PanelInicioCliente.Degradado(true);
        banda.setLayout(layout);
        banda.setPreferredSize(new Dimension(0, 58));
        return banda;
    }

    private static JLabel etiquetaBanda(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.fuenteInter(19));
        etiqueta.setForeground(Color.WHITE);
        return etiqueta;
    }

    private void agregarImporte(String concepto, JLabel valor) {
        agregarImporte(new JLabel(concepto), valor);
    }

    private void agregarImporte(JLabel concepto, JLabel valor) {
        concepto.setFont(Tema.fuenteInter(19));
        valor.setFont(Tema.fuenteInter(19));
        valor.setHorizontalAlignment(SwingConstants.RIGHT);
        importesResumen.add(concepto);
        importesResumen.add(valor);
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
        Color fondo = Color.decode(oscuro ? "#0F1624" : "#F5F7FA");
        setBackground(fondo);
        pagina.setBackground(fondo);
        scroll.setBackground(fondo);
        scroll.getViewport().setBackground(fondo);
        titulo.setForeground(texto());
        lblEstado.setForeground(secundario());
        actualizarColorMensaje();
        aplicarColorResumen();
        estiloTexto(btnActualizar, secundario(), acento());
        estiloTexto(btnVaciar, secundario(), colorError());
        filasProducto.forEach(FilaProducto::aplicarTema);
        repaint();
    }

    private void aplicarColorResumen() {
        for (Component componente : importesResumen.getComponents()) {
            if (componente instanceof JLabel etiqueta) {
                boolean esImporte = etiqueta.getHorizontalAlignment() == SwingConstants.RIGHT;
                etiqueta.setForeground(esImporte && etiqueta != lblTotal ? secundario() : texto());
            }
        }
        separador.setForeground(Color.decode(oscuro ? "#63718A" : "#18243D"));
    }

    private Color texto() { return Color.decode(oscuro ? "#F2F5FB" : "#131E33"); }
    private Color secundario() { return Color.decode(oscuro ? "#B4BED0" : "#586375"); }
    private Color acento() { return Color.decode(oscuro ? "#5CD6EB" : "#087C99"); }
    private Color colorError() { return Color.decode(oscuro ? "#FFA7AD" : "#A62645"); }
    private Color colorDisponible() { return Color.decode(oscuro ? "#9AE4A8" : "#247A40"); }
    private Color superficie() { return Color.decode(oscuro ? "#18243A" : "#FFFFFF"); }

    private static BotonVisual botonTexto(String texto) {
        BotonVisual boton = new BotonVisual(texto);
        boton.setContentAreaFilled(false);
        boton.setOpaque(false);
        boton.setMargin(new Insets(3, 6, 3, 6));
        boton.setFont(Tema.fuenteInter(14));
        return boton;
    }

    private static void estiloTexto(AbstractButton boton, Color normal, Color hover) {
        boton.setForeground(normal);
        boton.putClientProperty("FlatLaf.style", "borderWidth: 0; innerFocusWidth: 1; focusWidth: 0;"
                + " hoverForeground: " + String.format("#%06X", hover.getRGB() & 0xFFFFFF) + ";");
    }

    public void abrirCarrito() {
        visita++;
        recargarDesdeVista();
    }

    private void recargarDesdeVista() {
        limpiarMensaje();
        cargarCarrito();
    }

    public void cargarCarrito() {
        if (ocupado) {
            recargaPendiente = true;
            return;
        }

        establecerOcupado(true);
        if (detalles.isEmpty()) {
            lblEstado.setText("Cargando carrito…");
        }

        new SwingWorker<DatosCarrito, Void>() {
            @Override
            protected DatosCarrito doInBackground() throws SQLException {
                Carrito carrito = carritoDAO.buscarPorCliente(sesion.getIdPersona());
                if (carrito == null || carrito.getIdCarrito() != sesion.getIdCarrito()) {
                    return null;
                }

                Map<Integer, ImageIcon> imagenes = new HashMap<>();
                for (DetalleCarrito detalle : carrito.getDetalles()) {
                    Producto producto = detalle.getProducto();
                    ImageIcon imagen = CargadorImagenes.cargar(producto.getImagenProducto(), 46, 51);
                    if (imagen != null) {
                        imagenes.put(producto.getIdProducto(), imagen);
                    }
                }

                BigDecimal tasa = null;
                try {
                    tasa = tasaIVADAO.consultarVigente().porcentaje();
                } catch (SQLException | IllegalStateException e) {
                    // El carrito se puede editar incluso si el resumen no puede consultar el IVA.
                }
                return new DatosCarrito(carrito, imagenes, tasa);
            }

            @Override
            protected void done() {
                try {
                    DatosCarrito datos = get();
                    if (datos == null) {
                        mostrarErrorCarga();
                    } else {
                        mostrarCarrito(datos);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarErrorCarga();
                } catch (ExecutionException e) {
                    mostrarErrorCarga();
                } finally {
                    establecerOcupado(false);
                    if (recargaPendiente) {
                        recargaPendiente = false;
                        cargarCarrito();
                    }
                }
            }
        }.execute();
    }

    private void mostrarCarrito(DatosCarrito datos) {
        detalles = datos.carrito().getDetalles();
        tasaVigente = datos.tasa();
        filas.removeAll();
        filasProducto = detalles.stream().map(detalle -> new FilaProducto(detalle,
                datos.imagenes().get(detalle.getProducto().getIdProducto()))).toList();
        filasProducto.forEach(filas::add);
        if (detalles.isEmpty()) {
            lblEstado.setText("Tu carrito está vacío");
            filas.add(lblEstado);
        }
        filas.revalidate();
        filas.repaint();
        actualizarResumen();
    }

    private void actualizarResumen() {
        long unidades = 0;
        BigDecimal subtotal = BigDecimal.ZERO;
        boolean conPrecios = true;
        for (DetalleCarrito detalle : detalles) {
            unidades += detalle.getCantidad();
            BigDecimal precio = precio(detalle);
            if (precio == null) {
                conPrecios = false;
            } else {
                subtotal = subtotal.add(precio.multiply(BigDecimal.valueOf(detalle.getCantidad())));
            }
        }

        lblProductos.setText(Long.toString(unidades));
        lblSubtotal.setText(conPrecios ? moneda.format(subtotal) : SIN_DATO);
        lblEnvio.setText(moneda.format(BigDecimal.ZERO));
        BigDecimal tasa = tasaVigente;
        lblTasa.setText(tasa == null ? "IVA" : "IVA (" + tasa.stripTrailingZeros().toPlainString()
                .replace('.', ',') + "%)");
        lblTasa.setToolTipText(tasa == null ? "No se pudo consultar la tasa de IVA vigente." : null);
        Importes importes = conPrecios && tasa != null ? TasaIVA.calcularImportes(subtotal, tasa) : null;
        lblIva.setText(importes == null ? SIN_DATO : moneda.format(importes.iva()));
        lblTotal.setText(importes == null ? SIN_DATO : moneda.format(importes.total()));
    }

    private static BigDecimal precio(DetalleCarrito detalle) {
        Double precio = detalle.getProducto().getPrecioVenta();
        return precio == null ? null : BigDecimal.valueOf(precio);
    }

    private void cambiarCantidad(FilaProducto fila, int paso) {
        DetalleCarrito detalle = fila.detalle;
        int cantidad = detalle.getCantidad() + paso;
        ejecutarCambio(() -> carritoDAO.modificarCantidad(sesion.getIdCarrito(),
                        detalle.getProducto().getIdProducto(), cantidad),
                "Cantidad actualizada correctamente.",
                "No se pudo actualizar. Comprueba la disponibilidad.", () -> {
                    fila.actualizarCantidad(cantidad);
                    actualizarResumen();
                });
    }

    private void retirarProducto(DetalleCarrito detalle) {
        ejecutarCambio(() -> carritoDAO.retirarProducto(sesion.getIdCarrito(),
                        detalle.getProducto().getIdProducto()),
                "Producto retirado correctamente.", "No fue posible retirar el producto.", null);
    }

    private void actualizarControles() {
        btnActualizar.setEnabled(!ocupado);
        btnVaciar.setEnabled(!ocupado && !detalles.isEmpty());
        btnPedido.setEnabled(!ocupado && !detalles.isEmpty());
        filasProducto.forEach(FilaProducto::actualizarControles);
    }

    private void mostrarErrorCarga() {
        detalles = List.of();
        filasProducto = List.of();
        tasaVigente = null;
        filas.removeAll();
        lblEstado.setText("Error de carga · Pulsa Actualizar");
        filas.add(lblEstado);
        filas.revalidate();
        filas.repaint();
        for (JLabel valor : List.of(lblProductos, lblSubtotal, lblEnvio, lblIva, lblTotal)) {
            valor.setText(SIN_DATO);
        }
        lblTasa.setText("IVA");
        lblTasa.setToolTipText(null);
        if (lblMensaje.getText().isBlank()) {
            mostrarMensaje("No se pudo cargar el carrito.", false);
        }
    }

    private void limpiarMensaje() {
        lblMensaje.setText(" ");
        lblMensaje.setToolTipText(null);
    }

    private void mostrarMensaje(String mensaje, boolean exito) {
        mensajeExito = exito;
        lblMensaje.setText(mensaje);
        lblMensaje.setToolTipText(mensaje);
        actualizarColorMensaje();
    }

    private void actualizarColorMensaje() {
        lblMensaje.setForeground(lblMensaje.getToolTipText() == null ? secundario()
                : mensajeExito ? colorDisponible() : colorError());
    }

    private class NombreProducto extends BotonVisual {
        private final String nombre;
        private List<String> lineas = List.of();
        private int anchoTexto;

        NombreProducto(String nombre) {
            super("");
            this.nombre = nombre;
            setContentAreaFilled(false);
            setOpaque(false);
            setFont(Tema.fuenteInter(15).deriveFont(Font.BOLD));
            setMargin(new Insets(2, 2, 2, 2));
            setToolTipText(nombre);
            getAccessibleContext().setAccessibleName(nombre);
            ajustarAncho(160);
        }

        void ajustarAncho(int ancho) {
            Insets margen = getInsets();
            int espacio = ancho - margen.left - margen.right;
            if (espacio <= 0 || nombre.isEmpty()) {
                return;
            }
            FontMetrics fuente = getFontMetrics(getFont());
            AttributedString frase = new AttributedString(nombre);
            frase.addAttribute(TextAttribute.FONT, getFont());
            LineBreakMeasurer cortes = new LineBreakMeasurer(frase.getIterator(), fuente.getFontRenderContext());
            List<String> nuevas = new ArrayList<>();
            while (cortes.getPosition() < nombre.length()) {
                int inicio = cortes.getPosition();
                cortes.nextLayout(espacio);
                nuevas.add(nombre.substring(inicio, cortes.getPosition()).strip());
            }
            if (!nuevas.equals(lineas)) {
                lineas = nuevas;
                anchoTexto = lineas.stream().mapToInt(fuente::stringWidth).max().orElse(0);
                revalidate();
                repaint();
            }
        }

        @Override public int getBaseline(int ancho, int alto) {
            return -1;
        }

        @Override public Dimension getPreferredSize() {
            Insets margen = getInsets();
            return new Dimension(anchoTexto + margen.left + margen.right,
                    lineas.size() * getFontMetrics(getFont()).getHeight() + margen.top + margen.bottom);
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                dibujo.setFont(getFont());
                dibujo.setColor(!isEnabled() ? secundario() : getModel().isRollover() ? acento() : texto());
                FontMetrics fuente = dibujo.getFontMetrics();
                Insets margen = getInsets();
                int y = margen.top + fuente.getAscent();
                for (String linea : lineas) {
                    dibujo.drawString(linea, margen.left, y);
                    y += fuente.getHeight();
                }
            } finally {
                dibujo.dispose();
            }
        }
    }

    private class FilaProducto extends JPanel {
        private final DetalleCarrito detalle;
        private final BotonVisual btnRetirar = botonTexto("×");
        private final BotonVisual btnMenos = botonTexto("−");
        private final BotonVisual btnMas = botonTexto("+");
        private final NombreProducto btnNombre;
        private final JComponent miniatura;
        private final JPanel ficha;
        private final JPanel cantidad;
        private final JLabel estado;
        private final JLabel unidades;
        private final JLabel precio;
        private final JLabel subtotal;

        FilaProducto(DetalleCarrito detalle, ImageIcon imagen) {
            super(new MigLayout("insets 6px 14px, fillx, gap 0", COLUMNAS));
            setOpaque(false);
            this.detalle = detalle;
            Producto producto = detalle.getProducto();
            Runnable abrir = () -> alAbrirProducto.accept(producto, imagen);
            String disponibilidad = obtenerDisponibilidad(detalle);

            btnRetirar.setFont(Tema.fuenteInter(26));
            btnRetirar.setToolTipText("Retirar " + producto.getNombre());
            btnRetirar.getAccessibleContext().setAccessibleName(btnRetirar.getToolTipText());
            btnRetirar.addActionListener(e -> retirarProducto(detalle));

            btnNombre = new NombreProducto(producto.getNombre());
            btnNombre.addActionListener(e -> abrir.run());

            if (imagen == null) {
                JLabel sinImagen = new JLabel("Sin imagen", SwingConstants.CENTER);
                sinImagen.setFont(Tema.fuenteInter(9));
                miniatura = sinImagen;
            } else {
                BotonVisual foto = botonTexto("");
                foto.setIcon(imagen);
                foto.setMargin(new Insets(3, 0, 3, 0));
                foto.getAccessibleContext().setAccessibleName("Ver " + producto.getNombre());
                foto.addActionListener(e -> abrir.run());
                miniatura = foto;
            }

            estado = new JLabel(disponibilidad);
            estado.setFont(Tema.fuenteInter(12));
            estado.setToolTipText(disponibilidad);
            JPanel textos = new JPanel(new MigLayout("insets 0, gapy 3px, fillx, wrap 1", "[0:,grow,fill]"));
            textos.setOpaque(false);
            textos.add(btnNombre, "growx 0, alignx left, aligny center, w 0:pref");
            textos.add(estado, "w 0:pref");
            textos.addComponentListener(new ComponentAdapter() {
                @Override
                public void componentResized(ComponentEvent e) {
                    btnNombre.ajustarAncho(textos.getWidth());
                }
            });
            ficha = new JPanel(new MigLayout("insets 5px 7px, gap 7px, fillx", "[50!,center][0:,grow,fill]"));
            ficha.add(miniatura, "growx 0");
            ficha.add(textos);

            JPanel productoCelda = new JPanel(new MigLayout("insets 0, gap 4px, fillx", "[32!][0:,grow,fill]"));
            productoCelda.setOpaque(false);
            productoCelda.add(btnRetirar);
            productoCelda.add(ficha, "hmin 62");

            unidades = new JLabel(Integer.toString(detalle.getCantidad()), SwingConstants.CENTER);
            unidades.setFont(Tema.fuenteInter(17));
            cantidad = new JPanel(new MigLayout("insets 0 2px, gap 0", "[23!][0:36:,grow,fill][23!]"));
            cantidad.setOpaque(false);
            btnMenos.setToolTipText("Reducir cantidad");
            btnMas.setToolTipText("Aumentar cantidad");
            btnMenos.getAccessibleContext().setAccessibleName(btnMenos.getToolTipText());
            btnMas.getAccessibleContext().setAccessibleName(btnMas.getToolTipText());
            btnMenos.addActionListener(e -> cambiarCantidad(this, -1));
            btnMas.addActionListener(e -> cambiarCantidad(this, 1));
            cantidad.add(btnMenos, "h 34!");
            cantidad.add(unidades);
            cantidad.add(btnMas, "h 34!");

            BigDecimal precioNumerico = precio(detalle);
            precio = new JLabel(precioNumerico == null ? SIN_DATO : moneda.format(precioNumerico));
            subtotal = new JLabel(precioNumerico == null ? SIN_DATO
                    : moneda.format(precioNumerico.multiply(BigDecimal.valueOf(detalle.getCantidad()))));
            for (JLabel costo : List.of(precio, subtotal)) {
                costo.setFont(Tema.fuenteInter(18));
                costo.setToolTipText(costo.getText());
            }
            add(productoCelda);
            add(precio);
            add(cantidad);
            add(subtotal);
            aplicarTema();
        }

        private void aplicarTema() {
            ficha.setBackground(Color.decode(oscuro ? "#202E47" : "#FAFAFC"));
            Color borde = Color.decode(oscuro ? "#3D4D67" : "#DDE2E9");
            ficha.setBorder(BorderFactory.createLineBorder(borde, 1, true));
            cantidad.setBorder(BorderFactory.createLineBorder(borde, 1, true));
            estado.setForeground(estado.getText().equals("Disponible") ? colorDisponible() : colorError());
            for (JLabel etiqueta : List.of(precio, subtotal, unidades)) {
                etiqueta.setForeground(texto());
            }
            miniatura.setForeground(secundario());
            estiloTexto(btnRetirar, secundario(), colorError());
            estiloTexto(btnNombre, texto(), acento());
            estiloTexto(btnMenos, texto(), acento());
            estiloTexto(btnMas, texto(), acento());
            if (miniatura instanceof AbstractButton foto) {
                estiloTexto(foto, texto(), acento());
            }
        }

        private void actualizarControles() {
            btnRetirar.setEnabled(!ocupado);
            btnNombre.setEnabled(!ocupado);
            if (miniatura instanceof AbstractButton foto) {
                foto.setEnabled(!ocupado);
            }
            btnMenos.setEnabled(!ocupado && detalle.getCantidad() > 1);
            btnMas.setEnabled(!ocupado && detalle.getCantidad() < detalle.getProducto().getStock()
                    && detalle.getProducto().puedeVenderse(detalle.getCantidad() + 1));
        }

        private void actualizarCantidad(int cantidad) {
            detalle.modificarCantidad(cantidad);
            unidades.setText(Integer.toString(cantidad));
            BigDecimal valor = precio(detalle);
            subtotal.setText(valor == null ? SIN_DATO : moneda.format(valor.multiply(BigDecimal.valueOf(cantidad))));
            subtotal.setToolTipText(subtotal.getText());
            String disponibilidad = obtenerDisponibilidad(detalle);
            estado.setText(disponibilidad);
            estado.setToolTipText(disponibilidad);
            estado.setForeground("Disponible".equals(disponibilidad) ? colorDisponible() : colorError());
        }
    }

    private class Papel extends JPanel {
        Papel() {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 9, 6));
        }

        @Override
        protected void paintChildren(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                Insets margen = getInsets();
                dibujo.clip(new RoundRectangle2D.Float(0, 0,
                        getWidth() - margen.right, getHeight() - margen.bottom, 17, 17));
                super.paintChildren(dibujo);
            } finally {
                dibujo.dispose();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int ancho = getWidth() - 6;
                int alto = getHeight() - 9;
                for (int margen = 5; margen >= 1; margen--) {
                    dibujo.setColor(new Color(0, 0, 0, oscuro ? 14 : 9));
                    dibujo.fillRoundRect(1, margen + 2, ancho + margen, alto + 1, 20, 20);
                }
                dibujo.setColor(superficie());
                dibujo.fillRoundRect(0, 0, ancho, alto, 17, 17);
            } finally {
                dibujo.dispose();
            }
        }
    }

    private static class Pagina extends JPanel implements Scrollable {
        private static final int ANCHO_MINIMO = 560;

        Pagina() {
            super(new MigLayout("insets 19px 25px 18px, fillx, wrap 1, gapy 14px", "[grow,fill]"));
        }

        @Override public Dimension getPreferredSize() {
            return new Dimension(ANCHO_MINIMO, super.getPreferredSize().height);
        }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int eje, int direccion) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int eje, int direccion) {
            return Math.max(20, area.height - 20);
        }
        @Override public boolean getScrollableTracksViewportWidth() {
            return getParent() == null || getParent().getWidth() >= ANCHO_MINIMO;
        }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }


    private void abrirPedido() {
        limpiarMensaje();
        DialogoConfirmarPedido dialogo = new DialogoConfirmarPedido(
                SwingUtilities.getWindowAncestor(this), sesion, oscuro);
        Comprobante comprobante = dialogo.abrir();
        if (comprobante != null) {
            Importes importes = comprobante.importes();
            mostrarMensaje("Pedido #" + comprobante.venta() + " confirmado. Factura #"
                    + comprobante.factura() + ".", true);
            JTextArea resumen = new JTextArea("Pedido #" + comprobante.venta()
                    + " · Empaquetándose\nFactura #" + comprobante.factura()
                    + "\nEntrega: " + dialogo.getDestinoConfirmado().formatearDireccion()
                    + "\nMétodo de pago: " + comprobante.metodo()
                    + "\nSubtotal: $" + importes.subtotal().toPlainString()
                    + "\nIVA: $" + importes.iva().toPlainString()
                    + "\nTotal: $" + importes.total().toPlainString(), 9, 42);
            resumen.setEditable(false);
            resumen.setFont(Tema.fuenteInter(14));
            resumen.setFocusable(false);
            resumen.setLineWrap(true);
            resumen.setWrapStyleWord(true);
            resumen.setCaretPosition(0);
            JOptionPane.showMessageDialog(this, new JScrollPane(resumen),
                    "Pedido confirmado", JOptionPane.INFORMATION_MESSAGE);
        }
        cargarCarrito();
    }

    private String obtenerDisponibilidad(DetalleCarrito detalle) {

        Producto producto = detalle.getProducto();

        if (!producto.estaActivo()) {
            return "No disponible";
        }

        if (producto.getStock() == 0) {
            return "Agotado";
        }

        if (detalle.getCantidad() > producto.getStock()) {
            return "Stock insuficiente";
        }

        if (!producto.puedeVenderse(detalle.getCantidad())) {
            return "No disponible";
        }

        return "Disponible";
    }

    private void vaciarCarrito() {

        if (ocupado || detalles.isEmpty()) {
            return;
        }

        limpiarMensaje();
        int respuesta = JOptionPane.showConfirmDialog(
                this,
                "¿Deseas retirar todos los productos del carrito?",
                "Vaciar carrito",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (respuesta == JOptionPane.YES_OPTION) {

            ejecutarCambio(
                    () -> carritoDAO.vaciar(
                            sesion.getIdCarrito()),
                    "Carrito vaciado correctamente.",
                    "No fue posible vaciar el carrito.", null
            );
        }
    }

    private void ejecutarCambio(Callable<Boolean> operacion,
                                String mensajeExito,
                                String mensajeError,
                                Runnable actualizarVista) {

        if (ocupado) {
            return;
        }

        establecerOcupado(true);

        long visitaActual = visita;
        limpiarMensaje();
        lblMensaje.setForeground(secundario());
        lblMensaje.setText("Procesando solicitud...");

        SwingWorker<Boolean, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected Boolean doInBackground()
                            throws Exception {

                        return operacion.call();
                    }

                    @Override
                    protected void done() {
                        boolean recargar = true;
                        try {

                            boolean resultado = get();
                            if (resultado && actualizarVista != null && !recargaPendiente) {
                                actualizarVista.run();
                                recargar = false;
                            }

                            mostrarResultadoCambio(visitaActual,
                                    resultado
                                            ? mensajeExito
                                            : mensajeError,
                                    resultado
                            );

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarResultadoCambio(visitaActual,
                                    "La operación fue interrumpida.",
                                    false);

                        } catch (ExecutionException e) {

                            mostrarResultadoCambio(visitaActual,
                                    "No se pudo confirmar la operación. "
                                            + "Se recargará el carrito.",
                                    false);

                        } finally {

                            establecerOcupado(false);

                            if (recargar || recargaPendiente) {
                                recargaPendiente = false;
                                cargarCarrito();
                            }
                        }
                    }
                };

        worker.execute();
    }

    private void mostrarResultadoCambio(long visitaActual, String mensaje, boolean exito) {
        if (visitaActual == visita && isShowing()) {
            mostrarMensaje(mensaje, exito);
        }
    }

    private void establecerOcupado(boolean ocupado) {

        this.ocupado = ocupado;

        setCursor(Cursor.getPredefinedCursor(
                ocupado
                        ? Cursor.WAIT_CURSOR
                        : Cursor.DEFAULT_CURSOR));

        actualizarControles();
    }

}
