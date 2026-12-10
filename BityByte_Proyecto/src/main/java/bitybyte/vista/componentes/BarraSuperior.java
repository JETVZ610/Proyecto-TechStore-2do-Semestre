package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;

public class BarraSuperior extends JPanel {
    private final JButton menu;

    public BarraSuperior(String nombre, String rol, Runnable alternarMenu, Runnable cambiarContrasena,
                         java.util.function.BooleanSupplier oscuro, Runnable cambiarTema, Runnable cerrarSesion) {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        setPreferredSize(new Dimension(0, 96));
        setBorder(BorderFactory.createEmptyBorder(10, 18, 10, 18));

        JPanel marca = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        marca.setOpaque(false);
        menu = BarraTienda.icono(new BarraTienda.Icono("menu"), "Abrir menú", alternarMenu);
        marca.add(menu);
        ImageIcon original = new ImageIcon(getClass().getResource("/marca/isotipo-oscuro.png"));
        JLabel logo = new JLabel("<html>Bit<span style='color:#1BB6D3'>&amp;</span>Byte</html>",
                new ImageIcon(original.getImage().getScaledInstance(58, 58, Image.SCALE_SMOOTH)), SwingConstants.LEFT);
        logo.setIconTextGap(9);
        logo.setFont(Tema.fuenteTechnoma(36));
        logo.setForeground(Color.WHITE);
        marca.add(logo);
        JPanel linea = new JPanel();
        linea.setBackground(new Color(255, 255, 255, 170));
        linea.setPreferredSize(new Dimension(1, 39));
        marca.add(linea);
        JLabel empresarial = new JLabel("Empresarial");
        empresarial.setFont(Tema.fuenteInter(18));
        empresarial.setForeground(Color.WHITE);
        marca.add(empresarial);
        JPanel izquierda = new JPanel(new GridBagLayout());
        izquierda.setOpaque(false);
        izquierda.add(marca);
        add(izquierda, BorderLayout.WEST);

        JPanel usuario = new JPanel();
        usuario.setOpaque(false);
        usuario.setLayout(new BoxLayout(usuario, BoxLayout.Y_AXIS));
        JLabel persona = new JLabel(nombre);
        persona.setFont(Tema.fuenteInter(16).deriveFont(Font.BOLD));
        persona.setForeground(Color.WHITE);
        persona.setAlignmentX(Component.RIGHT_ALIGNMENT);
        JLabel tipo = new JLabel(rol);
        tipo.setFont(Tema.FUENTE_NORMAL);
        tipo.setForeground(new Color(218, 211, 232));
        tipo.setAlignmentX(Component.RIGHT_ALIGNMENT);
        usuario.add(persona);
        usuario.add(tipo);

        JButton perfil = BarraTienda.icono(new BarraTienda.Icono("perfil"), "Menú de perfil", null);
        perfil.addActionListener(e -> BarraTienda.mostrarPerfil(perfil, nombre, rol,
                new BarraTienda.AccionPerfil(oscuro.getAsBoolean() ? "Modo claro" : "Modo oscuro", cambiarTema, "#28415C"),
                new BarraTienda.AccionPerfil("Cerrar sesión", cerrarSesion, "#28415C"),
                new BarraTienda.AccionPerfil("Cambiar contraseña", cambiarContrasena, "#8A354A")));
        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setOpaque(false);
        derecha.add(usuario);
        derecha.add(perfil, new GridBagConstraints(1, 0, 1, 1, 0, 0,
                GridBagConstraints.CENTER, GridBagConstraints.NONE, new Insets(0, 13, 0, 0), 0, 0));
        add(derecha, BorderLayout.EAST);
    }

    public void indicarMenuAbierto(boolean abierto) {
        String texto = abierto ? "Cerrar menú" : "Abrir menú";
        menu.setToolTipText(texto);
        menu.getAccessibleContext().setAccessibleName(texto);
    }

    public void enfocarMenu() {
        menu.requestFocusInWindow();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() == 0 || getHeight() == 0) {
            return;
        }
        Graphics2D dibujo = (Graphics2D) g.create();
        dibujo.setPaint(new RadialGradientPaint(getWidth() * .68f, getHeight() * 1.25f,
                getWidth() * .61f, new float[]{0f, .33f, .73f, 1f},
                new Color[]{Color.decode("#A53374"), Color.decode("#52254F"),
                        Color.decode("#101936"), Color.decode("#080F20")}));
        dibujo.fillRect(0, 0, getWidth(), getHeight());
        dibujo.dispose();
    }
}
