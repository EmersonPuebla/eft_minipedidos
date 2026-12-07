# MiniPedidos EFT

Este repositorio parte de la base de **P3 MiniPedidos** y agrega los componentes de la Evaluación Final Transversal:

- frontend Angular con login OIDC;
- backend Spring Boot con validación JWT de Keycloak;
- PostgreSQL;
- clúster RabbitMQ de 3 nodos;
- Kafka KRaft de 3 brokers + Kafka UI;
- 3 colas funcionales, cada una con su DLQ;
- exchange `direct` y exchange `topic`;
- panel Rabbit/Kafka heredado de P3.

## Arquitectura

```text
Angular (Keycloak login)
        |
        v
Spring Boot :8080/:8082
   |          |           |
   v          v           v
RabbitMQ   Kafka KRaft   PostgreSQL
3 nodos    3 brokers     pedidos
```

## Topología RabbitMQ

| Cola | DLQ | Exchange | Routing key |
|---|---|---|---|
| `pedidos.cola` | `pedidos.dlq` | `pedidos.exchange` (direct) | `pedidos.nuevo` |
| `pedidos.auditoria` | `pedidos.auditoria.dlq` | `pedidos.topic` (topic) | `pedido.#` |
| `pedidos.notificaciones` | `pedidos.notificaciones.dlq` | `pedidos.topic` (topic) | `pedido.error` |

La cola principal conserva ACK/NACK, reintentos con TTL y DLQ. Las colas de auditoría y notificaciones tienen consumidores propios y su DLX/DLQ configurados.

## Topología Kafka

- Cluster KRaft con 3 nodos combinados broker+controller.
- Tópicos `pedidos-creados` y `pedidos-alertas`.
- 3 particiones y 3 réplicas por tópico.
- Kafka UI en el puerto `8081`.
- Panel Kafka con líderes, réplicas, ISR, lag, failover real y pausa de consumidores.

## Levantar la infraestructura

```bash
docker compose -f docker-compose-eft.yml up -d
```

Servicios:

| Servicio | URL local |
|---|---|
| PostgreSQL | `localhost:5432` |
| Keycloak | `http://localhost:8180` |
| Kafka UI | `http://localhost:8081` |
| RabbitMQ Management | `http://localhost:15672` |

Credenciales de laboratorio:

```text
RabbitMQ: minipedidos / minipedidos
Keycloak: keycloak-admin / keycloak-admin
Usuario de aplicación: admin / admin
```

## Backend

```bash
DB_URL=jdbc:postgresql://localhost:5432/minipedidos \
DB_USER=minipedidos \
DB_PASSWORD=minipedidos \
RABBITMQ_USER=minipedidos \
RABBITMQ_PASSWORD=minipedidos \
KAFKA_BOOTSTRAP_SERVERS=localhost:29092,localhost:29093,localhost:29094 \
KAFKA_REPLICAS=3 \
./mvnw spring-boot:run
```

Pruebas:

```bash
./mvnw clean verify
```

## Frontend Angular

```bash
cd frontend
pnpm install
pnpm build
```

El frontend usa Keycloak en el mismo host, puerto `8180`. La URL se puede sobreescribir con:

```html
<script>
  window.__KEYCLOAK_URL__ = 'https://keycloak.example.com';
</script>
```

## API Manager / AWS API Gateway

El template `infra/api-gateway-httpapi.yml` crea un HTTP API con:

- integración HTTP al backend;
- JWT Authorizer contra Keycloak;
- ruta `ANY /api/{proxy+}`;
- CORS;
- stage `prod`.

Uso:

```bash
BACKEND_URL="https://backend.example.com" \
KEYCLOAK_ISSUER="https://keycloak.example.com/realms/minipedidos" \
FRONTEND_ORIGIN="https://frontend.example.com" \
./scripts/crear-api-gateway.sh
```

Luego se cambia la URL base del frontend por la salida `ApiUrl` del stack.

## URLs de demo temporal

Las URLs de Cloudflare Tunnel cambian al reiniciar el túnel. Para la demo:

```text
Frontend:  https://currency-finance-downtown-wyoming.trycloudflare.com
Keycloak:  https://remarkable-dolls-breakdown-cluster.trycloudflare.com
```

Si se reinicia el túnel, actualizar:

1. `window.__KEYCLOAK_URL__` en el `index.html` desplegado.
2. El issuer/JWKS del backend.
3. `redirectUris` y `webOrigins` del cliente Keycloak.
