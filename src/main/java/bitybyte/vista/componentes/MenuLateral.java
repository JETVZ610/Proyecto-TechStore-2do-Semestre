package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.LinkedHashMap;
import java.util.Map;

public class MenuLateral extends JPanel {
    private final JPanel opciones = new JPanel();
    private final Map<String, JButton> botones = new LinkedHashMap<>();
    private JButton activo;

    public MenuLateral(Runnable cerrarSesion) {
        super(new BorderLayout(0, 12));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(18, 24, 18, 24));
        opciones.setLayout(new BoxLayout(opciones, BoxLayout.Y_AXIS));
        opciones.setOpaque(false);
        JPanel lista = new JPanel(new BorderLayout());
        lista.setOpaque(false);
        lista.add(opciones, BorderLayout.NORTH);
        JScrollPane scroll = new JScrollPane(lista);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        add(scroll, BorderLayout.CENTER);

        JButton salir = crearBoton("Cerrar sesión", 23);
        salir.addActionListener(e -> cerrarSesion.run());
        add(salir, BorderLayout.SOUTH);
    }

    public void agregarOpcion(String id, String texto, Runnable accion) {
        JButton boton = crearBoton(texto, 20);
        boton.setAlignmentX(Component.LEFT_ALIGNMENT);
        boton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        boton.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                ajustarFuente(boton);
            }
        });
        boton.addActionListener(e -> accion.run());
        botones.put(id, boton);
        opciones.add(boton);
        opciones.add(Box.createVerticalStrut(3));
    }

    public void agregarAccionNuevaVenta(Runnable accion) {
        JButton venta = new BotonDegradado("Nueva Venta", true, 20);
        venta.setAlignmentX(Component.LEFT_ALIGNMENT);
        venta.setPreferredSize(new Dimension(208, 55));
        venta.setMaximumSize(new Dimension(208, 55));
        venta.addActionListener(e -> accion.run());
        opciones.add(Box.createVerticalStrut(12));
        opciones.add(venta);
    }

    public void seleccionar(String id) {
        activo = botones.get(id);
        botones.values().forEach(this::ajustarFuente);
    }

    private void ajustarFuente(JButton boton) {
        int estilo = boton == activo ? Font.BOLD : Font.PLAIN;
        Font fuente = Tema.fuenteInter(20).deriveFont(estilo);
        Insets insets = boton.getInsets();
        int ancho = boton.getWidth() - insets.left - insets.right;
        if (ancho > 0) {
            for (int tamano = 20; tamano > 14 && boton.getFontMetrics(fuente).stringWidth(boton.getText()) > ancho; ) {
                fuente = fuente.deriveFont((float) --tamano);
            }
        }
        if (!fuente.equals(boton.getFont())) {
            boton.setFont(fuente);
        }
    }

    public void enfocarOpcionActual() {
        if (activo != null) {
            activo.requestFocusInWindow();
        }
    }

    private JButton crearBoton(String texto, int tamano) {
        JButton boton = BarraTienda.enlace(texto);
        boton.setFont(Tema.fuenteInter(tamano));
        boton.setHorizontalAlignment(SwingConstants.LEFT);
        boton.setMargin(new Insets(7, 13, 7, 13));
        boton.putClientProperty("FlatLaf.style", "borderWidth: 0; focusWidth: 1; focusColor: #36CAE3;"
                + " hoverForeground: #7AE5F5; pressedForeground: #7AE5F5;");
        return boton;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (getWidth() == 0 || getHeight() == 0) {
            return;
        }
        Graphics2D dibujo = (Graphics2D) g.create();
        dibujo.setPaint(new RadialGradientPaint(getWidth() * 1.18f, getHeight() * .52f,
                getHeight() * .74f, new float[]{0f, .35f, 1f},
                new Color[]{Color.decode("#51234E"), Color.decode("#101A39"), Color.decode("#070E1F")}));
        dibujo.fillRect(0, 0, getWidth(), getHeight());
        dibujo.dispose();
    }
}
