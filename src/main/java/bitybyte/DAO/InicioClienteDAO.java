package bitybyte.DAO;

import bitybyte.database.Conexion;
import bitybyte.modelo.inventario.Producto;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class InicioClienteDAO {

    public record Destacado(Producto producto, String etiqueta) {}

    public List<Destacado> listarDestacados() throws SQLException {
        Map<Integer, Producto> activos = new ProductoDAO().listarActivos().stream()
                .collect(Collectors.toMap(Producto::getIdProducto, Function.identity()));
        List<Destacado> resultado = new ArrayList<>(4);
        String sql = """
                SELECT d.ID_Producto
                FROM DETALLE_VENTA d
                WHERE EXISTS (SELECT 1 FROM PAGO p WHERE p.ID_Venta = d.ID_Venta
                              AND p.Estado_Pago = N'Pagado')
                GROUP BY d.ID_Producto
                ORDER BY SUM(CAST(d.Cantidad AS BIGINT)) DESC, d.ID_Producto DESC
                """;
        List<Producto> populares = new ArrayList<>(2);
        try (var con = Conexion.obtenerConexion();
             var consulta = con.prepareStatement(sql);
             var filas = consulta.executeQuery()) {
            while (populares.size() < 2 && filas.next()) {
                Producto producto = activos.get(filas.getInt(1));
                if (producto != null) {
                    populares.add(producto);
                }
            }
        }
        activos.values().stream().sorted(Comparator.comparingInt(Producto::getIdProducto).reversed())
                .limit(2).forEach(producto -> resultado.add(new Destacado(producto, "Nuevo")));
        populares.forEach(producto -> resultado.add(new Destacado(producto, "Popular")));
        return resultado;
    }
}
