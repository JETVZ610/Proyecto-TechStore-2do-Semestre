package bitybyte.enums;

public enum EstadoPedido {
    EMPAQUETANDOSE("Empaquetándose"),
    EN_CAMINO("En camino"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    EstadoPedido(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoPedido desdeEtiqueta(String etiqueta) {
        for (EstadoPedido estado : values()) {
            if (estado.etiqueta.equalsIgnoreCase(etiqueta)) {
                return estado;
            }
        }
        throw new IllegalArgumentException("Estado de pedido desconocido.");
    }

    public EstadoPedido siguienteEntrega() {
        return switch (this) {
            case EMPAQUETANDOSE -> EN_CAMINO;
            case EN_CAMINO -> ENTREGADO;
            case ENTREGADO, CANCELADO -> null;
        };
    }
}
