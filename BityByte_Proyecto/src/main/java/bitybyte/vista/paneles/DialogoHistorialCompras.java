package bitybyte.vista.paneles;

import bitybyte.DAO.CompraDAO;
import bitybyte.DAO.CompraDAO.CompraRegistrada;
import bitybyte.DAO.CompraDAO.Movimiento;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Compra;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;

class DialogoHistorialCompras extends JDialog {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Sesion sesion;
    private final Proveedor proveedor;
    private final DefaultTableModel resumen = modelo("Compra", "Fecha", "Empleado", "Total USD");
    private final DefaultTableModel detalles =
            modelo("ID producto", "Producto", "Cantidad", "Precio unitario USD", "Subtotal USD");
    private final JTable tablaCompras = new JTable(resumen);
    private final JLabel lblTotales = new JLabel(" ");
    private final JButton btnActualizar = new JButton("Actualizar");
    private List<CompraRegistrada> compras = List.of();

    DialogoHistorialCompras(Window ventana, Sesion sesion, Proveedor proveedor) {
        super(ventana, "Historial de compras", ModalityType.APPLICATION_MODAL);
        if (!sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        this.proveedor = proveedor;

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configurarVista();
        setSize(Math.min(860, ventana.getWidth()), Math.min(560, ventana.getHeight()));
        setLocationRelativeTo(ventana);
    }

    void abrir() {
        cargar();
        setVisible(true);
    }

    private void configurarVista() {
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        contenido.setBackground(Tema.FONDO);
        JTextField identidad = new JTextField(proveedor.getRazonSocial() + " · " + proveedor.getRuc());
        identidad.setEditable(false);
        JPanel encabezado = new JPanel(new BorderLayout(8, 0));
        encabezado.setOpaque(false);
        encabezado.add(identidad, BorderLayout.CENTER);
        encabezado.add(btnActualizar, BorderLayout.EAST);

        tablaCompras.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaCompras.setRowHeight(30);
        JTable tablaDetalles = new JTable(detalles);
        tablaDetalles.setRowHeight(30);
        tablaDetalles.getColumnModel().getColumn(1).setPreferredWidth(180);
        JSplitPane tablas = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(tablaCompras), new JScrollPane(tablaDetalles));
        tablas.setResizeWeight(0.5);

        lblTotales.setFont(Tema.FUENTE_NEGRITA);
        contenido.add(encabezado, BorderLayout.NORTH);
        contenido.add(tablas, BorderLayout.CENTER);
        contenido.add(lblTotales, BorderLayout.SOUTH);
        setContentPane(contenido);

        btnActualizar.addActionListener(e -> cargar());
        tablaCompras.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });
    }

    private void cargar() {
        btnActualizar.setEnabled(false);
        tablaCompras.clearSelection();
        resumen.setRowCount(0);
        compras = List.of();
        mostrarMensaje("Cargando historial...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<List<CompraRegistrada>, Void>() {
            @Override
            protected List<CompraRegistrada> doInBackground() throws Exception {
                return new CompraDAO().listarHistorial(proveedor.getRuc(), sesion.getIdPersona());
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    compras = get();
                    for (CompraRegistrada compra : compras) {
                        resumen.addRow(new Object[]{compra.id(), compra.fecha().format(FORMATO_FECHA),
                                compra.empleado(), compra.totales().total().toPlainString()});
                    }
                    if (compras.isEmpty()) {
                        mostrarMensaje("Este proveedor aún no tiene compras registradas.", Tema.TEXTO_SECUNDARIO);
                    } else {
                        tablaCompras.setRowSelectionInterval(0, 0);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarMensaje("Se interrumpió la consulta del historial.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mostrarMensaje(causa instanceof SecurityException ? causa.getMessage()
                            : "No fue posible cargar el historial.", Tema.ERROR);
                } finally {
                    btnActualizar.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrarDetalle() {
        detalles.setRowCount(0);
        int fila = tablaCompras.getSelectedRow();
        if (fila < 0 || fila >= compras.size()) {
            mostrarMensaje("Selecciona una compra para consultar sus líneas.", Tema.TEXTO_SECUNDARIO);
            return;
        }

        CompraRegistrada compra = compras.get(fila);
        for (Movimiento detalle : compra.detalles()) {
            detalles.addRow(new Object[]{detalle.idProducto(), detalle.producto(), detalle.cantidad(),
                    detalle.precioUnitario().toPlainString(), detalle.subtotal().toPlainString()});
        }
        Compra.Totales totales = compra.totales();
        mostrarMensaje("Subtotal $" + totales.subtotal().toPlainString() + "    IVA ("
                + compra.porcentajeIVA().toPlainString() + "%) $" + totales.iva().toPlainString()
                + "    Total $" + totales.total().toPlainString(), Tema.TEXTO_PRINCIPAL);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblTotales.setText(mensaje);
        lblTotales.setForeground(color);
    }

    private static DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) {
                return false;
            }
        };
    }
}
