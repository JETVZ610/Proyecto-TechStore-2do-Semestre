package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteDAO;
import bitybyte.DAO.ClienteDAO.Consulta;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.sesion.Sesion;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class PanelClientes extends JPanel {

    private final Sesion sesion;
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final JTextField txtCedula = new JTextField(15);
    private final JButton btnBuscar = new JButton("Buscar por cédula");
    private final JButton btnRegistrar = new JButton("Registrar cliente");
    private final JTextArea ficha = new JTextArea();
    private final JLabel lblMensaje = new JLabel(" ");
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
        JLabel titulo = new JLabel("Clientes presenciales");
        titulo.setFont(Tema.FUENTE_TITULO);
        JPanel busqueda = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        busqueda.setOpaque(false);
        JLabel cedula = new JLabel("Cédula");
        cedula.setLabelFor(txtCedula);
        busqueda.add(cedula);
        busqueda.add(txtCedula);
        busqueda.add(btnBuscar);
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
        add(scroll, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(10, 0));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        Tema.aplicarBotonPrincipal(btnRegistrar);
        pie.add(lblMensaje, BorderLayout.CENTER);
        pie.add(btnRegistrar, BorderLayout.EAST);
        add(pie, BorderLayout.SOUTH);

        btnBuscar.addActionListener(e -> buscar());
        txtCedula.addActionListener(e -> buscar());
        btnRegistrar.addActionListener(e -> registrar());
        txtCedula.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { limpiarConsulta(); }
            @Override
            public void removeUpdate(DocumentEvent e) { limpiarConsulta(); }
            @Override
            public void changedUpdate(DocumentEvent e) { limpiarConsulta(); }
        });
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
        btnRegistrar.setEnabled(!ocupado && consulta != null && !consulta.registradaComoCliente());
    }

    public boolean estaGuardando() {
        return guardando;
    }
}
