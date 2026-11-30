package com.minipedidos.controller;

import com.minipedidos.model.Pedido;
import com.minipedidos.producer.KafkaPedidoProducer;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Endpoint de laboratorio para publicar un evento directamente en Kafka sin
 * pasar por RabbitMQ. Sirve para demostrar el productor y el consumidor Kafka
 * de forma aislada.
 */
@RestController
@RequestMapping("/api/kafka")
public class KafkaDemoController {

    private final KafkaPedidoProducer producer;

    public KafkaDemoController(KafkaPedidoProducer producer) {
        this.producer = producer;
    }

    @PostMapping("/prueba")
    public ResponseEntity<Map<String, Object>> publicarPrueba(@Valid @RequestBody Pedido pedido) {
        if (pedido.getPedidoId() == null) {
            pedido.setPedidoId(ThreadLocalRandom.current().nextLong(900_000L, 999_999L));
        }
        if (pedido.getEstado() == null) {
            pedido.setEstado("PENDIENTE");
        }
        if (pedido.getMessageId() == null) {
            pedido.setMessageId("kafka-demo-" + pedido.getPedidoId());
        }
        producer.publicarPedido(pedido);

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje", "Evento enviado a Kafka");
        respuesta.put("topico", KafkaPedidoProducer.TOPICO_PEDIDOS);
        respuesta.put("pedidoId", pedido.getPedidoId());
        respuesta.put("messageId", pedido.getMessageId());
        return ResponseEntity.accepted().body(respuesta);
    }
}
