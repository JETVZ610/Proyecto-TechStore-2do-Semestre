package bitybyte.excepciones;

public final class OperacionNoAutorizadaException extends SecurityException {
    public OperacionNoAutorizadaException(String mensaje) {
        super(mensaje);
    }
}
