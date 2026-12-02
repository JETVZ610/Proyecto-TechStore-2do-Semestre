package bitybyte.vista.paneles;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaLocalDAO;
import bitybyte.DAO.VentaLocalDAO.Articulo;
import bitybyte.DAO.VentaDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaLocalDAO.DatosVenta;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.ParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

class DialogoVentaLocal extends JDialog {

    private final Sesion sesion;
    private final Persona cliente;
    private final VentaLocalDAO ventaDAO = new VentaLocalDAO();
    private final JComboBox<Articulo> cmbProductos = new JComboBox<>();
    private final JComboBox<Metodo> cmbMetodos = new JComboBox<>();
    private final JSpinner cantidad = new JSpinner(new SpinnerNumberModel(1, 1, Integer.MAX_VALUE, 1));
    private final JButton btnAgregar = new JButton("Agregar o actualizar");
    private final JButton btnRetirar = new JButton("Retirar línea");
    private final JButton btnActualizar = new JButton("Actualizar datos");
    private final JButton btnCancelar = new JButton("Cancelar");
    private final JButton btnConfirmar = new JButton("Confirmar venta");
    private final JLabel lblTotales = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"ID", "Producto", "Cantidad", "Precio unitario", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tabla = new JTable(modelo);
    private final Map<Integer, Linea> lineas = new LinkedHashMap<>();
    private List<Linea> filas = List.of();
    private IVA iva;
    private boolean ocupado;
    private boolean requiereActualizar;
    private Comprobante venta;

    DialogoVentaLocal(Window ventana, Sesion sesion, Persona cliente) {
        super(ventana, "Venta presencial", ModalityType.APPLICATION_MODAL);
        this.sesion = sesion;
        this.cliente = cliente;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configurarVista();
        setSize(Math.min(850, ventana.getWidth()), Math.min(560, ventana.getHeight()));
        setLocationRelativeTo(ventana);
    }

    Comprobante abrir() {
        cargar();
        setVisible(true);
        return venta;
    }

    private void configurarVista() {
        JPanel fondo = new JPanel(new BorderLayout(0, 12));
        fondo.setBackground(Tema.FONDO);
        fondo.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JTextField comprador = new JTextField(cliente.obtenerNombreCompleto() + " · " + cliente.getCedula());
        comprador.setEditable(false);
        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        encabezado.add(comprador, BorderLayout.NORTH);

        JPanel seleccion = new JPanel(new BorderLayout(8, 0));
        seleccion.setOpaque(false);
        seleccion.add(cmbProductos, BorderLayout.CENTER);
        JPanel unidades = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        unidades.setOpaque(false);
        unidades.add(new JLabel("Cantidad"));
        cantidad.setPreferredSize(new Dimension(85, 30));
        unidades.add(cantidad);
        unidades.add(btnAgregar);
        seleccion.add(unidades, BorderLayout.EAST);
        encabezado.add(seleccion, BorderLayout.CENTER);
        fondo.add(encabezado, BorderLayout.NORTH);

        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(190);
        fondo.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel pago = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pago.setOpaque(false);
        pago.add(new JLabel("Método de pago simulado"));
        pago.add(cmbMetodos);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(btnActualizar);
        acciones.add(btnRetirar);
        acciones.add(btnCancelar);
        Tema.aplicarBotonPrincipal(btnConfirmar);
        acciones.add(btnConfirmar);

        JPanel pie = new JPanel();
        pie.setLayout(new BoxLayout(pie, BoxLayout.Y_AXIS));
        pie.setOpaque(false);
        pago.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTotales.setAlignmentX(Component.LEFT_ALIGNMENT);
        lblTotales.setFont(Tema.FUENTE_NEGRITA);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        acciones.setAlignmentX(Component.LEFT_ALIGNMENT);
        pie.add(pago);
        pie.add(lblTotales);
        pie.add(acciones);
        pie.add(lblMensaje);
        fondo.add(pie, BorderLayout.SOUTH);
        setContentPane(fondo);

        cmbProductos.addActionListener(e -> seleccionarProducto());
        cmbMetodos.addActionListener(e -> actualizarControles());
        tabla.getSelectionModel().addListSelectionListener(e -> seleccionarLinea());
        btnAgregar.addActionListener(e -> agregar());
        btnRetirar.addActionListener(e -> retirar());
        btnActualizar.addActionListener(e -> cargar());
        btnCancelar.addActionListener(e -> dispose());
        btnConfirmar.addActionListener(e -> confirmar());
        actualizarControles();
    }

    private void cargar() {
        ejecutar(() -> ventaDAO.preparar(cliente.getIdPersona(), sesion.getIdPersona()), this::mostrarDatos,
                "Cargando productos, métodos de pago e IVA...", "No fue posible cargar los datos de la venta.", false);
    }

    private void mostrarDatos(DatosVenta datos) {
        iva = datos.iva();
        Metodo anterior = (Metodo) cmbMetodos.getSelectedItem();
        cmbMetodos.setModel(new DefaultComboBoxModel<>(datos.metodos().toArray(Metodo[]::new)));
        cmbMetodos.setSelectedIndex(-1);
        if (anterior != null && datos.metodos().contains(anterior)) {
            cmbMetodos.setSelectedItem(anterior);
        }

        Map<Integer, Linea> actualizadas = new LinkedHashMap<>();
        for (Articulo articulo : datos.articulos()) {
            Linea linea = lineas.get(articulo.id());
            if (linea != null && linea.cantidad() <= articulo.stock()) {
                actualizadas.put(articulo.id(), new Linea(articulo.id(), articulo.nombre(),
                        linea.cantidad(), articulo.precio()));
            }
        }
        boolean retiro = actualizadas.size() < lineas.size();
        lineas.clear();
        lineas.putAll(actualizadas);
        cmbProductos.setModel(new DefaultComboBoxModel<>(datos.articulos().toArray(Articulo[]::new)));
        seleccionarProducto();
        requiereActualizar = false;
        mostrarLineas();
        if (retiro) {
            mensaje("Se retiraron las líneas sin stock suficiente. Revisa las cantidades.", Tema.ADVERTENCIA);
        } else if (datos.articulos().isEmpty() || datos.metodos().isEmpty()) {
            mensaje("Para vender se requieren productos con stock y un método de pago.", Tema.ADVERTENCIA);
        } else {
            mensaje("Selecciona los productos y el método de pago.", Tema.TEXTO_SECUNDARIO);
        }
    }

    private void seleccionarProducto() {
        Articulo articulo = (Articulo) cmbProductos.getSelectedItem();
        Linea anterior = articulo == null ? null : lineas.get(articulo.id());
        cantidad.setValue(anterior == null ? 1 : anterior.cantidad());
        actualizarControles();
    }

    private void seleccionarLinea() {
        int indice = tabla.getSelectedRow();
        if (indice >= 0 && indice < filas.size()) {
            Linea linea = filas.get(indice);
            for (int i = 0; i < cmbProductos.getItemCount(); i++) {
                if (cmbProductos.getItemAt(i).id() == linea.idProducto()) {
                    cmbProductos.setSelectedIndex(i);
                    cantidad.setValue(linea.cantidad());
                    break;
                }
            }
        }
        actualizarControles();
    }

    private void agregar() {
        Articulo articulo = (Articulo) cmbProductos.getSelectedItem();
        if (articulo == null) {
            return;
        }
        try {
            cantidad.commitEdit();
            int unidades = (Integer) cantidad.getValue();
            if (unidades > articulo.stock()) {
                mensaje("La cantidad supera el stock disponible del producto.", Tema.ERROR);
                return;
            }
            lineas.put(articulo.id(), new Linea(articulo.id(), articulo.nombre(), unidades, articulo.precio()));
            mostrarLineas();
            mensaje("Línea actualizada.", Tema.TEXTO_SECUNDARIO);
        } catch (ParseException e) {
            mensaje("Ingresa una cantidad entera mayor que cero.", Tema.ERROR);
        }
    }

    private void retirar() {
        int indice = tabla.getSelectedRow();
        if (indice >= 0 && indice < filas.size()) {
            lineas.remove(filas.get(indice).idProducto());
            mostrarLineas();
        }
    }

    private void mostrarLineas() {
        tabla.clearSelection();
        modelo.setRowCount(0);
        filas = List.copyOf(lineas.values());
        for (Linea linea : filas) {
            modelo.addRow(new Object[]{linea.idProducto(), linea.producto(), linea.cantidad(),
                    "$" + linea.precio().toPlainString(), "$" + linea.subtotal().toPlainString()});
        }
        lblTotales.setText(iva == null ? " " : resumen());
        actualizarControles();
    }

    private String resumen() {
        Importes importes = VentaDAO.calcularImportes(filas, iva.porcentaje());
        return "Subtotal $" + importes.subtotal().toPlainString() + "    IVA ("
                + iva.porcentaje().toPlainString() + "%) $" + importes.iva().toPlainString()
                + "    Total $" + importes.total().toPlainString();
    }

    private void confirmar() {
        Metodo metodo = (Metodo) cmbMetodos.getSelectedItem();
        if (metodo == null || filas.isEmpty()) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "¿Confirmar el pago simulado mediante " + metodo.nombre()
                + "?\n" + resumen(), "Confirmar venta", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        List<Linea> detalle = filas;
        IVA tasa = iva;
        ejecutar(() -> ventaDAO.confirmar(cliente.getIdPersona(), sesion.getIdPersona(), detalle, metodo.id(), tasa),
                comprobante -> {
                    venta = comprobante;
                    dispose();
                }, "Registrando venta, pago y factura...",
                "No se pudo confirmar el resultado. Revisa el historial antes de repetir la venta.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String texto,
                              String fallo, boolean guardando) {
        ocupado = true;
        setDefaultCloseOperation(guardando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        actualizarControles();
        mensaje(texto, Tema.TEXTO_SECUNDARIO);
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
                    requiereActualizar = true;
                    mensaje(fallo, Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    requiereActualizar = !guardando || !(causa instanceof IllegalArgumentException);
                    mensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo, Tema.ERROR);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(texto);
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && iva != null && !requiereActualizar;
        boolean hayProducto = cmbProductos.getSelectedItem() != null;
        cmbProductos.setEnabled(disponible && hayProducto);
        cantidad.setEnabled(disponible && hayProducto);
        btnAgregar.setEnabled(disponible && hayProducto);
        cmbMetodos.setEnabled(disponible && cmbMetodos.getItemCount() > 0);
        btnRetirar.setEnabled(!ocupado && tabla.getSelectedRow() >= 0);
        btnActualizar.setEnabled(!ocupado);
        btnCancelar.setEnabled(!ocupado || getDefaultCloseOperation() == DISPOSE_ON_CLOSE);
        btnConfirmar.setEnabled(disponible && !filas.isEmpty() && cmbMetodos.getSelectedItem() != null);
    }
}
