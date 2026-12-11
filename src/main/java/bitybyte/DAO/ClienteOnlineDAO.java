package bitybyte.DAO;

import bitybyte.excepciones.OperacionNoAutorizadaException;
import bitybyte.excepciones.RegistroDuplicadoException;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.database.Conexion;
import bitybyte.modelo.personas.ClienteOnline;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.personas.Empleado;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.Carrito;
import bitybyte.utilidades.SeguridadContrasenas;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteOnlineDAO {

    private final PersonaDAO personaDAO = new PersonaDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final CarritoDAO carritoDAO = new CarritoDAO();
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public ClienteOnline buscarPorId(int idPersona) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            return buscarPorId(con, idPersona, false);
        }
    }

    ClienteOnline buscarPorId(Connection con, int idPersona, boolean bloquear) throws SQLException {

        validarId(idPersona);

        String sql = "SELECT Contrasena, Activo "
                + "FROM CLIENTE_ONLINE"
                + (bloquear ? " WITH (UPDLOCK, HOLDLOCK)" : "")
                + " WHERE ID_Persona = ?";

        String contrasena;
        boolean activo;

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idPersona);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return null;
                }

                contrasena = rs.getString("Contrasena");
                activo = rs.getBoolean("Activo");
            }
        }

        Persona persona = personaDAO.buscarPorId(
                con, idPersona
        );

        Carrito carrito = carritoDAO.buscarPorCliente(
                con, idPersona
        );

        if (persona == null || carrito == null) {

            throw new SQLException(
                    "La cuenta online tiene referencias inválidas.");
        }

        return new ClienteOnline(
                persona,
                contrasena,
                carrito,
                activo
        );
    }

    public ClienteOnline buscarPorCedula(String cedula) throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {

            Persona persona = personaDAO.buscarPorCedula(
                    con, cedula
            );

            if (persona == null) {
                return null;
            }

            return buscarPorId(
                    con, persona.getIdPersona(), false
            );
        }
    }

    public List<ClienteOnline> listar() throws SQLException {

        return ejecutarListado(false);
    }

    public List<ClienteOnline> listarActivos() throws SQLException {

        return ejecutarListado(true);
    }

    public ClienteOnline autenticar(String correo, String contrasena)
            throws SQLException {

        Persona persona = personaDAO.buscarPorCorreo(correo);

        if (persona == null) {
            return null;
        }

        ClienteOnline cliente = buscarPorId(persona.getIdPersona());

        if (cliente == null
                || !cliente.validarCredenciales(contrasena)) {
            return null;
        }

        return cliente;
    }

    public boolean requiereDatosParaRegistro(String cedula, String correo) throws SQLException {
        return consultarPersonaParaRegistro(cedula, correo) == null;
    }

    public Persona consultarPersonaParaRegistro(String cedula, String correo) throws SQLException {
        validarCedula(cedula);
        validarCorreo(correo);

        try (Connection con = Conexion.obtenerConexion()) {
            Persona persona = personaDAO.buscarPorCedula(con, cedula);
            if (persona != null) {
                validarCorreoDePersona(persona, correo);
                comprobarCuentaNueva(con, persona.getIdPersona(), false);
            }
            return persona;
        }
    }

    private void validarCorreoDePersona(Persona persona, String correo) {
        if (!persona.getCorreoElectronico().equalsIgnoreCase(correo)) {
            throw new IllegalArgumentException("La cédula y el correo no corresponden a la misma persona.");
        }
    }

    private void comprobarCuentaNueva(Connection con, int idPersona, boolean bloquear) throws SQLException {
        String tabla = bloquear ? "CLIENTE_ONLINE WITH (UPDLOCK, HOLDLOCK)" : "CLIENTE_ONLINE";
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + tabla + " WHERE ID_Persona = ?")) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    throw new RegistroDuplicadoException("La persona ya dispone de una cuenta online.");
                }
            }
        }
    }

    public ClienteOnline insertar(
            String cedula,
            String nombres,
            String apellidos,
            String correo,
            List<String> telefonos,
            Direccion direccion,
            String contrasena,
            String confirmacion)
            throws SQLException {

        validarCedula(cedula);
        validarCorreo(correo);
        validarContrasena(contrasena);

        if (!contrasena.equals(confirmacion)) {
            throw new IllegalArgumentException(
                    "Las contraseñas no coinciden.");
        }

        String hash = SeguridadContrasenas.generarHash(contrasena);
        return ejecutarTransaccion(con -> {
            Persona persona = personaDAO.buscarParaRegistro(
                    con, cedula
            );

            if (persona == null) {

                if (direccion == null) {
                    throw new IllegalStateException("Vuelve a comprobar la cédula y el correo.");
                }
                try {
                    persona = personaDAO.insertar(con, cedula, nombres, apellidos, correo, telefonos, direccion);
                } catch (SQLException e) {
                    if (e.getErrorCode() == 2601 || e.getErrorCode() == 2627) {
                        throw new RegistroDuplicadoException("La cédula o el correo ya está registrado.", e);
                    }
                    throw e;
                }

            } else {

                validarCorreoDePersona(persona, correo);
            }

            int idPersona = persona.getIdPersona();

            comprobarCuentaNueva(con, idPersona, true);

            clienteDAO.insertar(con, persona);

            String sql = """
                    INSERT INTO CLIENTE_ONLINE (
                        ID_Persona, Contrasena, Activo
                    )
                    VALUES (?, ?, 1)
                    """;

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setInt(1, idPersona);
                ps.setNString(2, hash);

                if (ps.executeUpdate() != 1) {

                    throw new SQLException(
                            "No se pudo registrar la cuenta online.");
                }
            }

            Carrito carrito = carritoDAO.insertar(
                    con, idPersona
            );

            return new ClienteOnline(
                    persona,
                    hash,
                    carrito,
                    true
            );
        });
    }

    public Persona consultarPerfil(int idPersona) throws SQLException {
        return ejecutarTransaccion(con -> {
            verificarCuentaActiva(con, idPersona);
            Persona persona = personaDAO.buscarPorId(con, idPersona);
            if (persona == null) {
                throw new SQLException("No se encontró la ficha personal.");
            }
            return persona;
        });
    }

    public Persona actualizarPerfil(int idPersona, Persona anterior, Persona datos) throws SQLException {
        return ejecutarTransaccion(con -> {
            verificarCuentaActiva(con, idPersona);
            return personaDAO.actualizarFicha(con, idPersona, anterior, datos);
        });
    }

    public List<VentaHistorica> consultarHistorial(int idPersona) throws SQLException {
        return ejecutarTransaccion(con -> {
            verificarCuentaActiva(con, idPersona);
            return new VentaDAO().listarHistorial(con, idPersona, true);
        });
    }

    void verificarCuentaActiva(Connection con, int idPersona) throws SQLException {
        validarId(idPersona);
        String sql = """
                SELECT 1 FROM CLIENTE_ONLINE WITH (UPDLOCK, HOLDLOCK)
                WHERE ID_Persona = ? AND Activo = 1
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPersona);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new OperacionNoAutorizadaException("Se requiere una cuenta online activa.");
                }
            }
        }
    }

    public boolean cambiarContrasena(
            int idPersona,
            String actual,
            String nueva,
            String confirmacion) throws SQLException {

        validarId(idPersona);
        validarContrasena(nueva);

        if (!nueva.equals(confirmacion)) {
            return false;
        }

        return ejecutarTransaccion(con -> {

            ClienteOnline cliente = buscarPorId(
                    con, idPersona, true
            );

            if (cliente == null
                    || !cliente.validarCredenciales(actual)) {

                return false;
            }

            return actualizarContrasena(
                    con, idPersona,
                    SeguridadContrasenas.generarHash(nueva)
            );
        });
    }

    public boolean recuperarContrasena(
            String cedula,
            String correo,
            String nueva,
            String confirmacion) throws SQLException {

        validarCedula(cedula);
        validarCorreo(correo);
        validarContrasena(nueva);

        if (!nueva.equals(confirmacion)) {
            return false;
        }

        String sql = """
                UPDATE co
                SET Contrasena = ?
                FROM CLIENTE_ONLINE co
                INNER JOIN PERSONA p
                    ON co.ID_Persona = p.ID_Persona
                WHERE p.Cedula = ?
                  AND p.Correo_Electronico = ?
                """;

        try (Connection con = Conexion.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, SeguridadContrasenas.generarHash(nueva));
            ps.setString(2, cedula);
            ps.setString(3, correo);

            return ps.executeUpdate() == 1;
        }
    }

    public boolean activar(int idPersona, int idResponsable) throws SQLException {

        return cambiarEstado(idPersona, idResponsable, true);
    }

    public boolean desactivar(int idPersona, int idResponsable) throws SQLException {

        return cambiarEstado(
                idPersona, idResponsable, false
        );
    }

    private boolean cambiarEstado(int idPersona, int idResponsable, boolean activo) throws SQLException {

        validarId(idPersona);
        validarId(idResponsable);

        return ejecutarTransaccion(con -> {

            Empleado responsable = empleadoDAO.buscarPorId(
                    con, idResponsable, true
            );

            if (responsable == null
                    || !responsable.estaActivo()
                    || !responsable.tieneRol("Empleado Admin")) {

                throw new OperacionNoAutorizadaException(
                        "No tiene autorización para modificar "
                                + "el estado de la cuenta online.");
            }

            String sql = "UPDATE CLIENTE_ONLINE "
                    + "SET Activo = ? WHERE ID_Persona = ?";

            try (PreparedStatement ps = con.prepareStatement(sql)) {

                ps.setBoolean(1, activo);
                ps.setInt(2, idPersona);

                return ps.executeUpdate() == 1;
            }
        });
    }

    private boolean actualizarContrasena(
            Connection con,
            int idPersona,
            String contrasena) throws SQLException {

        String sql = "UPDATE CLIENTE_ONLINE "
                + "SET Contrasena = ? WHERE ID_Persona = ?";

        try (PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setNString(1, contrasena);
            ps.setInt(2, idPersona);

            return ps.executeUpdate() == 1;
        }
    }

    private List<ClienteOnline> ejecutarListado(boolean soloActivos) throws SQLException {

        List<ClienteOnline> clientes = new ArrayList<>();
        List<Integer> identificadores = new ArrayList<>();

        String sql = "SELECT ID_Persona FROM CLIENTE_ONLINE"
                + (soloActivos ? " WHERE Activo = 1" : "")
                + " ORDER BY ID_Persona";

        try (Connection con = Conexion.obtenerConexion()) {

            try (PreparedStatement ps =
                         con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    identificadores.add(
                            rs.getInt("ID_Persona")
                    );
                }
            }

            for (int id : identificadores) {

                ClienteOnline cliente = buscarPorId(
                        con, id, false
                );

                if (cliente != null
                        && (!soloActivos || cliente.estaActivo())) {

                    clientes.add(cliente);
                }
            }
        }

        return clientes;
    }

    @FunctionalInterface
    interface OperacionSQL<T> {

        T ejecutar(Connection con) throws SQLException;
    }

    <T> T ejecutarTransaccion(
            OperacionSQL<T> operacion)
            throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {

            con.setAutoCommit(false);

            try {

                T resultado = operacion.ejecutar(con);

                con.commit();

                return resultado;

            } catch (SQLException | RuntimeException e) {

                try {
                    con.rollback();

                } catch (SQLException errorRollback) {

                    e.addSuppressed(errorRollback);
                }

                throw e;
            }
        }
    }

    private void validarId(int id) {

        if (id <= 0) {

            throw new IllegalArgumentException(
                    "El identificador debe ser positivo.");
        }
    }

    private void validarCedula(String cedula) {

        if (cedula == null || !cedula.matches("[0-9]{10}")) {

            throw new IllegalArgumentException(
                    "La cédula debe contener 10 dígitos.");
        }
    }

    private void validarCorreo(String correo) {

        if (correo == null || correo.isBlank()
                || correo.length() > 150
                || !correo.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {

            throw new IllegalArgumentException(
                    "Ingresa un correo electrónico válido de hasta 150 caracteres.");
        }
    }

    private void validarContrasena(String contrasena) {

        if (contrasena == null || contrasena.isBlank()
                || contrasena.length() > 255) {

            throw new IllegalArgumentException("La contraseña debe contener entre 1 " + "y 255 caracteres.");}
    }
}
