package bitybyte.vista.paneles;

import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

public class PanelHistorialCliente extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String PEDIDO = "Pedido online";
    private static final String PRESENCIAL = "Compra presencial";

    private final Sesion sesion;
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JLabel lblMensaje = new JLabel(" ");
    private final JTextArea detalle = new JTextArea();
    private final JComboBox<String> cmbModalidad = new JComboBox<>(new String[]{"Todas las compras", PEDIDO, PRESENCIAL});
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Venta", "Fecha", "Modalidad", "Estado del pedido", "Pago", "Total USD"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) { return false; }

        @Override
        public Class<?> getColumnClass(int columna) {
            return switch (columna) {
                case 0 -> Integer.class;
                case 5 -> BigDecimal.class;
                default -> String.class;
            };
        }
    };
    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private List<VentaHistorica> ventas = List.of();
    private boolean cargando;
    private boolean cargado;

    public PanelHistorialCliente(Sesion sesion) {
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        configurarVista();
    }

    private void configurarVista() {
        JPanel encabezado = new JPanel(new BorderLayout(8, 0));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Mis compras");
        titulo.setFont(Tema.FUENTE_TITULO);
        encabezado.add(titulo, BorderLayout.WEST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(cmbModalidad);
        acciones.add(btnActualizar);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        tabla.setRowSorter(filtros);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.getColumnModel().getColumn(1).setPreferredWidth(115);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(110);
        tabla.getColumnModel().getColumn(3).setPreferredWidth(115);

        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JScrollPane lista = new JScrollPane(tabla);
        JScrollPane factura = new JScrollPane(detalle);
        factura.setBorder(BorderFactory.createTitledBorder("Detalle y factura"));
        JSplitPane division = new JSplitPane(JSplitPane.VERTICAL_SPLIT, lista, factura);
        division.setResizeWeight(0.45);
        add(division, BorderLayout.CENTER);

        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        add(lblMensaje, BorderLayout.SOUTH);
        cmbModalidad.addActionListener(e -> filtrar());
        btnActualizar.addActionListener(e -> cargar());
        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle();
            }
        });
    }

    public void cargar() {
        if (cargando) {
            return;
        }
        cargando = true;
        cargado = false;
        btnActualizar.setEnabled(false);
        cmbModalidad.setEnabled(false);
        mostrarVentas(List.of());
        mensaje("Cargando historial...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<List<VentaHistorica>, Void>() {
            @Override
            protected List<VentaHistorica> doInBackground() throws Exception {
                return new ClienteOnlineDAO().consultarHistorial(sesion.getIdPersona());
            }

            @Override
            protected void done() {
                try {
                    mostrarVentas(get());
                    cargado = true;
                    mostrarCantidad();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta de compras.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mensaje(causa instanceof SecurityException ? causa.getMessage()
                            : "No fue posible cargar el historial. Pulsa Actualizar para reintentar.", Tema.ERROR);
                } finally {
                    cargando = false;
                    btnActualizar.setEnabled(true);
                    cmbModalidad.setEnabled(true);
                }
            }
        }.execute();
    }

    private void mostrarVentas(List<VentaHistorica> datos) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        ventas = datos;
        for (VentaHistorica venta : ventas) {
            Comprobante comprobante = venta.comprobante();
            modelo.addRow(new Object[]{comprobante.venta(), venta.fechaVenta().format(FECHA),
                    venta.esPedido() ? PEDIDO : PRESENCIAL,
                    venta.esPedido() ? venta.estadoPedido() : "—", venta.estadoPago(), comprobante.importes().total()});
        }
        seleccionarPrimera();
    }

    private void filtrar() {
        if (cmbModalidad.getSelectedIndex() == 0) {
            filtros.setRowFilter(null);
        } else {
            String modalidad = (String) cmbModalidad.getSelectedItem();
            filtros.setRowFilter(RowFilter.regexFilter("^" + Pattern.quote(modalidad) + "$", 2));
        }
        seleccionarPrimera();
        if (cargado) {
            mostrarCantidad();
        }
    }

    private void seleccionarPrimera() {
        if (tabla.getRowCount() > 0) {
            tabla.setRowSelectionInterval(0, 0);
        } else {
            detalle.setText("");
        }
    }

    private void mostrarCantidad() {
        int cantidad = tabla.getRowCount();
        mensaje(cantidad == 0 ? "No hay compras para mostrar."
                : (cantidad == 1 ? "1 compra" : cantidad + " compras"), Tema.TEXTO_SECUNDARIO);
    }

    private void mostrarDetalle() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            detalle.setText("");
            return;
        }
        VentaHistorica venta = ventas.get(tabla.convertRowIndexToModel(fila));
        Comprobante comprobante = venta.comprobante();
        StringBuilder texto = new StringBuilder()
                .append("Factura #").append(comprobante.factura()).append(" · Venta #").append(comprobante.venta())
                .append("\nEmitida: ").append(comprobante.fecha().format(FECHA))
                .append("\nModalidad: ").append(venta.esPedido() ? PEDIDO : PRESENCIAL);
        if (venta.esPedido()) {
            texto.append("\nEstado del pedido: ").append(venta.estadoPedido())
                    .append("\nDirección de entrega: ").append(venta.entrega().formatearDireccion());
        }

        texto.append("\nPago: ").append(comprobante.metodo()).append(" · ").append(venta.estadoPago())
                .append("\nMonto cobrado: $").append(comprobante.cobrado().toPlainString());
        if (venta.fechaReembolso() != null) {
            texto.append("\nFecha de reembolso: ").append(venta.fechaReembolso().format(FECHA));
        }

        texto.append("\n\nProductos\n");
        for (Linea linea : comprobante.lineas()) {
            texto.append("#").append(linea.idProducto()).append(" ").append(linea.producto())
                    .append(" · ").append(linea.cantidad()).append(" × $").append(linea.precio().toPlainString())
                    .append(" = $").append(linea.subtotal().toPlainString()).append("\n");
        }
        Importes importes = comprobante.importes();
        texto.append("\nSubtotal: $").append(importes.subtotal().toPlainString())
                .append("\nIVA (").append(comprobante.porcentaje().toPlainString()).append("%): $")
                .append(importes.iva().toPlainString()).append("\nTotal factura: $")
                .append(importes.total().toPlainString());
        detalle.setText(texto.toString());
        detalle.setCaretPosition(0);
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setForeground(color);
        lblMensaje.setText(texto);
    }
}
