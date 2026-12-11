package bitybyte.DAO;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.excepciones.ProductoNoDisponibleException;
import bitybyte.excepciones.ReglaNegocioException;
import bitybyte.excepciones.StockInsuficienteException;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.personas.Ciudad;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.ventas.TasaIVA;
import bitybyte.modelo.ventas.TasaIVA.Importes;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VentaDAO {

    private final ProductoDAO productoDAO = new ProductoDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();

    public record Metodo(int id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record Linea(int idProducto, String producto, int cantidad, BigDecimal precio) {
        public BigDecimal subtotal() {
            return precio.multiply(BigDecimal.valueOf(cantidad));
        }
    }

    public record Comprobante(int venta, int factura, LocalDateTime fecha, String metodo,
                              BigDecimal porcentaje, BigDecimal cobrado, List<Linea> lineas) {
        public Importes importes() {
            return calcularImportes(lineas, porcentaje);
        }
    }

    public record VentaHistorica(Comprobante comprobante, LocalDateTime fechaVenta, String estadoPedido,
                                 Direccion entrega, String estadoPago, LocalDateTime fechaReembolso,
                                 String cliente, String cedula, String registradoPor) {
        public boolean esPedido() {
            return estadoPedido != null;
        }
    }

    private static final String CONSULTA_HISTORIAL = """
                SELECT v.ID_Venta, v.Fecha_Venta, f.ID_Factura, f.Fecha_Emision, m.Nombre, i.Porcentaje,
                       p.Monto, p.Estado_Pago, p.Fecha_Reembolso, cl.Cedula,
                       CONCAT(cl.Nombres, N' ', cl.Apellidos) AS Cliente,
                       NULLIF(CONCAT(emp.Nombres, N' ', emp.Apellidos), N' ') AS Registrado_Por,
                       pe.Estado_Pedido, pe.ID_Ciudad_Envio, c.Nombre_Ciudad, c.Provincia,
                       pe.Calle_Principal_Envio, pe.Calle_Secundaria_Envio, pe.Referencia_Envio,
                       d.ID_Producto, pr.Nombre_Producto, d.Cantidad, d.Precio_Unitario_Venta
                FROM VENTA v
                LEFT JOIN VENTA_LOCAL vl ON vl.ID_Venta = v.ID_Venta
                LEFT JOIN PEDIDO pe ON pe.ID_Venta = v.ID_Venta
                LEFT JOIN PERSONA emp ON emp.ID_Persona = vl.ID_Persona_Empleado
                INNER JOIN PERSONA cl ON cl.ID_Persona = COALESCE(
                    pe.ID_Persona_ClienteOnline, vl.ID_Persona_Cliente)
                LEFT JOIN CIUDAD c ON c.ID_Ciudad = pe.ID_Ciudad_Envio
                INNER JOIN FACTURA f ON f.ID_Venta = v.ID_Venta
                INNER JOIN TASA_IVA i ON i.ID_IVA = f.ID_IVA
                INNER JOIN PAGO p ON p.ID_Venta = v.ID_Venta
                INNER JOIN METODO_PAGO m ON m.ID_Metodo_Pago = p.ID_Metodo_Pago
                INNER JOIN DETALLE_VENTA d ON d.ID_Venta = v.ID_Venta
                INNER JOIN PRODUCTO pr ON pr.ID_Producto = d.ID_Producto
                """;
    private static final String ORDEN_HISTORIAL = " ORDER BY v.Fecha_Venta DESC, v.ID_Venta DESC, d.Nro_Linea";

    List<VentaHistorica> listarHistorial(Connection con, int idCliente, boolean incluirPedidos) throws SQLException {
        String sql = CONSULTA_HISTORIAL + " WHERE vl.ID_Persona_Cliente = ?"
                + (incluirPedidos ? " OR pe.ID_Persona_ClienteOnline = ?" : "") + ORDEN_HISTORIAL;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            if (incluirPedidos) {
                ps.setInt(2, idCliente);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return construirHistorial(rs);
            }
        }
    }

    VentaHistorica consultarDetallePedido(Connection con, int idVenta) throws SQLException {
        return consultarDetalle(con, idVenta, " WHERE pe.ID_Venta = ?");
    }

    VentaHistorica consultarDetalleLocal(Connection con, int idVenta) throws SQLException {
        return consultarDetalle(con, idVenta, " WHERE vl.ID_Venta = ?");
    }

    private VentaHistorica consultarDetalle(Connection con, int idVenta, String condicionModalidad) throws SQLException {
        String sql = CONSULTA_HISTORIAL + condicionModalidad + ORDEN_HISTORIAL;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idVenta);
            try (ResultSet rs = ps.executeQuery()) {
                List<VentaHistorica> detalle = construirHistorial(rs);
                return detalle.isEmpty() ? null : detalle.get(0);
            }
        }
    }

    private List<VentaHistorica> construirHistorial(ResultSet rs) throws SQLException {
        List<VentaHistorica> ventas = new ArrayList<>();
        boolean hayFila = rs.next();
        while (hayFila) {
            int venta = rs.getInt("ID_Venta");
            LocalDateTime fechaVenta = rs.getTimestamp("Fecha_Venta").toLocalDateTime();
            int factura = rs.getInt("ID_Factura");
            LocalDateTime emision = rs.getTimestamp("Fecha_Emision").toLocalDateTime();
            String metodo = rs.getNString("Nombre");
            BigDecimal porcentaje = rs.getBigDecimal("Porcentaje");
            BigDecimal monto = rs.getBigDecimal("Monto");
            String estadoPago = rs.getNString("Estado_Pago");
            Timestamp reembolso = rs.getTimestamp("Fecha_Reembolso");
            String estadoPedido = rs.getNString("Estado_Pedido");
            String cliente = rs.getNString("Cliente");
            String cedula = rs.getString("Cedula");
            String registradoPor = rs.getNString("Registrado_Por");
            Direccion entrega = estadoPedido == null ? null : leerDireccionEntrega(rs);
            List<Linea> lineas = new ArrayList<>();
            do {
                lineas.add(new Linea(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                        rs.getInt("Cantidad"), rs.getBigDecimal("Precio_Unitario_Venta")));
                hayFila = rs.next();
            } while (hayFila && rs.getInt("ID_Venta") == venta);

            Comprobante comprobante = new Comprobante(venta, factura, emision, metodo, porcentaje, monto,
                    List.copyOf(lineas));
            ventas.add(new VentaHistorica(comprobante, fechaVenta, estadoPedido, entrega, estadoPago,
                    reembolso == null ? null : reembolso.toLocalDateTime(), cliente, cedula, registradoPor));
        }
        return ventas;
    }

    private Direccion leerDireccionEntrega(ResultSet rs) throws SQLException {
        Ciudad ciudad = new Ciudad(rs.getInt("ID_Ciudad_Envio"), rs.getNString("Nombre_Ciudad"),
                rs.getNString("Provincia"));
        return new Direccion(ciudad, rs.getNString("Calle_Principal_Envio"),
                rs.getNString("Calle_Secundaria_Envio"), rs.getNString("Referencia_Envio"));
    }

    public static Importes calcularImportes(List<Linea> lineas, BigDecimal porcentaje) {
        BigDecimal subtotal = lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return TasaIVA.calcularImportes(subtotal, porcentaje);
    }

    @FunctionalInterface
    interface RegistroModalidad {
        void insertar(Connection con, int idVenta) throws SQLException;
    }

    Comprobante confirmar(Connection con, List<Linea> lineas, int idMetodo, IVA ivaMostrado,
                          RegistroModalidad modalidad) throws SQLException {
        if (con.getAutoCommit()) {
            throw new SQLException("La confirmación requiere una transacción compartida.");
        }
        if (lineas.isEmpty() || ivaMostrado == null || idMetodo <= 0) {
            throw new IllegalArgumentException("Agrega al menos un producto y elige el método de pago.");
        }
        List<Linea> ordenadas = lineas.stream().sorted(Comparator.comparingInt(Linea::idProducto)).toList();
        List<Linea> definitivas = verificarProductos(con, ordenadas);
        String metodo = listarMetodos(con).stream().filter(opcion -> opcion.id() == idMetodo)
                .map(Metodo::nombre).findFirst()
                .orElseThrow(() -> new ReglaNegocioException("El método de pago ya no está disponible."));
        LocalDateTime fecha = tasaIVADAO.fechaServidor(con);
        IVA iva = tasaIVADAO.consultarIVA(con, fecha.toLocalDate(), true);
        if (iva.id() != ivaMostrado.id() || iva.porcentaje().compareTo(ivaMostrado.porcentaje()) != 0) {
            throw new ReglaNegocioException("El IVA cambió. Actualiza y revisa los importes.");
        }

        BigDecimal total = calcularImportes(definitivas, iva.porcentaje()).total();
        if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("El monto supera el máximo de 99999999.99.");
        }
        int venta = insertarConId(con, "INSERT INTO VENTA (Fecha_Venta) VALUES (?)", Timestamp.valueOf(fecha));
        modalidad.insertar(con, venta);
        guardarLineas(con, venta, definitivas);
        ejecutarCambio(con, """
                INSERT INTO PAGO (ID_Venta, ID_Metodo_Pago, Fecha_Pago, Monto, Estado_Pago)
                VALUES (?, ?, ?, ?, N'Pagado')
                """, venta, idMetodo, Timestamp.valueOf(fecha), total);
        int factura = insertarConId(con,
                "INSERT INTO FACTURA (ID_Venta, Fecha_Emision, ID_IVA) VALUES (?, ?, ?)",
                venta, Timestamp.valueOf(fecha), iva.id());

        return new Comprobante(venta, factura, fecha, metodo, iva.porcentaje(), total, List.copyOf(definitivas));
    }

    private List<Linea> verificarProductos(Connection con, List<Linea> lineas) throws SQLException {
        int anterior = 0;
        List<Linea> definitivas = new ArrayList<>();
        for (Linea linea : lineas) {
            int id = linea.idProducto();
            if (id <= anterior || linea.cantidad() <= 0) {
                throw new IllegalArgumentException("Cada producto debe tener una sola línea con cantidad positiva.");
            }
            anterior = id;

            Producto actual = productoDAO.buscarPorId(con, id, true);
            verificarDisponibilidad(actual, linea.cantidad(),
                    "El producto #" + id + " no está disponible en la cantidad solicitada.");
            BigDecimal precio = BigDecimal.valueOf(actual.getPrecioVenta()).setScale(2);
            if (precio.compareTo(linea.precio()) != 0) {
                throw new ReglaNegocioException("Cambió el precio del producto #" + id + ". Actualiza la venta.");
            }
            definitivas.add(new Linea(id, actual.getNombre(), linea.cantidad(), precio));
        }
        return definitivas;
    }

    static void verificarDisponibilidad(Producto producto, int cantidad, String mensaje) {
        if (producto != null && producto.puedeVenderse(cantidad)) {
            return;
        }
        if (producto != null && producto.estaActivo() && producto.getPrecioVenta() != null
                && cantidad > 0 && !producto.tieneStock(cantidad)) {
            throw new StockInsuficienteException(mensaje);
        }
        throw new ProductoNoDisponibleException(mensaje);
    }

    List<Metodo> listarMetodos(Connection con) throws SQLException {
        List<Metodo> metodos = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT ID_Metodo_Pago, Nombre FROM METODO_PAGO ORDER BY ID_Metodo_Pago");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                metodos.add(new Metodo(rs.getInt(1), rs.getNString(2)));
            }
        }
        return metodos;
    }

    private void guardarLineas(Connection con, int venta, List<Linea> lineas) throws SQLException {
        String insertar = """
                INSERT INTO DETALLE_VENTA (ID_Venta, Nro_Linea, ID_Producto, Cantidad, Precio_Unitario_Venta)
                VALUES (?, ?, ?, ?, ?)
                """;
        String actualizar = """
                UPDATE PRODUCTO SET Stock = Stock - ?
                WHERE ID_Producto = ? AND Estado_Producto = 'Activo' AND Stock >= ?
                """;
        try (PreparedStatement detalle = con.prepareStatement(insertar);
             PreparedStatement stock = con.prepareStatement(actualizar)) {
            int numero = 1;
            for (Linea linea : lineas) {
                detalle.setInt(1, venta);
                detalle.setInt(2, numero++);
                detalle.setInt(3, linea.idProducto());
                detalle.setInt(4, linea.cantidad());
                detalle.setBigDecimal(5, linea.precio());
                verificarCambio(detalle);

                stock.setInt(1, linea.cantidad());
                stock.setInt(2, linea.idProducto());
                stock.setInt(3, linea.cantidad());
                verificarCambio(stock);
            }
        }
    }

    private int insertarConId(Connection con, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignarParametros(ps, parametros);
            verificarCambio(ps);
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (!rs.next()) {
                    throw new SQLException("No se obtuvo el identificador de la operación.");
                }
                return rs.getInt(1);
            }
        }
    }

    void ejecutarCambio(Connection con, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignarParametros(ps, parametros);
            verificarCambio(ps);
        }
    }

    private void asignarParametros(PreparedStatement ps, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            if (parametros[i] instanceof String texto) {
                ps.setNString(i + 1, texto);
            } else {
                ps.setObject(i + 1, parametros[i]);
            }
        }
    }

    private void verificarCambio(PreparedStatement ps) throws SQLException {
        if (ps.executeUpdate() != 1) {
            throw new SQLException("No se pudo registrar un cambio de la venta.");
        }
    }

}
