package bitybyte.vista.paneles;

import bitybyte.DAO.ProductoDAO;
import bitybyte.DAO.SuministraDAO;
import bitybyte.DAO.SuministraDAO.Oferta;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.paneles.RejillaProductosOfrecidos.Ficha;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class DialogoOfertas extends JDialog {
    private final Sesion sesion;
    private final Proveedor proveedor;
    private final boolean oscuro;
    private final Tema.PaletaAcceso paleta;
    private final SuministraDAO dao = new SuministraDAO();
    private final RejillaProductosOfrecidos rejilla;
    private final JTextField buscar = new JTextField();
    private final JLabel mensaje = new JLabel(" ");
    private final JLabel precioElegido = new JLabel(" ");
    private final JButton actualizar = new BotonVisual("Actualizar");
    private final JButton editar = new BotonDegradado("Editar Precio", false, 18);
    private final JButton agregar = new BotonDegradado("Agregar Producto Ofrecido", true, 18);
    private List<Ficha> fichas = List.of();
    private List<Producto> disponibles = List.of();
    private Map<Integer, Oferta> ofertas = Map.of();
    private Producto seleccionado;
    private boolean ocupado;
    private boolean cargado;
    private boolean modificado;

    private record Datos(List<Ficha> fichas, List<Producto> disponibles, Map<Integer, Oferta> ofertas) {}
    private record OpcionProducto(Producto producto, String texto) {
        @Override public String toString() { return texto; }
    }

    DialogoOfertas(Window ventana, Sesion sesion, Proveedor proveedor, boolean oscuro) {
        super(ventana, "Ofertas del proveedor", ModalityType.APPLICATION_MODAL);
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.proveedor = proveedor;
        this.oscuro = oscuro;
        paleta = Tema.paletaAcceso(oscuro);
        rejilla = new RejillaProductosOfrecidos(oscuro, producto -> {
            seleccionado = producto;
            actualizarControles();
        });
        inicializar();
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(900, pantalla.width), Math.min(625, pantalla.height));
        setMinimumSize(new Dimension(Math.min(620, pantalla.width), Math.min(370, pantalla.height)));
        setLocationRelativeTo(ventana);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
    }

    private void inicializar() {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 22, 17, 22));
        contenido.setBackground(paleta.fondo());
        JPanel encabezado = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gap 7",
                "[grow,fill][]"));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Ofertas del Proveedor");
        titulo.setFont(Tema.fuenteTechnoma(34));
        encabezado.add(titulo);
        encabezado.add(actualizar);
        JLabel nombre = new JLabel(proveedor.getRazonSocial() + (proveedor.estaActivo() ? "" : " (inactivo)"));
        nombre.setFont(Tema.FUENTE_SUBTITULO);
        encabezado.add(nombre, "span 2, growx");
        buscar.putClientProperty("JTextField.placeholderText", "Buscar por nombre…");
        buscar.getAccessibleContext().setAccessibleName("Nombre del producto");
        encabezado.add(buscar, "span 2, growx, h 38!");
        contenido.add(encabezado, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(rejilla, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.getViewport().setBackground(PanelInventario.fondoTarjeta(oscuro));
        PanelInventario.Superficie tarjeta = new PanelInventario.Superficie();
        tarjeta.setLayout(new BorderLayout());
        tarjeta.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 4));
        tarjeta.setBackground(PanelInventario.fondoTarjeta(oscuro));
        tarjeta.add(scroll);
        contenido.add(tarjeta, BorderLayout.CENTER);

        JPanel pie = new JPanel(new MigLayout("insets 0, fillx, wrap 3, gap 9", "[grow,fill][] []"));
        pie.setOpaque(false);
        pie.add(mensaje, "span 3, growx");
        precioElegido.setFont(Tema.FUENTE_NEGRITA);
        pie.add(precioElegido, "wmin 0");
        pie.add(editar, "w 145!, h 48!");
        pie.add(agregar, "w 250!, h 48!");
        contenido.add(pie, BorderLayout.SOUTH);
        PanelInventario.aplicarColores(contenido, paleta, PanelInventario.fondoCampo(oscuro));
        PanelProveedores.alEscribir(buscar, this::filtrar);
        actualizar.addActionListener(e -> cargar("Cargando ofertas…"));
        editar.addActionListener(e -> abrirFormulario(ofertaElegida()));
        agregar.addActionListener(e -> abrirFormulario(null));
        setContentPane(contenido);
        actualizarControles();
    }

    boolean abrir() {
        cargar("Cargando ofertas…");
        setVisible(true);
        return modificado;
    }

    private void cargar(String texto) {
        ejecutar(() -> {
            int empleado = sesion.getIdPersona();
            Map<Integer, Oferta> actuales = dao.listar(empleado).stream()
                    .filter(oferta -> oferta.ruc().equals(proveedor.getRuc()))
                    .collect(Collectors.toMap(Oferta::idProducto, oferta -> oferta));
            List<Producto> productos = new ProductoDAO().listar(empleado);
            List<Ficha> ofrecidos = productos.stream().filter(producto -> actuales.containsKey(producto.getIdProducto()))
                    .map(Ficha::de).toList();
            List<Producto> aptos = productos.stream()
                    .filter(producto -> producto.getEstado() != EstadoProducto.DESCONTINUADO
                            && !actuales.containsKey(producto.getIdProducto()))
                    .toList();
            return new Datos(ofrecidos, aptos, actuales);
        }, datos -> {
            fichas = datos.fichas();
            disponibles = datos.disponibles();
            ofertas = datos.ofertas();
            cargado = true;
            filtrar();
            mensaje.setText(modificado ? "Cambios guardados." : " ");
        }, texto, "No se pudieron cargar las ofertas. Pulsa Actualizar.", false);
    }

    private void filtrar() {
        String texto = buscar.getText().trim().toLowerCase(Locale.ROOT);
        rejilla.mostrar(fichas.stream().filter(ficha -> ficha.producto().getNombre().toLowerCase(Locale.ROOT)
                .contains(texto)).toList(), cargado ? "No hay ofertas para esta búsqueda." : " ");
    }

    private Oferta ofertaElegida() {
        return seleccionado == null ? null : ofertas.get(seleccionado.getIdProducto());
    }

    private void actualizarControles() {
        Oferta oferta = ofertaElegida();
        actualizar.setEnabled(!ocupado);
        editar.setEnabled(!ocupado && cargado && proveedor.estaActivo() && oferta != null
                && seleccionado.getEstado() != EstadoProducto.DESCONTINUADO);
        agregar.setEnabled(!ocupado && cargado && proveedor.estaActivo() && !disponibles.isEmpty());
        precioElegido.setText(oferta == null ? "Selecciona un producto para ver su precio."
                : "Precio ofrecido  " + PanelCompras.moneda(oferta.precio()));
        if (!proveedor.estaActivo()) {
            agregar.setToolTipText("El proveedor debe estar activo para agregar ofertas.");
        } else if (cargado && disponibles.isEmpty()) {
            agregar.setToolTipText("Todos los productos disponibles ya se ofrecen.");
        } else {
            agregar.setToolTipText(null);
        }
    }

    private void abrirFormulario(Oferta anterior) {
        if (ocupado || (anterior == null ? !agregar.isEnabled() : !editar.isEnabled())) {
            return;
        }
        boolean nueva = anterior == null;
        String titulo = nueva ? "Agregar Producto Ofrecido" : "Editar Precio Ofrecido";
        JDialog formulario = new JDialog(this, titulo, ModalityType.APPLICATION_MODAL);
        formulario.setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        formulario.setResizable(false);
        JPanel contenido = new JPanel(new MigLayout("insets 19 22 19 22, fillx, wrap 1, gapy 7", "[grow,fill]"));
        contenido.setBackground(paleta.fondo());
        JLabel encabezado = new JLabel(titulo);
        encabezado.setFont(Tema.fuenteTechnoma(29));
        contenido.add(encabezado, "gapbottom 6");
        JComboBox<OpcionProducto> productos = new JComboBox<>();
        if (nueva) {
            Map<String, Long> nombres = disponibles.stream()
                    .collect(Collectors.groupingBy(producto -> producto.getNombre().toLowerCase(Locale.ROOT),
                            Collectors.counting()));
            for (Producto producto : disponibles) {
                String nombre = producto.getNombre();
                if (nombres.get(nombre.toLowerCase(Locale.ROOT)) > 1) {
                    nombre += " · " + producto.getMarca().getNombre() + " · " + producto.getCategoria().getNombre()
                            + " · #" + producto.getIdProducto();
                }
                productos.addItem(new OpcionProducto(producto, nombre));
            }
            JLabel etiqueta = new JLabel("Nombre del producto");
            etiqueta.setLabelFor(productos);
            contenido.add(etiqueta);
            contenido.add(productos, "w 405!, h 38!");
        } else {
            contenido.add(new JLabel(anterior.producto()));
        }
        JTextField precio = new JTextField(nueva ? "" : anterior.precio().toPlainString(), 12);
        JLabel etiqueta = new JLabel("Precio ofrecido (USD)");
        etiqueta.setLabelFor(precio);
        contenido.add(etiqueta, "gaptop 5");
        contenido.add(precio, "w 148!, h 38!, align left");
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        acciones.setOpaque(false);
        JButton cancelar = new BotonDegradado("Cancelar", false, 18);
        JButton guardar = new BotonDegradado("Guardar", true, 18);
        cancelar.setPreferredSize(new Dimension(119, 46));
        guardar.setPreferredSize(new Dimension(156, 46));
        acciones.add(cancelar);
        acciones.add(guardar);
        contenido.add(acciones, "gaptop 8");
        PanelInventario.aplicarColores(contenido, paleta, PanelInventario.fondoCampo(oscuro));
        cancelar.addActionListener(e -> formulario.dispose());
        guardar.addActionListener(e -> {
            String texto = precio.getText().trim().replace(',', '.');
            if (!texto.matches("[0-9]{1,8}(\\.[0-9]{1,2})?") || new BigDecimal(texto).signum() <= 0) {
                JOptionPane.showMessageDialog(formulario, "Ingresa un precio positivo con hasta dos decimales.",
                        titulo, JOptionPane.WARNING_MESSAGE);
                return;
            }
            int id = nueva ? productos.getItemAt(productos.getSelectedIndex()).producto().getIdProducto() : anterior.idProducto();
            BigDecimal monto = new BigDecimal(texto);
            formulario.dispose();
            ejecutar(() -> {
                dao.guardar(id, proveedor.getRuc(), monto, nueva ? null : anterior.precio(), sesion.getIdPersona());
                return null;
            }, guardado -> {
                modificado = true;
                if (nueva) {
                    buscar.setText("");
                }
                cargar("Oferta guardada. Actualizando…");
            }, "Guardando oferta…", "No se pudo confirmar el guardado. Pulsa Actualizar.", true);
        });
        formulario.setContentPane(contenido);
        formulario.getRootPane().setDefaultButton(guardar);
        formulario.pack();
        formulario.setLocationRelativeTo(this);
        formulario.setVisible(true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar,
                              String texto, String error, boolean escritura) {
        ocupado = true;
        mensaje.setText(texto);
        setDefaultCloseOperation(escritura ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return operacion.call(); }

            @Override protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                ocupado = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje.setText(error);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mensaje.setText(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : error);
                    mensaje.setToolTipText(mensaje.getText());
                    if (!escritura) {
                        cargado = false;
                        fichas = List.of();
                        ofertas = Map.of();
                        filtrar();
                    }
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }
}
