package bitybyte.vista.paneles;

import bitybyte.DAO.CiudadDAO;
import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Persona;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class DialogoRegistroClienteOnline extends JDialog {

    private final ClienteOnlineDAO clienteDAO = new ClienteOnlineDAO();
    private final JTextField txtCedula = new JTextField(25);
    private final JTextField txtCorreo = new JTextField(25);
    private final JPasswordField txtContrasena = new JPasswordField(25);
    private final JPasswordField txtConfirmacion = new JPasswordField(25);
    private final JButton btnContinuar = new BotonDegradado("Continuar", true, 20);
    private final JButton btnVolver = new BotonDegradado("Volver", false, 18);
    private final JButton btnCrear = new BotonDegradado("Crear Cuenta", true, 18);
    private final JButton btnCancelar = new BotonDegradado("Cancelar", false, 18);
    private final boolean oscuro = Tema.leerModoOscuro();
    private final Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
    private final JLabel lblMensaje = new JLabel(" ");
    private final JTextArea instrucciones = new JTextArea();
    private final CardLayout tarjetas = new CardLayout();
    private final JPanel contenido = new JPanel(tarjetas) {
        @Override public Dimension getPreferredSize() {
            for (Component paso : getComponents()) {
                if (paso.isVisible()) {
                    return paso.getPreferredSize();
                }
            }
            return super.getPreferredSize();
        }
    };
    private final JPanel registro = new JPanel(new BorderLayout(0, 8));
    private FormularioPersona formulario;
    private boolean datosVerificados;
    private boolean datosRegistrados;
    private String correoRegistrado;

    private record Verificacion(Persona persona, List<Ciudad> ciudades) {}

    public DialogoRegistroClienteOnline(Window ventana) {
        super(ventana, "Crear cuenta de cliente online", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        inicializarComponentes();
        mostrarIdentificacion();
    }

    public String abrir() {
        setVisible(true);
        return correoRegistrado;
    }

    private void inicializarComponentes() {
        JPanel identidad = new JPanel(new MigLayout("insets 0, fillx, wrap 1, gapy 17px", "[grow,fill]"));
        identidad.setOpaque(false);
        identidad.add(crearCampoIdentidad("Cédula de identidad", txtCedula), "w 390px!");
        identidad.add(crearCampoIdentidad("Correo electrónico", txtCorreo), "w 390px!");
        contenido.setOpaque(false);
        registro.setOpaque(false);
        contenido.add(identidad, "identificacion");
        contenido.add(registro, "registro");

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        acciones.setOpaque(false);
        colocarAccion(acciones, btnCancelar, 145);
        colocarAccion(acciones, btnVolver, 145);
        colocarAccion(acciones, btnContinuar, 200);
        colocarAccion(acciones, btnCrear, 185);

        JPanel pie = new JPanel(new BorderLayout(0, 5));
        pie.setOpaque(false);
        lblMensaje.setFont(Tema.fuenteInter(14));
        pie.add(lblMensaje, BorderLayout.NORTH);
        pie.add(acciones, BorderLayout.SOUTH);

        JPanel pagina = new JPanel(new MigLayout("insets 20px 24px 15px, fillx, wrap 1, gapy 10px",
                "[548px:pref,grow,fill]")) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setColor(new Color(0, 0, 0, 35));
                    dibujo.fillRoundRect(3, 4, getWidth() - 4, getHeight() - 4, 22, 22);
                    dibujo.setColor(paleta.fondo());
                    dibujo.fillRoundRect(0, 0, getWidth() - 4, getHeight() - 5, 22, 22);
                } finally {
                    dibujo.dispose();
                }
            }
        };
        pagina.setOpaque(false);
        JLabel titulo = etiqueta("Registrate en Bit&Byte!", 40);
        titulo.setFont(Tema.fuenteTechnoma(40));
        pagina.add(titulo);
        instrucciones.setFont(Tema.fuenteInter(16));
        instrucciones.setForeground(paleta.textoSecundario());
        instrucciones.setEditable(false);
        instrucciones.setFocusable(false);
        instrucciones.setOpaque(false);
        instrucciones.setBorder(BorderFactory.createEmptyBorder());
        instrucciones.setMargin(new Insets(0, 0, 0, 0));
        instrucciones.setLineWrap(true);
        instrucciones.setWrapStyleWord(true);
        instrucciones.setColumns(50);
        pagina.add(instrucciones, "w 0:pref, gapbottom 3px");
        pagina.add(contenido);
        pagina.add(pie);

        JPanel fondo = new JPanel(new BorderLayout());
        fondo.setBackground(Color.decode(oscuro ? "#0A101D" : "#EFF2F6"));
        fondo.setBorder(BorderFactory.createEmptyBorder(8, 8, 9, 9));
        fondo.add(pagina);
        JScrollPane scroll = new JScrollPane(fondo);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        setContentPane(scroll);

        btnContinuar.addActionListener(e -> verificarIdentidad());
        btnVolver.addActionListener(e -> mostrarIdentificacion());
        btnCrear.addActionListener(e -> registrar());
        btnCancelar.addActionListener(e -> dispose());
    }

    private static void colocarAccion(JPanel acciones, JButton boton, int ancho) {
        boton.setPreferredSize(new Dimension(ancho, 54));
        acciones.add(boton);
    }

    private void mostrarIdentificacion() {
        datosVerificados = false;
        datosRegistrados = false;
        formulario = null;
        registro.removeAll();
        limpiarContrasenas();
        tarjetas.show(contenido, "identificacion");
        instrucciones.setRows(1);
        instrucciones.setText("Ingresa la cédula y correo electrónico para continuar.");
        mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
        actualizarPaso();
        txtCedula.requestFocusInWindow();
    }

    private void verificarIdentidad() {
        String cedula = txtCedula.getText().trim();
        String correo = txtCorreo.getText().trim();
        ejecutar(() -> {
            Persona persona = clienteDAO.consultarPersonaParaRegistro(cedula, correo);
            List<Ciudad> ciudades = persona == null ? new CiudadDAO().listar() : List.of(persona.getDireccion().getCiudad());
            if (ciudades.isEmpty()) {
                throw new IllegalStateException("No hay ciudades registradas para la dirección principal.");
            }
            return new Verificacion(persona, ciudades);
        }, resultado -> mostrarRegistro(cedula, correo, resultado), "Comprobando los datos...",
                "No fue posible comprobar los datos. Intenta nuevamente.");
    }

    private void mostrarRegistro(String cedula, String correo, Verificacion resultado) {
        Persona persona = resultado.persona();
        datosRegistrados = persona != null;
        formulario = new FormularioPersona(cedula, correo, resultado.ciudades(), true);
        if (datosRegistrados) {
            formulario.cargar(persona);
            formulario.habilitarCampos(false);
        }
        formulario.aplicarTemaPerfil(oscuro, paleta.fondo());
        prepararCampo(txtContrasena, false);
        prepararCampo(txtConfirmacion, false);
        formulario.agregarClavesRegistro(
                etiqueta("Define la contraseña para tu acceso como Cliente Online", 14),
                txtContrasena, txtConfirmacion);
        registro.add(formulario, BorderLayout.CENTER);

        datosVerificados = true;
        instrucciones.setRows(datosRegistrados ? 2 : 1);
        instrucciones.setText(datosRegistrados
                ? "Tu cédula ya se encuentra registrada, completa los demás campos para confirmar la creación de tu cuenta online"
                : "Llena los campos para crear tu cuenta");
        tarjetas.show(contenido, "registro");
        mostrarMensaje(" ", Tema.TEXTO_SECUNDARIO);
        actualizarPaso();
        if (datosRegistrados) {
            txtContrasena.requestFocusInWindow();
        }
    }

    private JPanel crearCampoIdentidad(String texto, JTextField campo) {
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setOpaque(false);
        JLabel label = etiqueta(texto, 18);
        label.setLabelFor(campo);
        panel.add(label, BorderLayout.NORTH);
        panel.add(campo, BorderLayout.CENTER);
        prepararCampo(campo, true);
        return panel;
    }

    private void prepararCampo(JTextField campo, boolean inicial) {
        Color superficie = Color.decode(oscuro ? "#202E47" : "#FFFFFF");
        Color borde = Color.decode(oscuro ? "#43536D" : "#C9CDD5");
        campo.setFont(Tema.fuenteInter(15));
        campo.setBackground(superficie);
        campo.setForeground(paleta.texto());
        campo.setCaretColor(paleta.texto());
        campo.setDisabledTextColor(paleta.textoSecundario());
        campo.setPreferredSize(new Dimension(220, inicial ? 44 : 32));
        if (campo instanceof JPasswordField) {
            campo.putClientProperty("FlatLaf.style", Map.of("arc", 8, "borderColor", borde,
                    "focusedBackground", superficie, "disabledBackground", superficie, "showRevealButton", true));
        } else {
            campo.putClientProperty("FlatLaf.style", Map.of("arc", 8, "borderColor", borde,
                    "focusedBackground", superficie, "disabledBackground", superficie));
        }
    }

    private JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setFont(Tema.fuenteInter(tamano));
        etiqueta.setForeground(paleta.texto());
        return etiqueta;
    }

    private void actualizarPaso() {
        btnContinuar.setVisible(!datosVerificados);
        btnVolver.setVisible(datosVerificados);
        btnCrear.setVisible(datosVerificados);
        getRootPane().setDefaultButton(datosVerificados ? btnCrear : btnContinuar);
        pack();
        GraphicsConfiguration pantalla = getGraphicsConfiguration();
        Rectangle limites = pantalla.getBounds();
        Insets bordes = Toolkit.getDefaultToolkit().getScreenInsets(pantalla);
        setSize(Math.min(getWidth(), limites.width - bordes.left - bordes.right),
                Math.min(getHeight(), limites.height - bordes.top - bordes.bottom));
        setLocationRelativeTo(getOwner());
    }

    private void registrar() {
        if (!datosVerificados || formulario == null) {
            return;
        }
        Persona datos;
        try {
            datos = datosRegistrados ? null : formulario.obtenerDatos();
        } catch (IllegalArgumentException e) {
            mostrarMensaje(e.getMessage(), Tema.ERROR);
            return;
        }

        char[] contrasena = txtContrasena.getPassword();
        char[] confirmacion = txtConfirmacion.getPassword();
        String error = contrasena.length == 0 || contrasena.length > 255
                ? "Ingresa una contraseña de 1 a 255 caracteres."
                : !Arrays.equals(contrasena, confirmacion) ? "Las contraseñas no coinciden" : null;
        if (error != null) {
            Arrays.fill(contrasena, '\0');
            Arrays.fill(confirmacion, '\0');
            mostrarMensaje(error, Tema.ERROR);
            return;
        }
        limpiarContrasenas();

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
            formulario.habilitarCampos(!procesando && !datosRegistrados);
        }
    }

    private void mostrarMensaje(String mensaje, Color color) {
        lblMensaje.setForeground(Tema.ERROR.equals(color)
                ? (oscuro ? Color.decode("#FFA7AD") : color) : paleta.textoSecundario());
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
