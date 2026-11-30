package com.minipedidos.dto;

import com.minipedidos.model.Pedido;

import java.util.UUID;

/**
 * DTO tipado que viaja por los topicos Kafka.
 *
 * Se mantiene separado de {@link Pedido} para no acoplar el contrato de
 * mensajeria al modelo interno de RabbitMQ. El campo {@code tipoEvento}
 * permite distinguir un pedido creado, procesado, en reintento o fallido.
 */
public record PedidoEvento(
        Long pedidoId,
        String messageId,
        String cliente,
        String producto,
        Integer cantidad,
        String estado,
        String tipoEvento,
        String origen,
        String detalle,
        Long fecha
) {

    public static final String CREADO = "PEDIDO_CREADO";
    public static final String PROCESADO = "PEDIDO_PROCESADO";
    public static final String ERROR = "PEDIDO_ERROR";
    public static final String REINTENTO = "PEDIDO_REINTENTO";

    public static PedidoEvento desde(
            Pedido pedido,
            String tipoEvento,
            String origen,
            String detalle) {

        String messageId = pedido.getMessageId();
        if (messageId == null || messageId.isBlank()) {
            messageId = "evento-" + UUID.randomUUID();
        }

        return new PedidoEvento(
                pedido.getPedidoId(),
                messageId,
                pedido.getCliente(),
                pedido.getProducto(),
                pedido.getCantidad(),
                pedido.getEstado(),
                tipoEvento,
                origen,
                detalle,
                System.currentTimeMillis()
        );
    }

    /** Validacion de contrato minimo; se usa en el consumidor. */
    public void validar() {
        if (pedidoId == null) {
            throw new IllegalArgumentException("El pedidoId es obligatorio");
        }
        if (cliente == null || cliente.isBlank()) {
            throw new IllegalArgumentException("El cliente es obligatorio");
        }
        if (producto == null || producto.isBlank()) {
            throw new IllegalArgumentException("El producto es obligatorio");
        }
        if (cantidad == null || cantidad < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
        if (tipoEvento == null || tipoEvento.isBlank()) {
            throw new IllegalArgumentException("El tipoEvento es obligatorio");
        }
    }
}
