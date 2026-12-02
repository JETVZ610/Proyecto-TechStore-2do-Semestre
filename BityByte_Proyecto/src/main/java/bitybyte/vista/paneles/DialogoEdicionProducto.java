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

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ExecutionException;

class DialogoEdicionProducto extends JDialog {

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
    private final JButton btnGuardar = new JButton("Guardar cambios");
    private final JButton btnCancelar = new JButton("Cancelar");
    private boolean guardado;

    private record Opcion(int id, String nombre) {
        @Override
        public String toString() { return nombre; }
    }

    private record Clasificaciones(List<Categoria> categorias, List<Marca> marcas) {}

    DialogoEdicionProducto(Window ventana, Sesion sesion, Producto producto) {
        super(ventana, "Editar producto #" + producto.getIdProducto(), ModalityType.APPLICATION_MODAL);
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.producto = producto;
        selectorImagen = new SelectorImagenProducto(producto.getImagenProducto());

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        inicializarFormulario();
        pack();
        setLocationRelativeTo(ventana);
    }

    private void inicializarFormulario() {
        JPanel campos = new JPanel(new GridBagLayout());
        campos.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));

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

        agregarCampo(campos, "Nombre", txtNombre);
        agregarCampo(campos, "Descripción técnica", new JScrollPane(txtDescripcion));
        agregarCampo(campos, "Imagen", selectorImagen);
        agregarCampo(campos, "Categoría", cmbCategoria);
        agregarCampo(campos, "Marca", cmbMarca);
        agregarCampo(campos, "Precio de venta", txtPrecio);
        agregarCampo(campos, "Stock mínimo", txtMinimo);
        agregarCampo(campos, "Stock actual", new JLabel(String.valueOf(producto.getStock())));
        if (producto.getEstado() != EstadoProducto.DESCONTINUADO) {
            JPanel estado = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            estado.add(new JLabel(producto.estaActivo() ? "Activo" : "Pendiente"));
            estado.add(chkDescontinuar);
            agregarCampo(campos, "Estado", estado);
        } else {
            agregarCampo(campos, "Estado", new JLabel("Descontinuado"));
        }

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        Tema.aplicarBotonPrincipal(btnGuardar);
        btnGuardar.setEnabled(false);
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
        acciones.add(btnCancelar);
        acciones.add(btnGuardar);

        add(campos, BorderLayout.CENTER);
        add(acciones, BorderLayout.SOUTH);
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = panel.getComponentCount() / 2;
        posicion.gridx = 0;
        posicion.anchor = GridBagConstraints.WEST;
        posicion.insets = new Insets(3, 4, 3, 4);
        panel.add(new JLabel(etiqueta), posicion);
        posicion.gridx = 1;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, posicion);
    }

    boolean editar() {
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
                    btnGuardar.setEnabled(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError("Se interrumpió la carga de la ficha.");
                } catch (ExecutionException e) {
                    mostrarFallo(e, "No se pudieron cargar las categorías y marcas.");
                }
            }
        }.execute();
        setVisible(true);
        return guardado;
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
                new ProductoDAO().actualizarDatos(producto, nombre, descripcion, imagen,
                        categoria, marca, precio, minimo, descontinuar, sesion.getIdPersona());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    guardado = true;
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError("Se interrumpió la confirmación. Comprueba el inventario.");
                } catch (ExecutionException e) {
                    mostrarFallo(e, "No se pudo confirmar el cambio. Actualiza el inventario antes de reintentar.");
                } finally {
                    establecerGuardando(false);
                }
            }
        }.execute();
    }

    private void establecerGuardando(boolean guardando) {
        setDefaultCloseOperation(guardando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        txtNombre.setEditable(!guardando);
        txtDescripcion.setEditable(!guardando);
        selectorImagen.habilitarSeleccion(!guardando);
        txtPrecio.setEditable(!guardando && producto.estaActivo());
        txtMinimo.setEditable(!guardando && producto.estaActivo());
        cmbCategoria.setEnabled(!guardando);
        cmbMarca.setEnabled(!guardando);
        chkDescontinuar.setEnabled(!guardando);
        btnCancelar.setEnabled(!guardando);
        btnGuardar.setEnabled(!guardando);
        btnGuardar.setText(guardando ? "Guardando..." : "Guardar cambios");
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
}
