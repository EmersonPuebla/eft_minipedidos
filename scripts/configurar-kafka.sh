#!/usr/bin/env bash
# MiniPedidos - crea los topicos base de Kafka de forma idempotente.
set -euo pipefail

CONTENEDOR="${KAFKA_CONTAINER:-kafka}"
BROKER="${KAFKA_BROKER:-localhost:9092}"
PARTICIONES="${KAFKA_PARTICIONES:-3}"
REPLICAS="${KAFKA_REPLICAS:-1}"
TOPICOS=("pedidos-creados" "pedidos-alertas")
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"

echo "== MiniPedidos · configuración de tópicos Kafka =="

if [ "$(docker inspect -f '{{.State.Running}}' "$CONTENEDOR" 2>/dev/null || true)" != "true" ]; then
    echo "Kafka no está activo. Ejecuta: docker compose up -d"
    exit 1
fi

echo "Esperando al broker..."
for intento in $(seq 1 30); do
    if docker exec "$CONTENEDOR" /opt/kafka/bin/kafka-broker-api-versions.sh \
        --bootstrap-server "$BROKER" >/dev/null 2>&1; then
        break
    fi
    if [ "$intento" -eq 30 ]; then
        echo "ERROR: el broker no respondió."
        exit 1
    fi
    sleep 2
done

for topico in "${TOPICOS[@]}"; do
    if docker exec "$CONTENEDOR" "$KAFKA_TOPICS" \
        --bootstrap-server "$BROKER" --describe --topic "$topico" >/dev/null 2>&1; then
        echo "El tópico $topico ya existe."
    else
        echo "Creando tópico $topico..."
        docker exec "$CONTENEDOR" "$KAFKA_TOPICS" \
            --bootstrap-server "$BROKER" \
            --create --if-not-exists \
            --topic "$topico" \
            --partitions "$PARTICIONES" \
            --replication-factor "$REPLICAS" \
            --config retention.ms=604800000 \
            --config cleanup.policy=delete \
            --config min.insync.replicas=1
    fi
    docker exec "$CONTENEDOR" "$KAFKA_TOPICS" \
        --bootstrap-server "$BROKER" --describe --topic "$topico"
done

echo "Configuración finalizada."
