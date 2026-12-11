package bitybyte.vista.paneles;

import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.CargadorImagenes.Seleccion;
import bitybyte.utilidades.Tema;
import bitybyte.vista.componentes.BotonVisual;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.ExecutionException;
import java.util.prefs.Preferences;

class SelectorImagenProducto extends JPanel {
    private static final String ULTIMA_CARPETA = "ultimaCarpetaImagenes";

    private final JButton btnElegir = new BotonVisual("Elegir imagen");
    private final JLabel vistaPrevia = new JLabel("Sin imagen", SwingConstants.CENTER);
    private final JButton botonVistaPrevia;
    private Seleccion seleccion;
    private boolean cargando;
    private boolean cargandoVistaInicial;
    private boolean habilitado = true;
    private final boolean soloPng;
    private boolean tieneImagen;
    private boolean quitarImagen;

    SelectorImagenProducto(String rutaActual) {
        this(rutaActual, false);
    }

    SelectorImagenProducto(String rutaActual, boolean soloPng) {
        this(rutaActual, soloPng, false);
    }

    SelectorImagenProducto(String rutaActual, boolean soloPng, boolean paraEdicion) {
        super(new BorderLayout(8, 0));
        this.soloPng = soloPng;
        setOpaque(false);

        JPanel acciones = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        acciones.setOpaque(false);
        acciones.add(btnElegir);
        if (paraEdicion) {
            botonVistaPrevia = new JButton() {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (isEnabled() && (getModel().isRollover() || isFocusOwner())) {
                        Graphics2D dibujo = (Graphics2D) g.create();
                        dibujo.setColor(new Color(15, 22, 36, 190));
                        dibujo.fillRect(1, 1, getWidth() - 2, getHeight() - 2);
                        dibujo.setColor(Color.WHITE);
                        dibujo.setFont(Tema.FUENTE_NEGRITA);
                        String etiqueta = "Eliminar imagen";
                        FontMetrics medidas = dibujo.getFontMetrics();
                        dibujo.drawString(etiqueta, (getWidth() - medidas.stringWidth(etiqueta)) / 2,
                                (getHeight() + medidas.getAscent() - medidas.getDescent()) / 2);
                        dibujo.dispose();
                    }
                }
            };
            botonVistaPrevia.setContentAreaFilled(false);
            botonVistaPrevia.setOpaque(true);
            botonVistaPrevia.setBorder(BorderFactory.createLineBorder(Tema.BORDE));
            botonVistaPrevia.setPreferredSize(new Dimension(228, 190));
            botonVistaPrevia.setFocusable(!soloPng);
            botonVistaPrevia.getAccessibleContext().setAccessibleName("Eliminar imagen");
            if (!soloPng) {
                botonVistaPrevia.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            botonVistaPrevia.addActionListener(e -> {
                seleccion = null;
                quitarImagen = true;
                tieneImagen = false;
                mostrarVistaPrevia(null, null);
                btnElegir.requestFocusInWindow();
            });
            JPanel imagenPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            imagenPanel.setOpaque(false);
            imagenPanel.add(botonVistaPrevia);
            add(imagenPanel, BorderLayout.CENTER);
            acciones.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
            add(acciones, BorderLayout.SOUTH);
        } else {
            botonVistaPrevia = null;
            vistaPrevia.setPreferredSize(new Dimension(150, 100));
            add(vistaPrevia, BorderLayout.WEST);
            add(acciones, BorderLayout.CENTER);
        }
        cargandoVistaInicial = rutaActual != null && !rutaActual.isBlank();
        mostrarVistaPrevia(null, rutaActual);
        if (cargandoVistaInicial) {
            CargadorImagenes.cargarEnSegundoPlano(
                    () -> CargadorImagenes.cargar(rutaActual, paraEdicion ? 212 : 140, paraEdicion ? 174 : 95),
                    imagen -> {
                        cargandoVistaInicial = false;
                        tieneImagen = imagen != null;
                        mostrarVistaPrevia(imagen, rutaActual);
                    });
        }

        btnElegir.addActionListener(e -> elegirImagen());
    }

    private void elegirImagen() {
        Preferences preferencias = Preferences.userNodeForPackage(SelectorImagenProducto.class);
        File ultimaCarpeta = new File(preferencias.get(ULTIMA_CARPETA, ""));
        JFileChooser explorador = new JFileChooser(ultimaCarpeta.isDirectory() ? ultimaCarpeta : null);
        explorador.setDialogTitle(soloPng ? "Elegir imagen de la categoría" : "Elegir imagen del producto");
        explorador.setAcceptAllFileFilterUsed(false);
        explorador.setFileFilter(soloPng ? new FileNameExtensionFilter("Imágenes PNG", "png")
                : new FileNameExtensionFilter("Imágenes JPG, JPEG y PNG", "jpg", "jpeg", "png"));
        if (explorador.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path archivo = explorador.getSelectedFile().toPath().toAbsolutePath();
        Path carpeta = archivo.getParent();
        if (carpeta != null) {
            preferencias.put(ULTIMA_CARPETA, carpeta.toString());
        }
        cargando = true;
        btnElegir.setText("Cargando imagen...");
        actualizarControles();

        new SwingWorker<Seleccion, Void>() {
            @Override
            protected Seleccion doInBackground() throws IOException {
                if (soloPng && !archivo.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png")) {
                    throw new IOException("Selecciona un PNG.");
                }
                return botonVistaPrevia == null ? CargadorImagenes.seleccionar(archivo)
                        : CargadorImagenes.seleccionar(archivo, 212, 174);
            }

            @Override
            protected void done() {
                cargando = false;
                try {
                    if (!isDisplayable()) {
                        return;
                    }
                    seleccion = get();
                    quitarImagen = false;
                    tieneImagen = true;
                    mostrarVistaPrevia(seleccion.getVistaPrevia(), seleccion.getNombre());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarError();
                } catch (ExecutionException e) {
                    mostrarError();
                } finally {
                    actualizarControles();
                }
            }
        }.execute();
    }

    private void mostrarError() {
        JOptionPane.showMessageDialog(this,
                soloPng ? "Elige un PNG válido." : "No se pudo leer la imagen. Elige un JPG, JPEG o PNG válido.",
                "Imagen", JOptionPane.WARNING_MESSAGE);
    }

    private void mostrarVistaPrevia(ImageIcon imagen, String referencia) {
        if (botonVistaPrevia != null) {
            botonVistaPrevia.setText(imagen == null ? "Sin imagen" : "");
            botonVistaPrevia.setIcon(imagen);
            botonVistaPrevia.setDisabledIcon(imagen);
        } else {
            vistaPrevia.setText(imagen == null ? "Sin imagen" : "");
            vistaPrevia.setIcon(imagen);
            vistaPrevia.setToolTipText(referencia);
        }
        actualizarControles();
    }

    private void actualizarControles() {
        if (!cargando) {
            btnElegir.setText(tieneImagen ? "Cambiar imagen" : "Elegir imagen");
        }
        boolean puedeElegir = habilitado && !cargando && !cargandoVistaInicial;
        btnElegir.setEnabled(puedeElegir);
        if (botonVistaPrevia != null) {
            botonVistaPrevia.setEnabled(!soloPng && puedeElegir && tieneImagen);
        }
    }

    void aplicarTema(Tema.PaletaAcceso paleta, Color fondoCampo) {
        if (botonVistaPrevia != null) {
            botonVistaPrevia.setBackground(fondoCampo);
            botonVistaPrevia.setForeground(paleta.texto());
        }
        btnElegir.setBackground(fondoCampo);
        btnElegir.setForeground(paleta.texto());
    }

    boolean quitaImagen() {
        return quitarImagen;
    }

    Seleccion getSeleccion() {
        return seleccion;
    }

    boolean estaCargando() {
        return cargando;
    }

    void habilitarSeleccion(boolean habilitado) {
        this.habilitado = habilitado;
        actualizarControles();
    }
}
