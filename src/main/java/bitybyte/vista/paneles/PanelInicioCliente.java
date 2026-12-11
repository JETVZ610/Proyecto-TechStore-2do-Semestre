package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.DAO.InicioClienteDAO;
import bitybyte.modelo.inventario.Categoria;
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
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.Point2D;
import java.text.AttributedString;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

public class PanelInicioCliente extends JPanel {

    private static final int FILAS_CATEGORIAS_POR_PAGINA = 10;
    private static final int ANCHO_TARJETA_CATEGORIA = 220;
    private static final int ESPACIO_ENTRE_CATEGORIAS = 26;
    private record Tarjeta(String nombre, String detalle, String etiqueta, String ruta, Consumer<ImageIcon> abrir) {}

    private final JPanel cabecera = new JPanel(new BorderLayout());
    private final JPanel categorias = new JPanel(new GridLayout(1, 0, 14, 0));
    private final JPanel destacados = new JPanel(new GridLayout(1, 0, 14, 0));
    private final MigLayout distribucionCategorias = new MigLayout();
    private final JPanel listaCategorias = new JPanel(distribucionCategorias);
    private final JPanel paginaCategorias = new PaginaInicio();
    private final JLabel tituloCategorias = titulo("Categorías", Tema.TAMANO_TITULO_TIENDA, Color.BLACK);
    private final JLabel subtituloCategorias = etiqueta("Explora nuestros productos por sus categorías.", 19, false, Color.BLACK);
    private final JLabel numeroPagina = etiqueta("", 15, true, Color.BLACK);
    private final BotonVisual paginaAnterior = new BotonVisual("‹");
    private final BotonVisual paginaSiguiente = new BotonVisual("›");
    private final BotonVisual actualizarCategorias = new BotonVisual("Actualizar");
    private final JPanel paginacionCategorias = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
    private final JScrollPane scrollCategorias = new JScrollPane(paginaCategorias);
    private final JPanel pagina = new PaginaInicio();
    private final ImagenHero imagenHero = new ImagenHero();
    private final Map<JPanel, MiniaturasVisibles> miniaturas = Map.of(
            categorias, new MiniaturasVisibles(categorias), destacados, new MiniaturasVisibles(destacados),
            listaCategorias, new MiniaturasVisibles(listaCategorias));
    private final Map<JPanel, List<Tarjeta>> tarjetasCargadas = new HashMap<>();
    private Color superficie;
    private Color tarjeta;
    private Color texto;
    private Color secundario;
    private final Consumer<Categoria> abrirCategoria;
    private final BiConsumer<Producto, ImageIcon> abrirProducto;
    private final Runnable abrirCatalogo;
    private final Runnable abrirCategorias;
    private final JScrollPane scrollInicio;
    private int cargasInicio;
    private int indiceCategorias;
    private int columnasCategorias;
    private boolean cargandoCategorias;

    public PanelInicioCliente(boolean oscuro, Consumer<Categoria> abrirCategoria,
                              BiConsumer<Producto, ImageIcon> abrirProducto,
                              Runnable abrirCatalogo, Runnable abrirCategorias) {
        super(new BorderLayout());
        this.abrirCategoria = abrirCategoria;
        this.abrirProducto = abrirProducto;
        this.abrirCatalogo = abrirCatalogo;
        this.abrirCategorias = abrirCategorias;
        scrollInicio = new JScrollPane(pagina);
        scrollInicio.setBorder(null);
        scrollInicio.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollInicio.getVerticalScrollBar().setUnitIncrement(20);
        add(scrollInicio);
        aplicarTema(oscuro);
    }

    public void aplicarTema(boolean oscuro) {
        int desplazamiento = scrollInicio.getVerticalScrollBar().getValue();
        superficie = Color.decode(oscuro ? "#18243D" : "#FFFFFF");
        tarjeta = Color.decode(oscuro ? "#1F2D45" : "#FAFBFD");
        texto = Color.decode(oscuro ? "#F1F5F9" : "#172033");
        secundario = Color.decode(oscuro ? "#CBD5E1" : "#526078");

        pagina.removeAll();
        pagina.setBackground(Color.decode(oscuro ? "#0F1624" : "#F5F7FA"));
        scrollInicio.setBackground(pagina.getBackground());
        scrollInicio.getViewport().setBackground(pagina.getBackground());
        pagina.add(crearHero(), BorderLayout.NORTH);
        pagina.add(crearContenido(), BorderLayout.CENTER);
        aplicarTemaCategorias();
        tarjetasCargadas.forEach(this::dibujarTarjetas);
        pagina.revalidate();
        pagina.repaint();
        SwingUtilities.invokeLater(() -> scrollInicio.getVerticalScrollBar().setValue(desplazamiento));
    }

    public void integrarBarra(JComponent barra) {
        cabecera.add(barra, BorderLayout.CENTER);
    }

    public JComponent crearListadoCategorias() {
        paginaCategorias.setBorder(BorderFactory.createEmptyBorder(20, 26, 24, 26));
        JPanel encabezado = new JPanel(new MigLayout("insets 0 0 15px, wrap 2, fillx", "[grow,fill][]"));
        encabezado.setOpaque(false);
        subtituloCategorias.setHorizontalAlignment(SwingConstants.LEADING);
        encabezado.add(tituloCategorias);
        encabezado.add(actualizarCategorias);
        encabezado.add(subtituloCategorias, "span 2");
        actualizarCategorias.addActionListener(e -> cargarCategorias());

        JPanel cuadro = crearSuperficie(new MigLayout("insets 24px 28px 24px, wrap 1, fillx, gapy 15px",
                "[grow,fill]"));
        listaCategorias.setOpaque(false);
        ajustarColumnasCategorias();
        listaCategorias.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                ajustarColumnasCategorias();
            }
        });
        cuadro.add(listaCategorias, "w 0:pref");
        paginacionCategorias.setOpaque(false);
        paginacionCategorias.add(paginaAnterior);
        paginacionCategorias.add(numeroPagina);
        paginacionCategorias.add(paginaSiguiente);
        paginacionCategorias.setVisible(false);
        cuadro.add(paginacionCategorias, "hidemode 3");

        paginaAnterior.getAccessibleContext().setAccessibleName("Página anterior");
        paginaSiguiente.getAccessibleContext().setAccessibleName("Página siguiente");
        paginaAnterior.addActionListener(e -> cambiarPaginaCategorias(-1));
        paginaSiguiente.addActionListener(e -> cambiarPaginaCategorias(1));

        paginaCategorias.add(encabezado, BorderLayout.NORTH);
        paginaCategorias.add(cuadro, BorderLayout.CENTER);
        scrollCategorias.setBorder(null);
        scrollCategorias.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollCategorias.getVerticalScrollBar().setUnitIncrement(20);
        return scrollCategorias;
    }

    private void ajustarColumnasCategorias() {
        // Se reserva el ancho del scroll para mantener las columnas estables si este aparece.
        JScrollBar barra = scrollCategorias.getVerticalScrollBar();
        int ancho = listaCategorias.getWidth() - (barra.isVisible() ? 0 : barra.getPreferredSize().width);
        int columnas = Math.max(1,
                (ancho + ESPACIO_ENTRE_CATEGORIAS) / (ANCHO_TARJETA_CATEGORIA + ESPACIO_ENTRE_CATEGORIAS));
        if (columnas == columnasCategorias) {
            return;
        }
        int primeraCategoria = indiceCategorias * categoriasPorPagina();
        columnasCategorias = columnas;
        indiceCategorias = primeraCategoria / categoriasPorPagina();
        distribucionCategorias.setLayoutConstraints("insets 0, fillx, alignx center, gap "
                + ESPACIO_ENTRE_CATEGORIAS + "px 18px, wrap " + columnas);
        distribucionCategorias.setColumnConstraints(
                ("[0:" + ANCHO_TARJETA_CATEGORIA + "px:240px,grow,fill]").repeat(columnas));
        List<Tarjeta> datos = tarjetasCargadas.get(listaCategorias);
        if (datos != null) {
            dibujarTarjetas(listaCategorias, datos);
        }
        listaCategorias.revalidate();
        paginaCategorias.revalidate();
        listaCategorias.repaint();
    }

    private int categoriasPorPagina() {
        return FILAS_CATEGORIAS_POR_PAGINA * Math.max(1, columnasCategorias);
    }

    private void aplicarTemaCategorias() {
        paginaCategorias.setBackground(pagina.getBackground());
        scrollCategorias.setBackground(pagina.getBackground());
        scrollCategorias.getViewport().setBackground(pagina.getBackground());
        tituloCategorias.setForeground(texto);
        subtituloCategorias.setForeground(secundario);
        numeroPagina.setForeground(texto);
        for (BotonVisual boton : List.of(actualizarCategorias, paginaAnterior, paginaSiguiente)) {
            boton.setForeground(texto);
            boton.setFont(Tema.fuenteInter(boton == actualizarCategorias ? 14 : 19));
            boton.putClientProperty("FlatLaf.style", Map.of("background", superficie,
                    "foreground", texto, "hoverBackground", tarjeta, "focusedBackground", superficie,
                    "disabledBackground", superficie, "disabledText", secundario));
        }
        if (!tarjetasCargadas.containsKey(listaCategorias) && listaCategorias.getComponentCount() > 0
                && listaCategorias.getComponent(0) instanceof JLabel estado) {
            estado.setForeground(secundario);
        }
        paginaCategorias.repaint();
    }

    public void cargarInicio() {
        volverArriba();
        if (cargasInicio > 0) {
            return;
        }
        cargasInicio = 2;
        cargar(categorias, () -> listarCategorias(4), this::cargarInicio);
        cargar(destacados, this::listarDestacados, this::cargarInicio);
    }

    public void volverArriba() {
        scrollInicio.getVerticalScrollBar().setValue(0);
    }

    public void cargarCategorias() {
        if (!cargandoCategorias) {
            cargandoCategorias = true;
            indiceCategorias = 0;
            paginacionCategorias.setVisible(false);
            actualizarCategorias.setEnabled(false);
            scrollCategorias.getVerticalScrollBar().setValue(0);
            cargar(listaCategorias, () -> listarCategorias(Integer.MAX_VALUE), this::cargarCategorias);
        }
    }

    private void cambiarPaginaCategorias(int paso) {
        List<Tarjeta> datos = tarjetasCargadas.get(listaCategorias);
        if (datos != null) {
            indiceCategorias += paso;
            dibujarTarjetas(listaCategorias, datos);
            scrollCategorias.getVerticalScrollBar().setValue(0);
        }
    }

    private List<Tarjeta> listarCategorias(int limite) throws Exception {
        var datos = new CategoriaDAO().listarActivas().stream();
        if (limite == 4) {
            datos = datos.sorted(Comparator.comparing(c -> rutaCategoria(c) == null));
        }
        return datos.limit(limite)
                .map(c -> new Tarjeta(c.getNombre(), null, null,
                        rutaCategoria(c), imagen -> abrirCategoria.accept(c))).toList();
    }

    private String rutaCategoria(Categoria categoria) {
        if (categoria.getImagen() != null && !categoria.getImagen().isBlank()) {
            return categoria.getImagen();
        }
        String nombre = switch (categoria.getNombre().trim().toLowerCase(Locale.ROOT)) {
            case "almacenamiento" -> "almacenamiento";
            case "laptops" -> "laptops";
            case "monitores" -> "monitores";
            case "periféricos", "perifericos" -> "perifericos";
            default -> null;
        };
        return nombre == null ? null : "imagenes/categorias/" + nombre + ".png";
    }

    private List<Tarjeta> listarDestacados() throws Exception {
        NumberFormat moneda = NumberFormat.getCurrencyInstance(Locale.US);
        return new InicioClienteDAO().listarDestacados().stream().map(d -> {
            Producto p = d.producto();
            return new Tarjeta(p.getNombre(), moneda.format(p.getPrecioVenta()), d.etiqueta(),
                    p.getImagenProducto(), imagen -> abrirProducto.accept(p, imagen));
        }).toList();
    }

    private void cargar(JPanel destino, Callable<List<Tarjeta>> consulta, Runnable reintentar) {
        boolean esListado = destino == listaCategorias;
        tarjetasCargadas.remove(destino);
        miniaturas.get(destino).limpiar();
        destino.removeAll();
        destino.add(etiqueta("Cargando…", 15, false, secundario), esListado ? "span" : null);
        destino.revalidate();
        destino.repaint();
        new SwingWorker<List<Tarjeta>, Void>() {
            @Override
            protected List<Tarjeta> doInBackground() throws Exception {
                return consulta.call();
            }

            @Override
            protected void done() {
                destino.removeAll();
                try {
                    List<Tarjeta> datos = get();
                    tarjetasCargadas.put(destino, datos);
                    dibujarTarjetas(destino, datos);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    agregarReintento(destino, reintentar);
                } catch (ExecutionException e) {
                    agregarReintento(destino, reintentar);
                } finally {
                    if (esListado) {
                        cargandoCategorias = false;
                        actualizarCategorias.setEnabled(true);
                    } else {
                        cargasInicio--;
                    }
                    destino.revalidate();
                    destino.repaint();
                }
            }
        }.execute();
    }

    private void dibujarTarjetas(JPanel destino, List<Tarjeta> datos) {
        MiniaturasVisibles carga = miniaturas.get(destino);
        carga.limpiar();
        destino.removeAll();
        boolean esListado = destino == listaCategorias;
        List<Tarjeta> visibles = datos;
        if (esListado) {
            int porPagina = categoriasPorPagina();
            int paginas = Math.max(1, (datos.size() + porPagina - 1) / porPagina);
            indiceCategorias = Math.max(0, Math.min(indiceCategorias, paginas - 1));
            int inicio = indiceCategorias * porPagina;
            visibles = datos.subList(inicio, Math.min(inicio + porPagina, datos.size()));
            numeroPagina.setText((indiceCategorias + 1) + " / " + paginas);
            paginaAnterior.setEnabled(indiceCategorias > 0);
            paginaSiguiente.setEnabled(indiceCategorias + 1 < paginas);
            paginacionCategorias.setVisible(paginas > 1);
        }
        for (Tarjeta dato : visibles) {
            destino.add(crearTarjeta(dato, esListado, carga), esListado ? "h 224px!" : null);
        }
        if (datos.isEmpty()) {
            destino.add(etiqueta(esListado ? "Aún no hay categorías." : "Aún no hay elementos.",
                    15, false, secundario), esListado ? "span" : null);
        }
        destino.revalidate();
        destino.repaint();
        carga.programar();
    }

    private void agregarReintento(JPanel destino, Runnable reintentar) {
        JButton boton = new JButton("No se pudo cargar. Reintentar");
        boton.addActionListener(e -> reintentar.run());
        destino.add(boton, destino == listaCategorias ? "span, alignx center" : null);
    }

    private JPanel crearHero() {
        JPanel hero = new Degradado(false);
        hero.setLayout(new BorderLayout());
        cabecera.setOpaque(false);
        hero.add(cabecera, BorderLayout.NORTH);
        JPanel promocion = new JPanel(new BorderLayout(6, 0));
        promocion.setBorder(BorderFactory.createEmptyBorder(0, 48, 12, 12));
        promocion.setPreferredSize(new Dimension(0, 454));
        promocion.setOpaque(false);
        JPanel mensaje = new JPanel(new MigLayout("insets 0, wrap 1, gap 0", "[grow]", "[grow][][][][grow]"));
        mensaje.setOpaque(false);
        mensaje.add(new JLabel());
        mensaje.add(titulo("BUENA TECNOLOGÍA", 31, Color.WHITE), "gapbottom 8");
        JPanel titulo = new JPanel(new GridLayout(2, 1, 0, -13));
        titulo.setOpaque(false);
        for (String linea : List.of("MEJORES", "PRECIOS")) {
            JLabel palabra = titulo(linea, 82, Color.decode("#24BBD9"));
            titulo.add(palabra);
        }
        mensaje.add(titulo, "gapbottom 20");
        BotonDegradado comprar = new BotonDegradado("Comprar ahora  →", true, 20);
        comprar.addActionListener(e -> abrirCatalogo.run());
        mensaje.add(comprar, "w 238px!, h 63px!, gapbottom 6");
        mensaje.add(new JLabel());
        promocion.add(mensaje, BorderLayout.WEST);
        promocion.add(imagenHero, BorderLayout.CENTER);
        hero.add(promocion, BorderLayout.CENTER);
        return hero;
    }

    private JPanel crearContenido() {
        JPanel envoltura = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                pintarDegradado(g, getWidth(), 24);
            }
        };
        envoltura.setOpaque(false);
        envoltura.setBorder(BorderFactory.createEmptyBorder(0, 38, 28, 38));
        JPanel contenido = crearSuperficie(new MigLayout("insets 22 22 24 22, wrap 1, fillx",
                "[0:pref,grow,fill]"));
        categorias.setOpaque(false);
        destacados.setOpaque(false);
        contenido.add(encabezado("Nuestras categorías", abrirCategorias));
        contenido.add(categorias, "wmin 0, h 216!, gapbottom 22");
        contenido.add(encabezado("Productos destacados", abrirCatalogo));
        contenido.add(destacados, "wmin 0, h 241!");
        envoltura.add(contenido);
        return envoltura;
    }

    private JPanel crearSuperficie(LayoutManager distribucion) {
        JPanel contenido = new JPanel(distribucion) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D pincel = (Graphics2D) g.create();
                pincel.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                pincel.setColor(new Color(0, 0, 0, 22));
                pincel.fillRoundRect(4, 5, getWidth() - 5, getHeight() - 5, 22, 22);
                pincel.setColor(superficie);
                pincel.fillRoundRect(0, 0, getWidth() - 5, getHeight() - 5, 22, 22);
                pincel.dispose();
            }
        };
        contenido.setOpaque(false);
        return contenido;
    }

    private JPanel encabezado(String titulo, Runnable accion) {
        JPanel panel = new JPanel(new BorderLayout(10, 0));
        panel.setOpaque(false);
        JLabel nombre = titulo(titulo, Tema.TAMANO_TITULO_TIENDA, texto);
        panel.add(nombre, BorderLayout.CENTER);
        JButton ver = new BotonVisual("Ver todos  →");
        ver.setFont(Tema.fuenteInter(14).deriveFont(Font.BOLD));
        ver.setForeground(secundario);
        ver.setContentAreaFilled(false);
        ver.putClientProperty("FlatLaf.style", "borderWidth: 0; focusWidth: 1; focusColor: #0891B2;");
        ver.addActionListener(e -> accion.run());
        panel.add(ver, BorderLayout.EAST);
        return panel;
    }

    private JButton crearTarjeta(Tarjeta dato, boolean esListado, MiniaturasVisibles carga) {
        BotonVisual boton = new BotonVisual("");
        boolean categoria = dato.detalle() == null;
        String filas = categoria ? "[0:172px,grow,fill][]" : "[][0:170px,grow,fill][][25px!]";
        String insets = esListado ? "8px" : "5px";
        boton.setLayout(new MigLayout("insets " + insets + ", wrap 1, fill, gap 2px", "[0:pref,grow,center]",
                filas));
        boton.getAccessibleContext().setAccessibleName(dato.nombre());
        boton.setToolTipText(dato.nombre());
        boton.aplicarSombra();
        String color = String.format("#%06X", tarjeta.getRGB() & 0xffffff);
        boton.putClientProperty("FlatLaf.style", "arc: 15; background: " + color
                + "; hoverBackground: " + color + "; focusedBackground: " + color
                + "; pressedBackground: " + color + "; focusColor: #0891B2; borderColor: " + color + ";");
        if (!categoria) {
            JLabel estado = etiqueta(dato.etiqueta() == null ? "" : dato.etiqueta(), 12, true, secundario);
            if (dato.etiqueta() != null) {
                estado.setOpaque(true);
                estado.setBorder(BorderFactory.createEmptyBorder(3, 7, 3, 7));
                estado.setForeground(Color.decode("#172033"));
                estado.setBackground(Color.decode("Nuevo".equals(dato.etiqueta()) ? "#C6F2D5" : "#FFE1A2"));
            }
            boton.add(estado, "al left");
        }
        ImagenTarjeta foto = new ImagenTarjeta(secundario);
        boton.add(foto, "grow");
        carga.registrar(boton, dato.ruta(), esListado ? 202 : 236,
                esListado ? 158 : categoria ? 184 : 190, foto::mostrarImagen);
        boton.add(new NombreTarjeta(dato.nombre(), esListado ? 18 : 15, categoria ? 64 : 42, texto), "growx, wmin 0");
        if (!categoria) {
            boton.add(etiqueta(dato.detalle(), 16, true, texto), "growx, align center");
        }
        boton.addActionListener(e -> dato.abrir().accept(foto.imagen));
        return boton;
    }

    private static class NombreTarjeta extends JComponent {
        private record Lineas(List<TextLayout> trazos, float alto) {}

        private final String nombre;
        private final int altoMaximo;
        private int anchoAnterior;

        NombreTarjeta(String nombre, int tamano, int altoMaximo, Color color) {
            this.nombre = nombre.strip().replaceAll("\\s+", " ");
            this.altoMaximo = altoMaximo;
            setFont(Tema.fuenteInter(tamano).deriveFont(Font.BOLD));
            setForeground(color);
            addComponentListener(new ComponentAdapter() {
                @Override public void componentResized(ComponentEvent e) {
                    if (getWidth() != anchoAnterior) {
                        anchoAnterior = getWidth();
                        revalidate();
                    }
                }
            });
        }

        @Override public Dimension getPreferredSize() {
            FontMetrics metricas = getFontMetrics(getFont());
            int alto = metricas.getHeight() + 4;
            if (getWidth() > 8 && !nombre.isEmpty()) {
                Lineas lineas = medir(getFont(), metricas.getFontRenderContext(), getWidth() - 8, altoMaximo);
                alto = Math.max(alto, (int) Math.ceil(lineas.alto()) + 4);
            }
            return new Dimension(0, Math.min(alto, altoMaximo));
        }

        @Override protected void paintComponent(Graphics g) {
            int ancho = getWidth() - 8;
            if (ancho <= 0 || getHeight() <= 0 || nombre.isEmpty()) {
                return;
            }
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                dibujo.setColor(getForeground());
                for (int tamano = getFont().getSize(); tamano > 0; tamano--) {
                    Lineas lineas = medir(getFont().deriveFont((float) tamano), dibujo.getFontRenderContext(),
                            ancho, getHeight());
                    if (lineas.alto() <= getHeight()) {
                        float y = (getHeight() - lineas.alto()) / 2;
                        for (TextLayout linea : lineas.trazos()) {
                            y += linea.getAscent();
                            linea.draw(dibujo, (getWidth() - linea.getAdvance()) / 2, y);
                            y += linea.getDescent() + linea.getLeading();
                        }
                        break;
                    }
                }
            } finally {
                dibujo.dispose();
            }
        }

        private Lineas medir(Font fuente, FontRenderContext contexto, int ancho, int limiteAlto) {
            AttributedString texto = new AttributedString(nombre);
            texto.addAttribute(TextAttribute.FONT, fuente);
            LineBreakMeasurer medidor = new LineBreakMeasurer(texto.getIterator(), contexto);
            List<TextLayout> trazos = new ArrayList<>();
            float alto = 0;
            while (medidor.getPosition() < nombre.length() && alto <= limiteAlto) {
                TextLayout linea = medidor.nextLayout(ancho);
                alto += linea.getAscent() + linea.getDescent() + linea.getLeading();
                trazos.add(linea);
            }
            return new Lineas(trazos, alto);
        }
    }

    private static class ImagenTarjeta extends JComponent {
        private ImageIcon imagen;

        ImagenTarjeta(Color texto) {
            setForeground(texto);
            setFont(Tema.fuenteInter(13));
        }

        void mostrarImagen(ImageIcon imagen) {
            this.imagen = imagen;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            if (imagen == null) {
                String mensaje = "Sin imagen";
                g.setFont(getFont());
                g.setColor(getForeground());
                FontMetrics medidas = g.getFontMetrics();
                g.drawString(mensaje, (getWidth() - medidas.stringWidth(mensaje)) / 2,
                        (getHeight() - medidas.getHeight()) / 2 + medidas.getAscent());
                return;
            }
            double escala = Math.min((double) getWidth() / imagen.getIconWidth(),
                    (double) getHeight() / imagen.getIconHeight());
            int ancho = (int) (imagen.getIconWidth() * escala);
            int alto = (int) (imagen.getIconHeight() * escala);
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                dibujo.drawImage(imagen.getImage(), (getWidth() - ancho) / 2, (getHeight() - alto) / 2,
                        ancho, alto, this);
            } finally {
                dibujo.dispose();
            }
        }
    }

    private JLabel etiqueta(String valor, int tamano, boolean negrita, Color color) {
        JLabel etiqueta = new JLabel(valor, SwingConstants.CENTER);
        etiqueta.setFont(Tema.fuenteInter(tamano).deriveFont(negrita ? Font.BOLD : Font.PLAIN));
        etiqueta.setForeground(color);
        return etiqueta;
    }

    private JLabel titulo(String valor, int tamano, Color color) {
        // La edición de Technoma instalada asigna un símbolo a la i acentuada.
        String textoTitulo = valor.contains("í") || valor.contains("Í")
                ? "<html>" + valor.replace("í", "<font face='Inter'><b>í</b></font>")
                        .replace("Í", "<font face='Inter'><b>Í</b></font>") + "</html>"
                : valor;
        JLabel titulo = new JLabel(textoTitulo);
        titulo.setFont(Tema.fuenteTechnoma(tamano));
        titulo.setForeground(color);
        return titulo;
    }

    public static class Degradado extends JPanel {
        private final boolean soloBarra;

        public Degradado(boolean soloBarra) {
            this.soloBarra = soloBarra;
        }

        @Override
        protected void paintComponent(Graphics g) {
            pintarDegradado(g, getWidth(), soloBarra ? 550 : getHeight());
        }
    }

    private static void pintarDegradado(Graphics g, int ancho, int alto) {
        Graphics2D dibujo = (Graphics2D) g.create();
        dibujo.setPaint(new RadialGradientPaint(new Point2D.Float(ancho * .76f, alto > 24 ? alto * .43f : -290),
                Math.max(1, ancho * .83f), new float[]{0, .46f, .86f, 1},
                new Color[]{Color.decode("#153351"), Color.decode("#101A2C"),
                        Color.decode("#05070C"), Color.decode("#030507")}));
        dibujo.fillRect(0, 0, ancho, alto);
        dibujo.dispose();
    }

    private static class PaginaInicio extends JPanel implements Scrollable {
        PaginaInicio() { super(new BorderLayout()); }
        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle area, int eje, int direccion) { return 20; }
        @Override public int getScrollableBlockIncrement(Rectangle area, int eje, int direccion) {
            return Math.max(20, area.height - 20);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }

    private static class ImagenHero extends JComponent {
        private ImageIcon imagen;

        ImagenHero() {
            CargadorImagenes.cargarEnSegundoPlano(() -> CargadorImagenes.cargarMarca("perifericos-inicio.png", 560, 422),
                    icono -> {
                        imagen = icono;
                        repaint();
                    });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (imagen == null) {
                return;
            }
            double escala = Math.min((double) getWidth() / imagen.getIconWidth(),
                    (double) getHeight() / imagen.getIconHeight());
            int ancho = (int) (imagen.getIconWidth() * escala);
            int alto = (int) (imagen.getIconHeight() * escala);
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            dibujo.drawImage(imagen.getImage(), getWidth() - ancho, (getHeight() - alto) / 2, ancho, alto, this);
            dibujo.dispose();
        }
    }
}
