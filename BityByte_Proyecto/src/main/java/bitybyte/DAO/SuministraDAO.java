package bitybyte.DAO;

import bitybyte.database.Conexion;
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

    public void guardar(int idProducto, String ruc, BigDecimal precio, int idResponsable)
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
                    if (guardarPrecio(con, actualizar, precio, ruc, idProducto) == 0
                            && guardarPrecio(con, insertar, precio, ruc, idProducto) != 1) {
                        throw new SQLException("No se pudo registrar la oferta.");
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
