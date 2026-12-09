package bitybyte.utilidades;

import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.enums.EstadoPedido;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.geom.PathIterator;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class FacturaPDF {
    private static final Locale ECUADOR = Locale.forLanguageTag("es-EC");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DESCARGA = DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", ECUADOR);
    private static final PDRectangle HOJA = new PDRectangle(612, 765);
    private static final float IZQUIERDA = 43;
    private static final float DERECHA = 573;
    private static final float CANTIDAD = 360;
    private static final float UNITARIO = 476;
    private static final float ANCHO_PRODUCTO = 255;
    private static final float TEXTO = 11;
    private static final float INTERLINEADO = 14;
    private static final float LIMITE = 128;
    private static final FontRenderContext METRICAS = new FontRenderContext(null, true, true);

    public record Datos(Comprobante comprobante, String cliente, String cedula, String modalidad,
                        Direccion entrega, String estadoPago, LocalDateTime fechaReembolso,
                        String estadoPedido, String registradoPor) {
        public static Datos desdeVenta(VentaHistorica venta) {
            return new Datos(venta.comprobante(), venta.cliente(), venta.cedula(),
                    venta.esPedido() ? "Pedido online" : "Venta presencial", venta.entrega(), venta.estadoPago(),
                    venta.fechaReembolso(), venta.estadoPedido(), venta.registradoPor());
        }
    }

    private FacturaPDF() {}

    public static LocalDate fechaDescarga() {
        return LocalDate.now(ZoneId.of("America/Guayaquil"));
    }

    public static void generar(Datos datos, OutputStream destino) throws IOException {
        generar(datos, destino, fechaDescarga());
    }

    public static void generar(Datos datos, OutputStream destino, LocalDate descarga) throws IOException {
        try (PDDocument documento = new PDDocument()) {
            documento.getDocumentInformation().setTitle("Bit&Byte - Factura " + datos.comprobante().factura());
            PDFont normal = new PDType1Font(Standard14Fonts.FontName.TIMES_ROMAN);
            PDFont negrita = new PDType1Font(Standard14Fonts.FontName.TIMES_BOLD);
            PDFont titulo = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDImageXObject isotipo = logo(documento, "isotipo-mono.png");
            PDImageXObject marca = logo(documento, "horizontal-mono.png");
            List<List<String>> nombres = new ArrayList<>();
            for (Linea linea : datos.comprobante().lineas()) {
                nombres.add(ajustar("#" + linea.idProducto() + " " + linea.producto(), normal, ANCHO_PRODUCTO));
            }

            int indice = 0;
            int numero = 0;
            boolean fin;
            do {
                int inicioPagina = indice;
                PDPage pagina = new PDPage(HOJA);
                documento.addPage(pagina);
                try (PDPageContentStream lienzo = new PDPageContentStream(documento, pagina)) {
                    float y = cabecera(lienzo, titulo, isotipo, datos.comprobante(), ++numero);
                    if (numero == 1) {
                        y = datosCompra(lienzo, datos, normal, y);
                    }
                    if (indice < nombres.size()) {
                        y = encabezadoProductos(lienzo, negrita, y);
                    }
                    while (indice < nombres.size()) {
                        List<String> nombre = nombres.get(indice);
                        if (y - (nombre.size() - 1) * INTERLINEADO < LIMITE) {
                            break;
                        }
                        Linea linea = datos.comprobante().lineas().get(indice++);
                        derecha(lienzo, normal, Integer.toString(linea.cantidad()), CANTIDAD, y, TEXTO);
                        derecha(lienzo, normal, moneda(linea.precio()), UNITARIO, y, TEXTO);
                        derecha(lienzo, normal, moneda(linea.subtotal()), DERECHA, y, TEXTO);
                        for (String renglon : nombre) {
                            escribir(lienzo, normal, renglon, IZQUIERDA, y, TEXTO);
                            y -= INTERLINEADO;
                        }
                    }
                    if (numero > 1 && indice == inicioPagina && indice < nombres.size()) {
                        throw new IOException("Una línea de producto supera la altura de una página.");
                    }
                    fin = indice == nombres.size() && y - 83 >= LIMITE;
                    if (fin) {
                        totales(lienzo, datos.comprobante(), normal, negrita, y - 23);
                    }
                    pie(lienzo, normal, titulo, marca, descarga, numero, fin);
                }
            } while (!fin);
            documento.save(destino);
        }
    }

    private static PDImageXObject logo(PDDocument documento, String nombre) throws IOException {
        try (InputStream archivo = FacturaPDF.class.getResourceAsStream("/marca/" + nombre)) {
            if (archivo == null) {
                throw new IOException("No se encontró el recurso de marca " + nombre);
            }
            return PDImageXObject.createFromByteArray(documento, archivo.readAllBytes(), nombre);
        }
    }

    private static float cabecera(PDPageContentStream lienzo, PDFont fuente, PDImageXObject isotipo,
                                  Comprobante venta, int numero) throws IOException {
        String identificacion = "Factura #" + venta.factura() + " | Venta #" + venta.venta();
        if (numero == 1) {
            imagen(lienzo, isotipo, 35, 646, 96, 101);
            titulo(lienzo, fuente, "Bit&Byte", DERECHA, 678, 46, true);
            titulo(lienzo, fuente, identificacion, IZQUIERDA, 583, 29, false);
            return 559;
        }
        imagen(lienzo, isotipo, IZQUIERDA, 682, 48, 51);
        titulo(lienzo, fuente, identificacion, DERECHA, 701, 24, true);
        return 654;
    }

    private static float datosCompra(PDPageContentStream lienzo, Datos datos,
                                     PDFont fuente, float y) throws IOException {
        Comprobante venta = datos.comprobante();
        y = parrafo(lienzo, fuente, "Emisión: " + venta.fecha().format(FECHA), y);
        y = parrafo(lienzo, fuente, "Modalidad: " + datos.modalidad(), y);
        if (datos.registradoPor() != null && !datos.registradoPor().isBlank() && datos.estadoPedido() == null) {
            y = parrafo(lienzo, fuente, "Compra registrada por: " + datos.registradoPor(), y);
        }

        y = parrafo(lienzo, fuente, "Cliente: " + datos.cliente(), y - 12);
        y = parrafo(lienzo, fuente, "C.I.: " + datos.cedula(), y);
        y = parrafo(lienzo, fuente, "Método de pago: " + venta.metodo(), y - 12);
        y = parrafo(lienzo, fuente, "Estado del pago: " + datos.estadoPago(), y);
        if ("Reembolsado".equalsIgnoreCase(datos.estadoPago()) && datos.fechaReembolso() != null) {
            y = parrafo(lienzo, fuente, "Fecha de reembolso: " + datos.fechaReembolso().format(FECHA), y);
        }
        if (datos.estadoPedido() != null) {
            String estado = EstadoPedido.CANCELADO.getEtiqueta().equalsIgnoreCase(datos.estadoPedido())
                    ? EstadoPedido.CANCELADO.getEtiqueta() : "Confirmado";
            y = parrafo(lienzo, fuente, "Estado del pedido: " + estado, y);
        }
        if (datos.entrega() != null) {
            y = parrafo(lienzo, fuente, "Entrega: " + datos.entrega().formatearDireccion(), y - 12);
        }
        return y - 22;
    }

    private static float encabezadoProductos(PDPageContentStream lienzo, PDFont fuente, float y) throws IOException {
        escribir(lienzo, fuente, "Producto", IZQUIERDA, y, 13);
        derecha(lienzo, fuente, "Cantidad", CANTIDAD, y, 13);
        derecha(lienzo, fuente, "P. Unitario", UNITARIO, y, 13);
        derecha(lienzo, fuente, "Total", DERECHA, y, 13);
        raya(lienzo, IZQUIERDA - 2, DERECHA, y - 6);
        return y - 21;
    }

    private static void totales(PDPageContentStream lienzo, Comprobante venta, PDFont normal,
                                PDFont negrita, float y) throws IOException {
        float inicio = 414;
        raya(lienzo, inicio, DERECHA, y);
        Importes importes = venta.importes();
        escribir(lienzo, negrita, "Subtotal", inicio + 13, y - 17, 13);
        derecha(lienzo, normal, moneda(importes.subtotal()), DERECHA, y - 17, TEXTO);
        escribir(lienzo, negrita, "IVA (" + venta.porcentaje().stripTrailingZeros().toPlainString() + "%)",
                inicio + 13, y - 33, 13);
        derecha(lienzo, normal, moneda(importes.iva()), DERECHA, y - 33, TEXTO);
        raya(lienzo, inicio, DERECHA, y - 51);
        escribir(lienzo, negrita, "Total", inicio + 13, y - 70, 18);
        derecha(lienzo, normal, moneda(importes.total()), DERECHA, y - 67, TEXTO);
    }

    private static void pie(PDPageContentStream lienzo, PDFont normal, PDFont fuenteTitulo,
                            PDImageXObject marca, LocalDate descarga, int numero, boolean ultima) throws IOException {
        if (ultima) {
            titulo(lienzo, fuenteTitulo, "Gracias por su compra!", 27, 79, 29, false);
            imagen(lienzo, marca, 28, 24, 83, 40);
            lienzo.moveTo(121, 24);
            lienzo.lineTo(121, 59);
            lienzo.stroke();
            escribir(lienzo, normal, descarga.format(DESCARGA), 130, 39, TEXTO);
        }
        derecha(lienzo, normal, "Página " + numero, DERECHA, 23, 9);
    }

    private static void imagen(PDPageContentStream lienzo, PDImageXObject imagen,
                               float x, float y, float ancho, float alto) throws IOException {
        float escala = Math.min(ancho / imagen.getWidth(), alto / imagen.getHeight());
        float w = imagen.getWidth() * escala;
        float h = imagen.getHeight() * escala;
        lienzo.drawImage(imagen, x + (ancho - w) / 2, y + (alto - h) / 2, w, h);
    }

    private static void raya(PDPageContentStream lienzo, float izquierda, float derecha, float y) throws IOException {
        lienzo.setLineWidth(.55f);
        lienzo.moveTo(izquierda, y);
        lienzo.lineTo(derecha, y);
        lienzo.stroke();
    }

    private static void titulo(PDPageContentStream lienzo, PDFont alternativa, String texto,
                               float x, float y, float tamano, boolean alinearDerecha) throws IOException {
        Font marca = Tema.fuenteTechnoma(tamano);
        if (!"Technoma".equalsIgnoreCase(marca.getFamily()) || marca.canDisplayUpTo(texto) >= 0) {
            if (alinearDerecha) {
                derecha(lienzo, alternativa, texto, x, y, tamano);
            } else {
                escribir(lienzo, alternativa, texto, x, y, tamano);
            }
            return;
        }
        var silueta = marca.createGlyphVector(METRICAS, texto).getOutline();
        float inicio = alinearDerecha ? x - (float) silueta.getBounds2D().getMaxX() : x;
        PathIterator trazado = silueta.getPathIterator(null, .12);
        float[] punto = new float[6];
        while (!trazado.isDone()) {
            switch (trazado.currentSegment(punto)) {
                case PathIterator.SEG_MOVETO -> lienzo.moveTo(inicio + punto[0], y - punto[1]);
                case PathIterator.SEG_LINETO -> lienzo.lineTo(inicio + punto[0], y - punto[1]);
                case PathIterator.SEG_CLOSE -> lienzo.closePath();
            }
            trazado.next();
        }
        lienzo.fill();
        lienzo.saveGraphicsState();
        try {
            lienzo.beginText();
            lienzo.setRenderingMode(RenderingMode.NEITHER);
            lienzo.setFont(alternativa, tamano);
            lienzo.newLineAtOffset(inicio, y);
            lienzo.showText(texto);
            lienzo.endText();
        } finally {
            lienzo.restoreGraphicsState();
        }
    }

    private static float parrafo(PDPageContentStream lienzo, PDFont fuente, String texto, float y) throws IOException {
        for (String renglon : ajustar(texto, fuente, DERECHA - IZQUIERDA)) {
            escribir(lienzo, fuente, renglon, IZQUIERDA, y, TEXTO);
            y -= INTERLINEADO;
        }
        return y;
    }

    private static void derecha(PDPageContentStream lienzo, PDFont fuente, String texto,
                                float x, float y, float tamano) throws IOException {
        escribir(lienzo, fuente, texto, x - ancho(fuente, texto, tamano), y, tamano);
    }

    private static void escribir(PDPageContentStream lienzo, PDFont fuente, String texto,
                                 float x, float y, float tamano) throws IOException {
        if (!texto.isEmpty()) {
            lienzo.beginText();
            lienzo.setFont(fuente, tamano);
            lienzo.newLineAtOffset(x, y);
            lienzo.showText(texto);
            lienzo.endText();
        }
    }

    private static List<String> ajustar(String texto, PDFont fuente, float maximo) throws IOException {
        StringBuilder limpio = new StringBuilder();
        for (int codigo : texto.strip().replaceAll("\\s+", " ").codePoints().toArray()) {
            String caracter = new String(Character.toChars(codigo));
            try {
                fuente.encode(caracter);
                limpio.append(caracter);
            } catch (IllegalArgumentException e) {
                limpio.append('?');
            }
        }

        List<String> lineas = new ArrayList<>();
        String restante = limpio.toString();
        while (ancho(fuente, restante, TEXTO) > maximo) {
            int corte = 0;
            while (corte < restante.length() && ancho(fuente, restante.substring(0, corte + 1), TEXTO) <= maximo) {
                corte++;
            }
            int espacio = restante.lastIndexOf(' ', corte);
            corte = espacio > 0 ? espacio : Math.max(1, corte);
            lineas.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        lineas.add(restante);
        return lineas;
    }

    private static float ancho(PDFont fuente, String texto, float tamano) throws IOException {
        return fuente.getStringWidth(texto) / 1000 * tamano;
    }

    private static String moneda(BigDecimal monto) {
        return "$" + monto.toPlainString().replace('.', ',');
    }
}
