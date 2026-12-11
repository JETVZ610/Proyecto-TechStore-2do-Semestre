package bitybyte.excepciones;

public final class StockInsuficienteException extends ProductoNoDisponibleException {
    public StockInsuficienteException(String mensaje) {
        super(mensaje);
    }
}
