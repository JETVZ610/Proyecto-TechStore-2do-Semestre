package bitybyte.vista.componentes;

import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.sesion.Sesion;
import bitybyte.sesion.Sesion.TipoAcceso;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class DialogoContrasena extends JDialog {

    private final Sesion sesion;
    private final TipoAcceso tipoAcceso;
    private final boolean recuperacion;
    private final JTextField txtCedula = new JTextField(24);
    private final JTextField txtCorreo = new JTextField(24);
    private final JPasswordField txtActual = new JPasswordField(24);
    private final JPasswordField txtNueva = new JPasswordField(24);
    private final JPasswordField txtConfirmacion = new JPasswordField(24);
    private final JButton btnGuardar = new JButton("Guardar contraseña");
    private final JButton btnCancelar = new JButton("Cancelar");
    private final JLabel lblMensaje = new JLabel(" ");
    private String correoRecuperado;

    public static void cambiar(Window ventana, Sesion sesion) {
        new DialogoContrasena(ventana, sesion, sesion.getTipoAcceso(), "").setVisible(true);
    }

    public static String recuperar(Window ventana, TipoAcceso tipoAcceso, String correo) {
        DialogoContrasena dialogo = new DialogoContrasena(ventana, null, tipoAcceso, correo);
        dialogo.setVisible(true);
        return dialogo.correoRecuperado;
    }

    private DialogoContrasena(Window ventana, Sesion sesion, TipoAcceso tipoAcceso, String correo) {
        super(ventana, sesion == null ? "Recuperar contraseña" : "Cambiar contraseña",
                ModalityType.APPLICATION_MODAL);
        this.sesion = sesion;
        this.tipoAcceso = tipoAcceso;
        recuperacion = sesion == null;

        txtCorreo.setText(correo);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        inicializarComponentes();
        pack();
        setLocationRelativeTo(ventana);
    }

    private void inicializarComponentes() {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        String acceso = tipoAcceso == TipoAcceso.EMPLEADO ? "Empleado" : "Cliente online";
        JLabel titulo = new JLabel(recuperacion ? "Recuperación simulada · " + acceso : acceso);
        titulo.setFont(Tema.FUENTE_SUBTITULO);
        contenido.add(titulo, BorderLayout.NORTH);

        JPanel campos = new JPanel(new GridLayout(0, 2, 10, 8));
        if (recuperacion) {
            agregarCampo(campos, "Cédula", txtCedula);
            agregarCampo(campos, "Correo electrónico", txtCorreo);
        } else {
            agregarCampo(campos, "Contraseña actual", txtActual);
        }
        agregarCampo(campos, "Nueva contraseña", txtNueva);
        agregarCampo(campos, "Confirmar contraseña", txtConfirmacion);
        contenido.add(campos, BorderLayout.CENTER);

        JPanel pie = new JPanel(new BorderLayout(0, 8));
        lblMensaje.setFont(Tema.FUENTE_PEQUENA);
        pie.add(lblMensaje, BorderLayout.NORTH);
        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        Tema.aplicarBotonPrincipal(btnGuardar);
        acciones.add(btnCancelar);
        acciones.add(btnGuardar);
        pie.add(acciones, BorderLayout.SOUTH);
        contenido.add(pie, BorderLayout.SOUTH);

        add(contenido, BorderLayout.CENTER);
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnGuardar);
    }

    private void agregarCampo(JPanel panel, String nombre, JComponent campo) {
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        panel.add(campo);
    }

    private void guardar() {
        String cedula = txtCedula.getText().trim();
        String correo = txtCorreo.getText().trim();
        if (recuperacion && !cedula.matches("[0-9]{10}")) {
            mostrarMensaje("La cédula debe contener 10 dígitos.", Tema.ERROR);
            return;
        }
        if (recuperacion && (correo.length() > 150 || !correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))) {
            mostrarMensaje("Ingresa un correo electrónico válido.", Tema.ERROR);
            return;
        }

        char[] actual = txtActual.getPassword();
        char[] nueva = txtNueva.getPassword();
        char[] confirmacion = txtConfirmacion.getPassword();
        limpiarCampos();
        if ((!recuperacion && actual.length == 0) || nueva.length == 0 || nueva.length > 255) {
            borrar(actual, nueva, confirmacion);
            mostrarMensaje(recuperacion ? "Ingresa una contraseña de 1 a 255 caracteres."
                    : "Ingresa la contraseña actual y una nueva de 1 a 255 caracteres.", Tema.ERROR);
            return;
        }
        if (!Arrays.equals(nueva, confirmacion)) {
            borrar(actual, nueva, confirmacion);
            mostrarMensaje("Las contraseñas nuevas no coinciden.", Tema.ERROR);
            return;
        }

        establecerProcesando(true);
        mostrarMensaje("Guardando contraseña...", Tema.TEXTO_SECUNDARIO);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws SQLException {
                try {
                    return guardarEnCuenta(cedula, correo, new String(actual),
                            new String(nueva), new String(confirmacion));
                } finally {
                    borrar(actual, nueva, confirmacion);
                }
            }

            @Override
            protected void done() {
                establecerProcesando(false);
                try {
                    if (!get()) {
                        mostrarMensaje(recuperacion ? "Los datos no corresponden a una cuenta de este acceso."
                                : "La contraseña actual no es válida para una cuenta activa.", Tema.ERROR);
                        return;
                    }

                    if (recuperacion) {
                        correoRecuperado = correo;
                    }
                    JOptionPane.showMessageDialog(DialogoContrasena.this,
                            "Contraseña actualizada para este tipo de acceso.", getTitle(),
                            JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarMensaje("No se pudo confirmar el guardado.", Tema.ERROR);
                } catch (ExecutionException e) {
                    Throwable causa = e.getCause();
                    mostrarMensaje(causa instanceof IllegalArgumentException ? causa.getMessage()
                            : "No se pudo confirmar el guardado. Comprueba la conexión.", Tema.ERROR);
                }
            }
        }.execute();
    }

    private boolean guardarEnCuenta(String cedula, String correo, String actual, String nueva,
                                    String confirmacion) throws SQLException {
        if (tipoAcceso == TipoAcceso.EMPLEADO) {
            EmpleadoDAO dao = new EmpleadoDAO();
            return recuperacion ? dao.recuperarContrasena(cedula, correo, nueva, confirmacion)
                    : dao.cambiarContrasena(sesion.getIdPersona(), actual, nueva, confirmacion);
        }

        ClienteOnlineDAO dao = new ClienteOnlineDAO();
        return recuperacion ? dao.recuperarContrasena(cedula, correo, nueva, confirmacion)
                : dao.cambiarContrasena(sesion.getIdPersona(), actual, nueva, confirmacion);
    }

    private void establecerProcesando(boolean procesando) {
        setDefaultCloseOperation(procesando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        for (JComponent campo : List.of(txtCedula, txtCorreo, txtActual, txtNueva, txtConfirmacion,
                btnGuardar, btnCancelar)) {
            campo.setEnabled(!procesando);
        }
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(color);
        lblMensaje.setToolTipText(mensaje);
    }

    private void limpiarCampos() {
        txtActual.setText("");
        txtNueva.setText("");
        txtConfirmacion.setText("");
    }

    private static void borrar(char[]... claves) {
        for (char[] clave : claves) {
            Arrays.fill(clave, '\0');
        }
    }

    @Override
    public void dispose() {
        limpiarCampos();
        super.dispose();
    }
}
