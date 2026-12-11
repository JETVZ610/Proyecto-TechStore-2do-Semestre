package bitybyte.DAO;

import bitybyte.excepciones.RegistroDuplicadoException;
import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.compras.Proveedor;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import java.util.ArrayList;
import java.util.List;

public class ProveedorDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    private static final String CONSULTA_PROVEEDORES =
            "SELECT p.RUC, p.Razon_Social, p.Correo, "
                    + "p.Direccion, p.Activo, t.Telefono "
                    + "FROM PROVEEDOR p %s "
                    + "LEFT JOIN TELEFONO_PROVEEDOR t "
                    + "ON p.RUC = t.RUC_Proveedor ";

    private static final String SELECT_BASE = CONSULTA_PROVEEDORES.formatted("");

    private static final String ORDEN =
            "ORDER BY p.Razon_Social, p.RUC, t.Telefono";

    public Proveedor buscarPorRuc(String ruc) throws SQLException {

        validarRuc(ruc);

        String sql = SELECT_BASE
                + "WHERE p.RUC = ? " + ORDEN;

        List<Proveedor> proveedores = ejecutarListado(sql, ruc);

        return proveedores.isEmpty() ? null : proveedores.get(0);
    }

    public List<Proveedor> listar(int idResponsable) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.GESTIONAR_PROVEEDORES);
            return ejecutarListado(con, SELECT_BASE + ORDEN, null);
        }
    }

    public List<Proveedor> listarActivos() throws SQLException {

        String sql = SELECT_BASE + "WHERE p.Activo = 1 " + ORDEN;

        return ejecutarListado(sql, null);
    }

    public Proveedor insertar(String ruc, String razonSocial, String correo, String direccion,
                              List<String> telefonos, int idResponsable) throws SQLException {
        if (ruc == null || !ruc.matches("[0-9]{13}")) {
            throw new IllegalArgumentException("El RUC debe contener 13 dígitos.");
        }
        Proveedor proveedor = validarDatos(ruc, razonSocial, correo, direccion, telefonos);

        String sql = "INSERT INTO PROVEEDOR "
                + "(RUC, Razon_Social, Correo, Direccion, Activo) "
                + "VALUES (?, ?, ?, ?, 1)";

        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_PROVEEDORES, con -> {
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setString(1, proveedor.getRuc());
                        ps.setNString(2, proveedor.getRazonSocial());
                        ps.setString(3, proveedor.getCorreo());
                        ps.setNString(4, proveedor.getDireccion());

                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("No se pudo insertar el proveedor.");
                        }
                    } catch (SQLException e) {
                        if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
                            throw new RegistroDuplicadoException("Ya existe un proveedor con ese RUC.", e);
                        }
                        throw e;
                    }

                    insertarTelefonos(con, proveedor.getRuc(), proveedor.getTelefonos());
                    return proveedor;
                });
    }

    public boolean actualizar(Proveedor original, String razonSocial, String correo, String direccion,
                              List<String> telefonos, int idResponsable) throws SQLException {
        Proveedor proveedor = validarDatos(original.getRuc(), razonSocial, correo, direccion, telefonos);

        String consulta = CONSULTA_PROVEEDORES.formatted("WITH (UPDLOCK, HOLDLOCK)")
                + "WHERE p.RUC = ? " + ORDEN;
        String sql = "UPDATE PROVEEDOR "
                + "SET Razon_Social = ?, Correo = ?, Direccion = ? "
                + "WHERE RUC = ?";

        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_PROVEEDORES, con -> {
                    List<Proveedor> encontrados = ejecutarListado(con, consulta, proveedor.getRuc());
                    if (encontrados.isEmpty() || !mismosDatos(original, encontrados.get(0))) {
                        return false;
                    }

                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setNString(1, proveedor.getRazonSocial());
                        ps.setString(2, proveedor.getCorreo());
                        ps.setNString(3, proveedor.getDireccion());
                        ps.setString(4, proveedor.getRuc());

                        if (ps.executeUpdate() != 1) {
                            throw new SQLException("No se pudo actualizar el proveedor.");
                        }
                    }

                    eliminarTelefonos(con, proveedor.getRuc());
                    insertarTelefonos(con, proveedor.getRuc(), proveedor.getTelefonos());
                    return true;
                });
    }

    private boolean mismosDatos(Proveedor original, Proveedor actual) {
        return original.getRazonSocial().equals(actual.getRazonSocial())
                && original.getCorreo().equals(actual.getCorreo())
                && original.getDireccion().equals(actual.getDireccion())
                && original.getTelefonos().equals(actual.getTelefonos());
    }

    public boolean activar(String ruc, int idResponsable) throws SQLException {
        return cambiarEstado(ruc, true, idResponsable);
    }

    public boolean desactivar(String ruc, int idResponsable) throws SQLException {
        return cambiarEstado(ruc, false, idResponsable);
    }

    private boolean cambiarEstado(String ruc, boolean activo, int idResponsable) throws SQLException {

        validarRuc(ruc);

        String sql = "UPDATE PROVEEDOR SET Activo = ? WHERE RUC = ? AND Activo <> ?";

        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_PROVEEDORES, con -> {
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.setBoolean(1, activo);
                        ps.setString(2, ruc);
                        ps.setBoolean(3, activo);

                        return ps.executeUpdate() == 1;
                    }
                });
    }

    private void insertarTelefonos(Connection con, String ruc, List<String> telefonos) throws SQLException {

        String sql = "INSERT INTO TELEFONO_PROVEEDOR "
                + "(RUC_Proveedor, Telefono) VALUES (?, ?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            for (String telefono : telefonos) {

                ps.setString(1, ruc);
                ps.setString(2, telefono);

                if (ps.executeUpdate() != 1) {
                    throw new SQLException(
                            "No se pudo insertar el teléfono.");
                }
            }
        }
    }

    private void eliminarTelefonos(Connection con, String ruc)
            throws SQLException {

        String sql = "DELETE FROM TELEFONO_PROVEEDOR "
                + "WHERE RUC_Proveedor = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, ruc);

            ps.executeUpdate();
        }
    }

    private List<Proveedor> ejecutarListado(String sql, String ruc) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            return ejecutarListado(con, sql, ruc);
        }
    }

    private List<Proveedor> ejecutarListado(Connection con, String sql, String ruc) throws SQLException {

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            if (ruc != null) {
                ps.setString(1, ruc);
            }

            try (ResultSet rs = ps.executeQuery()) {

                return construirProveedores(rs);
            }
        }
    }

    private List<Proveedor> construirProveedores(ResultSet rs) throws SQLException {

        List<Proveedor> proveedores = new ArrayList<>();

        boolean hayFila = rs.next();

        while (hayFila) {

            String ruc = rs.getString("RUC");
            String razonSocial = rs.getString("Razon_Social");
            String correo = rs.getString("Correo");
            String direccion = rs.getString("Direccion");
            boolean activo = rs.getBoolean("Activo");

            List<String> telefonos = new ArrayList<>();

            do {

                String telefono = rs.getString("Telefono");

                if (telefono != null) {
                    telefonos.add(telefono);
                }

                hayFila = rs.next();

            } while (hayFila && ruc.equals(rs.getString("RUC")));

            if (telefonos.isEmpty()) {
                throw new SQLException(
                        "El proveedor " + ruc + " no tiene teléfonos.");}

            Proveedor proveedor = new Proveedor(
                    ruc,
                    razonSocial,
                    correo,
                    direccion,
                    telefonos,
                    activo
            );

            proveedores.add(proveedor);
        }

        return proveedores;
    }

    private void validarRuc(String ruc) {
        if (ruc == null || ruc.length() != 13 || ruc.isBlank()) {
            throw new IllegalArgumentException(
                    "El RUC debe tener 13 caracteres.");}
    }

    private Proveedor validarDatos(String ruc, String razonSocial, String correo, String direccion, List<String> telefonos) {

        validarRuc(ruc);

        Proveedor proveedor = new Proveedor(
                ruc, razonSocial, correo, direccion, telefonos, true
        );

        if (proveedor.getRazonSocial().length() > 150) {
            throw new IllegalArgumentException(
                    "La razón social no puede superar los 150 caracteres.");}
        if (proveedor.getCorreo().length() > 150) {
            throw new IllegalArgumentException(
                    "El correo no puede superar los 150 caracteres.");}
        if (!proveedor.getCorreo().matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Ingresa un correo electrónico válido.");
        }
        if (proveedor.getDireccion().length() > 250) {
            throw new IllegalArgumentException(
                    "La dirección no puede superar los 250 caracteres.");}
        for (String telefono : proveedor.getTelefonos()) {
            if (telefono.length() > 15) {
                throw new IllegalArgumentException(
                        "El teléfono no puede superar los 15 caracteres.");}
        }

        return proveedor;
    }
}
