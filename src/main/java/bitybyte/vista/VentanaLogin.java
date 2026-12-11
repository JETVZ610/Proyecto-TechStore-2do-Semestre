package bitybyte.vista;

import bitybyte.DAO.ClienteOnlineDAO;
import bitybyte.DAO.EmpleadoDAO;
import bitybyte.modelo.personas.ClienteOnline;
import bitybyte.modelo.personas.Empleado;
import bitybyte.sesion.Sesion;
import bitybyte.sesion.Sesion.TipoAcceso;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.PanelMarcaAcceso;
import bitybyte.vista.componentes.BotonVisual;
import bitybyte.vista.paneles.DialogoRegistroClienteOnline;
import bitybyte.vista.componentes.DialogoContrasena;
import com.formdev.flatlaf.ui.FlatPasswordFieldUI;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.font.TextAttribute;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class VentanaLogin extends JFrame {

    private static final Color FONDO_CAMPO = Color.decode("#FCFCFC");
    private static final Color FONDO_OJO_HOVER = Color.decode("#E7E9EE");
    private static final Color FONDO_OJO_PRESIONADO = Color.decode("#D7DBE2");

    private final JToggleButton btnCliente = new AccesoVisual("Cliente");
    private final JToggleButton btnEmpleado = new AccesoVisual("Empleado");
    private final JButton btnTema = new BotonVisual("");
    private final JLabel titulo = new JLabel();
    private final JLabel subtitulo = new JLabel("Acceso");
    private final JLabel lblCorreo = new JLabel("Correo electrónico");
    private final JLabel lblContrasena = new JLabel("Contraseña");

    private final JTextField txtCorreo = new JTextField();

    private final JPasswordField txtContrasena =
            new JPasswordField();

    private final JButton btnIngresar = new BotonIngresar();

    private final Consumer<Sesion> alAutenticar;
    private final JButton btnCrearCuenta = new BotonVisual("Crear cuenta");
    private final JButton btnRecuperar = new BotonVisual("Olvidé mi contraseña");

    private boolean oscuro = Tema.leerModoOscuro();
    private Tema.PaletaAcceso paleta;
    private JPanel panelAcceso;

    public VentanaLogin(Consumer<Sesion> alAutenticar) {

        this.alAutenticar = Objects.requireNonNull(alAutenticar);

        setTitle("Bit&Byte | Inicio de sesión");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        inicializarComponentes();
        Rectangle disponible = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new Dimension(Math.min(760, disponible.width), Math.min(480, disponible.height)));
        setSize(Math.min(1000, disponible.width), Math.min(700, disponible.height));
        setLocationRelativeTo(null);

        btnIngresar.addActionListener(e -> iniciarSesion());
        btnCrearCuenta.addActionListener(e -> abrirRegistroCliente());
        btnRecuperar.addActionListener(e -> abrirRecuperacion());
        btnCliente.addItemListener(e -> actualizarTipoAcceso());
        btnEmpleado.addItemListener(e -> actualizarTipoAcceso());

        getRootPane().setDefaultButton(btnIngresar);
    }

    private void inicializarComponentes() {
        JPanel contenedor = new JPanel(new GridBagLayout());
        JPanel marca = new PanelMarcaAcceso();
        JPanel acceso = crearPanelAcceso();
        marca.setPreferredSize(new Dimension(0, 0));
        acceso.setPreferredSize(new Dimension(0, 0));
        GridBagConstraints columnas = new GridBagConstraints();
        columnas.gridy = 0;
        columnas.weighty = 1;
        columnas.fill = GridBagConstraints.BOTH;
        columnas.gridx = 0;
        columnas.weightx = .442;
        contenedor.add(marca, columnas);
        columnas.gridx = 1;
        columnas.weightx = .558;
        contenedor.add(acceso, columnas);
        setIconImage(PanelMarcaAcceso.iconoVentana());
        setContentPane(contenedor);
    }

    private JPanel crearPanelAcceso() {
        JPanel panel = new JPanel(new MigLayout("insets 8px 20px, gap 0, fill, wrap 1",
                "[grow]", "[28px!][grow,center][10px!]"));
        configurarEnlace(btnTema, 13);
        btnTema.addActionListener(e -> {
            oscuro = !oscuro;
            aplicarPaleta();
            Tema.guardarModoOscuro(oscuro);
        });
        panel.add(btnTema, "al right");

        JPanel formulario = new JPanel(new MigLayout("insets 0, wrap 1, gap 0", "[334px!]"));
        formulario.setOpaque(false);

        Font technoma = new Font("Technoma", Font.PLAIN, 73);
        if (technoma.getFamily().equalsIgnoreCase("Technoma")) {
            titulo.setFont(technoma);
            titulo.setText("Bienvenido!");
        }
        titulo.setHorizontalAlignment(SwingConstants.CENTER);
        subtitulo.setHorizontalAlignment(SwingConstants.CENTER);
        subtitulo.setFont(Tema.fuenteInter(24));
        formulario.add(titulo, "growx, h 74px!, gapbottom 14px");
        formulario.add(subtitulo, "growx, gapbottom 14px");

        ButtonGroup tiposAcceso = new ButtonGroup();
        tiposAcceso.add(btnCliente);
        tiposAcceso.add(btnEmpleado);
        btnCliente.setSelected(true);
        JPanel opciones = new JPanel(new MigLayout("insets 0, fillx, gap 12",
                "[grow,fill][grow,fill]"));
        opciones.setOpaque(false);
        configurarEnlace(btnCliente, 22);
        configurarEnlace(btnEmpleado, 22);
        opciones.add(btnCliente, "h 34px!");
        opciones.add(btnEmpleado, "h 34px!");
        formulario.add(opciones, "growx, gapbottom 56px");

        txtCorreo.putClientProperty("JTextField.placeholderText", "Ingresa aquí tu correo");
        txtContrasena.putClientProperty("JTextField.placeholderText", "Ingresa aquí tu contraseña");
        configurarCampo(txtCorreo, false);
        configurarCampo(txtContrasena, true);
        agregarCampo(formulario, lblCorreo, txtCorreo, 18);
        agregarCampo(formulario, lblContrasena, txtContrasena, 0);

        configurarEnlace(btnRecuperar, 13);
        configurarEnlace(btnCrearCuenta, 13);
        formulario.add(btnRecuperar, "al right, gapbottom 57px");
        btnIngresar.setFont(Tema.fuenteInter(23).deriveFont(Font.BOLD));
        btnIngresar.setContentAreaFilled(false);
        btnIngresar.setRolloverEnabled(true);
        btnIngresar.setForeground(Color.WHITE);
        btnIngresar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnIngresar.putClientProperty("FlatLaf.style",
                "arc: 2; borderWidth: 0; focusWidth: 2; focusColor: #0891B2;"
                        + " hoverForeground: #FFFFFF;"
                        + " pressedForeground: #FFFFFF; focusedForeground: #FFFFFF;");
        formulario.add(btnIngresar, "w 264px!, h 51px!, al center");
        JPanel registro = new JPanel(new MigLayout("insets 0, gap 0", "[grow,center]", "[26px!]"));
        registro.setOpaque(false);
        registro.add(btnCrearCuenta, "al center");
        formulario.add(registro, "growx, gaptop 4px");

        panelAcceso = panel;
        aplicarPaleta();
        panel.add(formulario, "al center");

        JScrollPane desplazamiento = new JScrollPane(panel);
        desplazamiento.setBorder(BorderFactory.createEmptyBorder());
        desplazamiento.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        JLayeredPane capas = new JLayeredPane();
        capas.setLayout(new MigLayout("insets 0, gap 0, fill"));
        capas.add(desplazamiento, "grow, push");

        JLabel selloEco = new JLabel();
        selloEco.getAccessibleContext().setAccessibleName("Eco Friendly");
        selloEco.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 20));
        capas.setLayer(selloEco, JLayeredPane.PALETTE_LAYER);
        capas.add(selloEco, "pos 1.0al 1.0al");
        CargadorImagenes.cargarEnSegundoPlano(
                () -> CargadorImagenes.cargarMarca("eco-friendly.png", 64, 60), selloEco::setIcon);

        JPanel contenedor = new JPanel(new BorderLayout());
        contenedor.add(capas);
        return contenedor;
    }

    private void agregarCampo(JPanel formulario, JLabel etiqueta,
                              JTextField campo, int espacio) {
        etiqueta.setFont(Tema.fuenteInter(20));
        etiqueta.setLabelFor(campo);
        formulario.add(etiqueta, "gapbottom 3px");
        formulario.add(campo, "growx, h 43px!, gapbottom " + espacio + "px");
    }

    private void configurarCampo(JTextField campo, boolean contrasena) {
        campo.setFont(Tema.fuenteInter(14));
        campo.setBackground(FONDO_CAMPO);
        campo.setForeground(Color.decode("#172033"));
        campo.setCaretColor(Color.decode("#172033"));
        if (contrasena) {
            campo.setUI(new FlatPasswordFieldUI() {
                @Override
                protected JToggleButton createRevealButton() {
                    JToggleButton boton = super.createRevealButton();
                    if (boton.getIcon() != null) {
                        boton.setIcon(new IconoOjo(boton.getIcon()));
                    }
                    boton.setRolloverEnabled(true);
                    boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    return boton;
                }
            });
        }
        campo.putClientProperty("FlatLaf.style",
                "arc: 4; borderWidth: 2; borderColor: #C4C4C6;"
                        + " focusWidth: 1; focusedBorderColor: #0891B2; focusColor: #0891B2;"
                        + " placeholderForeground: #656B78;"
                        + (contrasena ? " showRevealButton: true;" : ""));
    }

    private void configurarEnlace(AbstractButton boton, float tamano) {
        Font fuente = Tema.fuenteInter(tamano);
        Font subrayada = fuente.deriveFont(Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON));
        boton.setFont(fuente);
        boton.setContentAreaFilled(false);
        boton.setBorderPainted(false);
        boton.setFocusPainted(false);
        boton.setRequestFocusEnabled(false);
        boton.setRolloverEnabled(true);
        boton.setMargin(new Insets(2, 4, 2, 4));
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.addChangeListener(e -> actualizarColorEnlace(boton));
        boton.addItemListener(e -> actualizarSubrayado(boton, fuente, subrayada));
        boton.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent evento) {
                actualizarSubrayado(boton, fuente, subrayada);
            }

            @Override
            public void focusLost(FocusEvent evento) {
                actualizarSubrayado(boton, fuente, subrayada);
            }
        });
        actualizarSubrayado(boton, fuente, subrayada);
    }

    private void actualizarSubrayado(AbstractButton boton, Font fuente, Font subrayada) {
        boton.setFont(boton.isSelected() || boton.isFocusOwner() ? subrayada : fuente);
    }

    private void actualizarColorEnlace(AbstractButton boton) {
        if (paleta == null) {
            return;
        }
        Color texto = boton.isSelected() ? paleta.texto() : paleta.textoSecundario();
        if (boton.isEnabled() && boton.getModel().isRollover()) {
            texto = paleta.textoHover();
        }
        boton.setForeground(texto);
    }

    private void actualizarTipoAcceso() {
        btnCrearCuenta.setVisible(btnCliente.isSelected());
        actualizarColorEnlace(btnCliente);
        actualizarColorEnlace(btnEmpleado);
    }

    private void aplicarPaleta() {
        paleta = Tema.paletaAcceso(oscuro);
        panelAcceso.setBackground(paleta.fondo());
        titulo.setForeground(oscuro ? Color.WHITE : Color.BLACK);
        subtitulo.setForeground(paleta.texto());
        lblCorreo.setForeground(paleta.texto());
        lblContrasena.setForeground(paleta.texto());
        actualizarColorEnlace(btnRecuperar);
        actualizarColorEnlace(btnCrearCuenta);
        actualizarColorEnlace(btnTema);
        btnTema.setText(oscuro ? "Modo claro" : "Modo oscuro");
        actualizarTipoAcceso();
        panelAcceso.repaint();
    }

    private static class AccesoVisual extends JToggleButton {
        AccesoVisual(String texto) {
            super(texto);
        }

        @Override
        public void paint(Graphics g) {
            BotonVisual.pintarConEscala(this, g, super::paint);
        }
    }

    private class BotonIngresar extends BotonVisual {

        private BotonIngresar() {
            super("Ingresar");
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (getWidth() > 16 && getHeight() > 16) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    Color inicio = paleta.inicioAccion();
                    Color fin = paleta.finAccion();
                    if (!isEnabled()) {
                        inicio = Color.decode("#545863");
                        fin = Color.decode("#363B45");
                    } else if (getModel().isPressed()) {
                        inicio = inicio.darker();
                        fin = fin.darker();
                    } else if (getModel().isRollover()) {
                        inicio = paleta.inicioAccionHover();
                        fin = paleta.finAccionHover();
                    }
                    int margen = 7;
                    int ancho = getWidth() - 2 * margen;
                    int alto = getHeight() - 2 * margen;
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (isEnabled() && getModel().isRollover()) {
                        dibujo.setColor(new Color(0, 0, 0, 42));
                        dibujo.fillRoundRect(margen + 2, margen + 2, ancho, alto, 14, 14);
                    }
                    dibujo.setPaint(new GradientPaint(margen, 0, inicio, margen + ancho, 0, fin));
                    dibujo.fillRoundRect(margen, margen, ancho, alto, 14, 14);
                } finally {
                    dibujo.dispose();
                }
            }
            super.paintComponent(g);
        }
    }

    private record IconoOjo(Icon original) implements Icon {

        @Override
        public int getIconWidth() {
            return original.getIconWidth() + 8;
        }

        @Override
        public int getIconHeight() {
            return original.getIconHeight() + 8;
        }

        @Override
        public void paintIcon(Component componente, Graphics g, int x, int y) {
            if (componente instanceof AbstractButton boton && boton.isEnabled()
                    && boton.getModel().isRollover()) {
                Graphics2D dibujo = (Graphics2D) g.create();
                try {
                    dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                            RenderingHints.VALUE_ANTIALIAS_ON);
                    dibujo.setColor(boton.getModel().isPressed() ? FONDO_OJO_PRESIONADO : FONDO_OJO_HOVER);
                    dibujo.fillRoundRect(x, y, getIconWidth(), getIconHeight(), 6, 6);
                } finally {
                    dibujo.dispose();
                }
            }
            original.paintIcon(componente, g, x + 4, y + 4);
        }
    }

    private void abrirRegistroCliente() {
        String correo = new DialogoRegistroClienteOnline(this).abrir();
        if (correo != null) {
            txtCorreo.setText(correo);
            txtContrasena.setText("");
            mostrarMensaje("Cuenta creada. Ya puedes ingresar como cliente online.",
                    JOptionPane.INFORMATION_MESSAGE);
            txtContrasena.requestFocusInWindow();
        }
    }

    private void abrirRecuperacion() {
        TipoAcceso tipo = btnCliente.isSelected() ? TipoAcceso.CLIENTE_ONLINE : TipoAcceso.EMPLEADO;
        String correo = DialogoContrasena.recuperar(this, tipo, txtCorreo.getText().trim());
        if (correo != null) {
            txtCorreo.setText(correo);
            txtContrasena.setText("");
            txtContrasena.requestFocusInWindow();
        }
    }

    private void iniciarSesion() {

        String correo = txtCorreo.getText().trim();

        if (correo.length() > 150
                || !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            mostrarMensaje(
                    "Ingresa un correo electrónico válido.",
                    JOptionPane.WARNING_MESSAGE);

            txtCorreo.requestFocusInWindow();

            return;
        }

        char[] contrasena = txtContrasena.getPassword();

        if (contrasena.length == 0) {

            mostrarMensaje(
                    "Ingresa tu contraseña.",
                    JOptionPane.WARNING_MESSAGE);

            txtContrasena.requestFocusInWindow();

            return;
        }

        boolean accesoCliente = btnCliente.isSelected();

        establecerProcesando(true);

        SwingWorker<Sesion, Void> worker =
                new SwingWorker<>() {

                    @Override
                    protected Sesion doInBackground() throws Exception {

                        try {

                            String clave = new String(contrasena);

                            if (accesoCliente) {

                                ClienteOnline cliente =
                                        new ClienteOnlineDAO()
                                                .autenticar(correo, clave);

                                return cliente == null
                                        ? null
                                        : Sesion.paraClienteOnline(cliente);

                            } else {

                                Empleado empleado =
                                        new EmpleadoDAO()
                                                .autenticar(correo, clave);

                                return empleado == null
                                        ? null
                                        : Sesion.paraEmpleado(empleado);
                            }

                        } finally {

                            Arrays.fill(contrasena, '\0');
                        }
                    }

                    @Override
                    protected void done() {

                        establecerProcesando(false);
                        txtContrasena.setText("");

                        Sesion sesion;

                        try {

                            sesion = get();

                        } catch (InterruptedException e) {

                            Thread.currentThread().interrupt();

                            mostrarMensaje(
                                    "La autenticación fue interrumpida.",
                                    JOptionPane.ERROR_MESSAGE);

                            return;

                        } catch (ExecutionException e) {

                            System.err.println(
                                    "Error de autenticación: " +
                                            e.getCause().getClass().getSimpleName());

                            mostrarMensaje(
                                    "No fue posible completar la autenticación.\n" +
                                            "Comprueba la conexión con la base de datos.",
                                    JOptionPane.ERROR_MESSAGE);

                            return;
                        }

                        if (sesion == null) {

                            mostrarMensaje(
                                    "Credenciales incorrectas o cuenta inactiva.",
                                    JOptionPane.WARNING_MESSAGE);

                            txtContrasena.requestFocusInWindow();

                            return;
                        }

                        alAutenticar.accept(sesion);

                        dispose();
                    }
                };

        worker.execute();
    }

    private void establecerProcesando(boolean procesando) {

        btnCliente.setEnabled(!procesando);
        btnEmpleado.setEnabled(!procesando);
        txtCorreo.setEnabled(!procesando);
        txtContrasena.setEnabled(!procesando);
        btnIngresar.setEnabled(!procesando);
        btnCrearCuenta.setEnabled(!procesando);
        btnRecuperar.setEnabled(!procesando);

        btnIngresar.setText(
                procesando ? "Validando..." : "Ingresar");

        setCursor(Cursor.getPredefinedCursor(
                procesando
                        ? Cursor.WAIT_CURSOR
                        : Cursor.DEFAULT_CURSOR));
    }

    private void mostrarMensaje(String mensaje, int tipo) {

        JOptionPane.showMessageDialog(
                this,
                mensaje,
                "Bit&Byte",
                tipo
        );
    }
}
