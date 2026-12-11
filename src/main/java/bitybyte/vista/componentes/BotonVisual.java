package bitybyte.vista.componentes;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

/** Agranda la pintura sin desplazar los controles vecinos ni cambiar su área de clic. */
public class BotonVisual extends JButton {
    private boolean sombra;

    public BotonVisual(String texto) {
        super(texto);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    @Override
    public void paint(Graphics g) {
        if (sombra && getWidth() > 16 && getHeight() > 16) {
            pintarConSombra(g);
            return;
        }
        pintarConEscala(this, g, super::paint);
    }

    public void aplicarSombra() {
        sombra = true;
    }

    private void pintarConSombra(Graphics g) {
        Graphics2D dibujo = (Graphics2D) g.create();
        try {
            boolean hover = isEnabled() && getModel().isRollover();
            int margen = hover ? 3 : 6;
            int ancho = getWidth() - 2 * margen;
            int alto = getHeight() - 2 * margen;
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            dibujo.setColor(new Color(0, 0, 0, hover ? 36 : 18));
            dibujo.fillRoundRect(margen + 2, margen + 3, ancho, alto, 14, 14);
            dibujo.translate(margen, margen);
            dibujo.scale((double) ancho / getWidth(), (double) alto / getHeight());
            super.paint(dibujo);
        } finally {
            dibujo.dispose();
        }
    }

    public static void pintarConEscala(AbstractButton boton, Graphics g, Consumer<Graphics> pintar) {
        if (!boton.isEnabled() || !boton.getModel().isRollover()) {
            pintar.accept(g);
            return;
        }
        Graphics2D dibujo = (Graphics2D) g.create();
        try {
            double escala = 1.04;
            dibujo.translate(boton.getWidth() * (1 - escala) / 2,
                    boton.getHeight() * (1 - escala) / 2);
            dibujo.scale(escala, escala);
            pintar.accept(dibujo);
        } finally {
            dibujo.dispose();
        }
    }
}
