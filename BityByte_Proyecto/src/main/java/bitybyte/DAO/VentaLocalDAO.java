package bitybyte.DAO;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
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
            throw new IllegalStateException("El comprador debe estar registrado como cliente.");
        }
    }

    public List<Comprobante> listarHistorial(int idCliente, int idResponsable) throws SQLException {
        String sql = """
                SELECT v.ID_Venta, f.ID_Factura, f.Fecha_Emision, m.Nombre, i.Porcentaje, p.Monto,
                       d.ID_Producto, pr.Nombre_Producto, d.Cantidad, d.Precio_Unitario_Venta
                FROM VENTA_LOCAL v
                INNER JOIN FACTURA f ON f.ID_Venta = v.ID_Venta
                INNER JOIN TASA_IVA i ON i.ID_IVA = f.ID_IVA
                INNER JOIN PAGO p ON p.ID_Venta = v.ID_Venta
                INNER JOIN METODO_PAGO m ON m.ID_Metodo_Pago = p.ID_Metodo_Pago
                INNER JOIN DETALLE_VENTA d ON d.ID_Venta = v.ID_Venta
                INNER JOIN PRODUCTO pr ON pr.ID_Producto = d.ID_Producto
                WHERE v.ID_Persona_Cliente = ?
                ORDER BY f.Fecha_Emision DESC, v.ID_Venta DESC, d.Nro_Linea
                """;
        List<Comprobante> ventas = new ArrayList<>();
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idCliente);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean hayFila = rs.next();
                    while (hayFila) {
                        int venta = rs.getInt("ID_Venta");
                        int factura = rs.getInt("ID_Factura");
                        LocalDateTime fecha = rs.getTimestamp("Fecha_Emision").toLocalDateTime();
                        String metodo = rs.getNString("Nombre");
                        BigDecimal porcentaje = rs.getBigDecimal("Porcentaje");
                        BigDecimal monto = rs.getBigDecimal("Monto");
                        List<Linea> lineas = new ArrayList<>();
                        do {
                            lineas.add(new Linea(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                                    rs.getInt("Cantidad"), rs.getBigDecimal("Precio_Unitario_Venta")));
                            hayFila = rs.next();
                        } while (hayFila && rs.getInt("ID_Venta") == venta);
                        ventas.add(new Comprobante(venta, factura, fecha, metodo, porcentaje, monto, List.copyOf(lineas)));
                    }
                }
            }
        }
        return ventas;
    }
}
