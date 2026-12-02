package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.PedidoDAO;
import bitybyte.DAO.PedidoDAO.DatosPedido;
import bitybyte.DAO.VentaDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.concurrent.ExecutionException;

class DialogoConfirmarPedido extends JDialog {

    private final Sesion sesion;
    private final PedidoDAO pedidoDAO = new PedidoDAO();
    private final JCheckBox usarPrincipal = new JCheckBox("Usar mi dirección principal", true);
    private final JTextArea principal = new JTextArea(3, 20);
    private final JComboBox<OpcionCiudad> ciudades = new JComboBox<>();
    private final JTextField calle = new JTextField(20);
    private final JTextField secundaria = new JTextField(20);
    private final JTextField referencia = new JTextField(20);
    private final JComboBox<Metodo> metodos = new JComboBox<>();
    private final JButton confirmar = new JButton("Confirmar pedido");
    private final JButton cancelar = new JButton("Volver al carrito");
    private final JLabel lblTotales = new JLabel(" ");
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Producto", "Cantidad", "Precio unitario", "Subtotal"}, 0) {
        @Override
        public boolean isCellEditable(int fila, int columna) {
            return false;
        }
    };
    private DatosPedido datos;
    private Comprobante comprobante;
    private Direccion destinoConfirmado;
    private boolean ocupado;

    private record OpcionCiudad(Ciudad ciudad) {
        @Override
        public String toString() {
            return ciudad.getNombreCiudad() + ", " + ciudad.getProvincia();
        }
    }

    DialogoConfirmarPedido(Window ventana, Sesion sesion) {
        super(ventana, "Confirmar pedido", ModalityType.APPLICATION_MODAL);
        if (sesion == null || !sesion.esClienteOnline()) {
            throw new IllegalArgumentException("Se requiere una sesión de cliente online.");
        }
        this.sesion = sesion;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        configurarVista();
        setSize(Math.min(920, ventana.getWidth()), Math.min(570, ventana.getHeight()));
        setLocationRelativeTo(ventana);
    }

    Comprobante abrir() {
        cargar();
        setVisible(true);
        return comprobante;
    }

    Direccion getDestinoConfirmado() {
        return destinoConfirmado;
    }

    private void configurarVista() {
        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        contenido.setBackground(Tema.FONDO);
        JTable tabla = new JTable(modelo);
        tabla.setRowHeight(32);
        tabla.setFillsViewportHeight(true);
        tabla.getColumnModel().getColumn(0).setPreferredWidth(155);
        contenido.add(new JScrollPane(tabla), BorderLayout.CENTER);
        contenido.add(crearPanelEntrega(), BorderLayout.EAST);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(confirmar);
        acciones.add(cancelar);
        acciones.add(confirmar);

        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        lblTotales.setFont(Tema.FUENTE_NEGRITA);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblTotales, BorderLayout.NORTH);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(acciones, BorderLayout.SOUTH);
        contenido.add(pie, BorderLayout.SOUTH);
        setContentPane(contenido);

        usarPrincipal.addActionListener(e -> actualizarControles());
        metodos.addActionListener(e -> actualizarControles());
        confirmar.addActionListener(e -> confirmar());
        cancelar.addActionListener(e -> dispose());
        actualizarControles();
    }

    private JScrollPane crearPanelEntrega() {
        JPanel campos = new JPanel();
        campos.setLayout(new BoxLayout(campos, BoxLayout.Y_AXIS));
        campos.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 4));

        usarPrincipal.setAlignmentX(Component.LEFT_ALIGNMENT);
        campos.add(usarPrincipal);
        principal.setEditable(false);
        principal.setLineWrap(true);
        principal.setWrapStyleWord(true);
        principal.setAlignmentX(Component.LEFT_ALIGNMENT);
        campos.add(principal);
        agregarCampo(campos, "Ciudad de entrega", ciudades);
        agregarCampo(campos, "Calle principal", calle);
        agregarCampo(campos, "Calle secundaria (opcional)", secundaria);
        agregarCampo(campos, "Referencia (opcional)", referencia);
        agregarCampo(campos, "Método de pago simulado", metodos);
        JScrollPane scroll = new JScrollPane(campos);
        scroll.setPreferredSize(new Dimension(310, 320));
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private void agregarCampo(JPanel panel, String texto, JComponent campo) {
        JLabel titulo = new JLabel(texto);
        titulo.setLabelFor(campo);
        titulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setAlignmentX(Component.LEFT_ALIGNMENT);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, campo.getPreferredSize().height));
        panel.add(Box.createVerticalStrut(6));
        panel.add(titulo);
        panel.add(campo);
    }

    private void cargar() {
        ocupado = true;
        actualizarControles();
        mensaje("Consultando carrito y datos del pedido...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<DatosPedido, Void>() {
            private List<Ciudad> catalogo;

            @Override
            protected DatosPedido doInBackground() throws Exception {
                DatosPedido pedido = pedidoDAO.preparar(sesion.getIdPersona(), sesion.getIdCarrito());
                catalogo = new CiudadDAO().listar();
                return pedido;
            }

            @Override
            protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                ocupado = false;
                try {
                    mostrarDatos(get(), catalogo);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mensaje("Se interrumpió la consulta. Vuelve al carrito.", Tema.ERROR);
                } catch (ExecutionException e) {
                    mostrarFallo(e, "No fue posible consultar los datos del pedido.");
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarDatos(DatosPedido pedido, List<Ciudad> catalogo) {
        datos = pedido;
        for (Linea linea : pedido.lineas()) {
            modelo.addRow(new Object[]{linea.producto(), linea.cantidad(),
                    "$" + linea.precio().toPlainString(), "$" + linea.subtotal().toPlainString()});
        }
        principal.setText(pedido.direccionPrincipal().formatearDireccion());
        principal.setCaretPosition(0);
        for (Ciudad ciudad : catalogo) {
            ciudades.addItem(new OpcionCiudad(ciudad));
        }
        ciudades.setSelectedIndex(-1);
        metodos.setModel(new DefaultComboBoxModel<>(pedido.metodos().toArray(Metodo[]::new)));
        metodos.setSelectedIndex(-1);
        Importes importes = VentaDAO.calcularImportes(pedido.lineas(), pedido.iva().porcentaje());
        lblTotales.setText("Subtotal $" + importes.subtotal().toPlainString() + "    IVA ("
                + pedido.iva().porcentaje().toPlainString() + "%) $" + importes.iva().toPlainString()
                + "    Total $" + importes.total().toPlainString());
        mensaje(pedido.metodos().isEmpty() ? "No hay métodos de pago disponibles."
                : "Revisa la dirección, las cantidades y los importes.", Tema.TEXTO_SECUNDARIO);
    }

    private void confirmar() {
        Metodo metodo = (Metodo) metodos.getSelectedItem();
        if (datos == null || metodo == null || ocupado) {
            return;
        }
        Direccion direccion;
        try {
            direccion = direccionElegida();
        } catch (IllegalArgumentException e) {
            mensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        JTextArea revision = new JTextArea("Entrega: " + direccion.formatearDireccion()
                + "\nMétodo de pago simulado: " + metodo.nombre() + "\n" + lblTotales.getText(), 7, 43);
        revision.setEditable(false);
        revision.setLineWrap(true);
        revision.setWrapStyleWord(true);
        if (JOptionPane.showConfirmDialog(this, new JScrollPane(revision), "Confirmar pago y pedido",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        DatosPedido revisados = datos;
        ocupado = true;
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        actualizarControles();
        mensaje("Guardando pedido, pago y factura...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Comprobante, Void>() {
            @Override
            protected Comprobante doInBackground() throws Exception {
                return pedidoDAO.confirmar(sesion.getIdPersona(), sesion.getIdCarrito(),
                        revisados.lineas(), metodo.id(), revisados.iva(), direccion);
            }

            @Override
            protected void done() {
                ocupado = false;
                setDefaultCloseOperation(DISPOSE_ON_CLOSE);
                try {
                    comprobante = get();
                    destinoConfirmado = direccion;
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    datos = null;
                    mensaje("No se pudo confirmar el resultado. Vuelve al carrito y actualízalo.", Tema.ERROR);
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof IllegalArgumentException)) {
                        datos = null;
                    }
                    mostrarFallo(e, "No se pudo confirmar el resultado. Vuelve al carrito y actualízalo.");
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private Direccion direccionElegida() {
        if (usarPrincipal.isSelected()) {
            return datos.direccionPrincipal();
        }

        OpcionCiudad opcion = (OpcionCiudad) ciudades.getSelectedItem();
        return new Direccion(opcion == null ? null : opcion.ciudad(), calle.getText().trim(),
                secundaria.getText().trim(), referencia.getText().trim());
    }

    private void actualizarControles() {
        boolean disponible = !ocupado && datos != null;
        boolean alternativa = disponible && !usarPrincipal.isSelected();
        usarPrincipal.setEnabled(disponible);
        ciudades.setEnabled(alternativa);
        calle.setEnabled(alternativa);
        secundaria.setEnabled(alternativa);
        referencia.setEnabled(alternativa);
        metodos.setEnabled(disponible && metodos.getItemCount() > 0);
        confirmar.setEnabled(disponible && metodos.getSelectedItem() != null);
        cancelar.setEnabled(!ocupado || getDefaultCloseOperation() == DISPOSE_ON_CLOSE);
    }

    private void mostrarFallo(ExecutionException e, String defecto) {
        Throwable causa = e.getCause();
        mensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                || causa instanceof SecurityException ? causa.getMessage() : defecto, Tema.ERROR);
    }

    private void mensaje(String texto, Color color) {
        lblMensaje.setText(texto);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(texto);
    }
}
