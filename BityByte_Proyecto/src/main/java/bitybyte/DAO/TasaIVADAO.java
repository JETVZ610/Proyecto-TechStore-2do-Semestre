package bitybyte.DAO;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class TasaIVADAO {

    public record IVA(int id, BigDecimal porcentaje) {}

    LocalDateTime fechaServidor(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT SYSDATETIME()");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getTimestamp(1).toLocalDateTime();
        }
    }

    IVA consultarIVA(Connection con, LocalDate fecha, boolean bloquear) throws SQLException {
        String tabla = bloquear ? "TASA_IVA WITH (HOLDLOCK)" : "TASA_IVA";
        String sql = "SELECT ID_IVA, Porcentaje FROM " + tabla
                + " WHERE Fecha_Inicio <= ? AND (Fecha_Fin IS NULL OR Fecha_Fin >= ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(fecha));
            ps.setDate(2, Date.valueOf(fecha));

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("No hay una tasa de IVA vigente en la fecha de la operación.");
                }
                IVA iva = new IVA(rs.getInt("ID_IVA"), rs.getBigDecimal("Porcentaje"));
                if (rs.next()) {
                    throw new IllegalStateException("Hay más de una tasa de IVA vigente en la fecha de la operación.");
                }
                return iva;
            }
        }
    }
}
