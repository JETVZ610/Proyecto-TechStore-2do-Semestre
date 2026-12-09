package bitybyte.DAO;

import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Categoria;
import bitybyte.utilidades.CargadorImagenes;
import bitybyte.utilidades.CargadorImagenes.Seleccion;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import java.util.ArrayList;
import java.util.List;

public class CategoriaDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public Categoria buscarPorId(int idCategoria) throws SQLException {

        try (Connection con = Conexion.obtenerConexion();
             PreparedStatement ps = con.prepareStatement(columnas(con) + " WHERE ID_Categoria = ?")) {
            ps.setInt(1, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return construirCategoria(rs);
                }
            }
        }

        return null;
    }

    public List<Categoria> listar(int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            verificarPermiso(con, idResponsable);
            return ejecutarListado(con, columnas(con) + " ORDER BY Nombre_Categoria");
        }
    }

    public List<Categoria> listarActivas() throws SQLException {

        try (Connection con = Conexion.obtenerConexion()) {
            return ejecutarListado(con, columnas(con) + " WHERE Activo = 1 ORDER BY Nombre_Categoria");
        }
    }

    private String columnas(Connection con) throws SQLException {
        String imagen = hayColumnaImagen(con) ? "Imagen_Categoria"
                : "CAST(NULL AS NVARCHAR(255)) AS Imagen_Categoria";
        return "SELECT ID_Categoria, Nombre_Categoria, Activo, " + imagen + " FROM CATEGORIA";
    }

    private boolean hayColumnaImagen(Connection con) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT COL_LENGTH('dbo.CATEGORIA', 'Imagen_Categoria')");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getObject(1) != null;
        }
    }

    private boolean verificarEsquemaImagen(Connection con, String ruta) throws SQLException {
        boolean existe = hayColumnaImagen(con);
        if (!existe && ruta != null) {
            throw new IllegalArgumentException("Para guardar imágenes, ejecuta Agregar_Imagen_Categoria.sql en la base.");
        }
        return existe;
    }

    public Categoria insertar(String nombre, Seleccion imagen, int idResponsable) throws SQLException {

        validarNombre(nombre);

        return guardarImagen(imagen, null, ruta -> ejecutarCambio(idResponsable, con -> {
            boolean conImagen = verificarEsquemaImagen(con, ruta);
            String sql = conImagen
                    ? "INSERT INTO CATEGORIA (Nombre_Categoria, Activo, Imagen_Categoria) VALUES (?, 1, ?)"
                    : "INSERT INTO CATEGORIA (Nombre_Categoria, Activo) VALUES (?, 1)";
            try (PreparedStatement ps = con.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {

                ps.setNString(1, nombre);
                if (conImagen) {
                    ps.setNString(2, ruta);
                }

                if (ps.executeUpdate() != 1) {
                    throw new SQLException("No se pudo insertar la categoría.");
                }

                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (!rs.next()) {
                        throw new SQLException("No se pudo recuperar el ID generado.");
                    }

                    return new Categoria(rs.getInt(1), nombre, true, ruta);
                }
            }
        }));
    }

    public boolean actualizar(int idCategoria, String nombreAnterior, String nombre,
                               String imagenAnterior, Seleccion imagen, int idResponsable) throws SQLException {

        validarNombre(nombre);

        return guardarImagen(imagen, imagenAnterior, ruta -> ejecutarCambio(idResponsable, con -> {
            boolean conImagen = verificarEsquemaImagen(con, ruta);
            String sql = conImagen
                    ? "UPDATE CATEGORIA SET Nombre_Categoria = ?, Imagen_Categoria = ? "
                      + "WHERE ID_Categoria = ? AND Nombre_Categoria = ? "
                      + "AND (Imagen_Categoria = ? OR (Imagen_Categoria IS NULL AND ? IS NULL))"
                    : "UPDATE CATEGORIA SET Nombre_Categoria = ? WHERE ID_Categoria = ? AND Nombre_Categoria = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setNString(1, nombre);
                int parametro = 2;
                if (conImagen) {
                    ps.setNString(parametro++, ruta);
                }
                ps.setInt(parametro++, idCategoria);
                ps.setNString(parametro++, nombreAnterior);
                if (conImagen) {
                    ps.setNString(parametro++, imagenAnterior);
                    ps.setNString(parametro, imagenAnterior);
                }

                if (ps.executeUpdate() != 1) {
                    throw new SQLException("La categoría cambió. Actualiza la lista y vuelve a intentar.");
                }
                return true;
            }
        }));
    }

    @FunctionalInterface
    private interface CambioImagen<T> {
        T ejecutar(String ruta) throws SQLException;
    }

    private <T> T guardarImagen(Seleccion imagen, String anterior, CambioImagen<T> cambio)
            throws SQLException {
        if (imagen == null) {
            return cambio.ejecutar(anterior);
        }
        String ruta;
        try {
            ruta = CargadorImagenes.importarCategoria(imagen);
        } catch (IOException e) {
            throw new SQLException("No se pudo guardar el PNG de la categoría.", e);
        }
        T resultado;
        try {
            resultado = cambio.ejecutar(ruta);
        } catch (SQLException | RuntimeException e) {
            CargadorImagenes.retirarCategoriaImportada(ruta);
            throw e;
        }
        CargadorImagenes.retirarCategoriaImportada(anterior);
        return resultado;
    }

    public boolean activar(int idCategoria, int idResponsable) throws SQLException {
        return cambiarEstado(idCategoria, true, idResponsable);
    }

    public boolean desactivar(int idCategoria, int idResponsable) throws SQLException {
        return cambiarEstado(idCategoria, false, idResponsable);
    }

    private boolean cambiarEstado(int idCategoria, boolean activo, int idResponsable) throws SQLException {

        String sql = "UPDATE CATEGORIA "
                + "SET Activo = ? "
                + "WHERE ID_Categoria = ? AND Activo <> ?";

        return ejecutarCambio(idResponsable, con -> {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setBoolean(1, activo);
                ps.setInt(2, idCategoria);
                ps.setBoolean(3, activo);

                return ps.executeUpdate() == 1;
            }
        });
    }

    private void verificarPermiso(Connection con, int idResponsable) throws SQLException {
        empleadoDAO.verificarPermiso(con, idResponsable,
                OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS);
    }

    private <T> T ejecutarCambio(int idResponsable, EmpleadoDAO.OperacionSQL<T> cambio)
            throws SQLException {
        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable,
                OperacionEmpleado.GESTIONAR_CATEGORIAS_Y_MARCAS, cambio);
    }

    private Categoria construirCategoria(ResultSet rs) throws SQLException {

        return new Categoria(
                rs.getInt("ID_Categoria"),
                rs.getString("Nombre_Categoria"),
                rs.getBoolean("Activo"),
                rs.getNString("Imagen_Categoria")
        );
    }

    private List<Categoria> ejecutarListado(Connection con, String sql) throws SQLException {

        List<Categoria> categorias = new ArrayList<>();

        try (PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categorias.add(construirCategoria(rs));
            }
        }

        return categorias;
    }

    private void validarNombre(String nombre) {

        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la categoría no puede estar vacío.");
        }

        if (nombre.length() > 100) {
            throw new IllegalArgumentException(
                    "El nombre no puede superar los 100 caracteres.");
        }
    }
}
