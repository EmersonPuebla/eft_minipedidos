#!/usr/bin/env bash
# MiniPedidos - evidencias de Kafka: tópicos, particiones, réplicas, configs y lag.
set -euo pipefail

CONTENEDOR="${KAFKA_CONTAINER:-kafka}"
BROKER="${KAFKA_BROKER:-localhost:9092}"
GRUPO="${KAFKA_GROUP_ID:-minipedidos-kafka-consumidores}"
TOPICOS=("pedidos-creados" "pedidos-alertas")
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"
KAFKA_CONFIGS="/opt/kafka/bin/kafka-configs.sh"
KAFKA_GROUPS="/opt/kafka/bin/kafka-consumer-groups.sh"

errores=0

echo "== MiniPedidos · verificación de Kafka =="

if [ "$(docker inspect -f '{{.State.Running}}' "$CONTENEDOR" 2>/dev/null || true)" != "true" ]; then
    echo "ERROR: Kafka no está activo."
    exit 1
fi

echo
echo "-- Tópicos --"
docker exec "$CONTENEDOR" "$KAFKA_TOPICS" --bootstrap-server "$BROKER" --list

for topico in "${TOPICOS[@]}"; do
    echo
    echo "-- $topico --"
    if ! docker exec "$CONTENEDOR" "$KAFKA_TOPICS" \
        --bootstrap-server "$BROKER" --describe --topic "$topico"; then
        echo "ERROR: falta el tópico $topico"
        errores=$((errores + 1))
        continue
    fi
    docker exec "$CONTENEDOR" "$KAFKA_CONFIGS" \
        --bootstrap-server "$BROKER" \
        --entity-type topics --entity-name "$topico" --describe
done

echo
echo "-- Consumer group $GRUPO --"
if ! docker exec "$CONTENEDOR" "$KAFKA_GROUPS" \
    --bootstrap-server "$BROKER" --describe --group "$GRUPO"; then
    echo "AVISO: el grupo aún no tiene offsets confirmados."
fi

echo
if [ "$errores" -eq 0 ]; then
    echo "RESULTADO: verificación satisfactoria."
else
    echo "RESULTADO: $errores error(es) detectado(s)."
    exit 1
fi
