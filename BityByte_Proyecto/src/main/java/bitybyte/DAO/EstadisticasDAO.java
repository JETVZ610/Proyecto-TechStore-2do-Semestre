package bitybyte.DAO;

import bitybyte.DAO.FinanzasDAO.Movimiento;
import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class EstadisticasDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final FinanzasDAO finanzasDAO = new FinanzasDAO();

    public record Mes(YearMonth periodo, long ventasPresenciales, long pedidos, BigDecimal cobros,
                      BigDecimal reembolsos, BigDecimal compras) {
        public BigDecimal diferencia() {
            return cobros.subtract(reembolsos).subtract(compras);
        }
    }

    public record Metodo(String nombre, long pagos, BigDecimal cobros) {}
    public record ProductoVendido(int id, String nombre, long unidades, BigDecimal subtotal) {}
    public record Reporte(List<Mes> meses, List<Metodo> metodos, List<ProductoVendido> productos) {}

    private static final class MovimientosMes {
        private long ventasPresenciales;
        private long pedidos;
        private BigDecimal cobros = BigDecimal.ZERO.setScale(2);
        private BigDecimal reembolsos = BigDecimal.ZERO.setScale(2);
        private BigDecimal compras = BigDecimal.ZERO.setScale(2);
    }

    public Reporte consultar(int idEmpleado, LocalDate desde, LocalDate hasta) throws SQLException {
        FinanzasDAO.validarPeriodo(desde, hasta);
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS);
            List<Movimiento> movimientos = finanzasDAO.consultarMovimientos(con, desde, hasta).movimientos();
            return new Reporte(agruparMeses(movimientos), agruparMetodos(movimientos),
                    consultarProductos(con, desde, hasta));
        }
    }

    public long contarUnidadesVendidas(int idEmpleado, LocalDate dia) throws SQLException {
        FinanzasDAO.validarPeriodo(dia, dia);
        String sql = """
                SELECT COALESCE(SUM(CAST(d.Cantidad AS BIGINT)), 0)
                FROM DETALLE_VENTA d
                INNER JOIN PAGO pa ON pa.ID_Venta = d.ID_Venta
                WHERE pa.Estado_Pago = N'Pagado' AND pa.Fecha_Pago BETWEEN ? AND ?
                  AND (EXISTS (SELECT 1 FROM VENTA_LOCAL v WHERE v.ID_Venta = d.ID_Venta)
                       OR EXISTS (SELECT 1 FROM PEDIDO pe WHERE pe.ID_Venta = d.ID_Venta))
                """;
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.CONSULTAR_ESTADISTICAS_FINANCIERAS);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                FinanzasDAO.asignarPeriodo(ps, 1, dia, dia);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getLong(1);
                }
            }
        }
    }

    private List<Mes> agruparMeses(List<Movimiento> movimientos) {
        Map<YearMonth, MovimientosMes> meses = new TreeMap<>();
        for (Movimiento movimiento : movimientos) {
            YearMonth periodo = YearMonth.from(movimiento.fecha());
            MovimientosMes mes = meses.computeIfAbsent(periodo, clave -> new MovimientosMes());
            switch (movimiento.tipo()) {
                case VENTA_PRESENCIAL -> {
                    mes.ventasPresenciales++;
                    mes.cobros = mes.cobros.add(movimiento.monto());
                }
                case PEDIDO -> {
                    mes.pedidos++;
                    mes.cobros = mes.cobros.add(movimiento.monto());
                }
                case COMPRA -> mes.compras = mes.compras.add(movimiento.monto());
                case REEMBOLSO -> mes.reembolsos = mes.reembolsos.add(movimiento.monto());
            }
        }

        return meses.entrySet().stream().map(entrada -> {
            MovimientosMes mes = entrada.getValue();
            return new Mes(entrada.getKey(), mes.ventasPresenciales, mes.pedidos,
                    mes.cobros, mes.reembolsos, mes.compras);
        }).toList();
    }

    private List<Metodo> agruparMetodos(List<Movimiento> movimientos) {
        Map<String, Metodo> metodos = new TreeMap<>();
        for (Movimiento movimiento : movimientos) {
            switch (movimiento.tipo()) {
                case VENTA_PRESENCIAL, PEDIDO -> metodos.merge(movimiento.metodo(),
                        new Metodo(movimiento.metodo(), 1, movimiento.monto()),
                        (anterior, actual) -> new Metodo(anterior.nombre(), anterior.pagos() + actual.pagos(),
                                anterior.cobros().add(actual.cobros())));
                case COMPRA, REEMBOLSO -> { }
            }
        }
        return metodos.values().stream()
                .sorted(Comparator.comparingLong(Metodo::pagos).reversed().thenComparing(Metodo::nombre))
                .toList();
    }

    private List<ProductoVendido> consultarProductos(Connection con, LocalDate desde, LocalDate hasta)
            throws SQLException {
        String sql = """
                SELECT TOP (20) pr.ID_Producto, pr.Nombre_Producto, SUM(CAST(d.Cantidad AS BIGINT)) AS Unidades,
                       SUM(CAST(d.Cantidad AS DECIMAL(10,0)) * d.Precio_Unitario_Venta) AS Subtotal
                FROM DETALLE_VENTA d
                INNER JOIN PAGO pa ON pa.ID_Venta = d.ID_Venta
                INNER JOIN PRODUCTO pr ON pr.ID_Producto = d.ID_Producto
                WHERE pa.Estado_Pago = N'Pagado' AND pa.Fecha_Pago BETWEEN ? AND ?
                  AND (EXISTS (SELECT 1 FROM VENTA_LOCAL v WHERE v.ID_Venta = d.ID_Venta)
                       OR EXISTS (SELECT 1 FROM PEDIDO pe WHERE pe.ID_Venta = d.ID_Venta))
                GROUP BY pr.ID_Producto, pr.Nombre_Producto
                ORDER BY Unidades DESC, pr.ID_Producto
                """;
        List<ProductoVendido> productos = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            FinanzasDAO.asignarPeriodo(ps, 1, desde, hasta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    productos.add(new ProductoVendido(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                            rs.getLong("Unidades"), rs.getBigDecimal("Subtotal")));
                }
            }
        }
        return List.copyOf(productos);
    }
}
