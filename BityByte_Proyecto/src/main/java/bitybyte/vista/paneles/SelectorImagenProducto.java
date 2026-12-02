package bitybyte.vista.paneles;

import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.CargadorImagenes.Seleccion;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;

class SelectorImagenProducto extends JPanel {

    private final JButton btnElegir = new JButton("Elegir imagen...");
    private final JLabel vistaPrevia = new JLabel("Sin imagen", SwingConstants.CENTER);
    private Seleccion seleccion;
    private boolean cargando;
    private boolean habilitado = true;

    SelectorImagenProducto(String rutaActual) {
        super(new BorderLayout(8, 0));
        setOpaque(false);

        vistaPrevia.setPreferredSize(new Dimension(150, 100));
        ImageIcon imagen = CargadorImagenes.cargar(rutaActual, 140, 95);
        if (imagen != null) {
            mostrarVistaPrevia(imagen, rutaActual);
        }

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acciones.setOpaque(false);
        acciones.add(btnElegir);
        add(vistaPrevia, BorderLayout.WEST);
        add(acciones, BorderLayout.CENTER);

        btnElegir.addActionListener(e -> elegirImagen());
    }

    private void elegirImagen() {
        JFileChooser explorador = new JFileChooser();
        explorador.setDialogTitle("Elegir imagen del producto");
        explorador.setAcceptAllFileFilterUsed(false);
        explorador.setFileFilter(new FileNameExtensionFilter("Imágenes JPG, JPEG y PNG", "jpg", "jpeg", "png"));
        if (explorador.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path archivo = explorador.getSelectedFile().toPath();
        cargando = true;
        btnElegir.setText("Cargando imagen...");
        btnElegir.setEnabled(false);

        new SwingWorker<Seleccion, Void>() {
            @Override
            protected Seleccion doInBackground() throws IOException {
                return CargadorImagenes.seleccionar(archivo);
            }

            @Override
            protected void done() {
                cargando = false;
                btnElegir.setText("Elegir imagen...");
                btnElegir.setEnabled(habilitado);
                if (!isDisplayable()) {
                    return;
                }

                try {
                    seleccion = get();
                    mostrarVistaPrevia(seleccion.getVistaPrevia(), seleccion.getNombre());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError();
                } catch (ExecutionException e) {
                    mostrarError();
                }
            }
        }.execute();
    }

    private void mostrarError() {
        JOptionPane.showMessageDialog(this,
                "No se pudo leer la imagen. Elige un JPG, JPEG o PNG válido.",
                "Imagen del producto", JOptionPane.WARNING_MESSAGE);
    }

    private void mostrarVistaPrevia(ImageIcon imagen, String referencia) {
        vistaPrevia.setText("");
        vistaPrevia.setIcon(imagen);
        vistaPrevia.setToolTipText(referencia);
    }

    Seleccion getSeleccion() {
        return seleccion;
    }

    boolean estaCargando() {
        return cargando;
    }

    void habilitarSeleccion(boolean habilitado) {
        this.habilitado = habilitado;
        btnElegir.setEnabled(habilitado && !cargando);
    }
}
