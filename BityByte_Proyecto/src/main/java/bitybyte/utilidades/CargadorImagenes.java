package bitybyte.utilidades;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class CargadorImagenes {

    private static final String PREFIJO = "imagenes/";
    private static final Pattern NOMBRE_IMPORTADO = Pattern.compile(
            "imagenes/producto-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.(jpg|png)");
    private static final Pattern CATEGORIA_IMPORTADA = Pattern.compile(
            "imagenes/categoria-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.png");
    private static final Path DIRECTORIO = localizarDirectorio();

    private CargadorImagenes() {
    }

    public static ImageIcon cargar(String ruta, int ancho, int alto) {
        String recurso = normalizarRuta(ruta);
        if (!recurso.startsWith(PREFIJO) || recurso.length() == PREFIJO.length()
                || recurso.contains("..") || recurso.contains(":")) {
            return null;
        }

        if (DIRECTORIO != null) {
            Path archivo = DIRECTORIO.resolve(recurso.substring(PREFIJO.length())).normalize();
            if (archivo.startsWith(DIRECTORIO) && Files.isRegularFile(archivo)) {
                try (InputStream entrada = Files.newInputStream(archivo)) {
                    return escalar(ImageIO.read(entrada), ancho, alto);
                } catch (IOException e) {
                    return null;
                }
            }
        }

        try (InputStream entrada = CargadorImagenes.class.getResourceAsStream("/" + recurso)) {
            return entrada == null ? null : escalar(ImageIO.read(entrada), ancho, alto);
        } catch (IOException e) {
            return null;
        }
    }

    public static Seleccion seleccionar(Path archivo) throws IOException {
        return seleccionar(archivo, 140, 95);
    }

    public static Seleccion seleccionar(Path archivo, int ancho, int alto) throws IOException {
        String nombre = archivo.getFileName().toString();
        int punto = nombre.lastIndexOf('.');
        String extension = punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        String formato = switch (extension) {
            case "jpg", "jpeg" -> "jpeg";
            case "png" -> "png";
            default -> throw new IOException("Selecciona un archivo JPG, JPEG o PNG.");
        };

        byte[] contenido = Files.readAllBytes(archivo);
        try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(contenido))) {
            Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
            if (!lectores.hasNext()) {
                throw new IOException("El archivo no contiene una imagen legible.");
            }

            ImageReader lector = lectores.next();
            try {
                if (!formato.equalsIgnoreCase(lector.getFormatName())) {
                    throw new IOException("El contenido de la imagen no coincide con su extensión.");
                }
                lector.setInput(entrada, true, true);
                ImageIcon vistaPrevia = escalar(lector.read(0), ancho, alto);
                return new Seleccion(nombre, formato.equals("jpeg") ? "jpg" : "png", contenido, vistaPrevia);
            } finally {
                lector.dispose();
            }
        }
    }

    public static String importar(Seleccion seleccion) throws IOException {
        return importar(seleccion, "producto-");
    }

    public static String importarCategoria(Seleccion seleccion) throws IOException {
        if (!"png".equals(seleccion.extension)) {
            throw new IOException("La imagen de una categoría debe ser PNG.");
        }
        return importar(seleccion, "categoria-");
    }

    private static String importar(Seleccion seleccion, String prefijo) throws IOException {
        if (DIRECTORIO == null) {
            throw new IOException("No se encontró el proyecto Maven para guardar la imagen.");
        }
        Files.createDirectories(DIRECTORIO);

        while (true) {
            String nombre = prefijo + UUID.randomUUID() + "." + seleccion.extension;
            Path destino = DIRECTORIO.resolve(nombre);
            try {
                Files.createFile(destino);
            } catch (FileAlreadyExistsException e) {
                continue;
            }

            try {
                Files.write(destino, seleccion.contenido, StandardOpenOption.WRITE);
            } catch (IOException e) {
                try {
                    Files.deleteIfExists(destino);
                } catch (IOException limpieza) {
                    e.addSuppressed(limpieza);
                }
                throw e;
            }
            return PREFIJO + nombre;
        }
    }

    public static boolean esImportada(String ruta) {
        return NOMBRE_IMPORTADO.matcher(normalizarRuta(ruta).toLowerCase(Locale.ROOT)).matches();
    }

    public static void retirarImportada(String ruta) throws IOException {
        if (DIRECTORIO != null && esImportada(ruta)) {
            Files.deleteIfExists(DIRECTORIO.resolve(normalizarRuta(ruta).substring(PREFIJO.length())));
        }
    }

    public static void retirarCategoriaImportada(String ruta) {
        String recurso = normalizarRuta(ruta);
        if (DIRECTORIO != null && CATEGORIA_IMPORTADA.matcher(recurso).matches()) {
            try {
                Files.deleteIfExists(DIRECTORIO.resolve(recurso.substring(PREFIJO.length())));
            } catch (IOException e) {
                System.err.println("No se pudo retirar una imagen de categoría reemplazada: " + recurso);
            }
        }
    }

    private static String normalizarRuta(String ruta) {
        if (ruta == null) {
            return "";
        }
        String recurso = ruta.replace('\\', '/');
        return recurso.startsWith("/") ? recurso.substring(1) : recurso;
    }

    private static ImageIcon escalar(BufferedImage imagen, int ancho, int alto) {
        if (imagen == null) {
            return null;
        }

        double escala = Math.min((double) ancho / imagen.getWidth(), (double) alto / imagen.getHeight());
        int nuevoAncho = Math.max(1, (int) (imagen.getWidth() * escala));
        int nuevoAlto = Math.max(1, (int) (imagen.getHeight() * escala));
        Image escalada = imagen.getScaledInstance(nuevoAncho, nuevoAlto, Image.SCALE_SMOOTH);
        return new ImageIcon(escalada);
    }

    private static Path localizarDirectorio() {
        try {
            Path codigo = Path.of(CargadorImagenes.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path encontrado = buscarDirectorio(codigo);
            if (encontrado != null) {
                return encontrado;
            }
        } catch (URISyntaxException | IllegalArgumentException e) {
            // Una ejecución empaquetada puede localizar el proyecto desde el directorio de trabajo.
        }
        return buscarDirectorio(Path.of("").toAbsolutePath());
    }

    private static Path buscarDirectorio(Path inicio) {
        for (Path carpeta = inicio; carpeta != null; carpeta = carpeta.getParent()) {
            if (Files.isRegularFile(carpeta.resolve("pom.xml")) && Files.isDirectory(carpeta.resolve("src/main"))) {
                return carpeta.resolve("src/main/resources/imagenes");
            }
        }
        return null;
    }

    public static final class Seleccion {
        private final String nombre;
        private final String extension;
        private final byte[] contenido;
        private final ImageIcon vistaPrevia;

        private Seleccion(String nombre, String extension, byte[] contenido, ImageIcon vistaPrevia) {
            this.nombre = nombre;
            this.extension = extension;
            this.contenido = contenido;
            this.vistaPrevia = vistaPrevia;
        }

        public String getNombre() { return nombre; }
        public ImageIcon getVistaPrevia() { return vistaPrevia; }
    }
}
