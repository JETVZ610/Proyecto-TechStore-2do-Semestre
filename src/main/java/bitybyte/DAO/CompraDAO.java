package bitybyte.DAO;

import bitybyte.excepciones.ProductoNoDisponibleException;
import bitybyte.excepciones.ReglaNegocioException;
import bitybyte.DAO.SuministraDAO.OfertaCompra;
import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.database.Conexion;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Compra;
import bitybyte.modelo.inventario.Producto;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class CompraDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final SuministraDAO suministraDAO = new SuministraDAO();

    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();
    public record DatosCompra(List<OfertaCompra> ofertas, IVA iva) {}
    public record LineaCompra(OfertaCompra oferta, int cantidad, BigDecimal precioVenta, Integer stockMinimo) {}
    public record Movimiento(int idProducto, String producto, int cantidad, BigDecimal precioUnitario) {
        public BigDecimal subtotal() {
            return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    public record CompraRegistrada(int id, LocalDateTime fecha, String empleado, String nombreEmpleado,
                                   BigDecimal porcentajeIVA, List<Movimiento> detalles) {
        public Compra.Totales totales() {
            BigDecimal subtotal = detalles.stream().map(Movimiento::subtotal)
                    .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            return Compra.calcularTotales(subtotal, porcentajeIVA);
        }
    }

    public record CompraConProveedor(String ruc, CompraRegistrada compra) {}

    public DatosCompra preparar(String ruc, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_COMPRAS);
            verificarProveedorActivo(con, ruc, false);
            List<OfertaCompra> ofertas = suministraDAO.listarParaCompra(con, ruc);
            return new DatosCompra(ofertas, tasaIVADAO.consultarIVA(
                    con, tasaIVADAO.fechaServidor(con).toLocalDate(), false));
        }
    }

    public int confirmar(String ruc, IVA ivaMostrado, List<LineaCompra> lineas, int idResponsable)
            throws SQLException {
        if (ivaMostrado == null || lineas == null || lineas.isEmpty()) {
            throw new IllegalArgumentException("Agrega al menos un producto y consulta el IVA vigente.");
        }

        List<LineaCompra> ordenadas = lineas.stream()
                .sorted(Comparator.comparingInt(linea -> linea.oferta().idProducto())).toList();
        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_COMPRAS, con -> {
                    validarProductos(con, ordenadas);
                    verificarProveedorActivo(con, ruc, true);

                    List<BigDecimal> precios = new ArrayList<>();
                    for (LineaCompra linea : ordenadas) {
                        BigDecimal vigente = suministraDAO.precioParaConfirmar(con, ruc, linea.oferta().idProducto());
                        if (vigente == null || vigente.compareTo(linea.oferta().precio()) != 0) {
                            throw new ReglaNegocioException("La oferta cambió. Actualiza y revisa los importes.");
                        }
                        precios.add(vigente);
                    }

                    LocalDateTime fecha = tasaIVADAO.fechaServidor(con);
                    IVA vigente = tasaIVADAO.consultarIVA(con, fecha.toLocalDate(), true);
                    if (vigente.id() != ivaMostrado.id()
                            || vigente.porcentaje().compareTo(ivaMostrado.porcentaje()) != 0) {
                        throw new ReglaNegocioException("El IVA cambió. Actualiza y revisa los importes.");
                    }

                    int idCompra = insertarCompra(con, ruc, idResponsable, fecha, vigente.id());
                    guardarDetalles(con, idCompra, ordenadas, precios);
                    return idCompra;
                });
    }

    private void validarProductos(Connection con, List<LineaCompra> lineas) throws SQLException {
        int anterior = 0;
        for (LineaCompra linea : lineas) {
            int id = linea.oferta().idProducto();
            if (id <= anterior || linea.cantidad() <= 0) {
                throw new IllegalArgumentException("Cada producto debe tener una sola línea con cantidad positiva.");
            }
            anterior = id;

            Producto producto = productoDAO.buscarPorId(con, id, true);
            if (producto == null || producto.getEstado() == EstadoProducto.DESCONTINUADO
                    || producto.getEstado() != linea.oferta().estado()) {
                throw new ProductoNoDisponibleException("Cambió el estado del producto #" + id + ". Actualiza la oferta.");
            }
            if ((long) producto.getStock() + linea.cantidad() > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("La compra supera el stock máximo del producto #" + id + ".");
            }
            if (producto.getEstado() == EstadoProducto.PENDIENTE) {
                Compra.validarCondicionesIniciales(linea.precioVenta(), linea.stockMinimo());
            }
        }
    }

    private void verificarProveedorActivo(Connection con, String ruc, boolean bloquear) throws SQLException {
        String tabla = bloquear ? "PROVEEDOR WITH (UPDLOCK, HOLDLOCK)" : "PROVEEDOR";
        String sql = "SELECT 1 FROM " + tabla + " WHERE RUC = ? AND Activo = 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ruc);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ReglaNegocioException("El proveedor ya no está activo.");
                }
            }
        }
    }

    private int insertarCompra(Connection con, String ruc, int empleado, LocalDateTime fecha, int iva)
            throws SQLException {
        String sql = """
                INSERT INTO COMPRA (Fecha_Compra, RUC_Proveedor, ID_Persona_Empleado, ID_IVA)
                VALUES (?, ?, ?, ?)
                """;
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setTimestamp(1, Timestamp.valueOf(fecha));
            ps.setString(2, ruc);
            ps.setInt(3, empleado);
            ps.setInt(4, iva);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se pudo registrar la compra.");
            }
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("No se obtuvo el ID de la compra.");
                }
                return rs.getInt(1);
            }
        }
    }

    private void guardarDetalles(Connection con, int idCompra, List<LineaCompra> lineas, List<BigDecimal> precios)
            throws SQLException {
        String insertar = """
                INSERT INTO DETALLE_COMPRA (ID_Compra, Nro_Linea, ID_Producto, Cantidad, Precio_Unitario_Compra)
                VALUES (?, ?, ?, ?, ?)
                """;
        String actualizar = """
                UPDATE PRODUCTO
                SET Stock = Stock + ?,
                    Precio_Venta = CASE WHEN Estado_Producto = 'Pendiente' THEN ? ELSE Precio_Venta END,
                    Stock_Minimo = CASE WHEN Estado_Producto = 'Pendiente' THEN ? ELSE Stock_Minimo END,
                    Estado_Producto = 'Activo'
                WHERE ID_Producto = ? AND Estado_Producto IN ('Activo', 'Pendiente')
                """;
        try (PreparedStatement detalle = con.prepareStatement(insertar);
             PreparedStatement producto = con.prepareStatement(actualizar)) {
            for (int i = 0; i < lineas.size(); i++) {
                LineaCompra linea = lineas.get(i);
                int idProducto = linea.oferta().idProducto();

                detalle.setInt(1, idCompra);
                detalle.setInt(2, i + 1);
                detalle.setInt(3, idProducto);
                detalle.setInt(4, linea.cantidad());
                detalle.setBigDecimal(5, precios.get(i));
                if (detalle.executeUpdate() != 1) {
                    throw new SQLException("No se pudo registrar el detalle de la compra.");
                }

                producto.setInt(1, linea.cantidad());
                producto.setBigDecimal(2, linea.precioVenta());
                producto.setObject(3, linea.stockMinimo(), Types.INTEGER);
                producto.setInt(4, idProducto);
                if (producto.executeUpdate() != 1) {
                    throw new SQLException("No se pudo actualizar el stock del producto #" + idProducto + ".");
                }
            }
        }
    }

    public List<CompraRegistrada> listarHistorial(String ruc, int idResponsable) throws SQLException {
        return consultarHistorial(idResponsable, "WHERE c.RUC_Proveedor = ?", ps -> ps.setString(1, ruc))
                .stream().map(CompraConProveedor::compra).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }

    public List<CompraConProveedor> listarHistorial(int idResponsable) throws SQLException {
        return consultarHistorial(idResponsable, "", ps -> { });
    }

    public List<CompraConProveedor> listarHistorial(int idResponsable, LocalDate desde, LocalDate hasta) throws SQLException {
        FinanzasDAO.validarPeriodo(desde, hasta);
        return consultarHistorial(idResponsable, "WHERE c.Fecha_Compra BETWEEN ? AND ?",
                ps -> FinanzasDAO.asignarPeriodo(ps, 1, desde, hasta));
    }

    @FunctionalInterface
    private interface ParametrosHistorial {
        void asignar(PreparedStatement sentencia) throws SQLException;
    }

    private List<CompraConProveedor> consultarHistorial(int idResponsable, String condicion, ParametrosHistorial parametros)
            throws SQLException {
        String sql = """
                SELECT c.ID_Compra, c.Fecha_Compra, c.RUC_Proveedor, e.Cod_Empleado,
                       NULLIF(CONCAT(emp.Nombres, N' ', emp.Apellidos), N' ') AS Nombre_Empleado, i.Porcentaje,
                       d.ID_Producto, p.Nombre_Producto, d.Cantidad, d.Precio_Unitario_Compra
                FROM COMPRA c
                INNER JOIN EMPLEADO e ON e.ID_Persona = c.ID_Persona_Empleado
                LEFT JOIN PERSONA emp ON emp.ID_Persona = e.ID_Persona
                INNER JOIN TASA_IVA i ON i.ID_IVA = c.ID_IVA
                INNER JOIN DETALLE_COMPRA d ON d.ID_Compra = c.ID_Compra
                INNER JOIN PRODUCTO p ON p.ID_Producto = d.ID_Producto
                %s
                ORDER BY c.Fecha_Compra DESC, c.ID_Compra DESC, d.Nro_Linea
                """.formatted(condicion);
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_COMPRAS);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                parametros.asignar(ps);
                try (ResultSet rs = ps.executeQuery()) {
                    return construirHistorial(rs);
                }
            }
        }
    }

    private List<CompraConProveedor> construirHistorial(ResultSet rs) throws SQLException {
        List<CompraConProveedor> compras = new ArrayList<>();
        boolean hayFila = rs.next();
        while (hayFila) {
            int id = rs.getInt("ID_Compra");
            LocalDateTime fecha = rs.getTimestamp("Fecha_Compra").toLocalDateTime();
            String ruc = rs.getString("RUC_Proveedor");
            String empleado = rs.getString("Cod_Empleado");
            String nombreEmpleado = rs.getNString("Nombre_Empleado");
            BigDecimal porcentaje = rs.getBigDecimal("Porcentaje");
            List<Movimiento> detalles = new ArrayList<>();
            do {
                detalles.add(new Movimiento(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                        rs.getInt("Cantidad"), rs.getBigDecimal("Precio_Unitario_Compra")));
                hayFila = rs.next();
            } while (hayFila && rs.getInt("ID_Compra") == id);
            CompraRegistrada compra = new CompraRegistrada(id, fecha, empleado, nombreEmpleado, porcentaje, List.copyOf(detalles));
            compras.add(new CompraConProveedor(ruc, compra));
        }
        return compras;
    }
}
