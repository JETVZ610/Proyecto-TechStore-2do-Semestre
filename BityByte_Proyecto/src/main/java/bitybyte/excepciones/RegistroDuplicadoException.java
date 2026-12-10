package bitybyte.excepciones;

public final class RegistroDuplicadoException extends IllegalArgumentException {
    public RegistroDuplicadoException(String mensaje) {
        super(mensaje);
    }

    public RegistroDuplicadoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
