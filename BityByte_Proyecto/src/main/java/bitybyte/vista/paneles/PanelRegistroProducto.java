package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.DAO.MarcaDAO;
import bitybyte.DAO.ProveedorDAO;
import bitybyte.DAO.ProductoDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Categoria;
import bitybyte.modelo.inventario.Marca;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.utilidades.CargadorImagenes.Seleccion;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelRegistroProducto extends JPanel {

    private final Sesion sesion;
    private final Consumer<Producto> alRegistrar;
    private final Runnable alCancelar;
    private final boolean oscuro;

    private final JTextField txtNombre = new JTextField();

    private final JTextArea txtDescripcion =
            new JTextArea(4, 25);

    private final SelectorImagenProducto selectorImagen = new SelectorImagenProducto(null, false, true);

    private final JComboBox<Opcion<Categoria>> cmbCategoria =
            new JComboBox<>();

    private final JComboBox<Opcion<Marca>> cmbMarca =
            new JComboBox<>();

    private final JComboBox<Opcion<Proveedor>> cmbProveedor =
            new JComboBox<>();

    private final JTextField txtPrecioCompra =
            new JTextField(9);

    private final JButton btnAgregar =
            new BotonVisual("Agregar proveedor");

    private final JButton btnRetirar =
            new BotonVisual("Retirar proveedor");

    private final JButton btnGuardar =
            new BotonDegradado("Registrar Producto", true, 20);

    private final JButton btnCancelar =
            new BotonDegradado("Cancelar", false, 20);

    private final JButton btnRecargar =
            new BotonVisual("Actualizar opciones");

    private final JLabel lblMensaje = new JLabel(" ");

    private final Map<String, Double> suministros =
            new LinkedHashMap<>();

    private final DefaultTableModel modelo =
            new DefaultTableModel(
                    new String[]{"RUC", "Proveedor", "Precio ofrecido"},
                    0) {

                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private final JTable tabla = new JTable(modelo);

    private boolean ocupado;
    private boolean guardando;
    private boolean opcionesCargadas;

    private record Opcion<T>(T valor, String texto) {

        @Override
        public String toString() {
            return texto;
        }
    }

    private record DatosFormulario(
            List<Categoria> categorias,
            List<Marca> marcas,
            List<Proveedor> proveedores) {
    }

    public PanelRegistroProducto(
            Sesion sesion,
            boolean oscuro,
            Consumer<Producto> alRegistrar,
            Runnable alCancelar) {

        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)
                || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {

            throw new IllegalArgumentException(
                    "No tiene permisos para registrar productos.");
        }

        this.sesion = sesion;
        this.oscuro = oscuro;
        this.alRegistrar = alRegistrar;
        this.alCancelar = alCancelar;

        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.paletaAcceso(oscuro).fondo());

        inicializarComponentes();
        PanelInventario.aplicarColores(this, Tema.paletaAcceso(oscuro), PanelInventario.fondoCampo(oscuro));
        selectorImagen.aplicarTema(Tema.paletaAcceso(oscuro), PanelInventario.fondoCampo(oscuro));

        btnAgregar.addActionListener(
                e -> agregarProveedor());

        btnRetirar.addActionListener(
                e -> retirarProveedor());

        btnGuardar.addActionListener(
                e -> registrarProducto());

        btnRecargar.addActionListener(
                e -> cargarOpciones());

        btnCancelar.addActionListener(e -> solicitarCancelacion());

        tabla.getSelectionModel().addListSelectionListener(
                e -> actualizarControles());

        actualizarControles();
    }

    private void inicializarComponentes() {

        add(PanelInventario.titulo("Registrar Producto Ofrecido"), BorderLayout.NORTH);

        JPanel formulario = new PanelProveedores.Pagina();

        formulario.setLayout(
                new BoxLayout(formulario, BoxLayout.Y_AXIS));

        formulario.setOpaque(false);

        formulario.add(crearPanelDatos());
        formulario.add(Box.createVerticalStrut(16));
        formulario.add(crearPanelSuministros());

        JScrollPane scroll = new JScrollPane(formulario);

        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Tema.paletaAcceso(oscuro).fondo());

        scroll.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, BorderLayout.CENTER);

        add(crearPanelInferior(), BorderLayout.SOUTH);
    }

    private JPanel crearPanelDatos() {

        JPanel panel = crearTarjeta();

        JLabel titulo = new JLabel("Información del producto");

        titulo.setFont(Tema.FUENTE_SUBTITULO);

        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        txtDescripcion.setFont(Tema.FUENTE_NORMAL);

        JPanel campos = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gapx 18", "[50%,grow,fill][50%,grow,fill]"));
        campos.setOpaque(false);
        JPanel izquierda = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 6", "[grow,fill]"));
        izquierda.setOpaque(false);
        JPanel derecha = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 6", "[grow,fill]"));
        derecha.setOpaque(false);
        agregarCampo(izquierda, "Nombre del Producto", txtNombre);
        agregarCampo(izquierda, "Categoría", cmbCategoria);
        agregarCampo(izquierda, "Marca", cmbMarca);
        agregarCampo(derecha, "Imagen", selectorImagen);
        agregarCampo(derecha, "Descripción Técnica", new JScrollPane(txtDescripcion));
        campos.add(izquierda, "aligny top");
        campos.add(derecha, "aligny top");

        panel.add(titulo, BorderLayout.NORTH);
        panel.add(campos, BorderLayout.CENTER);

        return panel;
    }

    private void agregarCampo(JPanel panel, String texto, JComponent campo) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.fuenteInter(16));
        etiqueta.setLabelFor(campo instanceof JScrollPane scroll ? scroll.getViewport().getView() : campo);
        panel.add(etiqueta);
        panel.add(campo, campo instanceof JTextField || campo instanceof JComboBox<?>
                ? "wmin 0, h 38!, gapbottom 7" : "wmin 0, gapbottom 7");
    }

    private JPanel crearPanelSuministros() {

        JPanel panel = crearTarjeta();

        JLabel titulo = new JLabel(
                "Proveedores y precios ofrecidos");

        titulo.setFont(Tema.FUENTE_SUBTITULO);

        JPanel campos = new JPanel(
                new BorderLayout(10, 0));

        campos.setOpaque(false);

        JPanel precio = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 6, 0));

        precio.setOpaque(false);

        precio.add(new JLabel("Precio USD:"));
        precio.add(txtPrecioCompra);
        precio.add(btnAgregar);

        campos.add(cmbProveedor, BorderLayout.CENTER);
        campos.add(precio, BorderLayout.EAST);

        JPanel contenido = new JPanel(
                new BorderLayout(0, 12));

        contenido.setOpaque(false);

        contenido.add(campos, BorderLayout.NORTH);

        tabla.setRowHeight(36);
        tabla.setFillsViewportHeight(true);
        tabla.setBackground(PanelInventario.fondoTarjeta(oscuro));
        tabla.setForeground(Tema.paletaAcceso(oscuro).texto());
        tabla.setSelectionBackground(Color.decode(oscuro ? "#304A67" : "#DCEAF6"));
        tabla.setSelectionForeground(Tema.paletaAcceso(oscuro).texto());

        tabla.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        tabla.setTableHeader(PanelInventario.encabezadoTabla(tabla, columna -> SwingConstants.LEFT));

        tabla.getColumnModel().getColumn(0)
                .setPreferredWidth(125);

        tabla.getColumnModel().getColumn(1)
                .setPreferredWidth(240);

        JScrollPane scroll = new JScrollPane(tabla);

        scroll.setPreferredSize(new Dimension(0, 140));

        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PanelInventario.fondoTarjeta(oscuro));

        contenido.add(scroll, BorderLayout.CENTER);

        JPanel acciones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 0, 0));

        acciones.setOpaque(false);

        acciones.add(btnRetirar);

        contenido.add(acciones, BorderLayout.SOUTH);

        panel.add(titulo, BorderLayout.NORTH);
        panel.add(contenido, BorderLayout.CENTER);

        return panel;
    }

    private JPanel crearPanelInferior() {

        JPanel panel = new JPanel(
                new BorderLayout(0, 10));

        panel.setOpaque(false);

        JLabel aviso = new JLabel(
                "Estado inicial: Pendiente | Stock: 0");

        aviso.setForeground(Tema.TEXTO_SECUNDARIO);
        aviso.setFont(Tema.FUENTE_PEQUENA);

        JPanel acciones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 8, 0));

        acciones.setOpaque(false);

        acciones.add(btnRecargar);
        btnCancelar.setPreferredSize(new Dimension(124, 50));
        int anchoGuardar = btnGuardar.getFontMetrics(btnGuardar.getFont()).stringWidth("Registrar Producto") + 58;
        btnGuardar.setPreferredSize(new Dimension(anchoGuardar, 54));
        acciones.add(btnCancelar);
        acciones.add(btnGuardar);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);

        panel.add(aviso, BorderLayout.NORTH);
        panel.add(acciones, BorderLayout.CENTER);
        panel.add(lblMensaje, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel crearTarjeta() {

        JPanel panel = new PanelInventario.Superficie();
        panel.setLayout(new BorderLayout(0, 14));
        panel.setBackground(PanelInventario.fondoTarjeta(oscuro));
        panel.setBorder(BorderFactory.createEmptyBorder(16, 18, 18, 18));

        return panel;
    }

    public void cargarOpciones() {

        if (ocupado) {
            return;
        }

        establecerOcupado(true);

        opcionesCargadas = false;

        mostrarInformacion("Cargando opciones...");

        SwingWorker<DatosFormulario, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected DatosFormulario doInBackground()
                            throws Exception {

                        new EmpleadoDAO().verificarPermiso(sesion.getIdPersona(),
                                OperacionEmpleado.GESTIONAR_PRODUCTOS);
                        return new DatosFormulario(
                                new CategoriaDAO().listarActivas(),
                                new MarcaDAO().listarActivas(),
                                new ProveedorDAO().listarActivos()
                        );
                    }

                    @Override
                    protected void done() {

                        try {

                            DatosFormulario datos = get();

                            cmbCategoria.removeAllItems();
                            cmbMarca.removeAllItems();
                            cmbProveedor.removeAllItems();

                            for (Categoria categoria : datos.categorias()) {

                                cmbCategoria.addItem(new Opcion<>(
                                        categoria, categoria.getNombre()));
                            }

                            for (Marca marca : datos.marcas()) {

                                cmbMarca.addItem(new Opcion<>(
                                        marca, marca.getNombre()));
                            }

                            for (Proveedor proveedor : datos.proveedores()) {

                                cmbProveedor.addItem(new Opcion<>(
                                        proveedor,
                                        proveedor.getRazonSocial() +
                                                " - " + proveedor.getRuc()));
                            }

                            opcionesCargadas =
                                    cmbCategoria.getItemCount() > 0
                                            && cmbMarca.getItemCount() > 0
                                            && cmbProveedor.getItemCount() > 0;

                            if (opcionesCargadas) {

                                mostrarInformacion(
                                        "Completa los datos del producto.");

                            } else {

                                mostrarError(
                                        "Se requieren categorías, marcas y proveedores activos.");
                            }

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarError("Carga interrumpida.");

                        } catch (ExecutionException e) {

                            mostrarError(e.getCause() instanceof SecurityException
                                    ? e.getCause().getMessage()
                                    : "No se pudieron cargar las opciones.");

                        } finally {

                            establecerOcupado(false);
                        }
                    }
                };

        worker.execute();
    }

    private void agregarProveedor() {

        if (ocupado || !opcionesCargadas) {
            return;
        }

        int indice = cmbProveedor.getSelectedIndex();

        if (indice < 0) {

            mostrarError("Selecciona un proveedor.");
            return;
        }

        Proveedor proveedor =
                cmbProveedor.getItemAt(indice).valor();

        if (suministros.containsKey(proveedor.getRuc())) {

            mostrarError("El proveedor ya está asociado.");
            return;
        }

        try {

            String texto = txtPrecioCompra.getText()
                    .trim().replace(',', '.');

            if (!texto.matches("[0-9]+(\\.[0-9]{1,2})?")) {

                throw new IllegalArgumentException();
            }

            BigDecimal precio = new BigDecimal(texto);

            if (precio.signum() <= 0
                    || precio.compareTo(
                    new BigDecimal("99999999.99")) > 0) {

                throw new IllegalArgumentException();
            }

            suministros.put(
                    proveedor.getRuc(),
                    precio.doubleValue());

            modelo.addRow(new Object[]{
                    proveedor.getRuc(),
                    proveedor.getRazonSocial(),
                    String.format(
                            Locale.US, "$%.2f",
                            precio.doubleValue())
            });

            txtPrecioCompra.setText("");

            mostrarInformacion("Proveedor asociado.");

            actualizarControles();

        } catch (IllegalArgumentException e) {

            mostrarError(
                    "Ingresa un precio positivo con máximo dos decimales.");
        }
    }

    private void retirarProveedor() {

        int fila = tabla.getSelectedRow();

        if (fila < 0 || ocupado) {
            return;
        }

        int indice = tabla.convertRowIndexToModel(fila);

        String ruc = (String) modelo.getValueAt(indice, 0);

        suministros.remove(ruc);

        modelo.removeRow(indice);

        mostrarInformacion("Proveedor retirado.");

        actualizarControles();
    }

    private void registrarProducto() {

        if (ocupado || !opcionesCargadas) {
            return;
        }

        String nombre = txtNombre.getText().trim();

        String descripcion = txtDescripcion.getText().trim();

        if (selectorImagen.estaCargando()) {
            mostrarError("Espera a que termine de cargar la imagen.");
            return;
        }
        Seleccion imagen = selectorImagen.getSeleccion();

        if (nombre.isBlank() || nombre.length() > 150) {

            mostrarError(
                    "Ingresa un nombre de máximo 150 caracteres.");
            return;
        }

        if (descripcion.isBlank()
                || descripcion.length() > 500) {

            mostrarError(
                    "Ingresa una descripción de máximo 500 caracteres.");
            return;
        }

        if (imagen == null) {
            mostrarError("Selecciona una imagen del producto.");
            return;
        }

        if (cmbCategoria.getSelectedIndex() < 0
                || cmbMarca.getSelectedIndex() < 0) {

            mostrarError("Selecciona una categoría y una marca.");
            return;
        }

        if (suministros.isEmpty()) {

            mostrarError(
                    "Debes asociar al menos un proveedor.");
            return;
        }

        int idCategoria = cmbCategoria.getItemAt(
                cmbCategoria.getSelectedIndex()
        ).valor().getIdCategoria();

        int idMarca = cmbMarca.getItemAt(
                cmbMarca.getSelectedIndex()
        ).valor().getIdMarca();

        Map<String, Double> precios =
                new LinkedHashMap<>(suministros);

        guardando = true;

        establecerOcupado(true);

        mostrarInformacion("Registrando producto...");

        SwingWorker<Producto, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected Producto doInBackground()
                            throws Exception {

                        return new ProductoDAO().insertar(
                                nombre,
                                descripcion,
                                imagen,
                                idCategoria,
                                idMarca,
                                precios,
                                sesion.getIdPersona()
                        );
                    }

                    @Override
                    protected void done() {

                        Producto producto = null;

                        try {

                            producto = get();

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarError(
                                    "No se pudo confirmar el registro.");

                        } catch (ExecutionException e) {

                            Throwable causa = e.getCause();

                            if (causa instanceof IllegalArgumentException
                                    || causa instanceof SecurityException) {

                                mostrarError(causa.getMessage());

                            } else if (causa instanceof IOException) {

                                mostrarError("No se pudo guardar la imagen en la carpeta del proyecto.");

                            } else {

                                mostrarError(
                                        "No se pudo confirmar el registro. "
                                                + "Verifica el inventario antes de reintentar.");
                            }

                        } finally {

                            guardando = false;

                            establecerOcupado(false);
                        }

                        if (producto != null) {

                            alRegistrar.accept(producto);
                        }
                    }
                };

        worker.execute();
    }

    void solicitarCancelacion() {
        if (guardando) {
            return;
        }

        int respuesta = JOptionPane.showConfirmDialog(this,
                "¿Deseas cancelar el registro del producto?", "Cancelar registro",
                JOptionPane.YES_NO_OPTION);
        if (respuesta == JOptionPane.YES_OPTION) {
            alCancelar.run();
        }
    }

    private void establecerOcupado(boolean ocupado) {

        this.ocupado = ocupado;

        btnGuardar.setText(
                guardando
                        ? "Registrando..."
                        : "Registrar Producto");

        setCursor(Cursor.getPredefinedCursor(
                ocupado
                        ? Cursor.WAIT_CURSOR
                        : Cursor.DEFAULT_CURSOR));

        actualizarControles();
    }

    private void actualizarControles() {

        boolean disponible = !ocupado && opcionesCargadas;

        txtNombre.setEnabled(!ocupado);
        txtDescripcion.setEnabled(!ocupado);
        selectorImagen.habilitarSeleccion(!ocupado);

        cmbCategoria.setEnabled(disponible);
        cmbMarca.setEnabled(disponible);
        cmbProveedor.setEnabled(disponible);

        txtPrecioCompra.setEnabled(disponible);

        btnAgregar.setEnabled(disponible);

        tabla.setEnabled(!ocupado);

        btnRetirar.setEnabled(
                !ocupado && tabla.getSelectedRow() >= 0);

        btnGuardar.setEnabled(disponible);

        btnCancelar.setEnabled(!ocupado);
        btnRecargar.setEnabled(!ocupado);
    }

    private void mostrarError(String mensaje) {

        lblMensaje.setForeground(Tema.ERROR);
        lblMensaje.setText(mensaje);
    }

    private void mostrarInformacion(String mensaje) {

        lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO);
        lblMensaje.setText(mensaje);
    }
}
