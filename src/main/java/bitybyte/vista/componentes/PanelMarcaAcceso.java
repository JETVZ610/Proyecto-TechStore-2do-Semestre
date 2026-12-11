package bitybyte.vista.componentes;

import bitybyte.utilidades.CargadorImagenes;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;

public class PanelMarcaAcceso extends JPanel {

    private static final Color INICIO = Color.decode("#121827");
    private static final Color VIOLETA = Color.decode("#302035");
    private static final Color MAGENTA = Color.decode("#772A56");
    private static final Color ROSA = Color.decode("#E23889");
    private static final BufferedImage LOGO = cargarImagen("central-oscuro.png", 4);
    private static final BufferedImage ICONO = cargarImagen("isotipo-claro.png", 16);
    private static final ImageIcon ISOTIPO_BARRA = CargadorImagenes.cargarMarca("isotipo-oscuro.png", 58, 58);

    public PanelMarcaAcceso() {
        getAccessibleContext().setAccessibleName("Bit&Byte");
    }

    public static Image iconoVentana() {
        return ICONO;
    }

    static ImageIcon isotipoBarra() {
        return ISOTIPO_BARRA;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int ancho = getWidth();
        int alto = getHeight();
        if (ancho <= 0 || alto <= 0) {
            return;
        }

        Graphics2D dibujo = (Graphics2D) g.create();
        try {
            dibujo.setPaint(new LinearGradientPaint(0, 0, ancho, alto,
                    new float[]{0f, .34f, .57f, .84f, 1f},
                    new Color[]{INICIO, INICIO, VIOLETA, MAGENTA, ROSA}));
            dibujo.fillRect(0, 0, ancho, alto);

            double escala = Math.min(ancho * .91 / LOGO.getWidth(), alto * .63 / LOGO.getHeight());
            int anchoLogo = (int) Math.round(LOGO.getWidth() * escala);
            int altoLogo = (int) Math.round(LOGO.getHeight() * escala);
            dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            dibujo.drawImage(LOGO, (ancho - anchoLogo) / 2,
                    (int) (alto * .466 - altoLogo / 2.0), anchoLogo, altoLogo, this);
        } finally {
            dibujo.dispose();
        }
    }

    private static BufferedImage cargarImagen(String nombre, int reduccion) {
        try (InputStream datos = PanelMarcaAcceso.class.getResourceAsStream("/marca/" + nombre)) {
            if (datos == null) {
                throw new IOException("Recurso de marca ausente: " + nombre);
            }
            try (ImageInputStream entrada = ImageIO.createImageInputStream(datos)) {
                Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
                if (!lectores.hasNext()) {
                    throw new IOException("Imagen de marca inválida: " + nombre);
                }
                ImageReader lector = lectores.next();
                try {
                    lector.setInput(entrada, true, true);
                    ImageReadParam parametros = lector.getDefaultReadParam();
                    parametros.setSourceSubsampling(reduccion, reduccion, 0, 0);
                    return lector.read(0, parametros);
                } finally {
                    lector.dispose();
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo cargar la identidad visual de Bit&Byte.", e);
        }
    }
}
