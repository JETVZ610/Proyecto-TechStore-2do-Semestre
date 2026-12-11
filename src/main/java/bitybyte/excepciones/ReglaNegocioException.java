package bitybyte.excepciones;

public class ReglaNegocioException extends IllegalStateException {
    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
