#!/usr/bin/env bash
# MiniPedidos - publica pedidos por la API y lee los eventos generados en Kafka.
set -euo pipefail

URL="${MINIPEDIDOS_URL:-http://localhost:8080}"
CONTENEDOR="${KAFKA_CONTAINER:-kafka}"
BROKER="${KAFKA_BROKER:-localhost:9092}"

echo "== MiniPedidos · productor REST -> Kafka =="

for datos in \
    '{"cliente":"Ana","producto":"Notebook","cantidad":2}' \
    '{"cliente":"Pedro","producto":"Mouse","cantidad":3}' \
    '{"cliente":"Maria","producto":"Teclado","cantidad":1}'; do
    echo "POST $datos"
    curl -fsS -X POST "$URL/api/pedidos" \
        -H "Content-Type: application/json" \
        -d "$datos"
    echo
done

echo
echo "-- Eventos en pedidos-creados --"
docker exec "$CONTENEDOR" /opt/kafka/bin/kafka-console-consumer.sh \
    --bootstrap-server "$BROKER" \
    --topic pedidos-creados \
    --from-beginning \
    --property print.key=true \
    --property print.partition=true \
    --property print.offset=true \
    --timeout-ms 8000 || true

echo
echo "Prueba finalizada."
