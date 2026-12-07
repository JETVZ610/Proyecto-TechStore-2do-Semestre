package bitybyte.vista.paneles;

import bitybyte.utilidades.FacturaPDF;
import bitybyte.utilidades.FacturaPDF.Datos;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;
import java.util.concurrent.ExecutionException;
import java.util.function.Supplier;

final class ExportarFactura {

    private static final String GUARDANDO = "guardandoFactura";
    record VistaPrevia(LocalDate fecha, byte[] pdf) {}

    private ExportarFactura() {}

    static JButton crearBoton(Supplier<Datos> datos) {
        JButton boton = new JButton("Guardar factura PDF");
        configurarBoton(boton, datos, () -> null);
        return boton;
    }

    static void configurarBoton(JButton boton, Supplier<Datos> datos, Supplier<VistaPrevia> vista) {
        boton.addActionListener(e -> {
            Datos factura = datos.get();
            if (factura != null && !Boolean.TRUE.equals(boton.getClientProperty(GUARDANDO))) {
                elegirDestino(boton, factura, datos, vista.get());
            }
        });
    }

    private static void elegirDestino(JButton boton, Datos factura, Supplier<Datos> datos, VistaPrevia vista) {
        JFileChooser selector = new JFileChooser();
        selector.setDialogTitle("Guardar factura PDF");
        selector.setFileFilter(new FileNameExtensionFilter("Documento PDF", "pdf"));
        selector.setSelectedFile(new java.io.File("factura-" + factura.comprobante().factura() + ".pdf"));
        if (selector.showSaveDialog(boton) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path archivo = selector.getSelectedFile().toPath().toAbsolutePath().normalize();
        if (archivo.getFileName() == null || Files.isDirectory(archivo)) {
            informar(boton, "Elige un archivo PDF como destino.", JOptionPane.ERROR_MESSAGE);
            return;
        }
        String nombre = archivo.getFileName().toString();
        Path destino = nombre.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? archivo : archivo.resolveSibling(nombre + ".pdf");
        if (Files.isDirectory(destino)) {
            informar(boton, "Elige un nombre que no corresponda a una carpeta.", JOptionPane.ERROR_MESSAGE);
            return;
        }
        boolean reemplazar = Files.exists(destino);
        if (reemplazar && JOptionPane.showConfirmDialog(boton, "¿Reemplazar el PDF existente?",
                "Guardar factura PDF", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        boton.putClientProperty(GUARDANDO, true);
        boton.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws IOException {
                guardar(factura, destino, reemplazar, vista);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    informar(boton, "Factura guardada en:\n" + destino, JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    informar(boton, "Se interrumpió la confirmación. Comprueba el archivo de destino.",
                            JOptionPane.ERROR_MESSAGE);
                } catch (ExecutionException e) {
                    informar(boton, "No se pudo guardar la factura. Comprueba la carpeta o elige otro destino.",
                            JOptionPane.ERROR_MESSAGE);
                } finally {
                    boton.putClientProperty(GUARDANDO, false);
                    boton.setEnabled(datos.get() != null);
                }
            }
        }.execute();
    }

    private static void guardar(Datos factura, Path destino, boolean reemplazar, VistaPrevia vista) throws IOException {
        Path temporal = Files.createTempFile(destino.getParent(), "factura-", ".tmp");
        try {
            try (OutputStream salida = Files.newOutputStream(temporal)) {
                LocalDate fecha = FacturaPDF.fechaDescarga();
                if (vista != null && fecha.equals(vista.fecha())) {
                    salida.write(vista.pdf());
                } else {
                    FacturaPDF.generar(factura, salida, fecha);
                }
            }
            if (reemplazar) {
                Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporal, destino);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private static void informar(Component padre, String mensaje, int tipo) {
        if (padre.isShowing()) {
            JOptionPane.showMessageDialog(padre, mensaje, "Guardar factura PDF", tipo);
        }
    }
}
