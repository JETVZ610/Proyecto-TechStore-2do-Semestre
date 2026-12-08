package bitybyte.vista.paneles;

import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.PedidoDAO.ResumenPedido;
import bitybyte.enums.EstadoPedido;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.utilidades.FacturaPDF.Datos;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelPedidos extends JPanel {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private final Sesion sesion;
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final JTextField txtBuscar = new JTextField();
    private final JComboBox<String> cmbEstado = new JComboBox<>();
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnDetalle = new JButton("Ver detalle");
    private final JButton btnAvanzar = new JButton("Avanzar estado");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"Pedido", "Fecha", "Cliente", "Cédula", "Estado"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };
    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private List<ResumenPedido> pedidos = List.of();
    private boolean ocupado;
    private boolean guardando;

    public PanelPedidos(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PEDIDOS)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }
        this.sesion = sesion;
        setLayout(new BorderLayout(0, 12));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        configurarVista();
        actualizarControles();
    }

    private void configurarVista() {
        JLabel titulo = new JLabel("Gestión de pedidos");
        titulo.setFont(Tema.FUENTE_TITULO);
        JPanel encabezado = new JPanel(new BorderLayout(8, 8));
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por pedido, cliente o cédula...");
        encabezado.add(txtBuscar, BorderLayout.CENTER);
        cmbEstado.addItem("Todos los estados");
        for (EstadoPedido estado : EstadoPedido.values()) {
            cmbEstado.addItem(estado.getEtiqueta());
        }
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        acciones.add(cmbEstado);
        acciones.add(btnActualizar);
        encabezado.add(acciones, BorderLayout.EAST);
        add(encabezado, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(38);
        tabla.setRowSorter(filtros);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getColumnModel().getColumn(2).setPreferredWidth(175);
        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(8, 0));
        pie.setOpaque(false);
        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controles.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnAvanzar);
        controles.add(btnDetalle);
        controles.add(btnAvanzar);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(controles, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });
        cmbEstado.addActionListener(e -> filtrar());
        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargar());
        btnAvanzar.addActionListener(e -> avanzar());
        btnDetalle.addActionListener(e -> consultarDetalle());
    }

    public void aplicarEstado(EstadoPedido estado) {
        txtBuscar.setText("");
        if (estado == null) {
            cmbEstado.setSelectedIndex(0);
        } else {
            cmbEstado.setSelectedItem(estado.getEtiqueta());
        }
    }

    public void cargar() {
        ResumenPedido pedido = seleccionado();
        cargar(pedido == null ? 0 : pedido.id(), null, Tema.TEXTO_SECUNDARIO);
    }

    private void cargar(int pedidoSeleccionado, String resultado, Color color) {
        if (ocupado) {
            return;
        }
        mostrarMensaje("Cargando pedidos...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> pedidoDAO.listarParaGestion(sesion.getIdPersona()), lista -> {
            mostrarPedidos(lista, pedidoSeleccionado);
            mostrarMensaje(resultado != null ? resultado
                    : lista.isEmpty() ? "Aún no hay pedidos registrados."
                    : "Selecciona un pedido para consultar su detalle.", color);
        }, error -> {
            mostrarPedidos(List.of(), 0);
            mostrarError(resultado != null ? resultado + " Pulsa Actualizar para recargar." : error);
        }, "No fue posible cargar los pedidos.", false);
    }

    private void mostrarPedidos(List<ResumenPedido> lista, int pedidoSeleccionado) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        pedidos = lista;
        int indice = -1;
        for (ResumenPedido pedido : lista) {
            if (pedido.id() == pedidoSeleccionado) {
                indice = modelo.getRowCount();
            }
            modelo.addRow(new Object[]{pedido.id(), pedido.fecha().format(FECHA), pedido.cliente(),
                    pedido.cedula(), pedido.estado().getEtiqueta()});
        }
        if (indice >= 0) {
            int fila = tabla.convertRowIndexToView(indice);
            if (fila >= 0) {
                tabla.setRowSelectionInterval(fila, fila);
            }
        }
    }

    private void filtrar() {
        List<RowFilter<DefaultTableModel, Integer>> condiciones = new ArrayList<>();
        String busqueda = txtBuscar.getText().trim();
        if (!busqueda.isEmpty()) {
            condiciones.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(busqueda), 0, 2, 3));
        }
        if (cmbEstado.getSelectedIndex() > 0) {
            String estado = (String) cmbEstado.getSelectedItem();
            condiciones.add(RowFilter.regexFilter("^" + Pattern.quote(estado) + "$", 4));
        }
        filtros.setRowFilter(condiciones.isEmpty() ? null : RowFilter.andFilter(condiciones));
    }

    private ResumenPedido seleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        return pedidos.get(tabla.convertRowIndexToModel(fila));
    }

    private void consultarDetalle() {
        ResumenPedido pedido = seleccionado();
        if (pedido == null) {
            return;
        }
        mostrarMensaje("Cargando detalle...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> pedidoDAO.consultarParaGestion(pedido.id(), sesion.getIdPersona()), detalle -> {
            JTextArea ficha = new JTextArea("Cliente: " + pedido.cliente() + " · " + pedido.cedula()
                    + "\n\n" + DetalleComprobante.formatear(detalle), 18, 48);
            ficha.setLineWrap(true);
            ficha.setWrapStyleWord(true);
            ficha.setEditable(false);
            ficha.setCaretPosition(0);
            mostrarMensaje("Detalle del pedido #" + pedido.id() + ".", Tema.TEXTO_SECUNDARIO);
            JPanel contenido = new JPanel(new BorderLayout(0, 8));
            contenido.add(new JScrollPane(ficha), BorderLayout.CENTER);
            JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            acciones.add(ExportarFactura.crearBoton(() -> Datos.desdeVenta(detalle)));
            contenido.add(acciones, BorderLayout.SOUTH);
            JOptionPane.showMessageDialog(this, contenido,
                    "Detalle del pedido #" + pedido.id(), JOptionPane.INFORMATION_MESSAGE);
        }, this::mostrarError, "No fue posible consultar el detalle del pedido.", false);
    }

    private void avanzar() {
        ResumenPedido pedido = seleccionado();
        EstadoPedido siguiente = pedido == null ? null : pedido.estado().siguienteEntrega();
        if (siguiente == null) {
            return;
        }
        if (JOptionPane.showConfirmDialog(this,
                "¿Cambiar el pedido #" + pedido.id() + " a «" + siguiente.getEtiqueta() + "»?",
                "Avanzar estado", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        mostrarMensaje("Guardando estado...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            pedidoDAO.avanzarEstado(pedido.id(), pedido.estado(), sesion.getIdPersona());
            return null;
        }, resultado -> cargar(pedido.id(), "Pedido #" + pedido.id() + " · " + siguiente.getEtiqueta(), Tema.EXITO),
                error -> cargar(pedido.id(), error, Tema.ERROR),
                "No se pudo confirmar el cambio. Revisa el estado actual antes de reintentar.", true);
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar,
                              Consumer<String> alFallar, String fallo, boolean escritura) {
        ocupado = true;
        guardando = escritura;
        actualizarControles();
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                ocupado = false;
                guardando = false;
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    alFallar.accept(fallo);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    alFallar.accept(causa instanceof SecurityException || causa instanceof IllegalArgumentException
                            || causa instanceof IllegalStateException ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarError(String mensaje) {
        mostrarMensaje(mensaje, Tema.ERROR);
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        ResumenPedido pedido = seleccionado();
        EstadoPedido siguiente = pedido == null ? null : pedido.estado().siguienteEntrega();
        btnActualizar.setEnabled(!ocupado);
        btnDetalle.setEnabled(!ocupado && pedido != null);
        btnAvanzar.setEnabled(!ocupado && siguiente != null);
        btnAvanzar.setText(siguiente == null ? "Avanzar estado" : "Marcar " + siguiente.getEtiqueta());
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
