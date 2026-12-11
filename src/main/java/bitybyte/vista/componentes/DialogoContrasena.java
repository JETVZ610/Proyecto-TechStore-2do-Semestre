package bitybyte.vista.componentes;

import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.sesion.Sesion;
import bitybyte.sesion.Sesion.TipoAcceso;
import bitybyte.utilidades.Tema;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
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
    private final JButton btnGuardar = new BotonDegradado("Guardar Contraseña", true, 20);
    private final JButton btnCancelar = new BotonDegradado("Cancelar", false, 20);
    private final JLabel lblMensaje = new JLabel(" ");
    private final JLabel lblCoincidencia = new JLabel(" ");
    private final boolean oscuro = Tema.leerModoOscuro();
    private final Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
    private boolean procesando;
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
        setResizable(false);
        inicializarComponentes();
        pack();
        setLocationRelativeTo(ventana);
    }

    private void inicializarComponentes() {
        JPanel fondo = new JPanel(new BorderLayout());
        fondo.setBackground(Color.decode(oscuro ? "#0A101D" : "#EFF2F6"));
        fondo.setBorder(BorderFactory.createEmptyBorder(10, 10, 12, 12));
        JPanel contenido = new JPanel(new MigLayout("insets 18px 22px 12px, fillx, wrap 1, gapy 8px",
                "[550px:pref,grow,fill]")) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setColor(new Color(0, 0, 0, 38));
                    dibujo.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 22, 22);
                    dibujo.setColor(paleta.fondo());
                    dibujo.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 22, 22);
                } finally {
                    dibujo.dispose();
                }
            }
        };
        contenido.setOpaque(false);
        String acceso = tipoAcceso == TipoAcceso.EMPLEADO ? "Empleado" : "Cliente";
        JLabel titulo = new JLabel(recuperacion ? "Recupera tu clave de " + acceso : "Cambia tu clave");
        titulo.setFont(Tema.fuenteTechnoma(36));
        titulo.setForeground(paleta.texto());
        contenido.add(titulo);
        JLabel indicacion = new JLabel(recuperacion
                ? "Completa los campos para recuperar tu contraseña de acceso."
                : "Completa los campos para cambiar tu contraseña de acceso.");
        indicacion.setFont(Tema.fuenteInter(16));
        indicacion.setForeground(paleta.textoSecundario());
        contenido.add(indicacion, "gapbottom 8px");

        JPanel campos = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 4px", "[grow,fill]"));
        campos.setOpaque(false);
        if (recuperacion) {
            agregarCampo(campos, "Cédula de Identidad", txtCedula);
            agregarCampo(campos, "Correo electrónico", txtCorreo);
        } else {
            agregarCampo(campos, "Contraseña actual", txtActual);
        }
        agregarCampo(campos, "Nueva contraseña", txtNueva);
        agregarCampo(campos, "Confirmar contraseña", txtConfirmacion);
        contenido.add(campos);

        lblCoincidencia.setFont(Tema.fuenteInter(14));
        lblCoincidencia.setForeground(colorError());
        contenido.add(lblCoincidencia, "w 0:pref");
        lblMensaje.setFont(Tema.fuenteInter(14));
        contenido.add(lblMensaje, "w 0:pref");
        JPanel acciones = new JPanel(new MigLayout("insets 0, fillx, gapx 8px", "[grow][] []"));
        acciones.setOpaque(false);
        acciones.add(btnCancelar, "cell 1 0, w 194px!, h 54px!");
        acciones.add(btnGuardar, "cell 2 0, w 235px!, h 54px!");
        contenido.add(acciones);

        fondo.add(contenido);
        setContentPane(fondo);
        DocumentListener comparacion = new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { comprobarCoincidencia(); }
            @Override public void removeUpdate(DocumentEvent e) { comprobarCoincidencia(); }
            @Override public void changedUpdate(DocumentEvent e) { comprobarCoincidencia(); }
        };
        txtNueva.getDocument().addDocumentListener(comparacion);
        txtConfirmacion.getDocument().addDocumentListener(comparacion);
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnGuardar);
    }

    private void agregarCampo(JPanel panel, String nombre, JComponent campo) {
        JLabel etiqueta = new JLabel(nombre);
        etiqueta.setForeground(paleta.texto());
        etiqueta.setFont(Tema.fuenteInter(17));
        etiqueta.setLabelFor(campo);
        panel.add(etiqueta);
        Color superficie = Color.decode(oscuro ? "#202E47" : "#FFFFFF");
        Color borde = Color.decode(oscuro ? "#43536D" : "#C9CDD5");
        campo.setFont(Tema.fuenteInter(16));
        campo.setBackground(superficie);
        campo.setForeground(paleta.texto());
        if (campo instanceof JTextField entrada) {
            entrada.setCaretColor(paleta.texto());
            entrada.setDisabledTextColor(paleta.textoSecundario());
        }
        Map<String, Object> estilo = new java.util.HashMap<>(Map.of("arc", 10, "borderColor", borde,
                "focusedBackground", superficie, "disabledBackground", superficie));
        if (campo instanceof JPasswordField) {
            estilo.put("showRevealButton", true);
        }
        campo.putClientProperty("FlatLaf.style", estilo);
        panel.add(campo, "w 385px!, h 41px!, gapbottom 5px");
    }

    private Color colorError() {
        return oscuro ? Color.decode("#FFA7AD") : Tema.ERROR;
    }

    private void comprobarCoincidencia() {
        char[] nueva = txtNueva.getPassword();
        char[] confirmacion = txtConfirmacion.getPassword();
        boolean coinciden;
        try {
            coinciden = Arrays.equals(nueva, confirmacion);
        } finally {
            borrar(nueva, confirmacion);
        }
        lblCoincidencia.setText(coinciden ? " " : "Las contraseñas no coinciden");
        btnGuardar.setEnabled(!procesando && coinciden);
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
        if ((!recuperacion && actual.length == 0) || nueva.length == 0 || nueva.length > 255) {
            borrar(actual, nueva, confirmacion);
            mostrarMensaje(recuperacion ? "Ingresa una contraseña de 1 a 255 caracteres."
                    : "Ingresa la contraseña actual y una nueva de 1 a 255 caracteres.", Tema.ERROR);
            return;
        }
        if (!Arrays.equals(nueva, confirmacion)) {
            borrar(actual, nueva, confirmacion);
            mostrarMensaje("Las contraseñas no coinciden", Tema.ERROR);
            return;
        }

        establecerProcesando(true);
        limpiarCampos();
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
        this.procesando = procesando;
        setDefaultCloseOperation(procesando ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        for (JComponent campo : List.of(txtCedula, txtCorreo, txtActual, txtNueva, txtConfirmacion,
                btnCancelar)) {
            campo.setEnabled(!procesando);
        }
        comprobarCoincidencia();
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setText(mensaje);
        lblMensaje.setForeground(Tema.ERROR.equals(color) ? colorError() : paleta.textoSecundario());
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
