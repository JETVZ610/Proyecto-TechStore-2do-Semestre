package bitybyte.vista.paneles;

import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

final class OpcionPago extends JToggleButton {
    private final Tema.PaletaAcceso paleta;

    OpcionPago(Metodo metodo, Tema.PaletaAcceso paleta, boolean compacta) {
        this(Imagen.de(metodo), metodo.nombre(), paleta, compacta);
    }

    private OpcionPago(Imagen imagen, String nombre, Tema.PaletaAcceso paleta, boolean compacta) {
        super(imagen == Imagen.OTRO ? nombre : imagen.etiqueta);
        setIcon(imagen.icono(this, compacta));
        this.paleta = paleta;
        getAccessibleContext().setAccessibleName(nombre);
        setFont(Tema.fuenteInter(compacta ? 12 : 14));
        setForeground(paleta.texto());
        setContentAreaFilled(false);
        setBorderPainted(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(compacta ? new Dimension(96, 85) : new Dimension(130, 132));
        if (compacta) {
            setMargin(new Insets(3, 4, 3, 4));
        }
        setVerticalAlignment(SwingConstants.CENTER);
        setVerticalTextPosition(SwingConstants.BOTTOM);
        setHorizontalTextPosition(SwingConstants.CENTER);
        setIconTextGap(compacta ? 4 : 7);
    }

    @Override protected void paintComponent(Graphics g) {
        if (isSelected() || (isEnabled() && (getModel().isRollover() || hasFocus()))) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color acento = paleta.textoHover();
            dibujo.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(),
                    isSelected() ? 44 : 20));
            dibujo.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
            dibujo.setColor(acento);
            dibujo.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 13, 13);
            dibujo.dispose();
        }
        super.paintComponent(g);
    }

    enum Imagen {
        DEBITO("Débito", "debito.png", 100),
        CREDITO("Crédito", "credito.png", 100),
        TRANSFERENCIA("Transferencia", "transferencia.png", 100),
        PAYPAL("Paypal", "paypal.png", 88),
        DEUNA("DeUna", "deuna.png", 84),
        EFECTIVO("Efectivo", null, 0),
        OTRO("Pago", null, 0);

        private final String etiqueta;
        private final String archivo;
        private final int tamano;
        private Set<JComponent> esperando = Collections.newSetFromMap(new WeakHashMap<>());
        private ImageIcon grande;
        private boolean solicitada;

        Imagen(String etiqueta, String archivo, int tamano) {
            this.etiqueta = etiqueta;
            this.archivo = archivo;
            this.tamano = tamano;
        }

        static Imagen de(Metodo metodo) {
            return switch (metodo.nombre().strip().toLowerCase(Locale.ROOT)) {
                case "tarjeta de débito", "tarjeta de debito", "débito", "debito" -> DEBITO;
                case "tarjeta de crédito", "tarjeta de credito", "crédito", "credito" -> CREDITO;
                case "transferencia bancaria", "transferencia" -> TRANSFERENCIA;
                case "paypal" -> PAYPAL;
                case "deuna" -> DEUNA;
                case "efectivo" -> EFECTIVO;
                default -> OTRO;
            };
        }

        private Icon icono(JComponent boton, boolean compacta) {
            if (archivo != null && esperando != null) {
                esperando.add(boton);
                if (!solicitada) {
                    solicitada = true;
                    CargadorImagenes.cargarEnSegundoPlano(
                            () -> CargadorImagenes.cargar("imagenes/pagos/" + archivo, tamano, tamano), icono -> {
                                grande = icono;
                                esperando.forEach(JComponent::repaint);
                                esperando = null;
                            });
                }
            }
            return new Icon() {
                @Override public int getIconWidth() { return compacta ? 66 : 108; }
                @Override public int getIconHeight() { return compacta ? 56 : 100; }

                @Override public void paintIcon(Component componente, Graphics dibujo, int x, int y) {
                    if (grande != null) {
                        if (compacta) {
                            int ancho = Math.max(1, Math.round(grande.getIconWidth() * .56f));
                            int alto = Math.max(1, Math.round(grande.getIconHeight() * .56f));
                            Graphics2D pincel = (Graphics2D) dibujo.create();
                            try {
                                pincel.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                        RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                                pincel.drawImage(grande.getImage(), x + (getIconWidth() - ancho) / 2,
                                        y + (getIconHeight() - alto) / 2, ancho, alto, componente);
                            } finally {
                                pincel.dispose();
                            }
                        } else {
                            grande.paintIcon(componente, dibujo,
                                    x + (getIconWidth() - grande.getIconWidth()) / 2,
                                    y + (getIconHeight() - grande.getIconHeight()) / 2);
                        }
                    } else if (Imagen.this == EFECTIVO) {
                        dibujarEfectivo(dibujo, x, y, getIconWidth(), getIconHeight());
                    }
                }
            };
        }

        private static void dibujarEfectivo(Graphics g, int x, int y, int ancho, int alto) {
            Graphics2D dibujo = (Graphics2D) g.create();
            dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int lado = Math.min(ancho, alto);
            dibujo.translate(x + (ancho - lado) / 2.0, y + (alto - lado) / 2.0);
            dibujo.scale(lado / 56.0, lado / 56.0);
            dibujo.setColor(Color.decode("#187C59"));
            dibujo.fillRoundRect(4, 14, 44, 27, 7, 7);
            dibujo.setColor(Color.decode("#2CC68C"));
            dibujo.fillRoundRect(8, 10, 44, 27, 7, 7);
            dibujo.setColor(Color.decode("#176747"));
            dibujo.drawRoundRect(12, 14, 36, 19, 5, 5);
            dibujo.setColor(Color.decode("#B5F5DC"));
            dibujo.fillOval(22, 15, 16, 16);
            dibujo.setColor(Color.decode("#176747"));
            dibujo.setFont(Tema.FUENTE_NEGRITA.deriveFont(12f));
            dibujo.drawString("$", 26, 28);
            dibujo.dispose();
        }
    }
}
