package bitybyte.DAO;

import bitybyte.excepciones.EstadoPedidoInvalidoException;
import bitybyte.excepciones.OperacionNoAutorizadaException;
import bitybyte.excepciones.ReglaNegocioException;
import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.database.Conexion;
import bitybyte.enums.EstadoPedido;
import bitybyte.enums.OperacionEmpleado;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.Carrito;
import bitybyte.modelo.ventas.DetalleCarrito;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PedidoDAO {

    private final VentaDAO ventaDAO = new VentaDAO();
    private final CarritoDAO carritoDAO = new CarritoDAO();
    private final PersonaDAO personaDAO = new PersonaDAO();
    private final ClienteOnlineDAO clienteDAO = new ClienteOnlineDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();
    private final EmpleadoDAO empleadoDAO = new EmpleadoDAO();

    public record DatosPedido(List<Linea> lineas, List<Metodo> metodos, IVA iva, Direccion direccionPrincipal) {}

    public record ResumenPedido(int id, LocalDateTime fecha, String cliente, String cedula, EstadoPedido estado) {}

    public record ProductoOmitido(String nombre, int cantidad) {}

    public record Repeticion(int lineasAgregadas, List<ProductoOmitido> omitidos) {}

    public List<ResumenPedido> listarParaGestion(int idEmpleado) throws SQLException {
        String sql = """
                SELECT pe.ID_Venta, v.Fecha_Venta, p.Nombres, p.Apellidos, p.Cedula, pe.Estado_Pedido
                FROM PEDIDO pe
                INNER JOIN VENTA v ON v.ID_Venta = pe.ID_Venta
                INNER JOIN PERSONA p ON p.ID_Persona = pe.ID_Persona_ClienteOnline
                ORDER BY v.Fecha_Venta DESC, pe.ID_Venta DESC
                """;
        List<ResumenPedido> pedidos = new ArrayList<>();
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.GESTIONAR_PEDIDOS);
            try (PreparedStatement ps = con.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    pedidos.add(new ResumenPedido(rs.getInt("ID_Venta"),
                            rs.getTimestamp("Fecha_Venta").toLocalDateTime(),
                            rs.getNString("Nombres") + " " + rs.getNString("Apellidos"),
                            rs.getString("Cedula"), EstadoPedido.desdeEtiqueta(rs.getNString("Estado_Pedido"))));
                }
            }
        }
        return pedidos;
    }

    public VentaHistorica consultarParaGestion(int idVenta, int idEmpleado) throws SQLException {
        try (Connection con = Conexion.obtenerConexion()) {
            empleadoDAO.verificarPermiso(con, idEmpleado, OperacionEmpleado.GESTIONAR_PEDIDOS);
            VentaHistorica detalle = ventaDAO.consultarDetallePedido(con, idVenta);
            if (detalle == null) {
                throw new IllegalStateException("No se encontró el detalle del pedido.");
            }
            return detalle;
        }
    }

    public void avanzarEstado(int idVenta, EstadoPedido esperado, int idEmpleado) throws SQLException {
        EstadoPedido siguiente = esperado == null ? null : esperado.siguienteEntrega();
        if (idVenta <= 0 || siguiente == null) {
            throw new IllegalArgumentException("El pedido no tiene un siguiente estado de entrega.");
        }

        empleadoDAO.ejecutarTransaccionAutorizada(idEmpleado, OperacionEmpleado.GESTIONAR_PEDIDOS, con -> {
            String sql = "UPDATE PEDIDO SET Estado_Pedido = ? WHERE ID_Venta = ? AND Estado_Pedido = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setNString(1, siguiente.getEtiqueta());
                ps.setInt(2, idVenta);
                ps.setNString(3, esperado.getEtiqueta());
                if (ps.executeUpdate() != 1) {
                    throw new EstadoPedidoInvalidoException("El estado del pedido cambió. Actualiza el listado y vuelve a revisarlo.");
                }
            }
            return null;
        });
    }

    public DatosPedido preparar(int idPersona, int idCarrito) throws SQLException {
        return clienteDAO.ejecutarTransaccion(con -> {
            List<Linea> lineas = consultarLineas(con, idPersona, idCarrito);
            Persona persona = personaDAO.buscarPorId(con, idPersona);
            if (persona == null) {
                throw new SQLException("No se encontró la dirección principal.");
            }
            IVA iva = tasaIVADAO.consultarIVA(con, tasaIVADAO.fechaServidor(con).toLocalDate(), false);
            return new DatosPedido(lineas, ventaDAO.listarMetodos(con), iva, persona.getDireccion());
        });
    }

    public void cancelar(int idPersona, int idVenta) throws SQLException {
        if (idVenta <= 0) {
            throw new IllegalArgumentException("Selecciona un pedido válido.");
        }

        clienteDAO.ejecutarTransaccion(con -> {
            clienteDAO.verificarCuentaActiva(con, idPersona);
            String sql = """
                    UPDATE PEDIDO SET Estado_Pedido = ?
                    WHERE ID_Venta = ? AND ID_Persona_ClienteOnline = ? AND Estado_Pedido = ?
                    """;
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setNString(1, EstadoPedido.CANCELADO.getEtiqueta());
                ps.setInt(2, idVenta);
                ps.setInt(3, idPersona);
                ps.setNString(4, EstadoPedido.EMPAQUETANDOSE.getEtiqueta());
                if (ps.executeUpdate() != 1) {
                    throw new EstadoPedidoInvalidoException("El pedido seleccionado ya no está disponible para cancelar.");
                }
            }

            restituirStock(con, idVenta);
            registrarReembolso(con, idVenta);
            return null;
        });
    }

    public Repeticion repetirEnCarrito(int idPersona, int idCarrito, int idVenta) throws SQLException {
        if (idVenta <= 0) {
            throw new IllegalArgumentException("Selecciona un pedido válido.");
        }

        return clienteDAO.ejecutarTransaccion(con -> {
            verificarCarritoActivo(con, idPersona, idCarrito);
            String sql = "SELECT 1 FROM PEDIDO WHERE ID_Venta = ? AND ID_Persona_ClienteOnline = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idVenta);
                ps.setInt(2, idPersona);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        throw new IllegalArgumentException("El pedido seleccionado no está disponible para repetir.");
                    }
                }
            }

            int agregadas = 0;
            List<ProductoOmitido> omitidos = new ArrayList<>();
            for (UnidadesVendidas linea : consultarUnidadesVendidas(con, idVenta)) {
                if (carritoDAO.agregarProducto(con, idCarrito, linea.idProducto(), linea.cantidad())) {
                    agregadas++;
                } else {
                    omitidos.add(new ProductoOmitido(linea.producto(), linea.cantidad()));
                }
            }
            return new Repeticion(agregadas, List.copyOf(omitidos));
        });
    }

    private record UnidadesVendidas(int idProducto, String producto, int cantidad) {}

    private List<UnidadesVendidas> consultarUnidadesVendidas(Connection con, int idVenta) throws SQLException {
        String consultar = """
                SELECT d.ID_Producto, p.Nombre_Producto, d.Cantidad
                FROM DETALLE_VENTA d WITH (HOLDLOCK)
                INNER JOIN PRODUCTO p ON p.ID_Producto = d.ID_Producto
                WHERE d.ID_Venta = ? ORDER BY d.ID_Producto
                """;
        List<UnidadesVendidas> lineas = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(consultar)) {
            ps.setInt(1, idVenta);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lineas.add(new UnidadesVendidas(rs.getInt("ID_Producto"), rs.getNString("Nombre_Producto"),
                            rs.getInt("Cantidad")));
                }
            }
        }
        if (lineas.isEmpty()) {
            throw new IllegalStateException("El pedido no tiene líneas registradas.");
        }
        return lineas;
    }

    private void restituirStock(Connection con, int idVenta) throws SQLException {
        List<UnidadesVendidas> lineas = consultarUnidadesVendidas(con, idVenta);
        String actualizar = """
                UPDATE PRODUCTO SET Stock = Stock + ?
                WHERE ID_Producto = ? AND Stock <= ?
                """;
        try (PreparedStatement ps = con.prepareStatement(actualizar)) {
            for (UnidadesVendidas linea : lineas) {
                ps.setInt(1, linea.cantidad());
                ps.setInt(2, linea.idProducto());
                ps.setInt(3, Integer.MAX_VALUE - linea.cantidad());
                if (ps.executeUpdate() != 1) {
                    throw new IllegalStateException("No se pudo restituir el stock del producto #"
                            + linea.idProducto() + ".");
                }
            }
        }
    }

    private void registrarReembolso(Connection con, int idVenta) throws SQLException {
        String sql = """
                UPDATE PAGO SET Estado_Pago = N'Reembolsado', Fecha_Reembolso = SYSDATETIME()
                WHERE ID_Venta = ? AND Estado_Pago = N'Pagado' AND Fecha_Reembolso IS NULL
                """;
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idVenta);
            if (ps.executeUpdate() != 1) {
                throw new IllegalStateException("No se encontró un pago pendiente de reembolso para el pedido.");
            }
        }
    }

    public Comprobante confirmar(int idPersona, int idCarrito, List<Linea> revisadas, int idMetodo,
                                  IVA iva, Direccion direccion) throws SQLException {
        validarDireccion(direccion);
        return clienteDAO.ejecutarTransaccion(con -> {
            List<Linea> actuales = consultarLineas(con, idPersona, idCarrito);
            if (!actuales.equals(revisadas)) {
                throw new ReglaNegocioException("El contenido o los precios cambiaron. Vuelve al carrito y revisa el pedido.");
            }

            Comprobante comprobante = ventaDAO.confirmar(con, revisadas, idMetodo, iva, (conexion, venta) ->
                    ventaDAO.ejecutarCambio(conexion, """
                            INSERT INTO PEDIDO (ID_Venta, ID_Persona_ClienteOnline, Estado_Pedido,
                                ID_Ciudad_Envio, Calle_Principal_Envio, Calle_Secundaria_Envio, Referencia_Envio)
                            VALUES (?, ?, N'Empaquetándose', ?, ?, ?, ?)
                            """, venta, idPersona, direccion.getCiudad().getIdCiudad(), direccion.getCallePrincipal(),
                            direccion.getCalleSecundaria(), direccion.getReferencia()));
            if (carritoDAO.vaciar(con, idCarrito) != revisadas.size()) {
                throw new SQLException("No se pudo vaciar el carrito confirmado.");
            }
            return comprobante;
        });
    }

    private List<Linea> consultarLineas(Connection con, int idPersona, int idCarrito) throws SQLException {
        verificarCarritoActivo(con, idPersona, idCarrito);
        Carrito carrito = carritoDAO.buscarPorId(con, idCarrito);
        if (carrito == null || carrito.estaVacio()) {
            throw new ReglaNegocioException("El carrito está vacío.");
        }

        List<Linea> lineas = new ArrayList<>();
        for (DetalleCarrito detalle : carrito.getDetalles()) {
            Producto producto = detalle.getProducto();
            VentaDAO.verificarDisponibilidad(producto, detalle.getCantidad(), "Revisa «" + producto.getNombre()
                    + "» en el carrito. La cantidad solicitada ya no está disponible.");
            lineas.add(new Linea(producto.getIdProducto(), producto.getNombre(), detalle.getCantidad(),
                    BigDecimal.valueOf(producto.getPrecioVenta()).setScale(2)));
        }
        lineas.sort(Comparator.comparingInt(Linea::idProducto));
        return List.copyOf(lineas);
    }

    private void verificarCarritoActivo(Connection con, int idPersona, int idCarrito) throws SQLException {
        if (idPersona <= 0 || idCarrito <= 0 || !carritoDAO.bloquearCarrito(con, idCarrito, idPersona)) {
            throw new OperacionNoAutorizadaException("Se requiere un carrito de la cuenta online activa.");
        }
    }

    private void validarDireccion(Direccion direccion) {
        if (direccion == null || direccion.getCiudad().getIdCiudad() <= 0) {
            throw new IllegalArgumentException("Selecciona una ciudad y completa la dirección de entrega.");
        }
        if (direccion.getCallePrincipal().length() > 150
                || superaLongitud(direccion.getCalleSecundaria(), 150)
                || superaLongitud(direccion.getReferencia(), 250)) {
            throw new IllegalArgumentException(
                    "Las calles admiten hasta 150 caracteres y la referencia hasta 250.");
        }
    }

    private boolean superaLongitud(String texto, int maximo) {
        return texto != null && texto.length() > maximo;
    }
}
