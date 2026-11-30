# MiniPedidos P3 · Guía condensada (Kafka)

> Resumen accionable de las guías Sesión 1–4 + Parte 1/2/3. Sin capturas ni relleno.
> Base: repositorio `p2_minipedidos` (RabbitMQ ya operativo) + módulo Kafka.

---

## 1. Qué se evalúa (P3 · EP5)

| Indicador | Peso | Dónde se cumple |
|---|---:|---|
| Configuración completa del cliente Kafka | 12 | `application.properties` + `docker-compose.yml` |
| Productores y consumidores con DTO sobre 2 tópicos | 12 | `KafkaPedidoProducer`, `KafkaPedidoConsumer` |
| Microservicio administrador de tópicos/configuraciones | 6 | `KafkaAdminController` + `KafkaAdminService` |
| Productores Kafka con DTO y serializers | 14 | eventos JSON tipados |
| Consumidores con `@KafkaListener`, lógica separada | 14 | `KafkaPedidoConsumer` |
| Manejo de errores, logging y reintentos | 12 | reintentos + `pedidos-alertas` |
| Parámetros de administración (retención, cleanup, particiones, réplicas) | 12 | panel + API + scripts |
| Consumer groups y balanceo | 12 | grupo + `concurrency=2` |
| Administración de tópicos y grupos | 6 | endpoints + panel |
| **Total** | **100** | |

**Tópicos:** `pedidos-creados` y `pedidos-alertas`, 3 particiones, retención 7 días, `cleanup.policy=delete`.

---

## 2. Arranque rápido

```bash
# 1. Infraestructura (RabbitMQ + Kafka + Kafka UI)
docker compose up -d
docker compose ps

# 2. Tópicos (idempotente)
./scripts/configurar-kafka.sh

# 3. Aplicación
./mvnw spring-boot:run

# 4. Verificación
./scripts/verificar-kafka.sh
./scripts/enviar-pedidos-kafka.sh
```

| Servicio | URL |
|---|---|
| Panel MiniPedidos (Rabbit) | <http://localhost:8080> |
| Panel administración Kafka | <http://localhost:8080/admin/index.html> |
| Kafka UI | <http://localhost:8081> |
| RabbitMQ Management | <http://localhost:15672> |

Token de laboratorio por defecto: `minipedidos-admin`.
Sobrescribir con `MINIPEDIDOS_ADMIN_TOKEN`.

---

## 3. Configuración Kafka

En `src/main/resources/application.properties`:

```properties
spring.kafka.bootstrap-servers=${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
spring.kafka.producer.key-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.value-serializer=org.apache.kafka.common.serialization.StringSerializer
spring.kafka.producer.acks=all
spring.kafka.producer.retries=10
spring.kafka.producer.properties.enable.idempotence=true
spring.kafka.producer.properties.compression.type=lz4

spring.kafka.consumer.key-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.value-deserializer=org.apache.kafka.common.serialization.StringDeserializer
spring.kafka.consumer.group-id=${KAFKA_GROUP_ID:minipedidos-kafka-consumidores}
spring.kafka.consumer.auto-offset-reset=earliest
spring.kafka.consumer.enable-auto-commit=false
spring.kafka.listener.ack-mode=manual
spring.kafka.listener.concurrency=2
spring.kafka.admin.fail-fast=false
```

El DTO se serializa a JSON con Jackson (`PedidoEvento`) y se envía como `String`; el consumidor lo deserializa y valida. Esto evita problemas de cabeceras de tipo entre versiones de Spring Kafka.

Variables útiles:

| Variable | Default | Uso |
|---|---|---|
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | broker(s) |
| `KAFKA_PARTICIONES` | `3` | particiones de los tópicos base |
| `KAFKA_REPLICAS` | `1` | 1 en P3; 3 en EFT |
| `KAFKA_GROUP_ID` | `minipedidos-kafka-consumidores` | consumer group |
| `MINIPEDIDOS_ADMIN_TOKEN` | `minipedidos-admin` | escrituras del panel |

---

## 4. Productor

`src/main/java/com/minipedidos/producer/KafkaPedidoProducer.java`

- `KafkaTemplate<String,String>` + `ObjectMapper`.
- Clave = `pedidoId` → orden por pedido y reparto entre particiones.
- Eventos:
  - `PEDIDO_CREADO` → `pedidos-creados`
  - `PEDIDO_PROCESADO` → `pedidos-creados`
  - `PEDIDO_REINTENTO` / `PEDIDO_ERROR` → `pedidos-alertas`
- `publicar()` registra topic/partición/offset y emite evento SSE. No propaga errores.

Flujo: `POST /api/pedidos` → RabbitMQ → `KafkaPedidoProducer.publicarPedido()`.

Prueba aislada sin Rabbit:

```bash
curl -s -X POST http://localhost:8080/api/kafka/prueba \
  -H 'Content-Type: application/json' \
  -d '{"cliente":"Ana","producto":"Notebook","cantidad":1}'
```

---

## 5. Consumidor

`src/main/java/com/minipedidos/consumer/KafkaPedidoConsumer.java`

- `@KafkaListener(topics="pedidos-creados", groupId="${spring.kafka.consumer.group-id}", concurrency=2)`.
- `Acknowledgment` manual: confirma solo al procesar o derivar.
- Hasta 3 reintentos con espera creciente.
- Si falla: publica en `pedidos-alertas`, registra el error y confirma el offset (evita mensaje veneno).
- Log contextual: tópico, partición, offset, clave, hilo.
- Idempotencia acotada por `tópico-partición-offset-clave`.

Ver grupo y lag:

```bash
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --describe --group minipedidos-kafka-consumidores
```

`LAG = LOG-END-OFFSET − CURRENT-OFFSET`. Debe tender a 0.

---

## 6. API administradora

Base: `/api/admin/kafka`. Lecturas públicas; escrituras con `X-Admin-Token`.

| Método | Ruta | Uso |
|---|---|---|
| GET | `/estado` | conectividad y nº de tópicos |
| GET | `/topicos` | listar |
| GET | `/topicos/{nombre}` | particiones, líder, réplicas, ISR |
| GET | `/topicos/{nombre}/configuracion` | retención, cleanup, min ISR |
| POST | `/topicos` | crear |
| DELETE | `/topicos/{nombre}` | eliminar |
| PUT | `/topicos/{nombre}/retencion` | `{"dias":3}` |
| PUT | `/topicos/{nombre}/configuracion` | cambios avanzados |
| GET | `/brokers` | nodos y controller |
| GET | `/grupos` | consumer groups |
| GET | `/grupos/{grupo}` | miembros, offsets y lag |

Ejemplos:

```bash
TOKEN=minipedidos-admin

curl -s http://localhost:8080/api/admin/kafka/topicos | python3 -m json.tool

curl -s -X POST http://localhost:8080/api/admin/kafka/topicos \
  -H 'Content-Type: application/json' -H "X-Admin-Token: $TOKEN" \
  -d '{"nombre":"pedidos-prueba","particiones":3,"replicas":1}'

curl -s -X PUT http://localhost:8080/api/admin/kafka/topicos/pedidos-prueba/retencion \
  -H 'Content-Type: application/json' -H "X-Admin-Token: $TOKEN" \
  -d '{"dias":3}'

curl -s http://localhost:8080/api/admin/kafka/grupos/minipedidos-kafka-consumidores \
  | python3 -m json.tool
```

---

## 7. Panel web

`src/main/resources/static/admin/index.html`

Operaciones: listar, consultar particiones/réplicas, configuraciones, crear, retención, eliminar, consumer groups, lag y brokers. Token solo para escrituras; se limpia tras cada operación.

Acceso: `http://localhost:8080/admin/index.html`.

---

## 8. Docker Compose

### P3 (1 broker)

`docker-compose.yml`: RabbitMQ + Kafka 4.1.2 KRaft + Kafka UI.

- Kafka externo: `localhost:9092`
- Kafka interno (UI): `kafka:19092`
- UI: `localhost:8081`

### EFT (clúster)

`docker-compose-eft.yml`: 3 RabbitMQ + 3 ZooKeeper + 3 brokers + UI.

```bash
docker compose -f docker-compose-eft.yml up -d

KAFKA_BOOTSTRAP_SERVERS=localhost:29092 \
KAFKA_REPLICAS=3 \
KAFKA_PARTICIONES=3 \
./mvnw spring-boot:run
```

Los brokers exponen `EXTERNAL` en `29092/29093/29094` y se anuncian como `localhost`, para que la app fuera de Docker vea los tres. La replicación 3 exige `KAFKA_REPLICAS=3`.

---

## 9. Evidencias para la entrega

```bash
# Compilación y pruebas
./mvnw clean verify

# Infraestructura
docker compose ps
docker compose exec kafka /opt/kafka/bin/kafka-topics.sh \
  --bootstrap-server localhost:9092 --describe --topic pedidos-creados

# Configuraciones
docker compose exec kafka /opt/kafka/bin/kafka-configs.sh \
  --bootstrap-server localhost:9092 --entity-type topics \
  --entity-name pedidos-creados --describe

# Consumer group y lag
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 --describe --group minipedidos-kafka-consumidores

# Eventos
docker compose exec kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic pedidos-creados \
  --from-beginning --property print.key=true \
  --property print.partition=true --property print.offset=true \
  --timeout-ms 8000
```

Checklist:

- [ ] `docker compose up -d` deja RabbitMQ, Kafka y Kafka UI arriba.
- [ ] `pedidos-creados` y `pedidos-alertas` con 3 particiones.
- [ ] `POST /api/pedidos` publica en RabbitMQ y Kafka.
- [ ] El consumidor registra tópico, partición, offset e hilo.
- [ ] Los errores llegan a `pedidos-alertas` con log.
- [ ] El panel lista/crea/consulta/elimina tópicos y cambia retención.
- [ ] El panel muestra consumer groups y lag.
- [ ] `./mvnw clean verify` termina en BUILD SUCCESS.
- [ ] `README.md` y esta guía están en el repo.

---

## 10. Errores frecuentes

| Síntoma | Causa / solución |
|---|---|
| `Connection to node -1 could not be established` | Kafka no está arriba o `bootstrap-servers` incorrecto |
| Tópico no aparece | ejecutar `./scripts/configurar-kafka.sh` o crearlo desde el panel |
| `TopicExistsException` | el tópico ya existe; es idempotente, no es error real |
| `403` en el panel | token distinto de `MINIPEDIDOS_ADMIN_TOKEN` |
| `503` en el panel | Kafka caído o `AdminClient` sin conexión |
| Consumer sin mensajes | `auto-offset-reset=earliest` solo aplica si el grupo no tiene offsets |
| Lag alto | menos consumidores que particiones o procesamiento lento |
| Puerto 8081 ocupado | cambiar el mapeo de `kafka-ui` |
| `PRECONDITION_FAILED` en Rabbit | cola existente con otros argumentos; borrar y redeclarar |

---

## 11. EFT: diferencias y pendientes

Ya cubierto por este repo:

- RabbitMQ con DLQ y logs.
- Administrador de colas, exchanges y bindings.
- Productor/consumidor Kafka con DTO, reintentos y tópico de alertas.
- Administrador de tópicos, configuraciones y consumer groups.
- Compose de clúster Kafka (3 ZK + 3 brokers) y clúster RabbitMQ (3 nodos).
- Kafka UI.

Pendiente para la EFT (no incluido en la P3):

- Frontend Angular con login IDaaS y envío del JWT.
- Filtro JWT en el backend.
- Base de datos cloud con entidades/repositorios.
- Defensa en video individual.

Prioridad si queda poco tiempo: IDaaS + filtro JWT + una entidad con repositorio, porque son 6 % + 6 % + 6 % y se ven fácil en la defensa.
