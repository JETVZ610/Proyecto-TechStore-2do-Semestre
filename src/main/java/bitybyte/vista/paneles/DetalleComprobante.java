package bitybyte.vista.paneles;

import bitybyte.DAO.VentaDAO.Comprobante;
import bitybyte.DAO.VentaDAO.Linea;
import bitybyte.DAO.VentaDAO.VentaHistorica;
import bitybyte.modelo.ventas.TasaIVA.Importes;

import java.time.format.DateTimeFormatter;

final class DetalleComprobante {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DetalleComprobante() {}

    static String formatear(VentaHistorica venta) {
        Comprobante comprobante = venta.comprobante();
        StringBuilder texto = new StringBuilder()
                .append("Factura #").append(comprobante.factura()).append(" · Venta #").append(comprobante.venta())
                .append("\nEmitida: ").append(comprobante.fecha().format(FECHA))
                .append("\nModalidad: ").append(venta.esPedido() ? "Pedido online" : "Compra presencial");
        if (venta.esPedido()) {
            texto.append("\nEstado del pedido: ").append(venta.estadoPedido())
                    .append("\nDirección de entrega: ").append(venta.entrega().formatearDireccion());
        }

        texto.append("\nPago: ").append(comprobante.metodo()).append(" · ").append(venta.estadoPago())
                .append("\nMonto cobrado: $").append(comprobante.cobrado().toPlainString());
        if (venta.fechaReembolso() != null) {
            texto.append("\nFecha de reembolso: ").append(venta.fechaReembolso().format(FECHA));
        }

        texto.append("\n\nProductos\n");
        for (Linea linea : comprobante.lineas()) {
            texto.append("#").append(linea.idProducto()).append(" ").append(linea.producto())
                    .append(" · ").append(linea.cantidad()).append(" × $").append(linea.precio().toPlainString())
                    .append(" = $").append(linea.subtotal().toPlainString()).append("\n");
        }
        Importes importes = comprobante.importes();
        texto.append("\nSubtotal: $").append(importes.subtotal().toPlainString())
                .append("\nIVA (").append(comprobante.porcentaje().toPlainString()).append("%): $")
                .append(importes.iva().toPlainString()).append("\nTotal factura: $")
                .append(importes.total().toPlainString());
        return texto.toString();
    }
}
