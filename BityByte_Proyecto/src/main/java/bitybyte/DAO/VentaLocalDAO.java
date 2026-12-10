package bitybyte.DAO;

import bitybyte.excepciones.ReglaNegocioException;
import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class VentaLocalDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final VentaDAO ventaDAO = new VentaDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();

    public record Articulo(int id, String nombre, int stock, BigDecimal precio) {
        @Override
        public String toString() {
            return "#" + id + " · " + nombre + " · $" + precio.toPlainString() + " · Stock " + stock;
        }
    }

    public record DatosVenta(List<Articulo> articulos, List<Metodo> metodos, IVA iva) {}

    public record ResumenVentaLocal(int id, LocalDateTime fecha, String cliente, String cedula) {}

    public DatosVenta preparar(int idCliente, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
            verificarCliente(con, idCliente);
            List<Articulo> articulos = new ArrayList<>();
            String sql = """
                    SELECT ID_Producto, Nombre_Producto, Stock, Precio_Venta
                    FROM PRODUCTO WHERE Estado_Producto = 'Activo' AND Stock > 0 AND Precio_Venta > 0
                    ORDER BY Nombre_Producto, ID_Producto
                    """;
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    articulos.add(new Articulo(rs.getInt(1), rs.getNString(2), rs.getInt(3), rs.getBigDecimal(4)));
                }
            }
            LocalDateTime fecha = tasaIVADAO.fechaServidor(con);
            return new DatosVenta(articulos, ventaDAO.listarMetodos(con),
                    tasaIVADAO.consultarIVA(con, fecha.toLocalDate(), false));
        }
    }

    public Comprobante confirmar(int idCliente, int idResponsable, List<Linea> lineas,
                                  int idMetodo, IVA ivaMostrado) throws SQLException {
        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable, OperacionEmpleado.REGISTRAR_VENTA_LOCAL, con -> {
            verificarCliente(con, idCliente);
            return ventaDAO.confirmar(con, lineas, idMetodo, ivaMostrado, (conexion, idVenta) ->
                    ventaDAO.ejecutarCambio(conexion, """
                            INSERT INTO VENTA_LOCAL (ID_Venta, ID_Persona_Cliente, ID_Persona_Empleado)
                            VALUES (?, ?, ?)
                            """, idVenta, idCliente, idResponsable));
        });
    }

    private void verificarCliente(Connection con, int idCliente) throws SQLException {
        if (clienteDAO.buscarPorId(con, idCliente) == null) {
            throw new ReglaNegocioException("El comprador debe estar registrado como cliente.");
        }
    }

    public List<Comprobante> listarHistorial(int idCliente, int idResponsable) throws SQLException {
        return listarHistorialDetallado(idCliente, idResponsable).stream().map(VentaHistorica::comprobante).toList();
    }

    public List<VentaHistorica> listarHistorialDetallado(int idCliente, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL);
            return ventaDAO.listarHistorial(con, idCliente, false);
        }
    }

    public List<ResumenVentaLocal> listarParaGestion(int idResponsable) throws SQLException {
        String sql = """
                SELECT vl.ID_Venta, v.Fecha_Venta, p.Nombres, p.Apellidos, p.Cedula
                FROM VENTA_LOCAL vl
                INNER JOIN VENTA v ON v.ID_Venta = vl.ID_Venta
                INNER JOIN PERSONA p ON p.ID_Persona = vl.ID_Persona_Cliente
                ORDER BY v.Fecha_Venta DESC, vl.ID_Venta DESC
                """;
        List<ResumenVentaLocal> ventas = new ArrayList<>();
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL);
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ventas.add(new ResumenVentaLocal(rs.getInt("ID_Venta"),
                            rs.getTimestamp("Fecha_Venta").toLocalDateTime(),
                            rs.getNString("Nombres") + " " + rs.getNString("Apellidos"), rs.getString("Cedula")));
                }
            }
        }
        return ventas;
    }

    public VentaHistorica consultarParaGestion(int idVenta, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL);
            VentaHistorica detalle = ventaDAO.consultarDetalleLocal(con, idVenta);
            if (detalle == null) {
                throw new IllegalStateException("No se encontró el detalle de la venta local.");
            }
            return detalle;
        }
    }
}
