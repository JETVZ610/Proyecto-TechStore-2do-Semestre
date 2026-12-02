package bitybyte.vista.paneles;

import bitybyte.DAO.ProveedorDAO;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Proveedor;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class PanelProveedores extends JPanel {

    private final Sesion sesion;
    private final ProveedorDAO proveedorDAO = new ProveedorDAO();
    private final JButton btnRegistrar = new JButton("Registrar proveedor");
    private final JButton btnRegistrarProducto = new JButton("Registrar producto ofrecido");
    private final JButton btnOfertas = new JButton("Ofertas");
    private final JButton btnActualizar = new JButton("Actualizar");
    private final JButton btnDetalle = new JButton("Ver detalle");
    private final JButton btnEditar = new JButton("Editar");
    private final JButton btnEstado = new JButton("Cambiar estado");
    private final JButton btnComprar = new JButton("Comprar");
    private final JButton btnHistorial = new JButton("Historial de compras");
    private final JTextField txtBuscar = new JTextField();
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modelo =
            new DefaultTableModel(new String[]{"RUC", "Razón social", "Correo", "Estado"}, 0) {
                @Override
                public boolean isCellEditable(int fila, int columna) {
                    return false;
                }
            };

    private final JTable tabla = new JTable(modelo);
    private final TableRowSorter<DefaultTableModel> filtros = new TableRowSorter<>(modelo);
    private List<Proveedor> proveedores = List.of();
    private boolean ocupado;
    private boolean guardando;
    private boolean cargaCorrecta;

    public PanelProveedores(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PROVEEDORES)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        inicializarComponentes();
        actualizarControles();
    }

    private void inicializarComponentes() {
        JPanel encabezado = new JPanel(new BorderLayout(10, 12));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel("Gestión de proveedores");
        titulo.setFont(Tema.FUENTE_TITULO);
        encabezado.add(titulo, BorderLayout.NORTH);

        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar por RUC o razón social...");

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        acciones.setOpaque(false);
        Tema.aplicarBotonPrincipal(btnRegistrar);
        acciones.add(btnRegistrar);
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_PRODUCTOS)) {
            acciones.add(btnRegistrarProducto);
        }
        encabezado.add(acciones, BorderLayout.CENTER);
        JPanel busqueda = new JPanel(new BorderLayout(8, 0));
        busqueda.setOpaque(false);
        busqueda.add(txtBuscar, BorderLayout.CENTER);
        JPanel consultas = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        consultas.setOpaque(false);
        consultas.add(btnActualizar);
        consultas.add(btnOfertas);
        busqueda.add(consultas, BorderLayout.EAST);
        JPanel superior = new JPanel(new BorderLayout(0, 8));
        superior.setOpaque(false);
        superior.add(encabezado, BorderLayout.NORTH);
        superior.add(busqueda, BorderLayout.CENTER);
        add(superior, BorderLayout.NORTH);

        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(40);
        tabla.setFillsViewportHeight(true);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setRowSorter(filtros);

        JScrollPane scroll = new JScrollPane(tabla);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        JPanel accionesFila = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        accionesFila.setOpaque(false);
        accionesFila.add(btnDetalle);
        accionesFila.add(btnEditar);
        accionesFila.add(btnEstado);
        if (sesion.puedeRealizar(OperacionEmpleado.GESTIONAR_COMPRAS)) {
            accionesFila.add(btnHistorial);
            Tema.aplicarBotonPrincipal(btnComprar);
            accionesFila.add(btnComprar);
        }
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(accionesFila, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void removeUpdate(DocumentEvent e) { filtrar(); }
            @Override
            public void changedUpdate(DocumentEvent e) { filtrar(); }
        });

        tabla.getSelectionModel().addListSelectionListener(e -> actualizarControles());
        btnActualizar.addActionListener(e -> cargarProveedores());
        btnRegistrar.addActionListener(e -> abrirFormulario(null));
        btnRegistrarProducto.addActionListener(e -> abrirRegistroProducto());
        btnOfertas.addActionListener(e -> new DialogoOfertas(
                SwingUtilities.getWindowAncestor(this), sesion).abrir());
        btnDetalle.addActionListener(e -> mostrarDetalle());
        btnEditar.addActionListener(e -> {
            Proveedor proveedor = obtenerSeleccionado();
            if (proveedor != null) {
                abrirFormulario(proveedor);
            }
        });
        btnEstado.addActionListener(e -> cambiarEstado());
        btnComprar.addActionListener(e -> abrirCompra());
        btnHistorial.addActionListener(e -> abrirHistorialCompras());
    }

    public void cargarProveedores() {
        cargarProveedores("Selecciona un proveedor para consultarlo o editarlo.", Tema.TEXTO_SECUNDARIO);
    }

    private void cargarProveedores(String mensaje, Color color) {
        if (ocupado) {
            return;
        }

        mostrarMensaje("Cargando proveedores...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> proveedorDAO.listar(sesion.getIdPersona()), lista -> {
            mostrarProveedores(lista);
            cargaCorrecta = true;
            mostrarMensaje(mensaje, color);
        }, error -> {
            cargaCorrecta = false;
            mostrarProveedores(List.of());
            mostrarMensaje(error, Tema.ERROR);
        }, Tema.EXITO.equals(color)
                ? mensaje + " Pulsa Actualizar para recargar el listado."
                : "No fue posible cargar los proveedores. Pulsa Actualizar para reintentar.", false);
    }

    private void mostrarProveedores(List<Proveedor> lista) {
        tabla.clearSelection();
        modelo.setRowCount(0);
        proveedores = lista;
        for (Proveedor proveedor : proveedores) {
            modelo.addRow(new Object[]{proveedor.getRuc(), proveedor.getRazonSocial(),
                    proveedor.getCorreo(), proveedor.estaActivo() ? "Activo" : "Inactivo"});
        }
    }

    private void filtrar() {
        String texto = txtBuscar.getText().trim();
        filtros.setRowFilter(texto.isEmpty() ? null
                : RowFilter.regexFilter("(?iu)" + Pattern.quote(texto), 0, 1));
    }

    private Proveedor obtenerSeleccionado() {
        int fila = tabla.getSelectedRow();
        if (fila < 0) {
            return null;
        }
        int indice = tabla.convertRowIndexToModel(fila);
        return indice < proveedores.size() ? proveedores.get(indice) : null;
    }

    private void mostrarDetalle() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor == null) {
            return;
        }

        JTextArea detalle = new JTextArea("RUC: " + proveedor.getRuc()
                + "\nRazón social: " + proveedor.getRazonSocial()
                + "\nCorreo electrónico: " + proveedor.getCorreo()
                + "\nDirección: " + proveedor.getDireccion()
                + "\nEstado: " + (proveedor.estaActivo() ? "Activo" : "Inactivo")
                + "\n\nTeléfonos de contacto\n" + String.join("\n", proveedor.getTelefonos()), 10, 36);
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(detalle), "Detalle del proveedor",
                JOptionPane.PLAIN_MESSAGE);
    }

    private void abrirCompra() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor == null || !proveedor.estaActivo()) {
            return;
        }
        Integer idCompra = new DialogoCompra(
                SwingUtilities.getWindowAncestor(this), sesion, proveedor).abrir();
        if (idCompra != null) {
            mostrarMensaje("Compra #" + idCompra + " confirmada.", Tema.EXITO);
        }
    }

    private void abrirHistorialCompras() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor != null) {
            new DialogoHistorialCompras(SwingUtilities.getWindowAncestor(this), sesion, proveedor).abrir();
        }
    }

    private void abrirRegistroProducto() {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(ventana, "Registrar producto ofrecido",
                Dialog.ModalityType.APPLICATION_MODAL);
        PanelRegistroProducto registro = new PanelRegistroProducto(sesion, producto -> {
            dialogo.dispose();
            mostrarMensaje("Producto #" + producto.getIdProducto() + " registrado como pendiente.", Tema.EXITO);
        }, dialogo::dispose);

        dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        dialogo.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evento) {
                registro.solicitarCancelacion();
            }
        });
        registro.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        dialogo.setContentPane(registro);
        dialogo.setSize(Math.min(850, ventana.getWidth()), Math.min(650, ventana.getHeight()));
        dialogo.setLocationRelativeTo(this);
        registro.cargarOpciones();
        dialogo.setVisible(true);
    }

    private void abrirFormulario(Proveedor original) {
        boolean nuevo = original == null;
        JDialog dialogo = new JDialog(SwingUtilities.getWindowAncestor(this),
                nuevo ? "Registrar proveedor" : "Editar proveedor", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JTextField txtRuc = new JTextField(nuevo ? "" : original.getRuc(), 28);
        JTextField txtRazon = new JTextField(nuevo ? "" : original.getRazonSocial());
        JTextField txtCorreo = new JTextField(nuevo ? "" : original.getCorreo());
        JTextField txtDireccion = new JTextField(nuevo ? "" : original.getDireccion());
        JTextArea txtTelefonos = new JTextArea(nuevo ? "" : String.join("\n", original.getTelefonos()), 4, 28);
        txtRuc.setEditable(nuevo);

        JPanel campos = new JPanel(new GridBagLayout());
        campos.setBorder(BorderFactory.createEmptyBorder(12, 16, 4, 16));
        agregarCampo(campos, "RUC", txtRuc);
        agregarCampo(campos, "Razón social", txtRazon);
        agregarCampo(campos, "Correo electrónico", txtCorreo);
        agregarCampo(campos, "Dirección", txtDireccion);
        agregarCampo(campos, "Teléfonos (uno por línea)", new JScrollPane(txtTelefonos));

        JButton btnGuardar = new JButton("Guardar");
        JButton btnCancelar = new JButton("Cancelar");
        Tema.aplicarBotonPrincipal(btnGuardar);
        btnCancelar.addActionListener(e -> dialogo.dispose());
        btnGuardar.addActionListener(e -> {
            String ruc = txtRuc.getText().trim();
            String razon = txtRazon.getText().trim();
            String correo = txtCorreo.getText().trim();
            String direccion = txtDireccion.getText().trim();
            List<String> telefonos = Arrays.stream(txtTelefonos.getText().split("\\R"))
                    .map(String::trim).filter(texto -> !texto.isEmpty()).toList();
            int responsable = sesion.getIdPersona();

            establecerFormularioOcupado(dialogo, campos, btnGuardar, btnCancelar, true);
            ejecutar(() -> {
                if (nuevo) {
                    proveedorDAO.insertar(ruc, razon, correo, direccion, telefonos, responsable);
                    return true;
                }
                return proveedorDAO.actualizar(original, razon, correo, direccion, telefonos, responsable);
            }, guardado -> {
                dialogo.dispose();
                if (guardado) {
                    txtBuscar.setText("");
                }
                cargarProveedores(guardado ? (nuevo ? "Proveedor registrado." : "Proveedor actualizado.")
                        : "El proveedor cambió desde la última consulta. Vuelve a abrir su ficha.",
                        guardado ? Tema.EXITO : Tema.ERROR);
            }, mensaje -> {
                establecerFormularioOcupado(dialogo, campos, btnGuardar, btnCancelar, false);
                JOptionPane.showMessageDialog(dialogo, mensaje, "Proveedor", JOptionPane.WARNING_MESSAGE);
            }, "No se pudo confirmar el guardado. Consulta el listado antes de reintentar.", true);
        });

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(btnCancelar);
        acciones.add(btnGuardar);
        dialogo.add(campos, BorderLayout.CENTER);
        dialogo.add(acciones, BorderLayout.SOUTH);
        dialogo.getRootPane().setDefaultButton(btnGuardar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.gridy = panel.getComponentCount() / 2;
        posicion.anchor = GridBagConstraints.WEST;
        posicion.insets = new Insets(3, 4, 3, 4);
        posicion.gridx = 0;
        panel.add(new JLabel(etiqueta), posicion);
        posicion.gridx = 1;
        posicion.weightx = 1;
        posicion.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, posicion);
    }

    private void establecerFormularioOcupado(JDialog dialogo, JPanel campos, JButton guardar,
                                             JButton cancelar, boolean procesando) {
        dialogo.setDefaultCloseOperation(procesando ? WindowConstants.DO_NOTHING_ON_CLOSE
                : WindowConstants.DISPOSE_ON_CLOSE);
        guardar.setText(procesando ? "Guardando..." : "Guardar");
        guardar.setEnabled(!procesando);
        cancelar.setEnabled(!procesando);
        for (Component campo : campos.getComponents()) {
            if (campo instanceof JScrollPane scroll) {
                scroll.getViewport().getView().setEnabled(!procesando);
            } else {
                campo.setEnabled(!procesando);
            }
        }
    }

    private void cambiarEstado() {
        Proveedor proveedor = obtenerSeleccionado();
        if (proveedor == null) {
            return;
        }

        boolean activar = !proveedor.estaActivo();
        String accion = activar ? "Activar" : "Desactivar";
        String mensaje = "¿" + accion + " el proveedor «" + proveedor.getRazonSocial() + "»?";
        if (!activar) {
            mensaje += "\nSus compras y asociaciones quedarán registradas.";
        }
        if (JOptionPane.showConfirmDialog(this, mensaje, accion + " proveedor",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        int responsable = sesion.getIdPersona();
        mostrarMensaje("Guardando cambios...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> activar ? proveedorDAO.activar(proveedor.getRuc(), responsable)
                : proveedorDAO.desactivar(proveedor.getRuc(), responsable), cambiado -> {
            String resultado = activar ? "Proveedor activado." : "Proveedor desactivado.";
            cargarProveedores(cambiado ? resultado : "El estado ya cambió. Se actualizó el listado.",
                    cambiado ? Tema.EXITO : Tema.TEXTO_SECUNDARIO);
        }, error -> mostrarMensaje(error, Tema.ERROR),
                "No se pudo confirmar el cambio. Actualiza la lista antes de reintentar.", true);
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
                            ? causa.getMessage() : fallo);
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void actualizarControles() {
        Proveedor proveedor = obtenerSeleccionado();
        boolean haySeleccion = !ocupado && cargaCorrecta && proveedor != null;
        btnActualizar.setEnabled(!ocupado);
        btnRegistrar.setEnabled(!ocupado && cargaCorrecta);
        btnRegistrarProducto.setEnabled(!ocupado && cargaCorrecta);
        btnOfertas.setEnabled(!ocupado && cargaCorrecta);
        btnDetalle.setEnabled(haySeleccion);
        btnEditar.setEnabled(haySeleccion);
        btnEstado.setEnabled(haySeleccion);
        btnComprar.setEnabled(haySeleccion && proveedor.estaActivo());
        btnHistorial.setEnabled(haySeleccion);
        btnEstado.setText(proveedor == null ? "Cambiar estado"
                : proveedor.estaActivo() ? "Desactivar" : "Activar");
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
