package bitybyte.DAO;

import bitybyte.DAO.TasaIVADAO.IVA;
import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.Metodo;
import bitybyte.modelo.inventario.Producto;
import bitybyte.modelo.personas.Direccion;
import bitybyte.modelo.personas.Persona;
import bitybyte.modelo.ventas.Carrito;
import bitybyte.modelo.ventas.DetalleCarrito;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class PedidoDAO {

    private final VentaDAO ventaDAO = new VentaDAO();
    private final CarritoDAO carritoDAO = new CarritoDAO();
    private final PersonaDAO personaDAO = new PersonaDAO();
    private final ClienteOnlineDAO clienteDAO = new ClienteOnlineDAO();
    private final TasaIVADAO tasaIVADAO = new TasaIVADAO();

    public record DatosPedido(List<Linea> lineas, List<Metodo> metodos, IVA iva, Direccion direccionPrincipal) {}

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

    public Comprobante confirmar(int idPersona, int idCarrito, List<Linea> revisadas, int idMetodo,
                                  IVA iva, Direccion direccion) throws SQLException {
        validarDireccion(direccion);
        return clienteDAO.ejecutarTransaccion(con -> {
            List<Linea> actuales = consultarLineas(con, idPersona, idCarrito);
            if (!actuales.equals(revisadas)) {
                throw new IllegalStateException("El contenido o los precios cambiaron. Vuelve al carrito y revisa el pedido.");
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
        if (idPersona <= 0 || idCarrito <= 0 || !carritoDAO.bloquearCarrito(con, idCarrito, idPersona)) {
            throw new SecurityException("Se requiere un carrito de la cuenta online activa.");
        }
        Carrito carrito = carritoDAO.buscarPorId(con, idCarrito);
        if (carrito == null || carrito.estaVacio()) {
            throw new IllegalStateException("El carrito está vacío.");
        }

        List<Linea> lineas = new ArrayList<>();
        for (DetalleCarrito detalle : carrito.getDetalles()) {
            Producto producto = detalle.getProducto();
            if (!producto.puedeVenderse(detalle.getCantidad())) {
                throw new IllegalStateException("Revisa «" + producto.getNombre()
                        + "» en el carrito. La cantidad solicitada ya no está disponible.");
            }
            lineas.add(new Linea(producto.getIdProducto(), producto.getNombre(), detalle.getCantidad(),
                    BigDecimal.valueOf(producto.getPrecioVenta()).setScale(2)));
        }
        lineas.sort(Comparator.comparingInt(Linea::idProducto));
        return List.copyOf(lineas);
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
