package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Map;

public class SelectorFecha extends JPanel {
    private static final Locale ESPANOL = Locale.forLanguageTag("es-EC");
    private static final DateTimeFormatter MES = DateTimeFormatter.ofPattern("LLLL yyyy", ESPANOL);
    private static final DateTimeFormatter DIA = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(ESPANOL);

    private final JTextField campo = new JTextField(10);
    private final JButton abrir = new BotonVisual("");
    private final Runnable alConfirmar;
    private boolean oscuro;

    public SelectorFecha(String nombre, Runnable alConfirmar) {
        super(new BorderLayout(4, 0));
        this.alConfirmar = alConfirmar;
        setOpaque(false);
        campo.setFont(Tema.FUENTE_NORMAL);
        campo.putClientProperty("JTextField.placeholderText", "AAAA-MM-DD");
        campo.getAccessibleContext().setAccessibleName(nombre);
        campo.addActionListener(e -> alConfirmar.run());
        abrir.setPreferredSize(new Dimension(38, 40));
        abrir.setToolTipText("Elegir fecha: " + nombre);
        abrir.getAccessibleContext().setAccessibleName(abrir.getToolTipText());
        abrir.setIcon(new Icon() {
            @Override public int getIconWidth() { return 16; }
            @Override public int getIconHeight() { return 16; }

            @Override public void paintIcon(Component componente, Graphics g, int x, int y) {
                Graphics2D dibujo = (Graphics2D) g.create();
                dibujo.translate(x, y);
                dibujo.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                dibujo.setColor(componente.getForeground());
                dibujo.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                dibujo.drawRoundRect(1, 3, 14, 12, 3, 3);
                dibujo.drawLine(1, 7, 15, 7);
                dibujo.drawLine(5, 1, 5, 5);
                dibujo.drawLine(11, 1, 11, 5);
                dibujo.fillRect(5, 10, 2, 2);
                dibujo.fillRect(9, 10, 2, 2);
                dibujo.dispose();
            }
        });
        abrir.addActionListener(e -> {
            Calendario calendario = new Calendario();
            calendario.show(abrir, abrir.getWidth() - calendario.getPreferredSize().width, abrir.getHeight() + 3);
        });
        add(campo, BorderLayout.CENTER);
        add(abrir, BorderLayout.EAST);
    }

    public void aplicarTema(boolean oscuro) {
        this.oscuro = oscuro;
    }

    @Override public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        campo.setEnabled(enabled);
        abrir.setEnabled(enabled);
    }

    public void asociarEtiqueta(JLabel etiqueta) {
        etiqueta.setLabelFor(campo);
    }

    public LocalDate getFecha() {
        String texto = campo.getText().trim();
        return texto.isEmpty() ? null : LocalDate.parse(texto);
    }

    public void setFecha(LocalDate fecha) {
        campo.setText(fecha == null ? "" : fecha.toString());
    }

    private final class Calendario extends JPopupMenu {
        private final Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        private final Color superficie = Color.decode(oscuro ? "#172238" : "#FFFFFF");
        private final JLabel titulo = new JLabel("", SwingConstants.CENTER);
        private final JPanel dias = new JPanel(new GridLayout(7, 7, 2, 2));
        private final LocalDate hoy = LocalDate.now();
        private final LocalDate seleccionada = fechaInicial();
        private YearMonth mes = YearMonth.from(seleccionada == null ? hoy : seleccionada);

        private Calendario() {
            setBorder(BorderFactory.createLineBorder(oscuro ? Color.decode("#304A67") : Tema.BORDE));
            JPanel contenido = new JPanel(new BorderLayout(0, 8));
            contenido.setBackground(superficie);
            contenido.setBorder(BorderFactory.createEmptyBorder(9, 9, 9, 9));
            JPanel navegacion = new JPanel(new BorderLayout(4, 0));
            navegacion.setOpaque(false);
            JButton anterior = boton("‹", "Mes anterior", superficie, paleta.texto());
            JButton siguiente = boton("›", "Mes siguiente", superficie, paleta.texto());
            anterior.addActionListener(e -> cambiarMes(-1));
            siguiente.addActionListener(e -> cambiarMes(1));
            titulo.setFont(Tema.FUENTE_NEGRITA);
            titulo.setForeground(paleta.texto());
            navegacion.add(anterior, BorderLayout.WEST);
            navegacion.add(titulo, BorderLayout.CENTER);
            navegacion.add(siguiente, BorderLayout.EAST);
            dias.setOpaque(false);
            dias.setPreferredSize(new Dimension(244, 213));
            JPanel acciones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
            acciones.setOpaque(false);
            JButton limpiar = boton("Limpiar", "Quitar fecha", superficie, paleta.texto());
            JButton hoyBoton = boton("Hoy", "Elegir la fecha de hoy", superficie, paleta.texto());
            limpiar.addActionListener(e -> confirmar(null));
            hoyBoton.addActionListener(e -> confirmar(hoy));
            acciones.add(limpiar);
            acciones.add(hoyBoton);
            contenido.add(navegacion, BorderLayout.NORTH);
            contenido.add(dias, BorderLayout.CENTER);
            contenido.add(acciones, BorderLayout.SOUTH);
            add(contenido);
            contenido.registerKeyboardAction(e -> cerrar(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                    JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            dibujarMes();
            SwingUtilities.invokeLater(anterior::requestFocusInWindow);
        }

        private LocalDate fechaInicial() {
            try {
                return getFecha();
            } catch (DateTimeParseException e) {
                return null;
            }
        }

        private void cambiarMes(int incremento) {
            if (incremento < 0 && mes.equals(YearMonth.from(LocalDate.MIN))
                    || incremento > 0 && mes.equals(YearMonth.from(LocalDate.MAX))) {
                return;
            }
            mes = mes.plusMonths(incremento);
            dibujarMes();
        }

        private void dibujarMes() {
            String nombre = mes.format(MES);
            titulo.setText(Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1));
            dias.removeAll();
            for (String dia : new String[]{"Lu", "Ma", "Mi", "Ju", "Vi", "Sá", "Do"}) {
                JLabel etiqueta = new JLabel(dia, SwingConstants.CENTER);
                etiqueta.setFont(Tema.FUENTE_PEQUENA);
                etiqueta.setForeground(paleta.textoSecundario());
                dias.add(etiqueta);
            }
            int inicio = mes.atDay(1).getDayOfWeek().getValue() - 1;
            for (int casilla = 0; casilla < 42; casilla++) {
                int numero = casilla - inicio + 1;
                if (numero < 1 || numero > mes.lengthOfMonth()) {
                    dias.add(Box.createGlue());
                    continue;
                }
                LocalDate fecha = mes.atDay(numero);
                boolean activa = fecha.equals(seleccionada);
                JButton dia = boton(Integer.toString(numero), fecha.format(DIA),
                        activa ? Color.decode("#A92866") : superficie,
                        activa ? Color.WHITE : fecha.equals(hoy) ? paleta.textoHover() : paleta.texto());
                if (activa || fecha.equals(hoy)) {
                    dia.setFont(dia.getFont().deriveFont(Font.BOLD));
                }
                dia.addActionListener(e -> confirmar(fecha));
                dias.add(dia);
            }
            dias.revalidate();
            dias.repaint();
        }

        private JButton boton(String texto, String descripcion, Color fondo, Color frente) {
            JButton boton = new BotonVisual(texto);
            boton.setFont(Tema.FUENTE_PEQUENA);
            boton.setForeground(frente);
            boton.setMargin(new Insets(2, 5, 2, 5));
            boton.putClientProperty("FlatLaf.style", Map.of("arc", 9, "background", fondo,
                    "hoverBackground", fondo.equals(superficie) ? Color.decode(oscuro ? "#304A67" : "#DCEAF6") : Tema.ROSA));
            boton.getAccessibleContext().setAccessibleName(descripcion);
            return boton;
        }

        private void confirmar(LocalDate fecha) {
            setFecha(fecha);
            cerrar();
            alConfirmar.run();
        }

        private void cerrar() {
            setVisible(false);
            abrir.requestFocusInWindow();
        }
    }
}
