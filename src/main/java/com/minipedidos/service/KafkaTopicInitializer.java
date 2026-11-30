package com.minipedidos.service;

import com.minipedidos.producer.KafkaPedidoProducer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Declara los topicos base al iniciar la aplicacion de forma idempotente.
 * Si Kafka aun no esta disponible, la aplicacion sigue funcionando y el
 * operador puede reintentar creando los topicos desde el panel.
 */
@Component
public class KafkaTopicInitializer {

    private static final Logger log = LoggerFactory.getLogger(KafkaTopicInitializer.class);

    private final KafkaAdminService admin;
    private final boolean habilitado;
    private final int particiones;
    private final short replicas;

    public KafkaTopicInitializer(
            KafkaAdminService admin,
            @Value("${demo.kafka.iniciar-topicos:true}") boolean habilitado,
            @Value("${demo.kafka.particiones:3}") int particiones,
            @Value("${demo.kafka.replicas:1}") short replicas) {

        this.admin = admin;
        this.habilitado = habilitado;
        this.particiones = particiones;
        this.replicas = replicas;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void inicializar() {
        if (!habilitado) {
            log.info("Creacion automatica de topicos Kafka deshabilitada");
            return;
        }
        try {
            boolean creado = admin.crearTopicoSiNoExiste(
                    KafkaPedidoProducer.TOPICO_PEDIDOS, particiones, replicas);
            log.info("Topico {} {}", KafkaPedidoProducer.TOPICO_PEDIDOS,
                    creado ? "creado" : "ya existia");

            creado = admin.crearTopicoSiNoExiste(
                    KafkaPedidoProducer.TOPICO_ALERTAS, particiones, replicas);
            log.info("Topico {} {}", KafkaPedidoProducer.TOPICO_ALERTAS,
                    creado ? "creado" : "ya existia");
        } catch (Exception e) {
            log.warn("No se pudieron declarar los topicos Kafka ({}). "
                            + "La aplicacion continua; revisa el broker y usa el panel.",
                    e.getMessage());
        }
    }
}
