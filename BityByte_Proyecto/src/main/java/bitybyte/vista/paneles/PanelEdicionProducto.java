package bitybyte.vista.paneles;

import bitybyte.DAO.CategoriaDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.DAO.MarcaDAO;
import bitybyte.DAO.ProductoDAO;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Categoria;
import bitybyte.modelo.inventario.Marca;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.CargadorImagenes.Seleccion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ExecutionException;

class PanelEdicionProducto extends JPanel {

    private final Sesion sesion;
    private final Producto producto;
    private final JTextField txtNombre = new JTextField(30);
    private final JTextArea txtDescripcion = new JTextArea(3, 30);
    private final SelectorImagenProducto selectorImagen;
    private final JComboBox<Opcion> cmbCategoria = new JComboBox<>();
    private final JComboBox<Opcion> cmbMarca = new JComboBox<>();
    private final JTextField txtPrecio = new JTextField();
    private final JTextField txtMinimo = new JTextField();
    private final JCheckBox chkDescontinuar = new JCheckBox("Descontinuar producto");
    private final JButton btnGuardar = new BotonDegradado("Guardar Cambios", true, 24);
    private final JButton btnCancelar = new BotonDegradado("Cancelar", false, 24);
    private final JButton btnVolver = new BotonVisual("← Volver a Inventario");
    private final JPanel fondo = new FormularioDesplazable();
    private final JPanel tarjeta = new PanelInventario.Superficie();
    private final JScrollPane desplazamiento = new JScrollPane(fondo);
    private final Runnable alCancelar;
    private final Runnable alGuardar;
    private final boolean desdeProveedores;
    private boolean guardando;

    private record Opcion(int id, String nombre) {
        @Override
        public String toString() { return nombre; }
    }

    private record Clasificaciones(List<Categoria> categorias, List<Marca> marcas) {}

    PanelEdicionProducto(Sesion sesion, Producto producto, boolean oscuro, Runnable alCancelar, Runnable alGuardar) {
        this(sesion, producto, oscuro, false, alCancelar, alGuardar);
    }

    PanelEdicionProducto(Sesion sesion, Producto producto, boolean oscuro, boolean desdeProveedores,
                         Runnable alCancelar, Runnable alGuardar) {
        super(new BorderLayout());
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.producto = producto;
        this.desdeProveedores = desdeProveedores;
        if (desdeProveedores && (producto.getEstado() != EstadoProducto.PENDIENTE
                || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES))) {
            throw new IllegalArgumentException("Se requiere autorización y un producto pendiente.");
        }
        this.alCancelar = alCancelar;
        this.alGuardar = alGuardar;
        selectorImagen = new SelectorImagenProducto(producto.getImagenProducto(), false, true);
        inicializarFormulario();
        aplicarTema(oscuro);
    }

    private void inicializarFormulario() {
        txtNombre.setText(producto.getNombre());
        txtDescripcion.setText(producto.getDescripcionTecnica());
        txtDescripcion.setLineWrap(true);
        txtDescripcion.setWrapStyleWord(true);
        if (producto.getPrecioVenta() != null) {
            txtPrecio.setText(BigDecimal.valueOf(producto.getPrecioVenta()).toPlainString());
        }
        if (producto.getStockMinimo() != null) {
            txtMinimo.setText(producto.getStockMinimo().toString());
        }
        txtPrecio.setEditable(producto.estaActivo());
        txtMinimo.setEditable(producto.estaActivo());

        JPanel campos = new JPanel(new MigLayout("insets 0, fillx, wrap 2, gapx 28",
                "[50%,grow,fill][50%,grow,fill]"));
        campos.setOpaque(false);
        JPanel izquierda = columna();
        JPanel derecha = columna();
        agregarCampo(izquierda, "Nombre del Producto", txtNombre);
        agregarCampo(izquierda, "Categoría", cmbCategoria);
        agregarCampo(izquierda, "Marca", cmbMarca);
        if (!desdeProveedores) {
            agregarCampo(izquierda, "Precio de venta", txtPrecio);
            agregarCampo(izquierda, "Stock mínimo", txtMinimo);
            chkDescontinuar.setOpaque(false);
            if (producto.getEstado() != EstadoProducto.DESCONTINUADO) {
                izquierda.add(chkDescontinuar, "gapbottom 6");
            } else {
                izquierda.add(new JLabel("Descontinuado"));
            }
        }
        agregarCampo(derecha, "Imagen", selectorImagen);
        JScrollPane descripcion = new JScrollPane(txtDescripcion);
        descripcion.setPreferredSize(new Dimension(100, 102));
        agregarCampo(derecha, "Descripción Técnica", descripcion);
        campos.add(izquierda, "aligny top");
        campos.add(derecha, "aligny top");

        btnVolver.setContentAreaFilled(false);
        btnVolver.setHorizontalAlignment(SwingConstants.LEFT);
        btnVolver.setFont(Tema.fuenteInter(17));
        btnVolver.addActionListener(e -> alCancelar.run());
        JPanel acciones = new JPanel(new MigLayout("insets 0, align right, gap 14", "[grow,push][] []"));
        acciones.setOpaque(false);
        acciones.add(Box.createHorizontalGlue());
        btnGuardar.setEnabled(false);
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> alCancelar.run());
        acciones.add(btnCancelar, "w 170!, h 55!");
        acciones.add(btnGuardar, "w 245!, h 55!");

        tarjeta.setLayout(new BorderLayout(0, 15));
        tarjeta.setBorder(BorderFactory.createEmptyBorder(13, 22, 20, 22));
        JPanel volver = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        volver.setOpaque(false);
        volver.add(btnVolver);
        if (!desdeProveedores) {
            tarjeta.add(volver, BorderLayout.NORTH);
        }
        tarjeta.add(campos, BorderLayout.CENTER);
        tarjeta.add(acciones, BorderLayout.SOUTH);

        JPanel pagina = new JPanel(new BorderLayout(0, 13));
        pagina.setOpaque(false);
        pagina.setBorder(BorderFactory.createEmptyBorder(20, 30, 22, 30));
        pagina.add(PanelInventario.titulo(desdeProveedores ? "Editar Producto Ofrecido" : "Editar Producto", 28),
                BorderLayout.NORTH);
        pagina.add(tarjeta, BorderLayout.CENTER);
        fondo.add(pagina, BorderLayout.NORTH);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.getVerticalScrollBar().setUnitIncrement(22);
        desplazamiento.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        add(desplazamiento);
    }

    private JPanel columna() {
        JPanel columna = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 5", "[grow,fill]"));
        columna.setOpaque(false);
        return columna;
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        JLabel texto = new JLabel(etiqueta);
        texto.setFont(Tema.fuenteInter(17));
        texto.setLabelFor(campo instanceof JScrollPane ? txtDescripcion : campo);
        panel.add(texto);
        if (campo instanceof JTextField || campo instanceof JComboBox<?>) {
            panel.add(campo, "wmin 0, h 38!, gapbottom 8");
        } else {
            panel.add(campo, "wmin 0, gapbottom 8");
        }
    }

    void cargarClasificaciones() {
        cmbCategoria.addItem(new Opcion(producto.getCategoria().getIdCategoria(), producto.getCategoria().getNombre()));
        cmbMarca.addItem(new Opcion(producto.getMarca().getIdMarca(), producto.getMarca().getNombre()));
        cmbCategoria.setEnabled(false);
        cmbMarca.setEnabled(false);
        new SwingWorker<Clasificaciones, Void>() {
            @Override
            protected Clasificaciones doInBackground() throws Exception {
                new EmpleadoDAO().verificarPermiso(sesion.getIdPersona(),
                        OperacionEmpleado.GESTIONAR_PRODUCTOS);
                return new Clasificaciones(new CategoriaDAO().listarActivas(),
                        new MarcaDAO().listarActivas());
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    Clasificaciones datos = get();
                    cmbCategoria.removeAllItems();
                    cmbMarca.removeAllItems();
                    for (Categoria categoria : datos.categorias()) {
                        cmbCategoria.addItem(new Opcion(categoria.getIdCategoria(), categoria.getNombre()));
                    }
                    for (Marca marca : datos.marcas()) {
                        cmbMarca.addItem(new Opcion(marca.getIdMarca(), marca.getNombre()));
                    }
                    seleccionarActual(cmbCategoria, producto.getCategoria().getIdCategoria(),
                            producto.getCategoria().getNombre());
                    seleccionarActual(cmbMarca, producto.getMarca().getIdMarca(),
                            producto.getMarca().getNombre());
                    cmbCategoria.setEnabled(true);
                    cmbMarca.setEnabled(true);
                    btnGuardar.setEnabled(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError("Se interrumpió la carga de la ficha.");
                } catch (ExecutionException e) {
                    mostrarFallo(e, "No se pudieron cargar las categorías y marcas.");
                }
            }
        }.execute();
    }

    void aplicarTema(boolean oscuro) {
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        Color campo = PanelInventario.fondoCampo(oscuro);
        PanelInventario.aplicarColores(this, paleta, campo);
        fondo.setBackground(paleta.fondo());
        desplazamiento.getViewport().setBackground(paleta.fondo());
        tarjeta.setBackground(PanelInventario.fondoTarjeta(oscuro));
        btnVolver.setForeground(paleta.textoSecundario());
        selectorImagen.aplicarTema(paleta, campo);
        repaint();
    }

    private void seleccionarActual(JComboBox<Opcion> combo, int id, String nombre) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).id() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        Opcion actual = new Opcion(id, nombre + " (inactiva)");
        combo.addItem(actual);
        combo.setSelectedItem(actual);
    }

    private void guardar() {
        if (selectorImagen.estaCargando()) {
            mostrarError("Espera a que termine de cargar la imagen.");
            return;
        }

        String nombre = txtNombre.getText().trim();
        String descripcion = txtDescripcion.getText().trim();
        Seleccion imagen = selectorImagen.getSeleccion();
        boolean quitarImagen = selectorImagen.quitaImagen();
        int categoria = cmbCategoria.getItemAt(cmbCategoria.getSelectedIndex()).id();
        int marca = cmbMarca.getItemAt(cmbMarca.getSelectedIndex()).id();
        BigDecimal precio;
        Integer minimo;
        try {
            String textoPrecio = txtPrecio.getText().trim().replace(',', '.');
            if (producto.estaActivo() && !textoPrecio.matches("[0-9]+(\\.[0-9]{1,2})?")) {
                mostrarError("Ingresa un precio de venta positivo con máximo dos decimales.");
                return;
            }
            precio = producto.estaActivo() ? new BigDecimal(textoPrecio) : null;
            minimo = producto.estaActivo() ? Integer.valueOf(txtMinimo.getText().trim()) : null;
        } catch (NumberFormatException e) {
            mostrarError("Ingresa un stock mínimo entero entre 0 y 2147483647.");
            return;
        }

        boolean descontinuar = chkDescontinuar.isSelected();
        if (descontinuar && JOptionPane.showConfirmDialog(this,
                "¿Descontinuar " + producto.getNombre() + " y guardar los cambios?\n"
                        + "Se conservará su historial y quedará fuera de nuevas ventas y compras.",
                "Descontinuar producto", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        establecerGuardando(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                ProductoDAO dao = new ProductoDAO();
                if (desdeProveedores) {
                    dao.actualizarPendiente(producto, nombre, descripcion, imagen,
                            quitarImagen, categoria, marca, sesion.getIdPersona());
                } else {
                    dao.actualizarDatos(producto, nombre, descripcion, imagen,
                            quitarImagen, categoria, marca, precio, minimo, descontinuar, sesion.getIdPersona());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    establecerGuardando(false);
                    alGuardar.run();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    establecerGuardando(false);
                    mostrarError("Se interrumpió la confirmación. Comprueba el listado.");
                } catch (ExecutionException e) {
                    establecerGuardando(false);
                    mostrarFallo(e, "No se pudo confirmar el cambio. Actualiza el listado antes de reintentar.");
                }
            }
        }.execute();
    }

    private void establecerGuardando(boolean guardando) {
        this.guardando = guardando;
        txtNombre.setEditable(!guardando);
        txtDescripcion.setEditable(!guardando);
        selectorImagen.habilitarSeleccion(!guardando);
        txtPrecio.setEditable(!guardando && producto.estaActivo());
        txtMinimo.setEditable(!guardando && producto.estaActivo());
        cmbCategoria.setEnabled(!guardando);
        cmbMarca.setEnabled(!guardando);
        chkDescontinuar.setEnabled(!guardando);
        btnCancelar.setEnabled(!guardando);
        btnVolver.setEnabled(!guardando);
        btnGuardar.setEnabled(!guardando);
        btnGuardar.setText(guardando ? "Guardando..." : "Guardar Cambios");
    }

    boolean estaGuardando() {
        return guardando;
    }

    private void mostrarFallo(ExecutionException e, String mensaje) {
        Throwable causa = e.getCause();
        if (causa instanceof IOException) {
            mostrarError("No se pudo guardar la imagen en la carpeta del proyecto.");
            return;
        }
        mostrarError(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                || causa instanceof SecurityException ? causa.getMessage() : mensaje);
    }

    private void mostrarError(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Editar producto", JOptionPane.WARNING_MESSAGE);
    }

    private static class FormularioDesplazable extends JPanel implements Scrollable {
        FormularioDesplazable() {
            super(new BorderLayout());
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int eje, int direccion) { return 22; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int eje, int direccion) {
            return Math.max(22, visible.height - 22);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
