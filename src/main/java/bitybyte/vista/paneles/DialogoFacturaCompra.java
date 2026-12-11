package bitybyte.vista.paneles;

import bitybyte.utilidades.FacturaPDF;
import bitybyte.utilidades.FacturaPDF.Datos;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonDegradado;
import bitybyte.vista.componentes.BotonVisual;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.swing.*;
import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.concurrent.ExecutionException;

final class DialogoFacturaCompra extends JDialog {
    private final Datos datos;
    private final JLabel hoja = new JLabel("Generando factura…", SwingConstants.CENTER);
    private final JLabel pagina = new JLabel("", SwingConstants.CENTER);
    private final JButton guardar = new BotonDegradado("Guardar PDF", true, 21);
    private final JButton anterior = new BotonVisual("‹");
    private final JButton siguiente = new BotonVisual("›");
    private final JPanel navegacion = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
    private final JScrollPane scroll;
    private ExportarFactura.VistaPrevia vista;
    private int indice;
    private int paginas;

    private record Pagina(ExportarFactura.VistaPrevia documento, ImageIcon imagen, int cantidad) {}

    DialogoFacturaCompra(Window propietario, Datos datos, boolean oscuro) {
        this(propietario, datos, oscuro, "Detalle de Compra");
    }

    DialogoFacturaCompra(Window propietario, Datos datos, boolean oscuro, String tituloVentana) {
        super(propietario, tituloVentana, ModalityType.APPLICATION_MODAL);
        this.datos = datos;
        Tema.PaletaAcceso paleta = Tema.paletaAcceso(oscuro);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        JPanel contenido = new JPanel(new BorderLayout(0, 10));
        contenido.setBackground(paleta.fondo());
        contenido.setBorder(BorderFactory.createEmptyBorder(12, 17, 12, 17));
        JPanel encabezado = new JPanel(new BorderLayout(16, 0));
        encabezado.setOpaque(false);
        JLabel titulo = new JLabel(tituloVentana);
        titulo.setFont(Tema.fuenteTechnoma(Tema.TAMANO_TITULO_TIENDA));
        titulo.setForeground(paleta.texto());
        guardar.setPreferredSize(new Dimension(166, 49));
        guardar.setEnabled(false);
        encabezado.add(titulo, BorderLayout.CENTER);
        encabezado.add(guardar, BorderLayout.EAST);
        contenido.add(encabezado, BorderLayout.NORTH);

        JPanel papel = new JPanel(new GridBagLayout());
        papel.setBackground(Color.decode(oscuro ? "#202E47" : "#E9EEF5"));
        hoja.setFont(Tema.fuenteInter(15));
        hoja.setForeground(paleta.texto());
        hoja.setBorder(BorderFactory.createLineBorder(Color.decode("#172033")));
        GridBagConstraints posicion = new GridBagConstraints();
        posicion.insets = new Insets(3, 6, 6, 6);
        papel.add(hoja, posicion);
        scroll = new JScrollPane(papel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        contenido.add(scroll, BorderLayout.CENTER);

        navegacion.setOpaque(false);
        pagina.setFont(Tema.fuenteInter(15));
        pagina.setForeground(paleta.texto());
        anterior.getAccessibleContext().setAccessibleName("Página anterior");
        siguiente.getAccessibleContext().setAccessibleName("Página siguiente");
        navegacion.add(anterior);
        navegacion.add(pagina);
        navegacion.add(siguiente);
        navegacion.setVisible(false);
        contenido.add(navegacion, BorderLayout.SOUTH);
        anterior.addActionListener(e -> cargarPagina(indice - 1));
        siguiente.addActionListener(e -> cargarPagina(indice + 1));
        ExportarFactura.configurarBoton(guardar, () -> vista == null ? null : datos, () -> vista);

        setContentPane(contenido);
        Rectangle pantalla = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(690, pantalla.width), Math.min(740, pantalla.height));
        setLocationRelativeTo(propietario);
    }

    void abrir() {
        cargarPagina(0);
        setVisible(true);
    }

    private void cargarPagina(int numero) {
        anterior.setEnabled(false);
        siguiente.setEnabled(false);
        ExportarFactura.VistaPrevia disponible = vista;
        int anchoVista = getWidth() - 66;
        int altoVista = getHeight() - 123;
        new SwingWorker<Pagina, Void>() {
            @Override protected Pagina doInBackground() throws IOException {
                ExportarFactura.VistaPrevia archivo = disponible;
                if (archivo == null) {
                    LocalDate fecha = FacturaPDF.fechaDescarga();
                    ByteArrayOutputStream salida = new ByteArrayOutputStream();
                    FacturaPDF.generar(datos, salida, fecha);
                    archivo = new ExportarFactura.VistaPrevia(fecha, salida.toByteArray());
                }
                try (PDDocument pdf = Loader.loadPDF(archivo.pdf())) {
                    var hojaPDF = pdf.getPage(numero).getMediaBox();
                    float escala = Math.max(.55f, Math.min(1f,
                            Math.min(anchoVista / hojaPDF.getWidth(), altoVista / hojaPDF.getHeight())));
                    var imagen = new PDFRenderer(pdf).renderImage(numero, escala);
                    return new Pagina(archivo, new ImageIcon(imagen), pdf.getNumberOfPages());
                }
            }

            @Override protected void done() {
                if (!isDisplayable()) {
                    return;
                }
                try {
                    Pagina resultado = get();
                    vista = resultado.documento();
                    indice = numero;
                    paginas = resultado.cantidad();
                    hoja.setText("");
                    hoja.setIcon(resultado.imagen());
                    scroll.getVerticalScrollBar().setValue(0);
                    guardar.setEnabled(true);
                    pagina.setText((indice + 1) + " / " + paginas);
                    navegacion.setVisible(paginas > 1);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError();
                } catch (ExecutionException e) {
                    mostrarError();
                } finally {
                    anterior.setEnabled(indice > 0);
                    siguiente.setEnabled(indice + 1 < paginas);
                }
            }
        }.execute();
    }

    private void mostrarError() {
        if (vista == null) {
            hoja.setText("No fue posible generar la factura.");
        } else {
            JOptionPane.showMessageDialog(this, "No fue posible mostrar esta página.",
                    "Detalle de compra", JOptionPane.ERROR_MESSAGE);
        }
    }
}
