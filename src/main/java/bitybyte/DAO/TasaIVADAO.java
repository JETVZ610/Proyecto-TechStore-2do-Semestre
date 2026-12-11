package bitybyte.DAO;

import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TasaIVADAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public record IVA(int id, BigDecimal porcentaje) {}

    public record PeriodoIVA(int id, BigDecimal porcentaje, LocalDate inicio, LocalDate fin) {}
    public record HistorialIVA(LocalDate hoy, List<PeriodoIVA> periodos) {}

    public IVA consultarVigente() throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            return consultarIVA(con, fechaServidor(con).toLocalDate(), false);
        }
    }

    public HistorialIVA listarParaGestion(int idEmpleado) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.GESTIONAR_TASA_IVA);
            return new HistorialIVA(fechaServidor(con).toLocalDate(), listarPeriodos(con, false));
        }
    }

    public void registrarTasa(int idEmpleado, BigDecimal porcentaje, LocalDate inicio) throws SQLException {
        if (porcentaje == null || porcentaje.signum() < 0 || porcentaje.scale() > 2
                || porcentaje.compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw new IllegalArgumentException("Ingresa un porcentaje de 0 a 99.99 con hasta dos decimales.");
        }
        if (inicio == null || inicio.getYear() < 1 || inicio.getYear() > 9999) {
            throw new IllegalArgumentException("Ingresa una fecha de inicio válida.");
        }

        empleadoDAO.ejecutarTransaccionAutorizada(idEmpleado, OperacionEmpleado.GESTIONAR_TASA_IVA, con -> {
            List<PeriodoIVA> periodos = listarPeriodos(con, true);
            if (inicio.isBefore(fechaServidor(con).toLocalDate())) {
                throw new IllegalArgumentException("La fecha de inicio debe ser hoy o una fecha futura.");
            }
            verificarVigencias(periodos);
            PeriodoIVA anterior = null;
            LocalDate finNuevo = null;
            for (PeriodoIVA periodo : periodos) {
                if (periodo.inicio().equals(inicio)) {
                    throw new IllegalArgumentException("Ya existe una tasa con esa fecha de inicio.");
                }
                if (periodo.inicio().isAfter(inicio)) {
                    finNuevo = periodo.inicio().minusDays(1);
                    break;
                }
                anterior = periodo;
            }

            if (anterior != null && (anterior.fin() == null || !anterior.fin().isBefore(inicio))) {
                cerrarPeriodo(con, anterior.id(), inicio);
            }
            insertarPeriodo(con, porcentaje, inicio, finNuevo);
            return null;
        });
    }

    private List<PeriodoIVA> listarPeriodos(Connection con, boolean bloquear) throws SQLException {
        String tabla = bloquear ? "TASA_IVA WITH (TABLOCKX, HOLDLOCK)" : "TASA_IVA";
        String sql = "SELECT ID_IVA, Porcentaje, Fecha_Inicio, Fecha_Fin FROM " + tabla + " ORDER BY Fecha_Inicio, ID_IVA";
        List<PeriodoIVA> periodos = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date fin = rs.getDate("Fecha_Fin");
                periodos.add(new PeriodoIVA(rs.getInt("ID_IVA"), rs.getBigDecimal("Porcentaje"),
                        rs.getDate("Fecha_Inicio").toLocalDate(), fin == null ? null : fin.toLocalDate()));
            }
        }
        return List.copyOf(periodos);
    }

    private void verificarVigencias(List<PeriodoIVA> periodos) {
        for (int i = 1; i < periodos.size(); i++) {
            PeriodoIVA anterior = periodos.get(i - 1);
            if (anterior.fin() == null || !anterior.fin().isBefore(periodos.get(i).inicio())) {
                throw new IllegalStateException("Hay vigencias de IVA superpuestas. Revisa el historial.");
            }
        }
    }

    private void cerrarPeriodo(Connection con, int idIVA, LocalDate inicioNuevo) throws SQLException {
        String consulta = """
                SELECT 1 FROM FACTURA WHERE ID_IVA = ? AND Fecha_Emision >= ?
                UNION ALL
                SELECT 1 FROM COMPRA WHERE ID_IVA = ? AND Fecha_Compra >= ?
                """;
        try (PreparedStatement ps = con.prepareStatement(consulta)) {
            ps.setInt(1, idIVA);
            ps.setDate(2, Date.valueOf(inicioNuevo));
            ps.setInt(3, idIVA);
            ps.setDate(4, Date.valueOf(inicioNuevo));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new IllegalArgumentException("La fecha afectaría compras o facturas ya registradas con la tasa anterior.");
                }
            }
        }

        try (PreparedStatement ps = con.prepareStatement("UPDATE TASA_IVA SET Fecha_Fin = ? WHERE ID_IVA = ?")) {
            ps.setDate(1, Date.valueOf(inicioNuevo.minusDays(1)));
            ps.setInt(2, idIVA);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se pudo cerrar el período anterior.");
            }
        }
    }

    private void insertarPeriodo(Connection con, BigDecimal porcentaje, LocalDate inicio, LocalDate fin)
            throws SQLException {
        String sql = "INSERT INTO TASA_IVA (Porcentaje, Fecha_Inicio, Fecha_Fin) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setBigDecimal(1, porcentaje);
            ps.setDate(2, Date.valueOf(inicio));
            if (fin == null) {
                ps.setNull(3, Types.DATE);
            } else {
                ps.setDate(3, Date.valueOf(fin));
            }
            if (ps.executeUpdate() != 1) {
                throw new SQLException("No se pudo registrar la tasa de IVA.");
            }
        }
    }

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
