package com.minipedidos.controller;

import com.minipedidos.config.RabbitMQConfig;
import com.minipedidos.dto.LoteRequest;
import com.minipedidos.model.Pedido;
import com.minipedidos.service.PedidoService;
import jakarta.validation.Valid;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    private final PedidoService pedidoService;
    private final RabbitTemplate rabbitTemplate;

    public DemoController(PedidoService pedidoService, RabbitTemplate rabbitTemplate) {
        this.pedidoService = pedidoService;
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostMapping("/dlq/auditoria")
    public ResponseEntity<Map<String, Object>> dlqAuditoria() {
        return forzarDlq(RabbitMQConfig.ROUTING_AUDITORIA_DEMO, "auditoria");
    }

    @PostMapping("/dlq/notificaciones")
    public ResponseEntity<Map<String, Object>> dlqNotificaciones() {
        return forzarDlq(RabbitMQConfig.ROUTING_NOTIFICACIONES, "notificaciones");
    }

    private ResponseEntity<Map<String, Object>> forzarDlq(String routingKey, String origen) {
        rabbitTemplate.convertAndSend(
                RabbitMQConfig.EXCHANGE_TOPIC,
                routingKey,
                Map.of(
                        "forzarDlq", true,
                        "origen", origen,
                        "fecha", System.currentTimeMillis()
                )
        );

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje", "Mensaje de prueba enviado a la DLQ de " + origen
                + ". Revisa la cola pedidos." + origen + ".dlq.");
        respuesta.put("exchange", RabbitMQConfig.EXCHANGE_TOPIC);
        respuesta.put("routingKey", routingKey);
        respuesta.put("dlq", "pedidos." + origen + ".dlq");
        return ResponseEntity.accepted().body(respuesta);
    }

    @PostMapping("/lote")
    public ResponseEntity<Map<String, Object>> lote(
            @Valid @RequestBody LoteRequest request) {

        List<Pedido> pedidos = pedidoService.crearLote(request.cantidad());

        Map<String, Object> respuesta = new LinkedHashMap<>();
        respuesta.put("mensaje", "Se enviaron " + pedidos.size()
                + " pedidos. Observa el reparto entre consumidores.");
        respuesta.put("cantidad", pedidos.size());
        respuesta.put("pedidos", pedidos);
        return ResponseEntity.accepted().body(respuesta);
    }
}
