package bitybyte.DAO;

import bitybyte.database.Conexion;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Categoria;
import bitybyte.modelo.inventario.Marca;
import bitybyte.modelo.inventario.Producto;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.CargadorImagenes.Seleccion;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;

import java.sql.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ProductoDAO {

    private static final Logger LOGGER = Logger.getLogger(ProductoDAO.class.getName());
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    private static final String CONSULTA_PRODUCTOS = """
            SELECT p.ID_Producto, p.Nombre_Producto,
                   p.Descripcion_Tecnica, p.Imagen_Producto,
                   p.Precio_Venta, p.Stock,
                   p.Stock_Minimo, p.Estado_Producto,
                   c.ID_Categoria, c.Nombre_Categoria,
                   c.Activo AS Categoria_Activa,
                   m.ID_Marca, m.Nombre_Marca,
                   m.Activo AS Marca_Activa
            FROM PRODUCTO p %s
            INNER JOIN CATEGORIA c
                ON p.ID_Categoria = c.ID_Categoria
            INNER JOIN MARCA m
                ON p.ID_Marca = m.ID_Marca
            """;

    private static final String SELECT_BASE = CONSULTA_PRODUCTOS.formatted("");

    private static final String ORDEN =
            " ORDER BY p.Nombre_Producto, p.ID_Producto";

    public Producto buscarPorId(int idProducto) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {

            return buscarPorId(con, idProducto, false);
        }
    }

    Producto buscarPorId(Connection con, int idProducto, boolean bloquear) throws SQLException {

        String sql = CONSULTA_PRODUCTOS.formatted(bloquear ? "WITH (UPDLOCK, HOLDLOCK)" : "")
                + " WHERE p.ID_Producto = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idProducto);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next() ? construirProducto(rs) : null;
            }
        }
    }

    public List<Producto> listar(int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable,
                    OperacionEmpleado.GESTIONAR_PRODUCTOS);
            return ejecutarListado(con, SELECT_BASE + ORDEN);
        }
    }

    public List<Producto> listarActivos() throws SQLException {
        return ejecutarListado(SELECT_BASE
                + " WHERE p.Estado_Producto = 'Activo'"
                + ORDEN);
    }

    public List<Producto> listarPendientes() throws SQLException {
        return ejecutarListado(SELECT_BASE
                + " WHERE p.Estado_Producto = 'Pendiente'"
                + ORDEN);
    }

    public List<Producto> listarDescontinuados() throws SQLException {
        return ejecutarListado(SELECT_BASE
                + " WHERE p.Estado_Producto = 'Descontinuado'"
                + ORDEN);
    }

    public List<Producto> listarStockBajo() throws SQLException {

        return ejecutarListado(SELECT_BASE
                + " WHERE p.Estado_Producto = 'Activo'"
                + " AND p.Stock <= p.Stock_Minimo"
                + ORDEN);
    }

    public Producto insertar(String nombre,
                             String descripcionTecnica,
                             Seleccion imagen,
                             int idCategoria,
                             int idMarca,
                             Map<String, Double> suministros,
                             int idResponsable) throws SQLException, IOException {

        validarDatos(nombre, descripcionTecnica, idCategoria, idMarca);
        if (imagen == null) {
            throw new IllegalArgumentException("Selecciona una imagen del producto.");
        }

        Map<String, BigDecimal> precios =
                validarSuministros(suministros);

        String sql = """
                INSERT INTO PRODUCTO (
                    Nombre_Producto, Descripcion_Tecnica,
                    Imagen_Producto, Precio_Venta, Stock,
                    Stock_Minimo, Estado_Producto,
                    ID_Categoria, ID_Marca
                )
                SELECT ?, ?, ?, NULL, 0, NULL,
                       'Pendiente', c.ID_Categoria, m.ID_Marca
                FROM CATEGORIA c WITH (UPDLOCK, HOLDLOCK)
                CROSS JOIN MARCA m WITH (UPDLOCK, HOLDLOCK)
                WHERE c.ID_Categoria = ? AND c.Activo = 1
                  AND m.ID_Marca = ? AND m.Activo = 1
                """;

        return guardarFicha(imagen, null, false, (con, ruta) -> {
            empleadoDAO.verificarPermiso(con, idResponsable,
                    OperacionEmpleado.GESTIONAR_PRODUCTOS);
            empleadoDAO.verificarPermiso(con, idResponsable,
                    OperacionEmpleado.GESTIONAR_PROVEEDORES);
            comprobarFichaNueva(con, nombre, descripcionTecnica, idCategoria, idMarca);
            int idProducto;

            try (PreparedStatement ps = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setNString(1, nombre);
                ps.setNString(2, descripcionTecnica);
                ps.setNString(3, ruta);
                ps.setInt(4, idCategoria);
                ps.setInt(5, idMarca);

                if (ps.executeUpdate() != 1) {
                    throw new SQLException(
                            "La categoría o marca no existe "
                                    + "o está inactiva.");}

                try (ResultSet rs = ps.getGeneratedKeys()) {

                    if (!rs.next()) {
                        throw new SQLException(
                                "No se pudo recuperar el ID "
                                        + "del producto.");}
                    idProducto = rs.getInt(1);
                }
            }

            insertarSuministros(con, idProducto, precios);

            Producto producto = buscarPorId(con, idProducto, false);

            if (producto == null) {
                throw new SQLException(
                        "No se pudo recuperar el producto registrado.");}
            return producto;
        });
    }

    private void comprobarFichaNueva(Connection con, String nombre, String descripcion,
                                      int idCategoria, int idMarca) throws SQLException {
        String sql = """
                SELECT TOP (1) ID_Producto
                FROM PRODUCTO WITH (UPDLOCK, HOLDLOCK)
                WHERE Nombre_Producto = ? AND Descripcion_Tecnica = ?
                  AND ID_Categoria = ? AND ID_Marca = ?
                ORDER BY ID_Producto
                """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setNString(1, nombre);
            ps.setNString(2, descripcion);
            ps.setInt(3, idCategoria);
            ps.setInt(4, idMarca);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException("Ya existe una ficha igual (producto #"
                            + rs.getInt(1) + "). Selecciónala en Ofertas para asociar un proveedor.");
                }
            }
        }
    }

    private void insertarSuministros(
            Connection con,
            int idProducto,
            Map<String, BigDecimal> precios) throws SQLException {

        String sql = """
                INSERT INTO SUMINISTRA (
                    RUC_Proveedor, ID_Producto,
                    Precio_Compra_Ofrecido
                )
                SELECT RUC, ?, ?
                FROM PROVEEDOR WITH (UPDLOCK, HOLDLOCK)
                WHERE RUC = ? AND Activo = 1
                """;

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Map.Entry<String, BigDecimal> entrada
                    : precios.entrySet()) {

                ps.setInt(1, idProducto);
                ps.setBigDecimal(2, entrada.getValue());
                ps.setString(3, entrada.getKey());

                if (ps.executeUpdate() != 1) {
                    throw new IllegalArgumentException(
                            "El proveedor " + entrada.getKey() + " ya no está disponible.");
                }
            }
        }
    }

    public void actualizarDatos(Producto original, String nombre, String descripcion,
                                Seleccion imagen, boolean quitarImagen, int idCategoria, int idMarca,
                                BigDecimal precioVenta, Integer stockMinimo,
                                boolean descontinuar, int idResponsable) throws SQLException, IOException {
        actualizarFicha(original, nombre, descripcion, imagen, quitarImagen, idCategoria, idMarca,
                precioVenta, stockMinimo, descontinuar, idResponsable, false);
    }

    public void actualizarPendiente(Producto original, String nombre, String descripcion, Seleccion imagen,
                                     boolean quitarImagen, int idCategoria, int idMarca, int idResponsable)
            throws SQLException, IOException {
        if (original.getEstado() != EstadoProducto.PENDIENTE) {
            throw new IllegalArgumentException("Solo se pueden editar productos pendientes desde Proveedores.");
        }
        actualizarFicha(original, nombre, descripcion, imagen, quitarImagen, idCategoria, idMarca,
                null, null, false, idResponsable, true);
    }

    private void actualizarFicha(Producto original, String nombre, String descripcion,
                                 Seleccion imagen, boolean quitarImagen, int idCategoria, int idMarca,
                                 BigDecimal precioVenta, Integer stockMinimo,
                                 boolean descontinuar, int idResponsable, boolean desdeProveedores)
            throws SQLException, IOException {

        validarDatos(nombre, descripcion, idCategoria, idMarca);

        if (original.estaActivo()) {
            if (precioVenta == null || precioVenta.scale() > 2 || precioVenta.signum() <= 0
                    || precioVenta.compareTo(new BigDecimal("99999999.99")) > 0) {
                throw new IllegalArgumentException(
                        "El precio debe ser positivo, con máximo dos decimales y hasta 99999999.99.");
            }
            if (stockMinimo == null || stockMinimo < 0) {
                throw new IllegalArgumentException("Ingresa un stock mínimo entero mayor o igual a cero.");
            }
        }

        String sql = """
                UPDATE p
                SET Nombre_Producto = ?, Descripcion_Tecnica = ?, Imagen_Producto = ?,
                    ID_Categoria = c.ID_Categoria, ID_Marca = m.ID_Marca,
                    Precio_Venta = CASE WHEN Estado_Producto = 'Activo' THEN ? ELSE Precio_Venta END,
                    Stock_Minimo = CASE WHEN Estado_Producto = 'Activo' THEN ? ELSE Stock_Minimo END,
                    Estado_Producto = CASE WHEN ? = 1 THEN 'Descontinuado' ELSE Estado_Producto END
                FROM PRODUCTO p
                INNER JOIN CATEGORIA c WITH (HOLDLOCK) ON c.ID_Categoria = ?
                INNER JOIN MARCA m WITH (HOLDLOCK) ON m.ID_Marca = ?
                WHERE p.ID_Producto = ?
                  AND (c.Activo = 1 OR p.ID_Categoria = c.ID_Categoria)
                  AND (m.Activo = 1 OR p.ID_Marca = m.ID_Marca)
                """;

        guardarFicha(imagen, original.getImagenProducto(), quitarImagen, (con, ruta) -> {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_PRODUCTOS);
                if (desdeProveedores) {
                    empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_PROVEEDORES);
                }
                Producto actual = buscarPorId(con, original.getIdProducto(), true);
                if (actual == null || !mismaFicha(original, actual)) {
                    throw new IllegalStateException(
                            "La ficha cambió. Cierra la edición y actualiza el listado.");
                }

                ps.setNString(1, nombre);
                ps.setNString(2, descripcion);
                ps.setNString(3, ruta);
                ps.setBigDecimal(4, precioVenta);
                ps.setObject(5, stockMinimo, Types.INTEGER);
                ps.setBoolean(6, descontinuar);
                ps.setInt(7, idCategoria);
                ps.setInt(8, idMarca);
                ps.setInt(9, actual.getIdProducto());

                if (ps.executeUpdate() != 1) {
                    throw new IllegalStateException(
                            "La categoría o la marca ya no está disponible. Vuelve a abrir la edición.");
                }
            }
            return null;
        });
    }

    @FunctionalInterface
    private interface GuardadoFicha<T> {
        T guardar(Connection con, String ruta) throws SQLException;
    }

    private <T> T guardarFicha(Seleccion imagen, String rutaAnterior, boolean quitarImagen, GuardadoFicha<T> guardado)
            throws SQLException, IOException {
        String nuevaRuta = null;
        boolean confirmacionIniciada = false;
        T resultado;
        try (Connection con = Conexion.obtenerConexion()) {
            con.setAutoCommit(false);
            try {
                if (imagen != null) {
                    nuevaRuta = CargadorImagenes.importar(imagen);
                }
                // La columna admite una cadena vacía y el cargador la muestra como «Sin imagen».
                String rutaFinal = nuevaRuta != null ? nuevaRuta : quitarImagen ? "" : rutaAnterior;
                resultado = guardado.guardar(con, rutaFinal);
                confirmacionIniciada = true;
                con.commit();
            } catch (SQLException | IOException | RuntimeException e) {
                try {
                    con.rollback();
                } catch (SQLException errorRollback) {
                    e.addSuppressed(errorRollback);
                }
                throw e;
            }
        } catch (SQLException | IOException | RuntimeException e) {
            retirarImagen(nuevaRuta, confirmacionIniciada);
            if (confirmacionIniciada) {
                retirarImagen(rutaAnterior, true);
            }
            throw e;
        }

        if (nuevaRuta != null || quitarImagen) {
            retirarImagen(rutaAnterior, true);
        }
        return resultado;
    }

    private void retirarImagen(String ruta, boolean comprobarReferencias) {
        if (!CargadorImagenes.esImportada(ruta)) {
            return;
        }

        try {
            if (!comprobarReferencias || !imagenReferenciada(ruta)) {
                CargadorImagenes.retirarImportada(ruta);
            }
        } catch (SQLException | IOException e) {
            LOGGER.log(Level.WARNING, "No se pudo comprobar o retirar una imagen de producto.", e);
        }
    }

    private boolean imagenReferenciada(String ruta) throws SQLException {
        String relativa = ruta.replace('\\', '/').toLowerCase(Locale.ROOT);
        if (relativa.startsWith("/")) {
            relativa = relativa.substring(1);
        }

        String sql = """
                SELECT TOP (1) 1 FROM PRODUCTO WITH (READCOMMITTEDLOCK)
                WHERE LOWER(REPLACE(Imagen_Producto, NCHAR(92), N'/')) IN (?, ?)
                """;
        try (Connection con = Conexion.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setNString(1, relativa);
            ps.setNString(2, "/" + relativa);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean mismaFicha(Producto original, Producto actual) {
        return original.getEstado() == actual.getEstado()
                && original.getNombre().equals(actual.getNombre())
                && original.getDescripcionTecnica().equals(actual.getDescripcionTecnica())
                && original.getImagenProducto().equals(actual.getImagenProducto())
                && original.getCategoria().getIdCategoria() == actual.getCategoria().getIdCategoria()
                && original.getMarca().getIdMarca() == actual.getMarca().getIdMarca()
                && Objects.equals(original.getPrecioVenta(), actual.getPrecioVenta())
                && Objects.equals(original.getStockMinimo(), actual.getStockMinimo());
    }

    private List<Producto> ejecutarListado(String sql) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            return ejecutarListado(con, sql);
        }
    }

    private List<Producto> ejecutarListado(Connection con, String sql) throws SQLException {

        List<Producto> productos = new ArrayList<>();

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                productos.add(construirProducto(rs));
            }
        }

        return productos;
    }

    Producto construirProducto(ResultSet rs) throws SQLException {

        Categoria categoria = new Categoria(
                rs.getInt("ID_Categoria"),
                rs.getString("Nombre_Categoria"),
                rs.getBoolean("Categoria_Activa")
        );

        Marca marca = new Marca(
                rs.getInt("ID_Marca"),
                rs.getString("Nombre_Marca"),
                rs.getBoolean("Marca_Activa")
        );

        BigDecimal precioSQL = rs.getBigDecimal("Precio_Venta");

        Double precioVenta = precioSQL == null
                ? null : precioSQL.doubleValue();

        int minimo = rs.getInt("Stock_Minimo");

        Integer stockMinimo = rs.wasNull() ? null : minimo;

        EstadoProducto estado;

        try {

            estado = EstadoProducto.valueOf(
                    rs.getString("Estado_Producto")
                            .toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException e) {

            throw new SQLException(
                    "Estado de producto desconocido.", e);}

        return new Producto(
                rs.getInt("ID_Producto"),
                rs.getString("Nombre_Producto"),
                rs.getString("Descripcion_Tecnica"),
                rs.getString("Imagen_Producto"),
                precioVenta,
                rs.getInt("Stock"),
                stockMinimo,
                estado,
                categoria,
                marca
        );
    }

    private void validarDatos(String nombre, String descripcionTecnica, int idCategoria, int idMarca) {

        validarTexto(nombre, 150, "El nombre");

        validarTexto(descripcionTecnica, 500,
                "La descripción técnica");

        if (idCategoria <= 0 || idMarca <= 0) {

            throw new IllegalArgumentException(
                    "Los identificadores de categoría "
                            + "y marca deben ser positivos.");}
    }

    private void validarTexto(String texto, int maximo, String campo) {

        if (texto == null || texto.isBlank()
                || texto.length() > maximo) {

            throw new IllegalArgumentException(
                    campo + " debe contener entre 1 y "
                            + maximo + " caracteres.");}
    }

    private Map<String, BigDecimal> validarSuministros(
            Map<String, Double> suministros) {

        if (suministros == null || suministros.isEmpty()) {

            throw new IllegalArgumentException(
                    "El producto debe tener al menos un proveedor.");}

        Map<String, BigDecimal> precios = new TreeMap<>();

        for (Map.Entry<String, Double> entrada
                : suministros.entrySet()) {

            String ruc = entrada.getKey();

            if (ruc == null || ruc.isBlank()
                    || ruc.length() != 13) {
                throw new IllegalArgumentException(
                        "El RUC debe tener 13 caracteres.");}

            precios.put(ruc, validarPrecio(entrada.getValue()));
        }

        return precios;
    }

    private BigDecimal validarPrecio(Double precio) {
        if (precio == null || !Double.isFinite(precio)
                || precio <= 0 || precio > 99999999.99) {
            throw new IllegalArgumentException(
                    "El precio debe ser positivo y no "
                            + "superar 99999999.99.");}
        try {
            return BigDecimal.valueOf(precio)
                    .setScale(2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "El precio debe tener como máximo "
                            + "dos decimales.", e);}
    }
}
