package bitybyte.vista.paneles;

import bitybyte.DAO.CompraDAO;
import bitybyte.DAO.CompraDAO.DatosCompra;
import bitybyte.DAO.CompraDAO.LineaCompra;
import bitybyte.DAO.ProductoDAO;
import bitybyte.DAO.SuministraDAO.OfertaCompra;
import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Compra;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.paneles.RejillaProductosOfrecidos.ControlCompra;
import bitybyte.vista.paneles.RejillaProductosOfrecidos.Ficha;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class DialogoCompra extends JDialog {
    private record Datos(DatosCompra compra, List<Ficha> fichas) {}

    private static final class Borrador {
        int cantidad;
        String precioVenta = "";
        String stockMinimo = "";
    }

    private record Cantidad(JLabel valor, JButton quitar, JButton sumar) {}
    private record Fila(JPanel panel, JLabel cantidad, JLabel subtotal, JTextField precioVenta, JTextField stockMinimo) {}

    private final Sesion sesion;
    private final boolean oscuro;
    private final Tema.PaletaAcceso paleta;
    private final CompraDAO dao = new CompraDAO();
    private final JComboBox<Proveedor> proveedor = new JComboBox<>();
    private final RejillaProductosOfrecidos productos;
    private final JPanel detalle = new JPanel();
    private final JLabel estado = new JLabel("Selecciona un proveedor.");
    private final JLabel subtotal = new JLabel("—");
    private final JLabel impuesto = new JLabel("—");
    private final JLabel etiquetaIVA = new JLabel("IVA");
    private final JLabel total = new JLabel("—");
    private final JButton cerrar = new BotonDegradado("Cerrar", false, 20);
    private final JButton confirmar = new BotonDegradado("Confirmar Compra", true, 20);
    private final Map<String, LinkedHashMap<Integer, Borrador>> borradores = new HashMap<>();
    private final Map<Integer, Cantidad> cantidades = new HashMap<>();
    private final Map<Integer, Fila> filas = new LinkedHashMap<>();
    private Map<Integer, OfertaCompra> ofertas = Map.of();
    private IVA iva;
    private boolean ocupado;
    private boolean enviando;
    private boolean resultadoIncierto;
    private Integer idCompra;

    DialogoCompra(Window ventana, Sesion sesion, List<Proveedor> activos, Proveedor inicial, boolean oscuro) {
        super(ventana, "Realizar Compra", ModalityType.APPLICATION_MODAL);
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.oscuro = oscuro;
        paleta = Tema.paletaAcceso(oscuro);
        productos = new RejillaProductosOfrecidos(oscuro, this::seleccionarProducto, this::prepararTarjeta);
        inicializar(activos, inicial);
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(690, pantalla.width), Math.min(465, pantalla.height)));
        setSize(Math.min(1060, pantalla.width), Math.min(820, pantalla.height));
        setResizable(true);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(ventana);
    }

    Integer abrir() {
        cargar(null);
        setVisible(true);
        return idCompra;
    }

    private void inicializar(List<Proveedor> activos, Proveedor inicial) {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(paleta.fondo());
        contenido.setBorder(BorderFactory.createEmptyBorder(15, 21, 17, 21));

        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 7", "[grow,fill]"));
        encabezado.setOpaque(false);
        encabezado.add(PanelInventario.titulo("Realizar Compra"));
        JLabel etiquetaProveedor = new JLabel("Proveedor");
        etiquetaProveedor.setLabelFor(proveedor);
        encabezado.add(etiquetaProveedor);
        activos.forEach(proveedor::addItem);
        proveedor.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> lista, Object valor,
                    int indice, boolean seleccionado, boolean foco) {
                return super.getListCellRendererComponent(lista, valor instanceof Proveedor p
                        ? p.getRazonSocial() + " · " + p.getRuc() : valor, indice, seleccionado, foco);
            }
        });
        if (inicial != null && activos.contains(inicial)) {
            proveedor.setSelectedItem(inicial);
        } else {
            proveedor.setSelectedIndex(-1);
            productos.mostrar(List.of(), "Selecciona un proveedor para ver sus productos.");
        }
        encabezado.add(proveedor, "h 38!");
        contenido.add(encabezado, BorderLayout.NORTH);

        JPanel cuerpo = new PanelProveedores.Pagina();
        cuerpo.setBackground(paleta.fondo());
        cuerpo.setLayout(new MigLayout("insets 0 0 6 5, fillx, wrap 1, gapy 9", "[grow,fill]"));
        cuerpo.add(seccion("Productos del proveedor"));
        JScrollPane catalogo = new JScrollPane(productos, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override public Dimension getPreferredSize() {
                return new Dimension(0, Math.min(400, productos.getPreferredSize().height));
            }
        };
        catalogo.setBorder(BorderFactory.createEmptyBorder());
        catalogo.getViewport().setBackground(productos.getBackground());
        catalogo.getVerticalScrollBar().setUnitIncrement(21);
        productos.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override public void componentResized(java.awt.event.ComponentEvent e) { catalogo.revalidate(); }
        });
        PanelInventario.Superficie cuadro = new PanelInventario.Superficie();
        cuadro.setLayout(new BorderLayout());
        cuadro.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 4));
        cuadro.setBackground(productos.getBackground());
        cuadro.add(catalogo);
        cuerpo.add(cuadro, "wmin 0");
        cuerpo.add(seccion("Lineas de Compra"), "gaptop 4");
        detalle.setOpaque(false);
        detalle.setLayout(new MigLayout("insets 0, fillx, wrap 1, gapy 7", "[grow,fill]"));
        cuerpo.add(detalle, "wmin 0");
        JScrollPane desplazamiento = new JScrollPane(cuerpo, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getViewport().setBackground(paleta.fondo());
        desplazamiento.getVerticalScrollBar().setUnitIncrement(23);
        contenido.add(desplazamiento, BorderLayout.CENTER);

        JPanel pie = new JPanel(new MigLayout("insets 0, fillx, wrap 4, gap 9", "[grow,fill][225!,fill][][]"));
        pie.setOpaque(false);
        estado.setFont(Tema.FUENTE_PEQUENA);
        pie.add(estado, "span 4, growx, wmin 0");
        pie.add(Box.createHorizontalGlue());
        JPanel importes = new JPanel(new MigLayout("insets 0 5 0 10, fillx, wrap 2, gapy 4", "[grow,fill][right]"));
        importes.setOpaque(false);
        importes.add(new JLabel("Subtotal"));
        importes.add(subtotal);
        importes.add(etiquetaIVA);
        importes.add(impuesto);
        importes.add(new JLabel("Total"));
        total.setFont(Tema.FUENTE_NEGRITA);
        importes.add(total);
        pie.add(importes);
        pie.add(cerrar, "w 118!, h 53!");
        pie.add(confirmar, "w 193!, h 53!");
        contenido.add(pie, BorderLayout.SOUTH);
        PanelInventario.aplicarColores(contenido, paleta, PanelInventario.fondoCampo(oscuro));
        setContentPane(contenido);
        proveedor.addActionListener(e -> cargar(null));
        cerrar.addActionListener(e -> dispose());
        confirmar.addActionListener(e -> confirmar());
        actualizarControles();
    }

    private static JLabel seccion(String texto) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.FUENTE_SUBTITULO);
        return etiqueta;
    }

    private void cargar(String aviso) {
        Proveedor elegido = (Proveedor) proveedor.getSelectedItem();
        if (ocupado || resultadoIncierto || elegido == null) {
            return;
        }
        ofertas = Map.of();
        iva = null;
        cantidades.clear();
        productos.mostrar(List.of(), "Cargando productos…");
        reconstruirDetalle();
        ejecutar(() -> {
            int empleado = sesion.getIdPersona();
            DatosCompra datos = dao.preparar(elegido.getRuc(), empleado);
            var disponibles = datos.ofertas().stream().map(OfertaCompra::idProducto).collect(Collectors.toSet());
            List<Ficha> fichas = new ProductoDAO().listar(empleado).stream()
                    .filter(producto -> disponibles.contains(producto.getIdProducto())).map(Ficha::de).toList();
            return new Datos(datos, fichas);
        }, datos -> {
            ofertas = datos.compra().ofertas().stream().collect(Collectors.toMap(OfertaCompra::idProducto, o -> o));
            boolean retirados = lineas().keySet().retainAll(ofertas.keySet());
            iva = datos.compra().iva();
            productos.mostrar(datos.fichas(), "Este proveedor no tiene productos disponibles.");
            reconstruirDetalle();
            mostrarMensaje(aviso != null ? aviso : retirados ? "Algunos productos ya no están disponibles."
                    : " ", paleta.textoSecundario());
        }, "Cargando productos e IVA…", error -> {
            productos.mostrar(List.of(), "No se pudo consultar la oferta.");
            mostrarMensaje(error + " Vuelve a seleccionar el proveedor para reintentar.", Tema.ERROR);
        }, false);
    }

    private LinkedHashMap<Integer, Borrador> lineas() {
        Proveedor actual = (Proveedor) proveedor.getSelectedItem();
        return borradores.computeIfAbsent(actual.getRuc(), ruc -> new LinkedHashMap<>());
    }

    private ControlCompra prepararTarjeta(Producto producto) {
        int id = producto.getIdProducto();
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        controles.setOpaque(false);
        JLabel valor = new JLabel("0", SwingConstants.CENTER);
        valor.setPreferredSize(new Dimension(57, 30));
        valor.setForeground(paleta.texto());
        valor.setFont(Tema.FUENTE_NEGRITA);
        JButton quitar = new BotonVisual("−");
        JButton sumar = new BotonVisual("+");
        for (JButton boton : new JButton[]{quitar, sumar}) {
            boton.setPreferredSize(new Dimension(31, 30));
            boton.setMargin(new Insets(0, 0, 0, 0));
            boton.setBackground(PanelInventario.fondoTarjeta(oscuro));
            boton.setForeground(paleta.texto());
        }
        quitar.getAccessibleContext().setAccessibleName("Disminuir cantidad de " + producto.getNombre());
        sumar.getAccessibleContext().setAccessibleName("Aumentar cantidad de " + producto.getNombre());
        quitar.addActionListener(e -> ajustarCantidad(id, -1));
        sumar.addActionListener(e -> ajustarCantidad(id, 1));
        controles.add(quitar);
        controles.add(valor);
        controles.add(sumar);
        cantidades.put(id, new Cantidad(valor, quitar, sumar));
        actualizarCantidad(id);
        return new ControlCompra(PanelCompras.moneda(ofertas.get(id).precio()), controles, lineas().containsKey(id));
    }

    private void seleccionarProducto(Producto producto) {
        int id = producto.getIdProducto();
        if (!lineas().containsKey(id)) {
            ajustarCantidad(id, 1);
        } else {
            productos.marcarCompra(id, true);
        }
    }

    private void ajustarCantidad(int id, int cambio) {
        if (ocupado || resultadoIncierto || !ofertas.containsKey(id)) {
            return;
        }
        Borrador anterior = lineas().get(id);
        long nueva = (anterior == null ? 0L : anterior.cantidad) + cambio;
        if (nueva < 0 || nueva > Integer.MAX_VALUE) {
            return;
        }
        if (nueva == 0) {
            lineas().remove(id);
            Fila fila = filas.remove(id);
            detalle.remove(fila.panel());
            mostrarVacio();
        } else if (anterior == null) {
            Borrador borrador = new Borrador();
            borrador.cantidad = (int) nueva;
            lineas().put(id, borrador);
            if (filas.isEmpty()) {
                detalle.removeAll();
            }
            agregarFila(ofertas.get(id), borrador);
        } else {
            anterior.cantidad = (int) nueva;
            actualizarFila(id, anterior);
        }
        productos.marcarCompra(id, nueva > 0);
        actualizarCantidad(id);
        actualizarTotales();
        actualizarControles();
        detalle.revalidate();
        detalle.repaint();
    }

    private void reconstruirDetalle() {
        detalle.removeAll();
        filas.clear();
        if (iva != null) {
            lineas().forEach((id, borrador) -> agregarFila(ofertas.get(id), borrador));
        }
        mostrarVacio();
        actualizarTotales();
        detalle.revalidate();
        detalle.repaint();
    }

    private void mostrarVacio() {
        if (filas.isEmpty()) {
            JLabel vacio = new JLabel("Aún no hay productos en la compra.");
            vacio.setForeground(paleta.textoSecundario());
            detalle.add(vacio);
        }
    }

    private void agregarFila(OfertaCompra oferta, Borrador borrador) {
        JPanel fila = new JPanel(new MigLayout("insets 9 12, fillx, wrap 3, gap 8", "[grow,fill][95!,right][118!,right]"));
        fila.setBackground(PanelInventario.fondoCampo(oscuro));
        JLabel nombre = new JLabel(oferta.nombre());
        nombre.setFont(Tema.FUENTE_NEGRITA);
        nombre.setToolTipText(oferta.nombre());
        JLabel cantidad = new JLabel();
        JLabel importe = new JLabel();
        fila.add(nombre, "wmin 0");
        fila.add(cantidad);
        fila.add(importe);
        JTextField precio = null;
        JTextField minimo = null;
        if (oferta.estado() == EstadoProducto.PENDIENTE) {
            JPanel condiciones = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gap 5", "[grow,fill][grow,fill]"));
            condiciones.setOpaque(false);
            precio = new JTextField(borrador.precioVenta);
            minimo = new JTextField(borrador.stockMinimo);
            JLabel lblPrecio = new JLabel("Precio de venta inicial (USD)");
            JLabel lblMinimo = new JLabel("Stock mínimo inicial");
            lblPrecio.setLabelFor(precio);
            lblMinimo.setLabelFor(minimo);
            condiciones.add(lblPrecio);
            condiciones.add(lblMinimo);
            condiciones.add(precio, "h 33!");
            condiciones.add(minimo, "h 33!");
            enlazar(precio, texto -> borrador.precioVenta = texto);
            enlazar(minimo, texto -> borrador.stockMinimo = texto);
            fila.add(condiciones, "span 3, growx");
        }
        PanelInventario.aplicarColores(fila, paleta, PanelInventario.fondoTarjeta(oscuro));
        filas.put(oferta.idProducto(), new Fila(fila, cantidad, importe, precio, minimo));
        actualizarFila(oferta.idProducto(), borrador);
        detalle.add(fila);
    }

    private static void enlazar(JTextField campo, Consumer<String> alEscribir) {
        PanelProveedores.alEscribir(campo, () -> alEscribir.accept(campo.getText()));
    }

    private void actualizarFila(int id, Borrador borrador) {
        Fila fila = filas.get(id);
        fila.cantidad().setText("Cantidad  " + borrador.cantidad);
        fila.subtotal().setText(PanelCompras.moneda(importe(id, borrador)));
    }

    private void actualizarCantidad(int id) {
        Borrador borrador = lineas().get(id);
        int cantidad = borrador == null ? 0 : borrador.cantidad;
        Cantidad control = cantidades.get(id);
        String texto = Integer.toString(cantidad);
        control.valor().setText(texto);
        control.valor().setFont(Tema.fuenteInter(texto.length() > 7 ? 8 : 14).deriveFont(Font.BOLD));
        control.valor().setToolTipText(texto);
        control.quitar().setEnabled(!ocupado && !resultadoIncierto && cantidad > 0);
        control.sumar().setEnabled(!ocupado && !resultadoIncierto && cantidad < Integer.MAX_VALUE);
    }

    private BigDecimal importe(int id, Borrador borrador) {
        return ofertas.get(id).precio().multiply(BigDecimal.valueOf(borrador.cantidad));
    }

    private void actualizarTotales() {
        if (iva == null) {
            subtotal.setText("—");
            impuesto.setText("—");
            total.setText("—");
            etiquetaIVA.setText("IVA");
            return;
        }
        BigDecimal base = lineas().entrySet().stream().map(linea -> importe(linea.getKey(), linea.getValue()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Compra.Totales totales = Compra.calcularTotales(base, iva.porcentaje());
        subtotal.setText(PanelCompras.moneda(totales.subtotal()));
        impuesto.setText(PanelCompras.moneda(totales.iva()));
        etiquetaIVA.setText("IVA (" + iva.porcentaje().stripTrailingZeros().toPlainString() + " %)");
        total.setText(PanelCompras.moneda(totales.total()));
    }

    private void confirmar() {
        List<LineaCompra> detalleCompra = new ArrayList<>();
        for (var entrada : lineas().entrySet()) {
            int id = entrada.getKey();
            Borrador borrador = entrada.getValue();
            OfertaCompra oferta = ofertas.get(id);
            BigDecimal precio = null;
            Integer minimo = null;
            if (oferta.estado() == EstadoProducto.PENDIENTE) {
                try {
                    String texto = borrador.precioVenta.trim().replace(',', '.');
                    precio = texto.matches("[0-9]{1,8}(\\.[0-9]{1,2})?") ? new BigDecimal(texto) : null;
                    String stock = borrador.stockMinimo.trim();
                    minimo = stock.matches("[0-9]+") ? Integer.valueOf(stock) : null;
                    Compra.validarCondicionesIniciales(precio, minimo);
                } catch (IllegalArgumentException e) {
                    Fila fila = filas.get(id);
                    JTextField campo = precio == null || precio.signum() <= 0 ? fila.precioVenta() : fila.stockMinimo();
                    campo.requestFocusInWindow();
                    fila.panel().scrollRectToVisible(new Rectangle(0, 0, fila.panel().getWidth(), fila.panel().getHeight()));
                    mostrarMensaje("Completa el precio de venta y el stock mínimo de " + oferta.nombre() + ".", Tema.ERROR);
                    return;
                }
            }
            detalleCompra.add(new LineaCompra(oferta, borrador.cantidad, precio, minimo));
        }
        String ruc = ((Proveedor) proveedor.getSelectedItem()).getRuc();
        IVA consultado = iva;
        ejecutar(() -> dao.confirmar(ruc, consultado, detalleCompra, sesion.getIdPersona()), id -> {
            idCompra = id;
            dispose();
        }, "Confirmando compra…", error -> mostrarMensaje(error, Tema.ERROR), true);
    }

    private <T> void ejecutar(Callable<T> trabajo, Consumer<T> alCompletar, String progreso,
            Consumer<String> alFallar, boolean escritura) {
        ocupado = true;
        enviando = escritura;
        setDefaultCloseOperation(escritura ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        mostrarMensaje(progreso, paleta.textoSecundario());
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return trabajo.call(); }

            @Override protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                ocupado = false;
                enviando = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    resultadoIncierto = escritura;
                    alFallar.accept(escritura ? "La confirmación se interrumpió. Consulta el historial." : "Consulta interrumpida.");
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    if (escritura && causa instanceof IllegalStateException) {
                        cargar("Se actualizaron los datos. Revisa las líneas y los importes antes de confirmar.");
                    } else if (causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException) {
                        alFallar.accept(causa.getMessage());
                    } else {
                        resultadoIncierto = escritura;
                        alFallar.accept(escritura ? "No se pudo confirmar el resultado. Consulta el historial antes de reintentar."
                                : "No se pudieron cargar los datos de la compra.");
                    }
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String texto, Color color) {
        estado.setText(texto);
        estado.setForeground(color);
        estado.setToolTipText(texto);
    }

    private void actualizarControles() {
        boolean habilitado = !ocupado && !resultadoIncierto;
        proveedor.setEnabled(habilitado);
        productos.habilitarCompra(habilitado);
        for (int id : cantidades.keySet()) {
            actualizarCantidad(id);
        }
        for (Fila fila : filas.values()) {
            if (fila.precioVenta() != null) {
                fila.precioVenta().setEnabled(habilitado);
                fila.stockMinimo().setEnabled(habilitado);
            }
        }
        confirmar.setEnabled(habilitado && iva != null && !filas.isEmpty());
        cerrar.setEnabled(!enviando);
    }
}
