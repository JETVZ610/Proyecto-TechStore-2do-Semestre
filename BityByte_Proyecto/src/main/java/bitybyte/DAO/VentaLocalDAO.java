package bitybyte.DAO;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.database.Conexion;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.ventas.TasaIVA;
import bitybyte.modelo.ventas.TasaIVA.Importes;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class VentaLocalDAO {

    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();
    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final ProductoDAO productoDAO = new ProductoDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();

    public record Metodo(int id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    public record Articulo(int id, String nombre, int stock, BigDecimal precio) {
        @Override
        public String toString() {
            return "#" + id + " · " + nombre + " · $" + precio.toPlainString() + " · Stock " + stock;
        }
    }

    public record DatosVenta(List<Articulo> articulos, List<Metodo> metodos, IVA iva) {}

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

    public static Importes calcularImportes(List<Linea> lineas, BigDecimal porcentaje) {
        BigDecimal subtotal = lineas.stream().map(Linea::subtotal).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        return TasaIVA.calcularImportes(subtotal, porcentaje);
    }

    public DatosVenta preparar(int idCliente, int idResponsable) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.REGISTRAR_VENTA_LOCAL);
            verificarCliente(con, idCliente);
            List<Articulo> articulos = new ArrayList<>();
            String sql = """
                    SELECT ID_Producto, Nombre_Producto, Stock, Precio_Venta
                    FROM PRODUCTO WHERE Estado_Producto = 'Activo' AND Stock > 0 AND Precio_Venta > 0
                    ORDER BY Nombre_Producto, ID_Producto
                    """;
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    articulos.add(new Articulo(rs.getInt(1), rs.getNString(2), rs.getInt(3), rs.getBigDecimal(4)));
                }
            }
            LocalDateTime fecha = tasaIVADAO.fechaServidor(con);
            return new DatosVenta(articulos, listarMetodos(con), tasaIVADAO.consultarIVA(con, fecha.toLocalDate(), false));
        }
    }

    public Comprobante confirmar(int idCliente, int idResponsable, List<Linea> lineas,
                                  int idMetodo, IVA ivaMostrado) throws SQLException {
        if (lineas.isEmpty() || ivaMostrado == null || idMetodo <= 0) {
            throw new IllegalArgumentException("Agrega al menos un producto y elige el método de pago.");
        }
        List<Linea> ordenadas = lineas.stream().sorted(Comparator.comparingInt(Linea::idProducto)).toList();
        return empleadoDAO.ejecutarTransaccionAutorizada(idResponsable, OperacionEmpleado.REGISTRAR_VENTA_LOCAL, con -> {
            verificarCliente(con, idCliente);
            List<Linea> definitivas = verificarProductos(con, ordenadas);
            String metodo = listarMetodos(con).stream().filter(opcion -> opcion.id() == idMetodo)
                    .map(Metodo::nombre).findFirst()
                    .orElseThrow(() -> new IllegalStateException("El método de pago ya no está disponible."));
            LocalDateTime fecha = tasaIVADAO.fechaServidor(con);
            IVA iva = tasaIVADAO.consultarIVA(con, fecha.toLocalDate(), true);
            if (iva.id() != ivaMostrado.id() || iva.porcentaje().compareTo(ivaMostrado.porcentaje()) != 0) {
                throw new IllegalStateException("El IVA cambió. Actualiza y revisa los importes.");
            }

            BigDecimal total = calcularImportes(definitivas, iva.porcentaje()).total();
            if (total.compareTo(new BigDecimal("99999999.99")) > 0) {
                throw new IllegalArgumentException("El monto supera el máximo de 99999999.99.");
            }
            int venta = insertarConId(con, "INSERT INTO VENTA (Fecha_Venta) VALUES (?)", Timestamp.valueOf(fecha));
            ejecutarCambio(con, "INSERT INTO VENTA_LOCAL (ID_Venta, ID_Persona_Cliente, ID_Persona_Empleado) VALUES (?, ?, ?)",
                    venta, idCliente, idResponsable);
            guardarLineas(con, venta, definitivas);
            ejecutarCambio(con, """
                    INSERT INTO PAGO (ID_Venta, ID_Metodo_Pago, Fecha_Pago, Monto, Estado_Pago)
                    VALUES (?, ?, ?, ?, N'Pagado')
                    """, venta, idMetodo, Timestamp.valueOf(fecha), total);
            int factura = insertarConId(con,
                    "INSERT INTO FACTURA (ID_Venta, Fecha_Emision, ID_IVA) VALUES (?, ?, ?)",
                    venta, Timestamp.valueOf(fecha), iva.id());

            return new Comprobante(venta, factura, fecha, metodo, iva.porcentaje(), total, List.copyOf(definitivas));
        });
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
            if (actual == null || !actual.puedeVenderse(linea.cantidad())) {
                throw new IllegalStateException("El producto #" + id + " no está disponible en la cantidad solicitada.");
            }
            BigDecimal precio = BigDecimal.valueOf(actual.getPrecioVenta()).setScale(2);
            if (precio.compareTo(linea.precio()) != 0) {
                throw new IllegalStateException("Cambió el precio del producto #" + id + ". Actualiza la venta.");
            }
            definitivas.add(new Linea(id, actual.getNombre(), linea.cantidad(), precio));
        }
        return definitivas;
    }

    private void verificarCliente(Connection con, int idCliente) throws SQLException {
        if (clienteDAO.buscarPorId(con, idCliente) == null) {
            throw new IllegalStateException("El comprador debe estar registrado como cliente.");
        }
    }

    private List<Metodo> listarMetodos(Connection con) throws SQLException {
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

    private void ejecutarCambio(Connection con, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            asignarParametros(ps, parametros);
            verificarCambio(ps);
        }
    }

    private void asignarParametros(PreparedStatement ps, Object[] parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) {
            ps.setObject(i + 1, parametros[i]);
        }
    }

    private void verificarCambio(PreparedStatement ps) throws SQLException {
        if (ps.executeUpdate() != 1) {
            throw new SQLException("No se pudo registrar un cambio de la venta.");
        }
    }

    public List<Comprobante> listarHistorial(int idCliente, int idResponsable) throws SQLException {
        String sql = """
                SELECT v.ID_Venta, f.ID_Factura, f.Fecha_Emision, m.Nombre, i.Porcentaje, p.Monto,
                       d.ID_Producto, pr.Nombre_Producto, d.Cantidad, d.Precio_Unitario_Venta
                FROM VENTA_LOCAL v
                INNER JOIN FACTURA f ON f.ID_Venta = v.ID_Venta
                INNER JOIN TASA_IVA i ON i.ID_IVA = f.ID_IVA
                INNER JOIN PAGO p ON p.ID_Venta = v.ID_Venta
                INNER JOIN METODO_PAGO m ON m.ID_Metodo_Pago = p.ID_Metodo_Pago
                INNER JOIN DETALLE_VENTA d ON d.ID_Venta = v.ID_Venta
                INNER JOIN PRODUCTO pr ON pr.ID_Producto = d.ID_Producto
                WHERE v.ID_Persona_Cliente = ?
                ORDER BY f.Fecha_Emision DESC, v.ID_Venta DESC, d.Nro_Linea
                """;
        List<Comprobante> ventas = new ArrayList<>();
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idResponsable, OperacionEmpleado.CONSULTAR_INFORMACION_COMERCIAL);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idCliente);
                try (ResultSet rs = ps.executeQuery()) {
                    boolean hayFila = rs.next();
                    while (hayFila) {
                        int venta = rs.getInt("ID_Venta");
                        int factura = rs.getInt("ID_Factura");
                        LocalDateTime fecha = rs.getTimestamp("Fecha_Emision").toLocalDateTime();
                        String metodo = rs.getNString("Nombre");
                        BigDecimal porcentaje = rs.getBigDecimal("Porcentaje");
                        BigDecimal monto = rs.getBigDecimal("Monto");
                        List<Linea> lineas = new ArrayList<>();
                        do {
                            lineas.add(new Linea(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                                    rs.getInt("Cantidad"), rs.getBigDecimal("Precio_Unitario_Venta")));
                            hayFila = rs.next();
                        } while (hayFila && rs.getInt("ID_Venta") == venta);
                        ventas.add(new Comprobante(venta, factura, fecha, metodo, porcentaje, monto, List.copyOf(lineas)));
                    }
                }
            }
        }
        return ventas;
    }
}
