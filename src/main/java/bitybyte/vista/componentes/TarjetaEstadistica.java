package bitybyte.vista.componentes;

import bitybyte.utilidades.Tema;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

public class TarjetaEstadistica extends JPanel {
    private static final Font FUENTE_IMPORTE = Tema.fuenteInter(26).deriveFont(Font.BOLD);
    private static final Font FUENTE_DESCRIPCION = Tema.fuenteInter(10);
    private final JLabel importe = new JLabel("—");
    private final JLabel descripcion = new JLabel();
    private final String formula;

    public TarjetaEstadistica(String nombre, String formula) {
        super(new BorderLayout());
        this.formula = formula;
        setOpaque(false);
        setPreferredSize(new Dimension(150, 103));
        setBorder(BorderFactory.createEmptyBorder(9, 12, 10, 16));
        JLabel titulo = new JLabel(nombre);
        titulo.setFont(Tema.fuenteTechnoma(20));
        descripcion.setFont(FUENTE_DESCRIPCION);
        descripcion.setText(formula);
        descripcion.setVerticalAlignment(SwingConstants.TOP);
        descripcion.setPreferredSize(new Dimension(0, 2 * descripcion.getFontMetrics(FUENTE_DESCRIPCION).getHeight()));
        JPanel encabezado = new JPanel();
        encabezado.setLayout(new BorderLayout());
        encabezado.setOpaque(false);
        encabezado.add(titulo, BorderLayout.NORTH);
        encabezado.add(descripcion, BorderLayout.CENTER);
        add(encabezado, BorderLayout.NORTH);
        importe.setFont(FUENTE_IMPORTE);
        importe.setVerticalAlignment(SwingConstants.TOP);
        importe.addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                ajustarImporte();
                ajustarDescripcion();
            }
        });
        add(importe, BorderLayout.CENTER);
    }

    public void actualizarValor(String valor) {
        importe.setText(valor);
        ajustarImporte();
    }

    public void aplicarTema(boolean oscuro) {
        importe.setForeground(Color.decode(oscuro ? "#36CAE3" : "#087E9A"));
        descripcion.setForeground(Tema.paletaAcceso(oscuro).textoSecundario());
    }

    private void ajustarImporte() {
        if (importe.getWidth() <= 0) {
            return;
        }
        Font fuente = FUENTE_IMPORTE;
        while (fuente.getSize() > 12 && importe.getFontMetrics(fuente)
                .stringWidth(importe.getText()) > importe.getWidth()) {
            fuente = fuente.deriveFont(fuente.getSize2D() - 1);
        }
        importe.setFont(fuente);
    }

    private void ajustarDescripcion() {
        boolean desborda = descripcion.getFontMetrics(FUENTE_DESCRIPCION).stringWidth(formula) > importe.getWidth();
        String texto = desborda ? "<html>" + formula + "</html>" : formula;
        if (!texto.equals(descripcion.getText())) {
            descripcion.setText(texto);
        }
    }
}
