package com.minipedidos.producer;

import com.minipedidos.dto.PedidoEvento;
import com.minipedidos.model.Pedido;
import com.minipedidos.service.EventoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

/**
 * Productor Kafka de MiniPedidos.
 *
 * El DTO {@link PedidoEvento} se serializa como JSON y se envia con la clave
 * {@code pedidoId}; asi todos los eventos de un mismo pedido conservan el
 * orden dentro de una particion.
 */
@Service
public class KafkaPedidoProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaPedidoProducer.class);

    public static final String TOPICO_PEDIDOS = "pedidos-creados";
    public static final String TOPICO_ALERTAS = "pedidos-alertas";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final EventoService eventos;

    public KafkaPedidoProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            EventoService eventos) {

        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.eventos = eventos;
    }

    public void publicarPedido(Pedido pedido) {
        publicar(TOPICO_PEDIDOS,
                PedidoEvento.desde(pedido, PedidoEvento.CREADO, "API", null));
    }

    public void publicarProcesado(Pedido pedido) {
        publicar(TOPICO_PEDIDOS,
                PedidoEvento.desde(pedido, PedidoEvento.PROCESADO, "RABBITMQ", null));
    }

    public void publicarReintento(Pedido pedido, String motivo) {
        publicar(TOPICO_ALERTAS,
                PedidoEvento.desde(pedido, PedidoEvento.REINTENTO, "RABBITMQ", motivo));
    }

    public void publicarAlerta(Pedido pedido, String motivo) {
        publicar(TOPICO_ALERTAS,
                PedidoEvento.desde(pedido, PedidoEvento.ERROR, "RABBITMQ", motivo));
    }

    /**
     * Publica un evento ya construido. No propaga la excepcion: una caida de
     * Kafka no debe romper el flujo principal de RabbitMQ ni la API.
     */
    public void publicar(String topico, PedidoEvento evento) {
        try {
            String json = objectMapper.writeValueAsString(evento);
            String clave = evento.pedidoId() == null
                    ? evento.messageId()
                    : String.valueOf(evento.pedidoId());

            kafkaTemplate.send(topico, clave, json)
                    .whenComplete((resultado, error) -> {
                        if (error != null) {
                            log.error("No se pudo publicar en Kafka topico={} pedido={}: {}",
                                    topico, evento.pedidoId(), error.getMessage());
                            eventos.publicar("KAFKA_ERROR",
                                    "Fallo al publicar en " + topico
                                            + " para el pedido #" + evento.pedidoId(),
                                    EventoService.datos(
                                            "topico", topico,
                                            "pedidoId", evento.pedidoId(),
                                            "error", error.getMessage()));
                            return;
                        }

                        var metadata = resultado.getRecordMetadata();
                        log.info("Kafka OK topico={} particion={} offset={} pedido={}",
                                metadata.topic(), metadata.partition(),
                                metadata.offset(), evento.pedidoId());

                        eventos.publicar("KAFKA_PUBLICADO",
                                "Evento " + evento.tipoEvento() + " del pedido #"
                                        + evento.pedidoId() + " publicado en " + topico,
                                EventoService.datos(
                                        "topico", topico,
                                        "pedidoId", evento.pedidoId(),
                                        "tipoEvento", evento.tipoEvento(),
                                        "particion", metadata.partition(),
                                        "offset", metadata.offset(),
                                        "clave", clave));
                    });
        } catch (Exception e) {
            log.error("No se pudo serializar el evento Kafka del pedido {}: {}",
                    evento.pedidoId(), e.getMessage());
            eventos.publicar("KAFKA_ERROR",
                    "No se pudo serializar el evento del pedido #" + evento.pedidoId(),
                    EventoService.datos(
                            "topico", topico,
                            "pedidoId", evento.pedidoId(),
                            "error", e.getMessage()));
        }
    }
}
