package bitybyte.utilidades;

import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.ventas.TasaIVA.Importes;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class FacturaPDF {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final float MARGEN = 42;
    private static final float ANCHO_PRODUCTO = 246;
    private static final float TAMANO = 10;
    private static final float INTERLINEADO = 15;
    private static final float LIMITE = 69;

    public record Datos(Comprobante comprobante, String cliente, String cedula,
                        String modalidad, Direccion entrega, String estadoPago) {}

    private FacturaPDF() {}

    public static void generar(Datos datos, OutputStream destino) throws IOException {
        String recurso = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
        try (PDDocument documento = new PDDocument(); InputStream fuente = PDType0Font.class.getResourceAsStream(recurso)) {
            if (fuente == null) {
                throw new IOException("No se encontró la fuente para generar la factura.");
            }
            PDFont normal = PDType0Font.load(documento, fuente);
            PDFont negrita = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            documento.getDocumentInformation().setTitle("Bit&Byte - Factura " + datos.comprobante().factura());
            List<List<Renglon>> bloques = prepararCuerpo(datos, normal);
            escribirPaginas(documento, datos, bloques, normal, negrita);
            documento.save(destino);
        }
    }

    private record Renglon(String texto, String cantidad, String unitario, String subtotal, boolean negrita) {}

    private static List<List<Renglon>> prepararCuerpo(Datos datos, PDFont fuente) throws IOException {
        Comprobante venta = datos.comprobante();
        List<List<Renglon>> bloques = new ArrayList<>();
        List<Renglon> cabecera = new ArrayList<>();
        agregarParrafo(cabecera, "Modalidad: " + datos.modalidad(), fuente);
        agregarParrafo(cabecera, "Cliente: " + datos.cliente() + " | Cédula: " + datos.cedula(), fuente);
        agregarParrafo(cabecera, "Método de pago: " + venta.metodo() + " | Estado: " + datos.estadoPago(), fuente);
        if (datos.entrega() != null) {
            agregarParrafo(cabecera, "Entrega: " + datos.entrega().formatearDireccion(), fuente);
        }
        cabecera.add(new Renglon("", "", "", "", false));
        bloques.add(cabecera);

        bloques.add(List.of(encabezadoProductos()));
        for (Linea linea : venta.lineas()) {
            List<String> nombre = ajustar("#" + linea.idProducto() + " " + linea.producto(), fuente, ANCHO_PRODUCTO);
            List<Renglon> producto = new ArrayList<>();
            producto.add(new Renglon(nombre.get(0), Integer.toString(linea.cantidad()),
                    moneda(linea.precio()), moneda(linea.subtotal()), false));
            for (int i = 1; i < nombre.size(); i++) {
                producto.add(new Renglon(nombre.get(i), "", "", "", false));
            }
            bloques.add(producto);
        }

        Importes importes = venta.importes();
        bloques.add(List.of(new Renglon("", "", "", "", false),
                new Renglon("Subtotal", "", "", moneda(importes.subtotal()), false),
                new Renglon("IVA (" + venta.porcentaje().toPlainString() + "%)", "", "", moneda(importes.iva()), false),
                new Renglon("Total de la factura", "", "", moneda(importes.total()), true),
                new Renglon("Monto registrado en el pago", "", "", moneda(venta.cobrado()), false)));
        return bloques;
    }

    private static void agregarParrafo(List<Renglon> destino, String texto, PDFont fuente) throws IOException {
        for (String linea : ajustar(texto, fuente, PDRectangle.A4.getWidth() - 2 * MARGEN)) {
            destino.add(new Renglon(linea, "", "", "", false));
        }
    }

    private static Renglon encabezadoProductos() {
        return new Renglon("Producto", "Cantidad", "P. unitario", "Subtotal", true);
    }

    private static void escribirPaginas(PDDocument documento, Datos datos, List<List<Renglon>> bloques,
                                       PDFont normal, PDFont negrita) throws IOException {
        int siguiente = 0;
        int numeroPagina = 1;
        int inicioTotales = bloques.size() - 1;
        while (siguiente < bloques.size()) {
            int inicioPagina = siguiente;
            PDPage pagina = new PDPage(PDRectangle.A4);
            documento.addPage(pagina);
            try (PDPageContentStream contenido = new PDPageContentStream(documento, pagina)) {
                float y = escribirCabecera(contenido, datos.comprobante(), normal, negrita);
                if (siguiente > 1 && siguiente < inicioTotales) {
                    escribirRenglon(contenido, encabezadoProductos(), y, normal, negrita);
                    y -= INTERLINEADO;
                }
                while (siguiente < bloques.size()) {
                    List<Renglon> bloque = bloques.get(siguiente);
                    if (y - INTERLINEADO * (bloque.size() - 1) < LIMITE) {
                        break;
                    }
                    for (Renglon renglon : bloque) {
                        escribirRenglon(contenido, renglon, y, normal, negrita);
                        y -= INTERLINEADO;
                    }
                    siguiente++;
                }
                if (siguiente == inicioPagina) {
                    throw new IOException("El contenido de la factura supera el espacio de una página.");
                }
                escribir(contenido, normal, "Página " + numeroPagina++, MARGEN, 41, TAMANO);
            }
        }
    }

    private static float escribirCabecera(PDPageContentStream contenido, Comprobante venta,
                                          PDFont normal, PDFont negrita) throws IOException {
        float y = PDRectangle.A4.getHeight() - MARGEN;
        escribir(contenido, negrita, "Bit&Byte", MARGEN, y, 22);
        escribir(contenido, normal, "Simulación académica", MARGEN, y - 20, TAMANO);
        escribir(contenido, negrita, "Factura #" + venta.factura() + " | Venta #" + venta.venta(),
                MARGEN, y - 48, 14);
        escribir(contenido, normal, "Emisión: " + venta.fecha().format(FECHA), MARGEN, y - 67, TAMANO);
        return y - 92;
    }

    private static void escribirRenglon(PDPageContentStream contenido, Renglon renglon, float y,
                                        PDFont normal, PDFont negrita) throws IOException {
        PDFont fuente = renglon.negrita() ? negrita : normal;
        float derecha = PDRectangle.A4.getWidth() - MARGEN;
        escribir(contenido, fuente, renglon.texto(), MARGEN, y, TAMANO);
        escribirDerecha(contenido, fuente, renglon.cantidad(), derecha - 174, y);
        escribirDerecha(contenido, fuente, renglon.unitario(), derecha - 87, y);
        escribirDerecha(contenido, fuente, renglon.subtotal(), derecha, y);
    }

    private static void escribirDerecha(PDPageContentStream contenido, PDFont fuente, String texto,
                                        float derecha, float y) throws IOException {
        escribir(contenido, fuente, texto, derecha - ancho(fuente, texto), y, TAMANO);
    }

    private static void escribir(PDPageContentStream contenido, PDFont fuente, String texto,
                                 float x, float y, float tamano) throws IOException {
        if (texto.isEmpty()) {
            return;
        }
        contenido.beginText();
        contenido.setFont(fuente, tamano);
        contenido.newLineAtOffset(x, y);
        contenido.showText(texto);
        contenido.endText();
    }

    private static List<String> ajustar(String texto, PDFont fuente, float maximo) throws IOException {
        String limpio = texto.strip().replaceAll("\\s+", " ");
        StringBuilder compatible = new StringBuilder();
        for (int i = 0; i < limpio.length();) {
            int codigo = limpio.codePointAt(i);
            String caracter = new String(Character.toChars(codigo));
            try {
                fuente.encode(caracter);
                compatible.append(caracter);
            } catch (IllegalArgumentException e) {
                compatible.append('?');
            }
            i += Character.charCount(codigo);
        }

        List<String> lineas = new ArrayList<>();
        String restante = compatible.toString();
        while (ancho(fuente, restante) > maximo) {
            int corte = 0;
            int siguiente = 0;
            while (siguiente < restante.length()) {
                siguiente = restante.offsetByCodePoints(siguiente, 1);
                if (ancho(fuente, restante.substring(0, siguiente)) > maximo) {
                    break;
                }
                corte = siguiente;
            }
            int espacio = restante.lastIndexOf(' ', corte);
            corte = espacio > 0 ? espacio : corte;
            lineas.add(restante.substring(0, corte));
            restante = restante.substring(corte).stripLeading();
        }
        lineas.add(restante);
        return lineas;
    }

    private static float ancho(PDFont fuente, String texto) throws IOException {
        return fuente.getStringWidth(texto) / 1000 * TAMANO;
    }

    private static String moneda(BigDecimal monto) {
        return "$" + monto.toPlainString();
    }
}
