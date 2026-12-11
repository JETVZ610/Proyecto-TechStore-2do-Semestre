package bitybyte.DAO;

import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.ventas.TasaIVA;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class FinanzasDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public enum Tipo {
        VENTA_PRESENCIAL("Venta presencial"), PEDIDO("Pedido online"),
        COMPRA("Compra de abastecimiento"), REEMBOLSO("Reembolso");

        private final String etiqueta;

        Tipo(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        @Override
        public String toString() {
            return etiqueta;
        }
    }

    public record Movimiento(LocalDateTime fecha, Tipo tipo, int referencia, String tercero,
                              String metodo, BigDecimal monto) {}

    public record Resumen(List<Movimiento> movimientos, BigDecimal ingresos, BigDecimal gastos,
                          BigDecimal reembolsos) {
        public BigDecimal diferencia() {
            return ingresos.subtract(gastos).subtract(reembolsos);
        }
    }

    private static final String CONSULTA_MOVIMIENTOS = """
            WITH PagosVenta AS (
                SELECT pa.ID_Venta, pa.Fecha_Pago, pa.Fecha_Reembolso, pa.Estado_Pago, pa.Monto,
                       mp.Nombre AS Metodo,
                       CASE WHEN pe.ID_Venta IS NULL THEN 'VENTA_PRESENCIAL' ELSE 'PEDIDO' END AS Tipo,
                       CONCAT(cl.Nombres, N' ', cl.Apellidos) AS Tercero
                FROM PAGO pa
                INNER JOIN METODO_PAGO mp ON mp.ID_Metodo_Pago = pa.ID_Metodo_Pago
                LEFT JOIN VENTA_LOCAL vl ON vl.ID_Venta = pa.ID_Venta
                LEFT JOIN PEDIDO pe ON pe.ID_Venta = pa.ID_Venta
                INNER JOIN PERSONA cl ON cl.ID_Persona =
                    COALESCE(pe.ID_Persona_ClienteOnline, vl.ID_Persona_Cliente)
            )
            SELECT Fecha_Pago AS Fecha, Tipo, ID_Venta AS Referencia, Tercero, Metodo,
                   Monto AS Base, CAST(NULL AS DECIMAL(5,2)) AS Porcentaje
            FROM PagosVenta
            WHERE Fecha_Pago BETWEEN ? AND ?
            UNION ALL
            SELECT Fecha_Reembolso, 'REEMBOLSO', ID_Venta, Tercero, Metodo, Monto, NULL
            FROM PagosVenta
            WHERE Estado_Pago = N'Reembolsado' AND Fecha_Reembolso BETWEEN ? AND ?
            UNION ALL
            SELECT c.Fecha_Compra, 'COMPRA', c.ID_Compra, pr.Razon_Social, NULL,
                   SUM(CAST(d.Cantidad AS DECIMAL(10,0)) * d.Precio_Unitario_Compra), iva.Porcentaje
            FROM COMPRA c
            INNER JOIN PROVEEDOR pr ON pr.RUC = c.RUC_Proveedor
            INNER JOIN DETALLE_COMPRA d ON d.ID_Compra = c.ID_Compra
            INNER JOIN TASA_IVA iva ON iva.ID_IVA = c.ID_IVA
            WHERE c.Fecha_Compra BETWEEN ? AND ?
            GROUP BY c.Fecha_Compra, c.ID_Compra, pr.Razon_Social, iva.Porcentaje
            ORDER BY Fecha DESC, Tipo, Referencia DESC
            """;

    public Resumen consultar(int idEmpleado, LocalDate desde, LocalDate hasta) throws SQLException {
        validarPeriodo(desde, hasta);
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.CONSULTAR_FINANZAS);
            return consultarMovimientos(con, desde, hasta);
        }
    }

    static void validarPeriodo(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)
                || desde.getYear() < 1 || hasta.getYear() > 9999) {
            throw new IllegalArgumentException("Ingresa un período válido con la fecha inicial antes de la final.");
        }
    }

    static void asignarPeriodo(PreparedStatement ps, int indice, LocalDate desde, LocalDate hasta)
            throws SQLException {
        ps.setTimestamp(indice, Timestamp.valueOf(desde.atStartOfDay()));
        ps.setTimestamp(indice + 1, Timestamp.valueOf(hasta.atTime(23, 59, 59, 999_999_900)));
    }

    Resumen consultarMovimientos(Connection con, LocalDate desde, LocalDate hasta) throws SQLException {
        List<Movimiento> movimientos = new ArrayList<>();
        BigDecimal ingresos = BigDecimal.ZERO.setScale(2);
        BigDecimal gastos = BigDecimal.ZERO.setScale(2);
        BigDecimal reembolsos = BigDecimal.ZERO.setScale(2);

        try (PreparedStatement ps = con.prepareStatement(CONSULTA_MOVIMIENTOS)) {
            for (int indice = 1; indice <= 5; indice += 2) {
                asignarPeriodo(ps, indice, desde, hasta);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Tipo tipo = Tipo.valueOf(rs.getString("Tipo"));
                    BigDecimal monto = rs.getBigDecimal("Base");
                    switch (tipo) {
                        case VENTA_PRESENCIAL, PEDIDO -> ingresos = ingresos.add(monto);
                        case REEMBOLSO -> reembolsos = reembolsos.add(monto);
                        case COMPRA -> {
                            monto = TasaIVA.calcularImportes(monto, rs.getBigDecimal("Porcentaje")).total();
                            gastos = gastos.add(monto);
                        }
                    }
                    movimientos.add(new Movimiento(rs.getTimestamp("Fecha").toLocalDateTime(), tipo,
                            rs.getInt("Referencia"), rs.getNString("Tercero"), rs.getNString("Metodo"), monto));
                }
            }
        }
        return new Resumen(List.copyOf(movimientos), ingresos, gastos, reembolsos);
    }
}
