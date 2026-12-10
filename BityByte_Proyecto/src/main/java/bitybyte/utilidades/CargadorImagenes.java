package bitybyte.utilidades;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.FileImageInputStream;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.URISyntaxException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Semaphore;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.regex.Pattern;

public final class CargadorImagenes {

    private static final String PREFIJO = "imagenes/";
    private static final Pattern NOMBRE_IMPORTADO = Pattern.compile(
            "imagenes/producto-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.(jpg|png)");
    private static final Pattern CATEGORIA_IMPORTADA = Pattern.compile(
            "imagenes/categoria-[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\.png");
    private static final Path DIRECTORIO = localizarDirectorio();
    private static final long MAXIMO_BYTES = 24L * 1024 * 1024;
    private static final int MAXIMO_ENTRADAS = 512;
    private static final Map<Clave, Entrada> CACHE = new LinkedHashMap<>(64, .75f, true);
    private static final Object[] BLOQUEOS = IntStream.range(0, 32).mapToObj(i -> new Object()).toArray();
    private static final Semaphore DECODIFICACIONES = new Semaphore(3);
    private static long bytesCache;

    private record Clave(String ruta, int ancho, int alto) {}
    private record Origen(Path archivo, FileTime modificado, long longitud, Object identidad) {}
    private record Entrada(Origen origen, ImageIcon icono, long bytes) {}

    private CargadorImagenes() {
    }

    public static ImageIcon cargar(String ruta, int ancho, int alto) {
        String recurso = normalizarRuta(ruta);
        if (!recurso.startsWith(PREFIJO) || recurso.length() == PREFIJO.length()
                || recurso.contains("..") || recurso.contains(":")) {
            return null;
        }

        return cargar(new Clave(recurso, ancho, alto));
    }

    public static ImageIcon cargarMarca(String nombre, int ancho, int alto) {
        return cargar(new Clave("marca/" + nombre, ancho, alto));
    }

    public static void cargarEnSegundoPlano(Supplier<ImageIcon> lectura, Consumer<ImageIcon> alCargar) {
        new SwingWorker<ImageIcon, Void>() {
            @Override protected ImageIcon doInBackground() {
                return lectura.get();
            }

            @Override protected void done() {
                ImageIcon imagen = null;
                try {
                    imagen = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    // Se comunica una imagen no disponible también si el lector falla internamente.
                }
                alCargar.accept(imagen);
            }
        }.execute();
    }

    private static ImageIcon cargar(Clave clave) {
        if (clave.ancho() <= 0 || clave.alto() <= 0) {
            return null;
        }
        Object bloqueo = BLOQUEOS[Math.floorMod(clave.hashCode(), BLOQUEOS.length)];
        synchronized (bloqueo) {
            Origen origen = localizarOrigen(clave.ruta());
            synchronized (CACHE) {
                Entrada entrada = CACHE.get(clave);
                if (entrada != null && entrada.origen().equals(origen)) {
                    return entrada.icono();
                }
            }
            try {
                DECODIFICACIONES.acquire();
                try {
                    ImageIcon imagen = decodificar(clave, origen);
                    if (origen.equals(localizarOrigen(clave.ruta()))) {
                        guardarEnCache(clave, origen, imagen);
                        return imagen;
                    }
                } finally {
                    DECODIFICACIONES.release();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException e) {
                // El consumidor conserva el indicador «Sin imagen» si el archivo no se puede leer.
            }
            return null;
        }
    }

    private static Origen localizarOrigen(String recurso) {
        if (DIRECTORIO != null && recurso.startsWith(PREFIJO)) {
            Path archivo = DIRECTORIO.resolve(recurso.substring(PREFIJO.length())).normalize();
            if (archivo.startsWith(DIRECTORIO)) {
                try {
                    BasicFileAttributes atributos = Files.readAttributes(archivo, BasicFileAttributes.class);
                    if (atributos.isRegularFile()) {
                        return new Origen(archivo, atributos.lastModifiedTime(), atributos.size(), atributos.fileKey());
                    }
                } catch (IOException e) {
                    // La imagen puede estar disponible como recurso del proyecto empaquetado.
                }
            }
        }
        return new Origen(null, null, 0, null);
    }

    private static ImageIcon decodificar(Clave clave, Origen origen) throws IOException {
        if (origen.archivo() != null) {
            try (ImageInputStream entrada = new FileImageInputStream(origen.archivo().toFile())) {
                return leer(entrada, clave.ancho(), clave.alto(), null);
            }
        }
        try (InputStream recurso = CargadorImagenes.class.getResourceAsStream("/" + clave.ruta())) {
            if (recurso == null) {
                return null;
            }
            try (ImageInputStream entrada = new MemoryCacheImageInputStream(recurso)) {
                return leer(entrada, clave.ancho(), clave.alto(), null);
            }
        }
    }

    private static void guardarEnCache(Clave clave, Origen origen, ImageIcon imagen) {
        long bytes = imagen == null ? 0 : 4L * imagen.getIconWidth() * imagen.getIconHeight();
        synchronized (CACHE) {
            Entrada anterior = CACHE.remove(clave);
            if (anterior != null) {
                bytesCache -= anterior.bytes();
            }
            if (bytes > MAXIMO_BYTES) {
                return;
            }
            CACHE.put(clave, new Entrada(origen, imagen, bytes));
            bytesCache += bytes;
            var entradas = CACHE.values().iterator();
            while (bytesCache > MAXIMO_BYTES || CACHE.size() > MAXIMO_ENTRADAS) {
                bytesCache -= entradas.next().bytes();
                entradas.remove();
            }
        }
    }

    private static void invalidar(String recurso) {
        synchronized (CACHE) {
            var entradas = CACHE.entrySet().iterator();
            while (entradas.hasNext()) {
                var entrada = entradas.next();
                if (entrada.getKey().ruta().equals(recurso)) {
                    bytesCache -= entrada.getValue().bytes();
                    entradas.remove();
                }
            }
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

        try {
            DECODIFICACIONES.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new InterruptedIOException("Se interrumpió la lectura de la imagen.");
        }
        try {
            byte[] contenido = Files.readAllBytes(archivo);
            try (ImageInputStream entrada = new MemoryCacheImageInputStream(new ByteArrayInputStream(contenido))) {
                ImageIcon vistaPrevia = leer(entrada, ancho, alto, formato);
                return new Seleccion(nombre, formato.equals("jpeg") ? "jpg" : "png", contenido, vistaPrevia);
            }
        } finally {
            DECODIFICACIONES.release();
        }
    }

    private static ImageIcon leer(ImageInputStream entrada, int ancho, int alto, String formato) throws IOException {
        Iterator<ImageReader> lectores = ImageIO.getImageReaders(entrada);
        if (!lectores.hasNext()) {
            throw new IOException("El archivo no contiene una imagen legible.");
        }

        ImageReader lector = lectores.next();
        try {
            if (formato != null && !formato.equalsIgnoreCase(lector.getFormatName())) {
                throw new IOException("El contenido de la imagen no coincide con su extensión.");
            }
            lector.setInput(entrada, true, true);
            int anchoOriginal = lector.getWidth(0);
            int altoOriginal = lector.getHeight(0);
            double escala = Math.min((double) ancho / anchoOriginal, (double) alto / altoOriginal);
            int anchoFinal = Math.max(1, (int) (anchoOriginal * escala));
            int altoFinal = Math.max(1, (int) (altoOriginal * escala));
            // Mantener hasta el doble de resolución antes del ajuste bicúbico.
            int reduccion = Math.max(1, (int) (.5 / escala));
            ImageReadParam parametros = lector.getDefaultReadParam();
            parametros.setSourceSubsampling(reduccion, reduccion, 0, 0);
            return escalar(lector.read(0, parametros), anchoFinal, altoFinal);
        } finally {
            lector.dispose();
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
            String recurso = normalizarRuta(ruta);
            Files.deleteIfExists(DIRECTORIO.resolve(recurso.substring(PREFIJO.length())));
            invalidar(recurso);
        }
    }

    public static void retirarCategoriaImportada(String ruta) {
        String recurso = normalizarRuta(ruta);
        if (DIRECTORIO != null && CATEGORIA_IMPORTADA.matcher(recurso).matches()) {
            try {
                Files.deleteIfExists(DIRECTORIO.resolve(recurso.substring(PREFIJO.length())));
                invalidar(recurso);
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

        if (imagen.getWidth() == ancho && imagen.getHeight() == alto
                && (imagen.getType() == BufferedImage.TYPE_INT_ARGB || imagen.getType() == BufferedImage.TYPE_INT_RGB)) {
            return new ImageIcon(imagen);
        }
        BufferedImage escalada = new BufferedImage(ancho, alto,
                imagen.getColorModel().hasAlpha() ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D dibujo = escalada.createGraphics();
        try {
            dibujo.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            dibujo.drawImage(imagen, 0, 0, ancho, alto, null);
        } finally {
            dibujo.dispose();
        }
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
