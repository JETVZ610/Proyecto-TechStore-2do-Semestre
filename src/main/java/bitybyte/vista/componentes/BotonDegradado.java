package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;

import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class BotonDegradado extends BotonVisual {
    private static final Color[] PRINCIPAL = colores("#98245D", "#DA337F", "#912050");
    private static final Color[] SECUNDARIO = colores("#090E1B", "#182642", "#09101E");
    private static final Color[] ADVERTENCIA = colores("#80232A", "#B9353D", "#7A2028");
    private static final Color[] PRINCIPAL_DESHABILITADO = colores("#68455A", "#795469", "#644456");
    private static final Color[] SECUNDARIO_DESHABILITADO = colores("#424952", "#535D6D", "#414956");
    private static final float[] PARADAS = {0f, .5f, 1f};
    private final boolean principal;
    private final boolean hoverAdvertencia;

    public BotonDegradado(String texto, boolean principal) {
        this(texto, principal, 31);
    }

    public BotonDegradado(String texto, boolean principal, int tamanoMaximo) {
        this(texto, principal, tamanoMaximo, false);
    }

    public BotonDegradado(String texto, boolean principal, int tamanoMaximo, boolean hoverAdvertencia) {
        super(texto);
        this.principal = principal;
        this.hoverAdvertencia = hoverAdvertencia;
        setContentAreaFilled(false);
        setOpaque(false);
        setMargin(new Insets(0, 10, 0, 10));
        Font base = Tema.fuenteInter(tamanoMaximo).deriveFont(Font.BOLD);
        setFont(base);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                ajustarTexto(base);
            }
        });
        addPropertyChangeListener("text", e -> ajustarTexto(base));
        setForeground(Color.WHITE);
        putClientProperty("FlatLaf.style", "arc: 18; focusWidth: 2; focusColor: #0891B2;"
                + " hoverForeground: #FFFFFF; focusedForeground: #FFFFFF; pressedForeground: #FFFFFF;"
                + " disabledText: #F0E9EE;");
    }

    private void ajustarTexto(Font base) {
        if (getWidth() == 0) {
            return;
        }
        Insets espacio = getInsets();
        int ancho = getWidth() - Math.max(36, espacio.left + espacio.right);
        int tamano = base.getSize();
        Font fuente = base;
        while (tamano > 13 && getFontMetrics(fuente).stringWidth(getText()) > ancho) {
            fuente = base.deriveFont((float) --tamano);
        }
        if (!fuente.equals(getFont())) {
            setFont(fuente);
        }
    }

    private static Color[] colores(String inicio, String centro, String fin) {
        return new Color[]{Color.decode(inicio), Color.decode(centro), Color.decode(fin)};
    }

    @Override
    protected void paintComponent(Graphics g) {
        int margen = 7;
        int ancho = getWidth() - 2 * margen;
        int alto = getHeight() - 2 * margen;
        if (ancho > 0 && alto > 0) {
            boolean hover = isEnabled() && getModel().isRollover();
            Color[] paleta = isEnabled() ? (principal ? PRINCIPAL : SECUNDARIO)
                    : (principal ? PRINCIPAL_DESHABILITADO : SECUNDARIO_DESHABILITADO);
            if (hoverAdvertencia && (hover || isEnabled() && getModel().isPressed())) {
                paleta = ADVERTENCIA;
            }
            if (hover || getModel().isPressed()) {
                paleta = paleta.clone();
                for (int i = 0; i < paleta.length; i++) {
                    paleta[i] = getModel().isPressed() ? paleta[i].darker() : aclarar(paleta[i]);
                }
            }
            Graphics2D dibujo = (Graphics2D) g.create();
            try {
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(new Color(0, 0, 0, hover ? 46 : 27));
                dibujo.fillRoundRect(margen + 3, margen + 4, ancho, alto, 19, 19);
                dibujo.setPaint(new LinearGradientPaint(margen, 0, margen + ancho, 0, PARADAS, paleta));
                dibujo.fillRoundRect(margen, margen, ancho, alto, 19, 19);
            } finally {
                dibujo.dispose();
            }
        }
        super.paintComponent(g);
    }

    private Color aclarar(Color color) {
        return new Color((int) (color.getRed() * .92 + 20),
                (int) (color.getGreen() * .92 + 20), (int) (color.getBlue() * .92 + 20));
    }
}
