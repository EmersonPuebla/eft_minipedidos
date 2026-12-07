package com.minipedidos.consumer;

import com.minipedidos.config.RabbitMQConfig;
import com.minipedidos.service.EventoService;
import com.rabbitmq.client.Channel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Consumidores de las colas EFT de auditoria y notificaciones.
 *
 * Demuestran que las tres colas de RabbitMQ tienen un consumidor real y que
 * cada una puede derivar mensajes a su propia DLQ si el procesamiento falla.
 */
@Component
public class EftColaConsumer {

    private static final Logger log = LoggerFactory.getLogger(EftColaConsumer.class);

    private final EventoService eventos;

    public EftColaConsumer(EventoService eventos) {
        this.eventos = eventos;
    }

    @RabbitListener(queues = {
            RabbitMQConfig.COLA_AUDITORIA,
            RabbitMQConfig.COLA_NOTIFICACIONES
    })
    public void recibir(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String cola = message.getMessageProperties().getConsumerQueue();

        try {
            String cuerpo = new String(message.getBody(), StandardCharsets.UTF_8);
            String resumen = cuerpo.length() > 240 ? cuerpo.substring(0, 240) + "..." : cuerpo;

            if (cuerpo.contains("forzarDlq")) {
                throw new IllegalStateException(
                        "Fallo forzado para demostrar la DLQ de " + cola);
            }

            log.info("EFT cola={} messageId={} cuerpo={}",
                    cola, message.getMessageProperties().getMessageId(), resumen);
            eventos.publicar("EFT_COLA_CONSUMIDA",
                    "Mensaje consumido desde " + cola,
                    EventoService.datos(
                            "cola", cola,
                            "messageId", message.getMessageProperties().getMessageId(),
                            "cuerpo", resumen));

            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("EFT error procesando cola={}: {}", cola, e.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
