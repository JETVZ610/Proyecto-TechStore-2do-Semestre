package bitybyte.DAO;

import bitybyte.excepciones.ReglaNegocioException;
import bitybyte.database.Conexion;
import bitybyte.enums.EstadoProducto;
import bitybyte.enums.OperacionEmpleado;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SuministraDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public record Oferta(int idProducto, String ruc, String proveedor, String producto,
                         boolean proveedorActivo, String estadoProducto, BigDecimal precio) {}

    public record OfertaCompra(int idProducto, String nombre, EstadoProducto estado, BigDecimal precio) {
        @Override
        public String toString() {
            return "#" + idProducto + " · " + nombre + " · $" + precio.toPlainString();
        }
    }

    List<OfertaCompra> listarParaCompra(Connection con, String ruc) throws SQLException {
        String sql = """
                SELECT p.ID_Producto, p.Nombre_Producto, p.Estado_Producto, s.Precio_Compra_Ofrecido
                FROM SUMINISTRA s
                INNER JOIN PRODUCTO p ON p.ID_Producto = s.ID_Producto
                INNER JOIN PROVEEDOR pr ON pr.RUC = s.RUC_Proveedor
                WHERE s.RUC_Proveedor = ? AND pr.Activo = 1
                  AND p.Estado_Producto IN ('Activo', 'Pendiente')
                ORDER BY p.Nombre_Producto, p.ID_Producto
                """;
        List<OfertaCompra> ofertas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ruc);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EstadoProducto estado = rs.getString("Estado_Producto").equalsIgnoreCase("Activo")
                            ? EstadoProducto.ACTIVO : EstadoProducto.PENDIENTE;
                    ofertas.add(new OfertaCompra(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                            estado, rs.getBigDecimal("Precio_Compra_Ofrecido")));
                }
            }
        }
        return ofertas;
    }

    BigDecimal precioParaConfirmar(Connection con, String ruc, int idProducto) throws SQLException {
        String sql = """
                SELECT Precio_Compra_Ofrecido FROM SUMINISTRA WITH (UPDLOCK, HOLDLOCK)
                WHERE RUC_Proveedor = ? AND ID_Producto = ?
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, ruc);
            ps.setInt(2, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : null;
            }
        }
    }

    public List<Oferta> listar(int idResponsable) throws SQLException {
        String sql = """
                SELECT s.ID_Producto, s.RUC_Proveedor, pr.Razon_Social, p.Nombre_Producto,
                       pr.Activo, p.Estado_Producto, s.Precio_Compra_Ofrecido
                FROM SUMINISTRA s
                INNER JOIN PROVEEDOR pr ON pr.RUC = s.RUC_Proveedor
                INNER JOIN PRODUCTO p ON p.ID_Producto = s.ID_Producto
                ORDER BY p.Nombre_Producto, s.ID_Producto, s.Precio_Compra_Ofrecido,
                         pr.Razon_Social, s.RUC_Proveedor
                """;
        List<Oferta> ofertas = new ArrayList<>();

        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_PROVEEDORES);
            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ofertas.add(new Oferta(rs.getInt("ID_Producto"), rs.getString("RUC_Proveedor"),
                            rs.getNString("Razon_Social"), rs.getNString("Nombre_Producto"),
                            rs.getBoolean("Activo"), rs.getNString("Estado_Producto"),
                            rs.getBigDecimal("Precio_Compra_Ofrecido")));
                }
            }
        }
        return ofertas;
    }

    public void guardar(int idProducto, String ruc, BigDecimal precio, BigDecimal precioAnterior, int idResponsable)
            throws SQLException {
        if (idProducto <= 0 || ruc == null || ruc.length() != 13 || ruc.isBlank()) {
            throw new IllegalArgumentException("Selecciona un producto y un proveedor.");
        }
        if (precio == null || precio.signum() <= 0 || precio.scale() > 2
                || precio.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException(
                    "Ingresa un precio positivo de hasta 99999999.99 y máximo dos decimales.");
        }

        String actualizar = """
                UPDATE SUMINISTRA SET Precio_Compra_Ofrecido = ?
                WHERE RUC_Proveedor = ? AND ID_Producto = ?
                """;
        String insertar = """
                INSERT INTO SUMINISTRA (Precio_Compra_Ofrecido, RUC_Proveedor, ID_Producto)
                VALUES (?, ?, ?)
                """;
        empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_PROVEEDORES, con -> {
                    comprobarDisponibilidad(con, idProducto, ruc);
                    BigDecimal precioActual = precioParaConfirmar(con, ruc, idProducto);
                    if (precioAnterior == null && precioActual != null) {
                        throw new ReglaNegocioException("El proveedor ya ofrece este producto. Actualiza las ofertas para ver su precio.");
                    }
                    if (precioAnterior != null && (precioActual == null || precioAnterior.compareTo(precioActual) != 0)) {
                        throw new ReglaNegocioException("La oferta cambió. Actualiza las ofertas antes de volver a editarla.");
                    }
                    if (guardarPrecio(con, precioAnterior == null ? insertar : actualizar, precio, ruc, idProducto) != 1) {
                        throw new SQLException("No se pudo guardar la oferta.");
                    }
                    return null;
                });
    }

    private void comprobarDisponibilidad(Connection con, int idProducto, String ruc) throws SQLException {
        String producto = """
                SELECT 1 FROM PRODUCTO WITH (UPDLOCK, HOLDLOCK)
                WHERE ID_Producto = ? AND Estado_Producto IN ('Activo', 'Pendiente')
                """;
        try (PreparedStatement ps = con.prepareStatement(producto)) {
            ps.setInt(1, idProducto);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("El producto no está disponible para abastecimiento.");
                }
            }
        }

        String proveedor = "SELECT 1 FROM PROVEEDOR WITH (UPDLOCK, HOLDLOCK) WHERE RUC = ? AND Activo = 1";
        try (PreparedStatement ps = con.prepareStatement(proveedor)) {
            ps.setString(1, ruc);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("El proveedor ya no está activo.");
                }
            }
        }
    }

    private int guardarPrecio(Connection con, String sql, BigDecimal precio, String ruc,
                              int idProducto) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, precio);
            ps.setString(2, ruc);
            ps.setInt(3, idProducto);
            return ps.executeUpdate();
        }
    }
}
