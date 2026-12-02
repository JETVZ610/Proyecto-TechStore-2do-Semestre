package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class DialogoRegistroClienteOnline extends JDialog {

    private final ClienteOnlineDAO clienteDAO = new ClienteOnlineDAO();
    private final JTextField txtCedula = new JTextField(25);
    private final JTextField txtCorreo = new JTextField(25);
    private final JPasswordField txtContrasena = new JPasswordField(25);
    private final JPasswordField txtConfirmacion = new JPasswordField(25);
    private final JButton btnContinuar = new JButton("Continuar");
    private final JButton btnVolver = new JButton("Volver");
    private final JButton btnCrear = new JButton("Crear cuenta");
    private final JButton btnCancelar = new JButton("Cancelar");
    private final JLabel lblMensaje = new JLabel(" ");
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas);
    private final JPanel registro = new JPanel(new BorderLayout());
    private FormularioPersona formulario;
    private boolean datosVerificados;
    private String correoRegistrado;

    private record Verificacion(boolean requiereDatos, List<Ciudad> ciudades) {}

    public DialogoRegistroClienteOnline(Window ventana) {
        super(ventana, "Crear cuenta de cliente online", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        inicializarComponentes();
        mostrarIdentificacion();
        pack();
        setLocationRelativeTo(ventana);
    }

    public String abrir() {
        setVisible(true);
        return correoRegistrado;
    }

    private void inicializarComponentes() {
        JPanel identidad = new JPanel(new GridLayout(0, 2, 10, 8));
        identidad.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        agregarCampo(identidad, "Cédula", txtCedula);
        agregarCampo(identidad, "Correo electrónico", txtCorreo);
        contenido.add(identidad, "identificacion");
        contenido.add(registro, "registro");

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        Tema.aplicarBotonPrincipal(btnContinuar);
        Tema.aplicarBotonPrincipal(btnCrear);
        acciones.add(btnCancelar);
        acciones.add(btnVolver);
        acciones.add(btnContinuar);
        acciones.add(btnCrear);

        JPanel pie = new JPanel(new BorderLayout());
        lblMensaje.setBorder(BorderFactory.createEmptyBorder(4, 16, 0, 16));
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.SOUTH);
        add(contenido, BorderLayout.CENTER);
        add(pie, BorderLayout.SOUTH);

        btnContinuar.addActionListener(e -> verificarIdentidad());
        btnVolver.addActionListener(e -> mostrarIdentificacion());
        btnCrear.addActionListener(e -> registrar());
        btnCancelar.addActionListener(e -> dispose());
    }

    private void mostrarIdentificacion() {
        datosVerificados = false;
        formulario = null;
        registro.removeAll();
        limpiarContrasenas();
        tarjetas.show(contenido, "identificacion");
        actualizarPaso();
        mostrarMensaje("Ingresa la cédula y el correo para continuar.", Tema.TEXTO_SECUNDARIO);
        txtCedula.requestFocusInWindow();
    }

    private void verificarIdentidad() {
        String cedula = txtCedula.getText().trim();
        String correo = txtCorreo.getText().trim();
        ejecutar(() -> {
            boolean requiereDatos = clienteDAO.requiereDatosParaRegistro(cedula, correo);
            List<Ciudad> ciudades = requiereDatos ? new CiudadDAO().listar() : List.of();
            if (requiereDatos && ciudades.isEmpty()) {
                throw new IllegalStateException("No hay ciudades registradas para la dirección principal.");
            }
            return new Verificacion(requiereDatos, ciudades);
        }, resultado -> mostrarRegistro(cedula, correo, resultado), "Comprobando los datos...",
                "No fue posible comprobar los datos. Intenta nuevamente.");
    }

    private void mostrarRegistro(String cedula, String correo, Verificacion resultado) {
        if (resultado.requiereDatos()) {
            formulario = new FormularioPersona(cedula, correo, resultado.ciudades());
            JScrollPane scroll = new JScrollPane(formulario);
            scroll.setBorder(BorderFactory.createEmptyBorder());
            scroll.setPreferredSize(new Dimension(480, 300));
            registro.add(scroll, BorderLayout.CENTER);
        } else {
            JLabel identidad = new JLabel("Se usarán los datos personales ya registrados.");
            identidad.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
            registro.add(identidad, BorderLayout.CENTER);
        }

        JPanel claves = new JPanel(new GridLayout(0, 2, 10, 8));
        claves.setBorder(BorderFactory.createEmptyBorder(12, 16, 8, 16));
        agregarCampo(claves, "Contraseña online", txtContrasena);
        agregarCampo(claves, "Confirmar contraseña", txtConfirmacion);
        registro.add(claves, BorderLayout.SOUTH);

        datosVerificados = true;
        tarjetas.show(contenido, "registro");
        actualizarPaso();
        mostrarMensaje("Define la contraseña para el acceso de cliente online.", Tema.TEXTO_SECUNDARIO);
        if (formulario == null) {
            txtContrasena.requestFocusInWindow();
        }
    }

    private void agregarCampo(JPanel panel, String etiqueta, JComponent campo) {
        JLabel label = new JLabel(etiqueta);
        label.setLabelFor(campo);
        panel.add(label);
        panel.add(campo);
    }

    private void actualizarPaso() {
        btnContinuar.setVisible(!datosVerificados);
        btnVolver.setVisible(datosVerificados);
        btnCrear.setVisible(datosVerificados);
        getRootPane().setDefaultButton(datosVerificados ? btnCrear : btnContinuar);
        pack();
    }

    private void registrar() {
        Persona datos;
        try {
            datos = formulario == null ? null : formulario.obtenerDatos();
        } catch (IllegalArgumentException e) {
            mostrarMensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        char[] contrasena = txtContrasena.getPassword();
        char[] confirmacion = txtConfirmacion.getPassword();
        limpiarContrasenas();
        if (!Arrays.equals(contrasena, confirmacion) || contrasena.length == 0 || contrasena.length > 255) {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
            mostrarMensaje("Ingresa una contraseña de 1 a 255 caracteres y repítela para confirmar.", Tema.ERROR);
            return;
        }

        String cedula = txtCedula.getText().trim();
        String correo = txtCorreo.getText().trim();
        ejecutar(() -> {
            try {
                clienteDAO.insertar(cedula, datos == null ? null : datos.getNombres(),
                        datos == null ? null : datos.getApellidos(), correo,
                        datos == null ? List.of() : datos.getTelefonos(),
                        datos == null ? null : datos.getDireccion(),
                        new String(contrasena), new String(confirmacion));
                return correo;
            } finally {
                Arrays.fill(contrasena, '\0');
                Arrays.fill(confirmacion, '\0');
            }
        }, registrado -> {
            correoRegistrado = registrado;
            dispose();
        }, "Creando cuenta y carrito...",
                "No se pudo confirmar el alta. Verifica el acceso antes de reintentar.");
    }

    private <T> void ejecutar(Callable<T> operacion, Consumer<T> alCompletar, String mensaje, String fallo) {
        establecerProcesando(true);
        mostrarMensaje(mensaje, Tema.TEXTO_SECUNDARIO);

        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return operacion.call();
            }

            @Override
            protected void done() {
                establecerProcesando(false);
                try {
                    alCompletar.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarMensaje(fallo, Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mostrarMensaje(causa instanceof IllegalArgumentException || causa instanceof IllegalStateException
                            ? causa.getMessage() : fallo, Tema.ERROR);
                }
            }
        }.execute();
    }

    private void establecerProcesando(boolean procesando) {
        setDefaultCloseOperation(procesando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        for (JComponent componente : List.of(txtCedula, txtCorreo, txtContrasena, txtConfirmacion,
                btnContinuar, btnVolver, btnCrear, btnCancelar)) {
            componente.setEnabled(!procesando);
        }
        if (formulario != null) {
            formulario.habilitarCampos(!procesando);
        }
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setForeground(color);
        lblMensaje.setText(mensaje);
        lblMensaje.setToolTipText(mensaje);
    }

    private void limpiarContrasenas() {
        txtContrasena.setText("");
        txtConfirmacion.setText("");
    }

    @Override
    public void dispose() {
        limpiarContrasenas();
        super.dispose();
    }
}
