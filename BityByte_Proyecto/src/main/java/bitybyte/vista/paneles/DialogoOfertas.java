package bitybyte.vista.paneles;

import bitybyte.DAO.ProductoDAO;
import bitybyte.DAO.ProveedorDAO;
import bitybyte.DAO.SuministraDAO;
import bitybyte.DAO.SuministraDAO.Oferta;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.modelo.inventario.Producto;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

class DialogoOfertas extends JDialog {

    private final Sesion sesion;
    private final SuministraDAO suministraDAO = new SuministraDAO();
    private final JComboBox<Opcion<Producto>> cmbProducto = new JComboBox<>();
    private final JComboBox<Opcion<Proveedor>> cmbProveedor = new JComboBox<>();
    private final JTextField txtPrecio = new JTextField(10);
    private final JButton btnGuardar = new JButton("Guardar oferta");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"ID", "Producto", "Proveedor", "RUC", "Estado del proveedor",
                    "Estado del producto", "Precio USD"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private List<Oferta> ofertas = List.of();
    private boolean ocupado;
    private boolean cargado;

    private record Opcion<T>(T valor, String texto) {
        @Override
        public String toString() {
            return texto;
        }
    }

    private record Datos(List<Producto> productos, List<Proveedor> proveedores, List<Oferta> ofertas) {}

    DialogoOfertas(Window ventana, Sesion sesion) {
        super(ventana, "Ofertas de proveedores", ModalityType.APPLICATION_MODAL);
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        inicializarComponentes();
        setSize(900, 470);
        setLocationRelativeTo(ventana);
    }

    private void inicializarComponentes() {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(Tema.FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JPanel selectores = new JPanel(new GridLayout(2, 2, 10, 4));
        selectores.setOpaque(false);
        selectores.add(new JLabel("Producto"));
        selectores.add(new JLabel("Proveedor"));
        selectores.add(cmbProducto);
        selectores.add(cmbProveedor);

        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(38);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(170);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(175);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(new JLabel("Precio ofrecido (USD)"));
        acciones.add(txtPrecio);
        Tema.aplicarBotonPrincipal(btnGuardar);
        acciones.add(btnGuardar);
        acciones.add(btnActualizar);

        JPanel pie = new JPanel(new BorderLayout(0, 8));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(acciones, BorderLayout.NORTH);
        pie.add(lblMensaje, BorderLayout.SOUTH);

        contenido.add(selectores, BorderLayout.NORTH);
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        setContentPane(contenido);

        cmbProducto.addActionListener(e -> mostrarOfertas());
        cmbProveedor.addActionListener(e -> mostrarOfertas());
        btnActualizar.addActionListener(e -> cargar());
        btnGuardar.addActionListener(e -> guardar());
        actualizarControles();
    }

    void abrir() {
        cargar();
        setVisible(true);
    }

    private void cargar() {
        Producto productoAnterior = productoSeleccionado();
        Proveedor proveedorAnterior = proveedorSeleccionado();
        ejecutar(() -> {
            int responsable = sesion.getIdPersona();
            return new Datos(new ProductoDAO().listar(responsable),
                    new ProveedorDAO().listar(responsable), suministraDAO.listar(responsable));
        }, datos -> {
            cargado = false;
            cmbProducto.removeAllItems();
            cmbProducto.addItem(new Opcion<>(null, "Todos los productos"));
            for (Producto producto : datos.productos()) {
                cmbProducto.addItem(new Opcion<>(producto, "#" + producto.getIdProducto() + " · "
                        + producto.getNombre() + " · " + producto.getMarca().getNombre()
                        + " · " + producto.getCategoria().getNombre()));
                if (productoAnterior != null && productoAnterior.getIdProducto() == producto.getIdProducto()) {
                    cmbProducto.setSelectedIndex(cmbProducto.getItemCount() - 1);
                }
            }

            cmbProveedor.removeAllItems();
            cmbProveedor.addItem(new Opcion<>(null, "Todos los proveedores"));
            for (Proveedor proveedor : datos.proveedores()) {
                cmbProveedor.addItem(new Opcion<>(proveedor, proveedor.getRazonSocial() + " · "
                        + proveedor.getRuc() + (proveedor.estaActivo() ? "" : " (inactivo)")));
                if (proveedorAnterior != null && proveedorAnterior.getRuc().equals(proveedor.getRuc())) {
                    cmbProveedor.setSelectedIndex(cmbProveedor.getItemCount() - 1);
                }
            }
            ofertas = datos.ofertas();
            cargado = true;
            mostrarOfertas();
        }, "Cargando ofertas...", "No fue posible consultar las ofertas.", false);
    }

    private void mostrarOfertas() {
        if (!cargado) {
            return;
        }

        Producto producto = productoSeleccionado();
        Proveedor proveedor = proveedorSeleccionado();
        modelo.setRowCount(0);
        txtPrecio.setText("");

        for (Oferta oferta : ofertas) {
            if ((producto != null && producto.getIdProducto() != oferta.idProducto())
                    || (proveedor != null && !proveedor.getRuc().equals(oferta.ruc()))) {
                continue;
            }

            modelo.addRow(new Object[]{oferta.idProducto(), oferta.producto(), oferta.proveedor(),
                    oferta.ruc(), oferta.proveedorActivo() ? "Activo" : "Inactivo",
                    oferta.estadoProducto(), oferta.precio().toPlainString()});
            if (producto != null && proveedor != null) {
                txtPrecio.setText(oferta.precio().toPlainString());
            }
        }
        lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO);
        lblMensaje.setText(modelo.getRowCount() + " ofertas. Selecciona un producto para comparar precios.");
        actualizarControles();
    }

    private Producto productoSeleccionado() {
        int indice = cmbProducto.getSelectedIndex();
        return indice <= 0 ? null : cmbProducto.getItemAt(indice).valor();
    }

    private Proveedor proveedorSeleccionado() {
        int indice = cmbProveedor.getSelectedIndex();
        return indice <= 0 ? null : cmbProveedor.getItemAt(indice).valor();
    }

    private void guardar() {
        Producto producto = productoSeleccionado();
        Proveedor proveedor = proveedorSeleccionado();
        if (ocupado || !puedeGuardar(producto, proveedor)) {
            return;
        }

        String texto = txtPrecio.getText().trim().replace(',', '.');
        if (!texto.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            mostrarError("Ingresa un precio positivo con máximo dos decimales.");
            return;
        }
        BigDecimal precio = new BigDecimal(texto);

        ejecutar(() -> {
            suministraDAO.guardar(producto.getIdProducto(), proveedor.getRuc(), precio, sesion.getIdPersona());
            return null;
        }, resultado -> cargarTrasGuardado(), "Guardando oferta...",
                "No se pudo confirmar el guardado. Actualiza antes de reintentar.", true);
    }

    private void cargarTrasGuardado() {
        ejecutar(() -> suministraDAO.listar(sesion.getIdPersona()), lista -> {
            ofertas = lista;
            mostrarOfertas();
            lblMensaje.setForeground(Tema.EXITO);
            lblMensaje.setText("Oferta guardada.");
        }, "Oferta guardada. Actualizando...", "La oferta se guardó. Pulsa Actualizar para consultar.", false);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String mensaje,
                              String fallo, boolean escritura) {
        ocupado = true;
        setDefaultCloseOperation(escritura ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        lblMensaje.setForeground(Tema.TEXTO_SECUNDARIO);
        lblMensaje.setText(mensaje);
        actualizarControles();

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }

                ocupado = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    if (!escritura || causa instanceof SecurityException) {
                        cargado = false;
                        modelo.setRowCount(0);
                    }
                    mostrarError(causa instanceof IllegalArgumentException || causa instanceof SecurityException
                            ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarError(String mensaje) {
        lblMensaje.setForeground(Tema.ERROR);
        lblMensaje.setText(mensaje);
    }

    private boolean puedeGuardar(Producto producto, Proveedor proveedor) {
        return producto != null && producto.getEstado() != EstadoProducto.DESCONTINUADO
                && proveedor != null && proveedor.estaActivo();
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && cargado;
        boolean editable = disponible && puedeGuardar(productoSeleccionado(), proveedorSeleccionado());
        cmbProducto.setEnabled(disponible);
        cmbProveedor.setEnabled(disponible);
        txtPrecio.setEnabled(editable);
        btnGuardar.setEnabled(editable);
        btnActualizar.setEnabled(!ocupado);
    }
}
