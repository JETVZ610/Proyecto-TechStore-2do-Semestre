package bitybyte.excepciones;

public class ProductoNoDisponibleException extends ReglaNegocioException {
    public ProductoNoDisponibleException(String mensaje) {
        super(mensaje);
    }
}
