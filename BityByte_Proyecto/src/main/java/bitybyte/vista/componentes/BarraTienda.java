package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.event.KeyEvent;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.Consumer;

public class BarraTienda extends JPanel {
    private final Map<String, JButton> opciones = new LinkedHashMap<>();
    private final CardLayout modosCentro = new CardLayout();
    private final JPanel centro = new JPanel(modosCentro);
    private final JTextField campoBusqueda = new JTextField(20);

    public BarraTienda(Runnable inicio, Runnable catalogo, Runnable categorias, Consumer<String> buscar,
                       Runnable carrito, Runnable perfil, Runnable compras, Runnable contrasena,
                       Runnable cerrarSesion, Supplier<String> nombre, BooleanSupplier oscuro, Runnable cambiarTema) {
        super(new BorderLayout(12, 0));
        setBorder(BorderFactory.createEmptyBorder(10, 24, 10, 24));
        setOpaque(false);
        ImageIcon imagen = new ImageIcon(BarraTienda.class.getResource("/marca/isotipo-oscuro.png"));
        JButton marca = icono(new ImageIcon(imagen.getImage().getScaledInstance(58, 58, Image.SCALE_SMOOTH)),
                "Bit&Byte · Inicio", inicio);
        marca.setLayout(new BorderLayout());
        marca.setIconTextGap(9);
        marca.setText("<html>Bit<span style='color:#1BB6D3'>&amp;</span>Byte</html>");
        marca.setFont(Tema.fuenteTechnoma(36));
        add(marca, BorderLayout.WEST);

        JPanel enlaces = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        enlaces.setOpaque(false);
        agregarEnlace(enlaces, "inicio", "Inicio", inicio);
        agregarEnlace(enlaces, "catalogo", "Catálogo", catalogo);
        agregarEnlace(enlaces, "categorias", "Categorías", categorias);
        JButton lupa = icono(new Icono("buscar"), "Buscar en el catálogo", this::abrirBusqueda);
        enlaces.add(lupa);
        centro.setOpaque(false);
        centro.add(centrar(enlaces), "navegacion");
        centro.add(centrar(crearBusqueda(buscar, lupa)), "busqueda");
        add(centro, BorderLayout.CENTER);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        acciones.setOpaque(false);
        acciones.add(icono(new Icono("carrito"), "Mi carrito", carrito));
        JButton usuario = icono(new Icono("perfil"), "Menú de perfil", null);
        usuario.addActionListener(e -> mostrarPerfil(usuario, nombre.get(), perfil, compras, contrasena,
                cerrarSesion, oscuro.getAsBoolean(), cambiarTema));
        acciones.add(usuario);
        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setOpaque(false);
        derecha.add(acciones);
        add(derecha, BorderLayout.EAST);
    }

    private JPanel centrar(JPanel contenido) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        panel.add(contenido);
        return panel;
    }

    private JPanel crearBusqueda(Consumer<String> buscar, JButton lupa) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
        panel.setOpaque(false);
        campoBusqueda.setFont(Tema.fuenteInter(14));
        campoBusqueda.putClientProperty("JTextField.placeholderText", "Buscar productos…");
        campoBusqueda.getAccessibleContext().setAccessibleName("Buscar productos");
        campoBusqueda.addActionListener(e -> {
            String texto = campoBusqueda.getText().trim();
            if (!texto.isEmpty()) {
                cerrarBusqueda();
                buscar.accept(texto);
            }
        });
        Runnable cancelar = () -> {
            cerrarBusqueda();
            lupa.requestFocusInWindow();
        };
        campoBusqueda.registerKeyboardAction(e -> cancelar.run(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
        JButton cerrar = enlace("×");
        cerrar.getAccessibleContext().setAccessibleName("Cerrar búsqueda");
        cerrar.addActionListener(e -> cancelar.run());
        panel.add(campoBusqueda);
        panel.add(cerrar);
        return panel;
    }

    private void abrirBusqueda() {
        modosCentro.show(centro, "busqueda");
        campoBusqueda.requestFocusInWindow();
    }

    public void cerrarBusqueda() {
        modosCentro.show(centro, "navegacion");
        campoBusqueda.setText("");
    }

    public void seleccionar(String id) {
        for (var opcion : opciones.entrySet()) {
            Font fuente = Tema.fuenteInter(17);
            opcion.getValue().setFont(opcion.getKey().equals(id)
                    ? fuente.deriveFont(Map.of(TextAttribute.UNDERLINE, TextAttribute.UNDERLINE_ON)) : fuente);
        }
    }

    private void agregarEnlace(JPanel panel, String id, String texto, Runnable accion) {
        JButton boton = enlace(texto);
        boton.setFont(Tema.fuenteInter(17));
        boton.addActionListener(e -> accion.run());
        opciones.put(id, boton);
        panel.add(boton);
    }

    static JButton icono(Icon imagen, String texto, Runnable accion) {
        JButton boton = enlace("");
        boton.setIcon(imagen);
        boton.setToolTipText(texto);
        boton.getAccessibleContext().setAccessibleName(texto);
        if (accion != null) {
            boton.addActionListener(e -> accion.run());
        }
        return boton;
    }

    static JButton enlace(String texto) {
        JButton boton = new BotonVisual(texto);
        boton.setMargin(new Insets(5, 8, 5, 8));
        boton.setForeground(Color.WHITE);
        boton.setContentAreaFilled(false);
        boton.putClientProperty("FlatLaf.style", "borderWidth: 0; focusWidth: 1; focusColor: #36CAE3;");
        return boton;
    }

    private void mostrarPerfil(JButton ancla, String nombre, Runnable perfil, Runnable compras,
                               Runnable contrasena, Runnable cerrarSesion, boolean oscuro, Runnable cambiarTema) {
        mostrarPerfil(ancla, nombre, "Cliente",
                new AccionPerfil("Mi perfil", perfil, "#28415C"),
                new AccionPerfil("Mis compras", compras, "#28415C"),
                new AccionPerfil(oscuro ? "Modo claro" : "Modo oscuro", cambiarTema, "#28415C"),
                new AccionPerfil("Cerrar sesión", cerrarSesion, "#28415C"),
                new AccionPerfil("Cambiar contraseña", contrasena, "#8A354A"));
    }

    record AccionPerfil(String texto, Runnable accion, String hover) {}

    static void mostrarPerfil(JButton ancla, String nombre, String rol, AccionPerfil... acciones) {
        JPopupMenu menu = new JPopupMenu();
        menu.putClientProperty("Popup.dropShadowPainted", false);
        menu.setBorder(BorderFactory.createEmptyBorder());
        menu.setOpaque(true);
        menu.setBackground(Color.decode("#18243D"));
        JPanel tarjeta = new JPanel(new MigLayout("insets 9, wrap 1, fillx, gapy 4", "[grow,fill]"));
        tarjeta.setBackground(Color.decode("#18243D"));
        JLabel persona = new JLabel(nombre);
        persona.setFont(Tema.fuenteInter(15).deriveFont(Font.BOLD));
        persona.setForeground(Color.WHITE);
        tarjeta.add(persona);
        JLabel tipo = new JLabel(rol);
        tipo.setForeground(Color.decode("#CBD5E1"));
        tarjeta.add(tipo, "gapbottom 5");
        for (AccionPerfil accion : acciones) {
            agregarAccion(tarjeta, menu, accion.texto(), accion.accion(), accion.hover());
        }
        menu.add(tarjeta);
        menu.show(ancla, ancla.getWidth() - menu.getPreferredSize().width, ancla.getHeight());
    }

    private static void agregarAccion(JPanel tarjeta, JPopupMenu menu, String texto, Runnable accion, String hover) {
        JButton boton = new BotonVisual(texto);
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.putClientProperty("FlatLaf.style", "arc: 7; borderWidth: 0; background: #18243D;"
                + " foreground: #FFFFFF; hoverForeground: #FFFFFF; pressedForeground: #FFFFFF;"
                + " hoverBackground: " + hover + "; pressedBackground: " + hover
                + "; focusedBackground: #263A55; focusColor: #36CAE3;");
        boton.addActionListener(e -> {
            menu.setVisible(false);
            accion.run();
        });
        tarjeta.add(boton);
    }

    record Icono(String tipo) implements Icon {
        @Override public int getIconWidth() { return 28; }
        @Override public int getIconHeight() { return 28; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.translate(x, y);
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujo.setColor(Color.WHITE);
            dibujo.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (tipo) {
                case "buscar" -> {
                    dibujo.drawOval(4, 4, 14, 14);
                    dibujo.drawLine(16, 16, 24, 24);
                }
                case "carrito" -> {
                    dibujo.drawPolyline(new int[]{2, 6, 9, 22, 26, 7}, new int[]{4, 4, 19, 19, 8, 8}, 6);
                    dibujo.fillOval(9, 22, 4, 4);
                    dibujo.fillOval(20, 22, 4, 4);
                }
                case "perfil" -> {
                    dibujo.drawOval(1, 1, 26, 26);
                    dibujo.fillOval(10, 6, 8, 8);
                    dibujo.fillRoundRect(6, 15, 16, 8, 8, 8);
                }
                case "menu" -> {
                    dibujo.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    for (int fila = 6; fila <= 22; fila += 8) {
                        dibujo.drawLine(2, fila, 26, fila);
                    }
                }
            }
            dibujo.dispose();
        }
    }
}
