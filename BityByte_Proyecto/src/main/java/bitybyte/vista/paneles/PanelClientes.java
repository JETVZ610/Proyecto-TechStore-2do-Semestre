package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteDAO;
import bitybyte.DAO.ClienteDAO.Consulta;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.DAO.VentaLocalDAO;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;
import bitybyte.utilidades.FacturaPDF.Datos;
import bitybyte.vista.componentes.BotonVisual;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelClientes extends JPanel {

    private static final DateTimeFormatter FECHA_VENTA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private final Sesion sesion;
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final JTextField txtCedula = new JTextField(15);
    private final JButton btnBuscar = new JButton("Buscar por cédula");
    private final JButton btnTodos = new BotonVisual("Ver todos");
    private final JButton btnRegistrar = new JButton("Registrar cliente");
    private final JButton btnVenta = new JButton("Nueva venta");
    private final JButton btnHistorial = new JButton("Historial de ventas");
    private final JTextArea ficha = new JTextArea();
    private final JLabel lblMensaje = new JLabel(" ");
    private final DefaultTableModel modeloClientes = new DefaultTableModel(
            new String[]{"Cédula", "Cliente", "Correo electrónico"}, 0) {
        @Override public boolean isCellEditable(int fila, int columna) { return false; }
    };
    private final JTable tablaClientes = new JTable(modeloClientes);
    private List<Persona> clientes = List.of();
    private Consulta consulta;
    private boolean ocupado;
    private boolean guardando;

    public PanelClientes(Sesion sesion) {
        if (sesion == null || !sesion.puedeRealizar(OperacionEmpleado.REGISTRAR_VENTA_LOCAL)) {
            throw new IllegalArgumentException("Se requiere un empleado autorizado.");
        }

        this.sesion = sesion;
        setLayout(new BorderLayout(0, 16));
        setBackground(Tema.FONDO);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        inicializarComponentes();
        limpiarConsulta();
    }

    private void inicializarComponentes() {
        JLabel titulo = new JLabel("Clientes");
        titulo.setFont(Tema.FUENTE_TITULO);
        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        busqueda.setOpaque(false);
        JLabel cedula = new JLabel("Cédula");
        cedula.setLabelFor(txtCedula);
        busqueda.add(cedula);
        busqueda.add(txtCedula);
        busqueda.add(btnBuscar);
        busqueda.add(btnTodos);
        JPanel encabezado = new JPanel(new BorderLayout(0, 10));
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(busqueda, BorderLayout.SOUTH);
        add(encabezado, BorderLayout.NORTH);

        ficha.setEditable(false);
        ficha.setLineWrap(true);
        ficha.setWrapStyleWord(true);
        ficha.setFont(Tema.FUENTE_NORMAL);
        ficha.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JScrollPane scroll = new JScrollPane(ficha);
        scroll.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
        tablaClientes.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaClientes.setRowHeight(29);
        tablaClientes.setAutoCreateRowSorter(true);
        JScrollPane listado = new JScrollPane(tablaClientes);
        listado.setPreferredSize(new Dimension(480, 0));
        JSplitPane cuerpo = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listado, scroll);
        cuerpo.setResizeWeight(.58);
        cuerpo.setBorder(BorderFactory.createEmptyBorder());
        add(cuerpo, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        Tema.aplicarBotonPrincipal(btnRegistrar);
        pie.add(lblMensaje, BorderLayout.CENTER);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        acciones.setOpaque(false);
        acciones.add(btnRegistrar);
        acciones.add(btnHistorial);
        acciones.add(btnVenta);
        pie.add(acciones, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        btnBuscar.addActionListener(e -> buscar());
        btnTodos.addActionListener(e -> {
            txtCedula.setText("");
            cargar();
        });
        txtCedula.addActionListener(e -> buscar());
        btnRegistrar.addActionListener(e -> registrar());
        btnVenta.addActionListener(e -> abrirVenta());
        btnHistorial.addActionListener(e -> abrirHistorial());
        tablaClientes.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !ocupado && tablaClientes.getSelectedRow() >= 0) {
                Persona persona = clientes.get(tablaClientes.convertRowIndexToModel(tablaClientes.getSelectedRow()));
                txtCedula.setText(persona.getCedula());
                mostrarConsulta(new Consulta(persona, true));
                mostrarMensaje("Cliente registrado.", Tema.TEXTO_SECUNDARIO);
            }
        });
        txtCedula.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { limpiarConsulta(); }
            @Override
            public void removeUpdate(DocumentEvent e) { limpiarConsulta(); }
            @Override
            public void changedUpdate(DocumentEvent e) { limpiarConsulta(); }
        });
    }

    public void cargar() {
        if (ocupado) {
            return;
        }
        mostrarMensaje("Cargando clientes...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> {
            new EmpleadoDAO().verificarPermiso(sesion.getIdPersona(), OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
            return clienteDAO.listar().stream().map(cliente -> cliente.getPersona()).toList();
        }, lista -> {
            clientes = lista;
            tablaClientes.clearSelection();
            modeloClientes.setRowCount(0);
            for (Persona persona : clientes) {
                modeloClientes.addRow(new Object[]{persona.getCedula(), persona.obtenerNombreCompleto(),
                        persona.getCorreoElectronico()});
            }
            mostrarMensaje(clientes.size() + " clientes registrados.", Tema.TEXTO_SECUNDARIO);
        }, mensaje -> {
            clientes = List.of();
            modeloClientes.setRowCount(0);
            limpiarConsulta();
            mostrarMensaje(mensaje, Tema.ERROR);
        }, "No fue posible listar los clientes.", false);
    }

    private void abrirVenta() {
        Persona comprador = consulta.persona();
        DialogoVentaLocal dialogo = new DialogoVentaLocal(
                SwingUtilities.getWindowAncestor(this), sesion, comprador);
        Comprobante comprobante = dialogo.abrir();
        if (comprobante != null) {
            mostrarMensaje("Venta #" + comprobante.venta() + " confirmada.", Tema.EXITO);
            mostrarComprobantes(comprador, List.of(new Datos(comprobante, comprador.obtenerNombreCompleto(),
                    comprador.getCedula(), "Venta presencial", null, "Pagado",
                    null, null, sesion.getNombreCompleto())), "Venta confirmada");
        }
    }

    private void abrirHistorial() {
        Persona comprador = consulta.persona();
        mostrarMensaje("Cargando ventas presenciales...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> new VentaLocalDAO().listarHistorialDetallado(comprador.getIdPersona(), sesion.getIdPersona()),
                ventas -> {
                    if (ventas.isEmpty()) {
                        mostrarMensaje("Este cliente aún no tiene ventas presenciales.", Tema.TEXTO_SECUNDARIO);
                    } else {
                        mostrarMensaje("Historial de ventas disponible.", Tema.TEXTO_SECUNDARIO);
                        mostrarComprobantes(comprador, ventas.stream().map(Datos::desdeVenta).toList(),
                                "Historial de ventas presenciales");
                    }
                }, mensaje -> mostrarMensaje(mensaje, Tema.ERROR), "No fue posible consultar el historial.", false);
    }

    private void mostrarComprobantes(Persona comprador, List<Datos> ventas, String titulo) {
        JTextArea detalle = new JTextArea(14, 46);
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        JPanel contenido = new JPanel(new BorderLayout(0, 8));
        contenido.add(new JScrollPane(detalle), BorderLayout.CENTER);

        JComboBox<String> selector = new JComboBox<>();
        for (Datos datos : ventas) {
            Comprobante venta = datos.comprobante();
            selector.addItem("Venta #" + venta.venta() + " · " + venta.fecha().format(FECHA_VENTA));
        }
        if (ventas.size() > 1) {
            selector.addActionListener(e -> detalle.setText(
                    formatearComprobante(comprador, ventas.get(selector.getSelectedIndex()).comprobante())));
            contenido.add(selector, BorderLayout.NORTH);
        }
        JButton btnFactura = ExportarFactura.crearBoton(() -> ventas.get(selector.getSelectedIndex()));
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(btnFactura);
        contenido.add(acciones, BorderLayout.SOUTH);
        detalle.setText(formatearComprobante(comprador, ventas.get(0).comprobante()));
        detalle.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, contenido, titulo, JOptionPane.INFORMATION_MESSAGE);
    }

    private String formatearComprobante(Persona comprador, Comprobante venta) {
        StringBuilder detalle = new StringBuilder()
                .append("Factura #").append(venta.factura()).append(" · Venta #").append(venta.venta())
                .append("\nFecha: ").append(venta.fecha().format(FECHA_VENTA))
                .append("\nCliente: ").append(comprador.obtenerNombreCompleto())
                .append("\nMétodo de pago: ").append(venta.metodo()).append("\n\n");
        for (var linea : venta.lineas()) {
            detalle.append("#").append(linea.idProducto()).append(" ").append(linea.producto())
                    .append(" · ").append(linea.cantidad()).append(" × $").append(linea.precio().toPlainString())
                    .append(" = $").append(linea.subtotal().toPlainString()).append("\n");
        }
        Importes importes = venta.importes();
        return detalle.append("\nSubtotal: $").append(importes.subtotal().toPlainString())
                .append("\nIVA (").append(venta.porcentaje().toPlainString()).append("%): $")
                .append(importes.iva().toPlainString()).append("\nTotal: $").append(importes.total().toPlainString())
                .append("\nMonto registrado en el pago: $").append(venta.cobrado().toPlainString()).toString();
    }

    private void limpiarConsulta() {
        consulta = null;
        ficha.setText("");
        mostrarMensaje("Ingresa los 10 dígitos de la cédula.", Tema.TEXTO_SECUNDARIO);
        actualizarControles();
    }

    private void buscar() {
        if (ocupado) {
            return;
        }

        String cedula = txtCedula.getText().trim();
        tablaClientes.clearSelection();
        limpiarConsulta();
        if (!cedula.matches("[0-9]{10}")) {
            mostrarMensaje("La cédula debe contener 10 dígitos.", Tema.ERROR);
            return;
        }

        mostrarMensaje("Buscando persona...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> clienteDAO.consultarPresencial(cedula, sesion.getIdPersona()),
                resultado -> {
                    mostrarConsulta(resultado);
                    if (resultado.registradaComoCliente()) {
                        mostrarMensaje("La persona ya está registrada como cliente.", Tema.TEXTO_SECUNDARIO);
                    } else if (resultado.persona() == null) {
                        mostrarMensaje("Cédula sin registro. Puedes dar de alta al cliente.", Tema.TEXTO_SECUNDARIO);
                    } else {
                        mostrarMensaje("La persona existe. Puedes registrarla como cliente.", Tema.TEXTO_SECUNDARIO);
                    }
                }, mensaje -> mostrarMensaje(mensaje, Tema.ERROR), "No fue posible consultar la cédula.", false);
    }

    private void mostrarConsulta(Consulta resultado) {
        consulta = resultado;
        Persona persona = resultado.persona();
        if (persona == null) {
            ficha.setText("");
            return;
        }

        ficha.setText("ID de persona: " + persona.getIdPersona()
                + "\nCédula: " + persona.getCedula()
                + "\nNombre: " + persona.obtenerNombreCompleto()
                + "\nCorreo: " + persona.getCorreoElectronico()
                + "\nDirección principal: " + persona.getDireccion().formatearDireccion()
                + "\nTeléfonos: " + String.join(", ", persona.getTelefonos())
                + "\n\nCliente: " + (resultado.registradaComoCliente() ? "Registrado" : "Por registrar"));
        ficha.setCaretPosition(0);
    }

    private void registrar() {
        if (ocupado || consulta == null || consulta.registradaComoCliente()) {
            return;
        }

        String cedula = txtCedula.getText().trim();
        if (consulta.persona() != null) {
            if (JOptionPane.showConfirmDialog(this, "¿Registrar como cliente a esta persona con sus datos actuales?",
                    "Registrar cliente", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                guardar(cedula, null, mensaje -> {
                    limpiarConsulta();
                    mostrarMensaje(mensaje, Tema.ERROR);
                }, () -> {});
            }
            return;
        }

        mostrarMensaje("Cargando ciudades...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> new CiudadDAO().listar(), ciudades -> {
            if (ciudades.isEmpty()) {
                mostrarMensaje("No hay ciudades registradas para la dirección principal.", Tema.ERROR);
                return;
            }

            mostrarMensaje("Completa la ficha para registrar al cliente.", Tema.TEXTO_SECUNDARIO);
            abrirFormulario(cedula, ciudades);
        }, mensaje -> mostrarMensaje(mensaje, Tema.ERROR), "No fue posible cargar las ciudades.", false);
    }

    private void abrirFormulario(String cedula, List<Ciudad> ciudades) {
        Window ventana = SwingUtilities.getWindowAncestor(this);
        JDialog dialogo = new JDialog(ventana, "Registrar cliente", Dialog.ModalityType.APPLICATION_MODAL);
        dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        FormularioPersona campos = new FormularioPersona(cedula, null, ciudades);

        JButton guardar = new JButton("Guardar");
        JButton cancelar = new JButton("Cancelar");
        Tema.aplicarBotonPrincipal(guardar);
        cancelar.addActionListener(e -> dialogo.dispose());
        guardar.addActionListener(e -> {
            Persona datos;
            try {
                datos = campos.obtenerDatos();
            } catch (IllegalArgumentException ex) {
                mostrarErrorFormulario(dialogo, ex.getMessage());
                return;
            }

            dialogo.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            guardar.setEnabled(false);
            cancelar.setEnabled(false);
            campos.habilitarCampos(false);
            guardar(cedula, datos, mensaje -> {
                dialogo.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
                guardar.setEnabled(true);
                cancelar.setEnabled(true);
                campos.habilitarCampos(true);
                mostrarErrorFormulario(dialogo, mensaje);
            }, dialogo::dispose);
        });

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        acciones.add(cancelar);
        acciones.add(guardar);
        dialogo.add(campos, BorderLayout.CENTER);
        dialogo.add(acciones, BorderLayout.SOUTH);
        dialogo.getRootPane().setDefaultButton(guardar);
        dialogo.pack();
        dialogo.setLocationRelativeTo(this);
        dialogo.setVisible(true);
        if (consulta != null && !consulta.registradaComoCliente()) {
            mostrarMensaje("Cédula sin registro. Puedes dar de alta al cliente.", Tema.TEXTO_SECUNDARIO);
        }
    }

    private void mostrarErrorFormulario(JDialog dialogo, String mensaje) {
        JOptionPane.showMessageDialog(dialogo, mensaje, "Registrar cliente", JOptionPane.WARNING_MESSAGE);
    }

    private void guardar(String cedula, Persona datos, Consumer<String> alFallar, Runnable alCompletar) {
        mostrarMensaje("Registrando cliente...", Tema.TEXTO_SECUNDARIO);
        ejecutar(() -> clienteDAO.registrarPresencial(cedula, datos, sesion.getIdPersona()),
                cliente -> {
                    alCompletar.run();
                    mostrarConsulta(new Consulta(cliente.getPersona(), true));
                    Persona persona = cliente.getPersona();
                    var actualizados = new ArrayList<>(clientes);
                    actualizados.add(persona);
                    clientes = List.copyOf(actualizados);
                    modeloClientes.addRow(new Object[]{persona.getCedula(), persona.obtenerNombreCompleto(),
                            persona.getCorreoElectronico()});
                    mostrarMensaje("Cliente registrado.", Tema.EXITO);
                }, alFallar, "No se pudo confirmar el registro. Vuelve a buscar la cédula antes de reintentar.", true);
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
                    alFallar.accept(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            || causa instanceof SecurityException ? causa.getMessage() : fallo);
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
        txtCedula.setEnabled(!ocupado);
        btnBuscar.setEnabled(!ocupado);
        btnTodos.setEnabled(!ocupado);
        tablaClientes.setEnabled(!ocupado);
        btnRegistrar.setEnabled(!ocupado && consulta != null && !consulta.registradaComoCliente());
        boolean clienteRegistrado = !ocupado && consulta != null && consulta.registradaComoCliente();
        btnVenta.setEnabled(clienteRegistrado);
        btnHistorial.setEnabled(clienteRegistrado
                && sesion.puedeRealizar(OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL));
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
