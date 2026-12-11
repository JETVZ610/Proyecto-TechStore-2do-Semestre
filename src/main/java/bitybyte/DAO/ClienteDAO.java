package bitybyte.DAO;

import bitybyte.excepciones.RegistroDuplicadoException;
import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.personas.Cliente;
import bitybyte.modelo.personas.Persona;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteDAO {

    private final PersonaDAO personaDAO = new PersonaDAO();
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public Cliente buscarPorId(int idPersona) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            return buscarPorId(con, idPersona);
        }
    }

    Cliente buscarPorId(Connection con, int idPersona) throws SQLException {

        if (idPersona <= 0) {
            throw new IllegalArgumentException("El ID de la persona debe ser positivo.");}

        if (!existeCliente(con, idPersona, false)) {
            return null;
        }

        Persona persona = personaDAO.buscarPorId(con, idPersona);

        if (persona == null) {
            throw new SQLException(
                    "No se encontraron los datos del cliente.");
        }

        return new Cliente(persona);
    }

    public Cliente buscarPorCedula(String cedula) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {

            Persona persona = personaDAO.buscarPorCedula(
                    con, cedula
            );

            if (persona == null) {
                return null;
            }

            return buscarPorId(con, persona.getIdPersona());
        }
    }

    public List<Cliente> listar() throws SQLException {

        List<Cliente> clientes = new ArrayList<>();
        List<Integer> identificadores = new ArrayList<>();

        String sql = "SELECT ID_Persona FROM CLIENTE "
                + "ORDER BY ID_Persona";

        try (Connection con = Conexion.obtenerConexion()) {

            try (PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    identificadores.add(
                            rs.getInt("ID_Persona")
                    );
                }
            }

            for (int id : identificadores) {

                Cliente cliente = buscarPorId(con, id);

                if (cliente != null) {
                    clientes.add(cliente);
                }
            }
        }

        return clientes;
    }

    public record Consulta(Persona persona, boolean registradaComoCliente) {}

    public Consulta consultarPresencial(String cedula, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
            Persona persona = personaDAO.buscarPorCedula(con, cedula);
            boolean registrada = persona != null && existeCliente(con, persona.getIdPersona(), false);
            return new Consulta(persona, registrada);
        }
    }

    public Cliente registrarPresencial(String cedula, Persona datosNuevos, int idResponsable) throws SQLException {
        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.REGISTRAR_VENTA_LOCAL, con -> {
                    Persona persona = personaDAO.buscarParaRegistro(con, cedula);
                    if (datosNuevos == null) {
                        if (persona == null) {
                            throw new IllegalStateException("No se encontró la persona. Vuelve a buscar la cédula.");
                        }
                    } else {
                        if (persona != null) {
                            throw new IllegalStateException(
                                    "La cédula ya está registrada. Vuelve a buscarla para revisar su ficha.");
                        }
                        if (!cedula.equals(datosNuevos.getCedula())) {
                            throw new IllegalArgumentException("La cédula no coincide con la ficha nueva.");
                        }
                        persona = insertarPersona(con, datosNuevos);
                    }

                    return insertar(con, persona);
                });
    }

    private Persona insertarPersona(Connection con, Persona datos) throws SQLException {
        String correo = datos.getCorreoElectronico();
        if (!correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Ingresa un correo electrónico válido.");
        }

        try {
            return personaDAO.insertar(con, datos.getCedula(), datos.getNombres(), datos.getApellidos(),
                    correo, datos.getTelefonos(), datos.getDireccion());
        } catch (SQLException e) {
            if (e.getErrorCode() == 2627 || e.getErrorCode() == 2601) {
                throw new RegistroDuplicadoException("La cédula o el correo ya pertenece a una persona.", e);
            }
            throw e;
        }
    }

    Cliente insertar(Connection con, Persona persona) throws SQLException {

        if (con.getAutoCommit()) {
            throw new SQLException("Se requiere una transacción compartida.");}

        if (persona == null || persona.getIdPersona() <= 0) {
            throw new IllegalArgumentException("Se requiere una persona registrada.");}

        if (existeCliente(con, persona.getIdPersona(), true)) {
            return new Cliente(persona);
        }

        String sql = "INSERT INTO CLIENTE (ID_Persona) "
                + "VALUES (?)";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, persona.getIdPersona());

            if (ps.executeUpdate() != 1) {

                throw new SQLException("No se pudo registrar el cliente.");}
        }

        return new Cliente(persona);
    }

    private boolean existeCliente(Connection con, int idPersona, boolean bloquear) throws SQLException {
        String tabla = bloquear ? "CLIENTE WITH (UPDLOCK, HOLDLOCK)" : "CLIENTE";
        String sql = "SELECT 1 FROM " + tabla + " WHERE ID_Persona = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
