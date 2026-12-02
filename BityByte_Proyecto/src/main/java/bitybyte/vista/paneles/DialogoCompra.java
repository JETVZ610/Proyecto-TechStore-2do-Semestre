package bitybyte.vista.paneles;

import bitybyte.DAO.CompraDAO;
import bitybyte.DAO.CompraDAO.DatosCompra;
import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.CompraDAO.LineaCompra;
import bitybyte.DAO.SuministraDAO.OfertaCompra;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Compra;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

class DialogoCompra extends JDialog {

    private final Sesion sesion;
    private final Proveedor proveedor;
    private final CompraDAO compraDAO = new CompraDAO();
    private final JComboBox<OfertaCompra> cmbProductos = new JComboBox<>();
    private final JButton btnLinea = new JButton("Agregar o editar línea");
    private final JButton btnRetirar = new JButton("Retirar línea");
    private final JButton btnActualizar = new JButton("Actualizar oferta");
    private final JButton btnConfirmar = new JButton("Confirmar compra");
    private final JButton btnCerrar = new JButton("Cerrar");
    private final JLabel lblTotales = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"Producto", "Cantidad", "Precio unitario", "Subtotal"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };
    private final JTable tabla = new JTable(modelo);
    private final Map<Integer, LineaCompra> lineas = new LinkedHashMap<>();
    private List<LineaCompra> filas = List.of();
    private IVA iva;
    private boolean ocupado;
    private boolean requiereActualizar;
    private Integer idCompra;

    DialogoCompra(Window ventana, Sesion sesion, Proveedor proveedor) {
        super(ventana, "Compra de abastecimiento", ModalityType.APPLICATION_MODAL);
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS) || !proveedor.estaActivo()) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado y un proveedor activo.");
        }

        this.sesion = sesion;
        this.proveedor = proveedor;
        configurarVista();
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(Math.min(860, ventana.getWidth()), Math.min(530, ventana.getHeight()));
        setLocationRelativeTo(ventana);
    }

    Integer abrir() {
        cargar();
        setVisible(true);
        return idCompra;
    }

    private void configurarVista() {
        JPanel fondo = new JPanel(new BorderLayout(0, 12));
        fondo.setBackground(Tema.FONDO);
        fondo.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JTextField proveedorActual = new JTextField(proveedor.getRazonSocial() + " · " + proveedor.getRuc());
        proveedorActual.setEditable(false);
        JPanel seleccion = new JPanel(new BorderLayout(8, 0));
        seleccion.setOpaque(false);
        seleccion.add(cmbProductos, BorderLayout.CENTER);
        seleccion.add(btnLinea, BorderLayout.EAST);
        JPanel encabezado = new JPanel(new BorderLayout(0, 8));
        encabezado.setOpaque(false);
        encabezado.add(proveedorActual, BorderLayout.NORTH);
        encabezado.add(seleccion, BorderLayout.SOUTH);
        fondo.add(encabezado, BorderLayout.NORTH);

        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(210);
        fondo.add(new JScrollPane(tabla), BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.setOpaque(false);
        acciones.add(btnRetirar);
        acciones.add(btnActualizar);
        acciones.add(btnCerrar);
        Tema.aplicarBotonPrincipal(btnConfirmar);
        acciones.add(btnConfirmar);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        lblTotales.setFont(Tema.FUENTE_NEGRITA);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblTotales, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.CENTER);
        pie.add(lblMensaje, BorderLayout.SOUTH);
        fondo.add(pie, BorderLayout.SOUTH);
        setContentPane(fondo);

        btnLinea.addActionListener(e -> editarLinea());
        cmbProductos.addActionListener(e -> actualizarControles());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (!e.getValueIsAdjusting() && fila >= 0 && fila < filas.size()) {
                cmbProductos.setSelectedItem(filas.get(fila).oferta());
            }
            actualizarControles();
        });
        btnRetirar.addActionListener(e -> retirarLinea());
        btnActualizar.addActionListener(e -> cargar());
        btnConfirmar.addActionListener(e -> confirmar());
        btnCerrar.addActionListener(e -> dispose());
        actualizarControles();
    }

    private void cargar() {
        ejecutar(() -> compraDAO.preparar(proveedor.getRuc(), sesion.getIdPersona()),
                this::mostrarOferta, "Cargando oferta e IVA...", "No fue posible consultar la oferta o el IVA.", false);
    }

    private void mostrarOferta(DatosCompra datos) {
        iva = datos.iva();
        OfertaCompra seleccionada = (OfertaCompra) cmbProductos.getSelectedItem();
        var opciones = new DefaultComboBoxModel<OfertaCompra>();
        Map<Integer, LineaCompra> actualizadas = new LinkedHashMap<>();
        for (OfertaCompra oferta : datos.ofertas()) {
            opciones.addElement(oferta);
            if (seleccionada != null && seleccionada.idProducto() == oferta.idProducto()) {
                opciones.setSelectedItem(oferta);
            }

            LineaCompra anterior = lineas.get(oferta.idProducto());
            if (anterior != null) {
                boolean siguePendiente = oferta.estado() == EstadoProducto.PENDIENTE
                        && anterior.oferta().estado() == EstadoProducto.PENDIENTE;
                actualizadas.put(oferta.idProducto(), new LineaCompra(oferta, anterior.cantidad(),
                        siguePendiente ? anterior.precioVenta() : null,
                        siguePendiente ? anterior.stockMinimo() : null));
            }
        }

        boolean seRetiraronLineas = actualizadas.size() < lineas.size();
        lineas.clear();
        lineas.putAll(actualizadas);
        cmbProductos.setModel(opciones);
        requiereActualizar = false;
        mostrarLineas();
        String mensaje = seRetiraronLineas ? "Se retiraron los productos que el proveedor ya no puede suministrar."
                : opciones.getSize() == 0 ? "Este proveedor no tiene productos disponibles para abastecimiento."
                : "Selecciona un producto del proveedor para agregarlo a la compra.";
        mostrarMensaje(mensaje, Tema.TEXTO_SECUNDARIO);
    }

    private void editarLinea() {
        OfertaCompra oferta = (OfertaCompra) cmbProductos.getSelectedItem();
        if (oferta == null) {
            return;
        }

        LineaCompra anterior = lineas.get(oferta.idProducto());
        boolean pendiente = oferta.estado() == EstadoProducto.PENDIENTE;
        JSpinner cantidad = new JSpinner(new SpinnerNumberModel(
                anterior == null ? 1 : anterior.cantidad(), 1, Integer.MAX_VALUE, 1));
        JTextField precioVenta = new JTextField(anterior == null || anterior.precioVenta() == null
                ? "" : anterior.precioVenta().toPlainString());
        JTextField stockMinimo = new JTextField(anterior == null || anterior.stockMinimo() == null
                ? "" : anterior.stockMinimo().toString());

        JPanel campos = new JPanel(new GridLayout(0, 2, 8, 6));
        campos.add(new JLabel("Cantidad"));
        campos.add(cantidad);
        if (pendiente) {
            campos.add(new JLabel("Precio de venta inicial (USD)"));
            campos.add(precioVenta);
            campos.add(new JLabel("Stock mínimo inicial"));
            campos.add(stockMinimo);
        }

        while (JOptionPane.showConfirmDialog(this, campos, "Configurar línea de compra",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                cantidad.commitEdit();
                BigDecimal precio = null;
                Integer minimo = null;
                if (pendiente) {
                    String texto = precioVenta.getText().trim().replace(',', '.');
                    if (!texto.matches("[0-9]+(\\.[0-9]{1,2})?")) {
                        throw new IllegalArgumentException("Ingresa un precio de venta con máximo dos decimales.");
                    }
                    precio = new BigDecimal(texto);
                    minimo = Integer.valueOf(stockMinimo.getText().trim());
                    Compra.validarCondicionesIniciales(precio, minimo);
                }

                lineas.put(oferta.idProducto(), new LineaCompra(oferta, (Integer) cantidad.getValue(), precio, minimo));
                mostrarLineas();
                return;
            } catch (ParseException e) {
                mostrarErrorLinea("Ingresa una cantidad entera mayor que cero.");
            } catch (NumberFormatException e) {
                mostrarErrorLinea("Ingresa un stock mínimo entero entre 0 y 2147483647.");
            } catch (IllegalArgumentException e) {
                mostrarErrorLinea(e.getMessage());
            }
        }
    }

    private void mostrarErrorLinea(String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, "Línea de compra", JOptionPane.WARNING_MESSAGE);
    }

    private void retirarLinea() {
        int fila = tabla.getSelectedRow();
        if (fila >= 0 && fila < filas.size()) {
            lineas.remove(filas.get(fila).oferta().idProducto());
            mostrarLineas();
        }
    }

    private void mostrarLineas() {
        tabla.clearSelection();
        modelo.setRowCount(0);
        filas = List.copyOf(lineas.values());
        for (LineaCompra linea : filas) {
            modelo.addRow(new Object[]{linea.oferta().nombre(), linea.cantidad(),
                    moneda(linea.oferta().precio()), moneda(subtotal(linea))});
        }

        lblTotales.setText(iva == null ? " " : resumenTotales());
        actualizarControles();
    }

    private BigDecimal subtotal(LineaCompra linea) {
        return linea.oferta().precio().multiply(BigDecimal.valueOf(linea.cantidad()));
    }

    private String resumenTotales() {
        BigDecimal subtotal = filas.stream().map(this::subtotal)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        Compra.Totales totales = Compra.calcularTotales(subtotal, iva.porcentaje());
        return "Subtotal " + moneda(totales.subtotal()) + "    IVA (" + iva.porcentaje().toPlainString()
                + "%) " + moneda(totales.iva()) + "    Total " + moneda(totales.total());
    }

    private String moneda(BigDecimal valor) {
        return "$" + valor.toPlainString();
    }

    private void confirmar() {
        if (lineas.values().stream().anyMatch(linea -> linea.oferta().estado() == EstadoProducto.PENDIENTE
                && (linea.precioVenta() == null || linea.stockMinimo() == null))) {
            mostrarMensaje("Completa el precio de venta y stock mínimo de los productos pendientes.", Tema.ERROR);
            return;
        }

        if (JOptionPane.showConfirmDialog(this, "¿Confirmar la compra de abastecimiento?\n" + resumenTotales(),
                "Confirmar compra", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        List<LineaCompra> detalle = new ArrayList<>(lineas.values());
        IVA ivaMostrado = iva;
        ejecutar(() -> compraDAO.confirmar(proveedor.getRuc(), ivaMostrado, detalle, sesion.getIdPersona()),
                id -> {
                    idCompra = id;
                    dispose();
                }, "Confirmando compra...", "No se pudo confirmar el resultado. Consulta el historial antes de reintentar.",
                true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String mensaje,
                              String fallo, boolean confirmar) {
        ocupado = true;
        setDefaultCloseOperation(confirmar ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        mostrarMensaje(mensaje, Tema.TEXTO_SECUNDARIO);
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
                    requiereActualizar = true;
                    mostrarMensaje(fallo, Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    requiereActualizar = !confirmar || !(causa instanceof IllegalArgumentException);
                    mostrarMensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo, Tema.ERROR);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setForeground(color);
        lblMensaje.setText(mensaje);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && iva != null && !requiereActualizar;
        cmbProductos.setEnabled(disponible && cmbProductos.getItemCount() > 0);
        btnLinea.setEnabled(disponible && cmbProductos.getSelectedItem() != null);
        btnRetirar.setEnabled(!ocupado && tabla.getSelectedRow() >= 0);
        btnConfirmar.setEnabled(disponible && !lineas.isEmpty());
        btnActualizar.setEnabled(!ocupado);
        btnCerrar.setEnabled(!ocupado || getDefaultCloseOperation() == DISPOSE_ON_CLOSE);
    }
}
