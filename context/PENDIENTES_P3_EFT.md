# Pendientes P3 y EFT · MiniPedidos

> Estado al 30-11-2026. Marca `[x]` hecho, `[ ]` pendiente, `[~]` hecho pero sin probar en Docker.
> Decisión de frontend: **Angular moderno (standalone, v17+)**. AngularJS 1.x está EOL desde 2022;
> si “1.1” era literal, no conviene usarlo en una entrega evaluada.

---

## 0. Resumen ejecutivo

| Entrega | Estado | Riesgo principal |
|---|---|---|
| **P3 (EP5)** | Código completo; falta ejecutar con Docker/Kafka y generar evidencias | Que no se alcance a probar el flujo real |
| **EFT** | Backend + Angular + Keycloak + PostgreSQL implementados; falta probar todo junto y grabar la defensa | Tiempo de integración y video |

**Estrategia 2x1:** el mismo backend sirve para P3 y EFT. La P3 se entrega ya. La EFT agrega Angular + login IDaaS + BD cloud sobre ese backend, sin rehacer Rabbit ni Kafka.

---

## 1. P3 · Qué falta

### 1.1 Código (prácticamente listo)

- [x] Cliente Kafka configurado (`bootstrap-servers`, serializers, `acks=all`, idempotencia, grupo, ACK manual).
- [x] Tópicos `pedidos-creados` y `pedidos-alertas` con 3 particiones.
- [x] Productor con DTO `PedidoEvento` y clave `pedidoId`.
- [x] Consumidor `@KafkaListener` con `concurrency=2`, validación, reintentos y derivación de errores.
- [x] API administradora: crear/listar/eliminar tópicos, configuraciones, retención, brokers y consumer groups con lag.
- [x] Panel Angular-less (HTML/JS) en `/admin/index.html`.
- [x] Docker Compose con RabbitMQ + Kafka 4.1.2 + Kafka UI.
- [x] Scripts `configurar-kafka.sh`, `verificar-kafka.sh`, `enviar-pedidos-kafka.sh`.
- [x] Tests: `./mvnw clean verify` → 38 tests, BUILD SUCCESS.
- [x] Guía condensada: `context/p3/material/GUIA_P3.md`.

### 1.2 Evidencias y entrega (lo que falta de verdad)

- [ ] Levantar `docker compose up -d` en tu máquina/Codespaces y confirmar Rabbit + Kafka + UI.
- [ ] Ejecutar `./scripts/configurar-kafka.sh` y `./scripts/verificar-kafka.sh`.
- [ ] Enviar pedidos con `./scripts/enviar-pedidos-kafka.sh` y capturar:
  - [ ] evento en `pedidos-creados` con partición y offset;
  - [ ] log del consumidor con hilo `#0-0` / `#0-1`;
  - [ ] `consumer-groups.sh --describe` con LAG 0;
  - [ ] una alerta en `pedidos-alertas` (pedido con cliente `error` o `timeout`).
- [ ] Probar el panel `/admin/index.html`: listar, crear `pedidos-prueba`, consultar, cambiar retención a 3 días, eliminar.
- [ ] `./mvnw clean verify` una última vez.
- [ ] Commit y push del backend (sin `target/`, sin `data/`).
- [ ] Subir enlace del repo a AVA/correo.
- [ ] Opcional: capturas del panel y de Kafka UI para la presentación.

### 1.3 Mejora opcional (si sobra tiempo, no bloquea)

- [ ] Cambiar `StringSerializer` por `JsonSerializer`/`JsonDeserializer` tipados.
  - Hoy el DTO se serializa a JSON con Jackson y viaja como `String`; es válido y evita problemas de cabeceras de tipo.
  - Si el docente exige explícitamente “serializer JSON”, es un cambio de propiedades + pruebas.

### 1.4 Checklist de entrega P3

- [ ] `docker compose up -d` funcional.
- [ ] Tópicos y particiones visibles.
- [ ] Productor y consumidor funcionando end-to-end.
- [ ] Admin de tópicos/configuraciones funcionando.
- [ ] Consumer group y lag visibles.
- [ ] Manejo de errores y logs demostrable.
- [ ] README + guía en el repo.
- [ ] Repo público y enlace enviado.

---

## 2. EFT · Qué falta

### 2.1 Ya cubierto

- [x] RabbitMQ: productor, consumidor, DLQ, logs de no entregados.
- [x] Administrador RabbitMQ: colas, exchanges y bindings.
- [x] Kafka: productor, consumidor, DTO, reintentos y tópico de alertas.
- [x] Administrador Kafka: tópicos, configuraciones, retención y consumer groups.
- [x] `docker-compose-eft.yml` con 3 RabbitMQ + 3 ZooKeeper + 3 brokers + Kafka UI.
  - [~] No probado en Docker en este entorno.
- [x] API REST y panel web funcional (vanilla).
- [x] Frontend Angular en `frontend/` con login Keycloak, panel de pedidos y admin Kafka.
- [x] Backend como resource server JWT (`SecurityConfig`, mapeo `realm_access.roles`).
- [x] Keycloak + PostgreSQL en `docker-compose-eft.yml` y realm importable.
- [x] Entidad, repositorio y CRUD PostgreSQL (`/api/db/pedidos`).
- [x] Tests y build (`38` tests y `pnpm build` OK).

### 2.2 Brechas contra la rúbrica EFT

| Indicador EFT | Peso | Estado | Acción |
|---|---:|---|---|
| Backend completo y sin errores | 11 % | [x] | Mantener `clean verify` |
| Frontend completo y sin errores | 9 % | [x] | `pnpm build` OK; probar navegador |
| Frontend con login IDaaS | 6 % | [x] | Probar Keycloak en Docker |
| Backend valida JWT | 6 % | [x] | Probar token real de Keycloak |
| BD cloud con entidades/repositorios/CRUD | 6 % | [x] | Local listo; cambiar `DB_URL` a Neon |
| Clúster RabbitMQ | 8 % | [~] | Probar `docker-compose-eft.yml` |
| Microservicios → colas Rabbit | 12 % | [x] | Ya funciona |
| DLQ + logs | 6 % | [x] | Ya funciona |
| Admin RabbitMQ | 6 % | [x] | Ya funciona |
| Kafka 3 ZK + 3 brokers | 15 % | [~] | Probar compose EFT |
| Microservicios → tópicos Kafka | 10 % | [x] | Ya funciona |
| Admin Kafka | 5 % | [x] | Ya funciona |
| **Defensa individual (video)** | **80 % del total EFT** | [ ] | Guion + grabación |

**Pendiente real EFT:** levantar el compose completo, probar login + escrituras con JWT, verificar el CRUD contra PostgreSQL, decidir si se hace el split de microservicios y grabar el video.

### 2.3 Brecha estructural: “varios microservicios”

Hoy es un **monolito modular** Spring Boot. La rúbrica menciona “varios microservicios”. Opciones:

1. **Documentar el monolito modular** como decisión consciente (paquetes `pedidos`, `kafka`, `admin`, `rabbit`) y demostrar que los componentes están desacoplados. Riesgo: el docente puede descontar.
2. **Split mínimo real** (recomendado si hay 2–3 horas):
   - `pedidos-service`: API de pedidos + productor/consumidor Rabbit + productor/consumidor Kafka.
   - `admin-service`: administración Rabbit + Kafka y panel.
   - Comunicación por REST o por el mismo broker.
   - Ambos con el mismo `docker-compose-eft.yml`.
3. **Split solo de despliegue**: dos `@SpringBootApplication` que comparten librería común. Menos trabajo, pero más riesgo de configuración.

**Decisión sugerida:** opción 2 solo si el resto está listo; si no, opción 1 documentada y priorizar Angular/IDaaS/BD, que suman 27 %.

---

## 3. Plan Angular KISS (frontend EFT)

> **Estado: implementado** en `frontend/` (Angular 22 standalone). Falta probarlo en navegador con Keycloak levantado.

### 3.1 Decisión

- **Angular moderno standalone** (v17+), sin NgModules, sin NgRx, sin librería UI.
- Dos vistas:
  1. `/login` → botón “Ingresar con IDaaS”.
  2. `/panel` → el panel actual (pedidos, ACK/NACK, DLQ, métricas, Kafka admin).
- Se reutiliza **toda la API REST y SSE existente**. No se reescribe el backend.
- El panel vanilla actual queda en `/` como respaldo y para la demo de P3.

### 3.2 Estructura propuesta

```text
frontend/
├── src/app/
│   ├── app.config.ts          # provideHttpClient, interceptor, router
│   ├── app.routes.ts          # /login, /panel, /admin
│   ├── auth/
│   │   ├── auth.service.ts    # keycloak-js: login, logout, token
│   │   ├── auth.guard.ts      # protege /panel y /admin
│   │   └── auth.interceptor.ts # Authorization: Bearer <token>
│   ├── servicios/
│   │   ├── pedidos.service.ts # /api/pedidos, /api/eventos
│   │   └── kafka.service.ts   # /api/admin/kafka
│   └── vistas/
│       ├── login/
│       ├── panel/
│       └── admin-kafka/
└── proxy.conf.json            # /api → http://localhost:8080
```

### 3.3 Login IDaaS con Keycloak (la opción más KISS)

**Infra:** agregar Keycloak al compose EFT.

```yaml
keycloak:
  image: quay.io/keycloak/keycloak:26.0
  command: start-dev --import-realm
  environment:
    KEYCLOAK_ADMIN: admin
    KEYCLOAK_ADMIN_PASSWORD: admin
  ports:
    - "8180:8080"
  volumes:
    - ./keycloak/realm-minipedidos.json:/opt/keycloak/data/import/realm-minipedidos.json
```

Realm `minipedidos`, cliente público `minipedidos-frontend` con:
- Standard flow habilitado.
- Valid redirect URIs: `http://localhost:4200/*`.
- Web origins: `http://localhost:4200`.
- Usuario de prueba `estudiante` / `estudiante`.

**Frontend:**

```bash
npm i keycloak-js
```

```ts
// auth.service.ts (esqueleto)
import Keycloak from 'keycloak-js';

const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'minipedidos',
  clientId: 'minipedidos-frontend'
});

export class AuthService {
  async init() {
    await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256' });
  }
  token() { return keycloak.token; }
  login() { return keycloak.login(); }
  logout() { return keycloak.logout(); }
}
```

**Interceptor:**

```ts
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const token = inject(AuthService).token();
  const cloned = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;
  return next(cloned);
};
```

### 3.4 Backend valida JWT (sin escribir un filtro a mano)

Agregar:

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
```

`application.properties`:

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8180/realms/minipedidos
```

`SecurityConfig` mínimo:

```java
http
  .csrf(csrf -> csrf.disable())                 // API + Bearer
  .cors(Customizer.withDefaults())
  .authorizeHttpRequests(auth -> auth
      .requestMatchers("/", "/admin/**", "/api/admin/kafka/**").hasRole("ADMIN")
      .requestMatchers("/api/**").authenticated()
      .anyRequest().permitAll())
  .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));
```

Esto cumple “filtro que valida el JWT”: Spring Security lo implementa con `BearerTokenAuthenticationFilter` + `JwtAuthenticationConverter`. En la defensa se explica así.

**CORS** (solo desarrollo):

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration c = new CorsConfiguration();
    c.setAllowedOrigins(List.of("http://localhost:4200"));
    c.setAllowedMethods(List.of("GET","POST","PUT","DELETE","OPTIONS"));
    c.setAllowedHeaders(List.of("*"));
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", c);
    return source;
}
```

### 3.5 Migración del panel actual (sin reescribir todo)

1. Crear Angular y las 2 rutas.
2. Copiar el HTML del panel actual dentro de `panel.component.html`, limpiando `<html>/<body>`.
3. Copiar la lógica `fetch` a `PedidosService` con `HttpClient`.
4. Reemplazar `EventSource('/api/eventos/stream')` por un método que actualice un signal/estado.
5. Copiar el panel Kafka a `admin-kafka.component` y su servicio.
6. Dejar el panel vanilla en `/` para no perder la demo si algo falla.

### 3.6 Entrega

- Repo separado `minipedidos-frontend` (Angular).
- Repo backend actual.
- `README` con: `npm install`, `npm start`, URL de Keycloak y usuario de prueba.
- Build: `npm run build` sin errores.

---

## 4. Plan BD cloud KISS (Neon Postgres)

> **Estado: implementado** con PostgreSQL local en `docker-compose-eft.yml` y variables `DB_URL`/`DB_USER`/`DB_PASSWORD` para apuntar a Neon.

1. Crear proyecto gratis en [Neon](https://neon.tech) o Supabase.
2. Copiar la cadena `jdbc:postgresql://...`.
3. Agregar dependencias:
   - `spring-boot-starter-data-jpa`
   - `org.postgresql:postgresql`
4. Configurar:

```properties
spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/minipedidos}
spring.datasource.username=${DB_USER:minipedidos}
spring.datasource.password=${DB_PASSWORD:minipedidos}
spring.jpa.hibernate.ddl-auto=update
```

5. Crear:
   - `PedidoEntity` (`@Entity`, `@Id pedidoId`).
   - `PedidoRepository extends JpaRepository<PedidoEntity, Long>`.
   - Adaptador `PedidoStoreJpa` que implemente la misma interfaz/API que `PedidoStore` para no tocar `PedidoService`, `PedidoConsumer` ni los controladores.
6. Endpoints CRUD:
   - `GET /api/pedidos` (ya existe) → lee de BD.
   - `GET /api/pedidos/{id}` (ya existe) → lee de BD.
   - `POST /api/pedidos` (ya existe) → guarda en BD.
   - `DELETE /api/pedidos/{id}` → nuevo, para demostrar CRUD completo.
7. Evidencia: captura de tabla en Neon + `curl` de alta/consulta/baja.
8. Si no hay tiempo: usar H2 en modo archivo y declarar “BD cloud” como pendiente; **no inventar** que es cloud.

**Atajo:** mantener `PedidoStore` como fachada y cambiar solo su implementación interna. Así la migración es de una clase, no de todo el flujo.

---

## 5. Orden de ejecución recomendado

### Hoy (P3, 1–2 h)

1. `docker compose up -d`.
2. `./scripts/configurar-kafka.sh`.
3. `./mvnw spring-boot:run`.
4. Probar panel + scripts + capturas.
5. `./mvnw clean verify`.
6. Commit/push y enviar P3.

### Mañana (EFT, orden por peso/tiempo)

1. **Probar `docker-compose-eft.yml`** (15 % + 8 %). Si falla, volver al compose P3 y documentar.
2. **Keycloak + Angular login + JWT backend** (9 % + 6 % + 6 % = 21 %). Es el bloque más rentable.
3. **BD cloud** (6 %): Neon + JPA + `PedidoStoreJpa`.
4. **Panel Angular** (9 %): migrar vistas.
5. **Split de microservicios** solo si queda tiempo.
6. **Video de defensa** (80 % de la EFT): guion de 5–8 min mostrando Rabbit, DLQ, Kafka, admin, Angular, login y BD.

---

## 6. Guion sugerido para el video EFT

1. Arquitectura: Angular → Spring Boot → RabbitMQ/Kafka/Postgres.
2. Login con IDaaS y JWT en una llamada.
3. Crear pedido; mostrar Rabbit y evento Kafka.
4. Mostrar ACK/NACK, reintento y DLQ.
5. Mostrar panel admin Rabbit (crear cola/exchange/binding).
6. Mostrar panel admin Kafka (tópico, retención, consumer lag).
7. Mostrar datos en la BD cloud.
8. Cierre: decisiones, límites y mejoras.

---

## 7. Riesgos y decisiones

| Riesgo | Mitigación |
|---|---|
| Angular 1.x EOL | Usar Angular moderno; si el docente exige 1.x, avisar por escrito |
| Keycloak no arranca | Tener `docker-compose-eft.yml` probado; si falla, usar realm export mínimo |
| JWT bloquea la demo | Dejar `/` y endpoints de lectura públicos; proteger solo escrituras |
| BD cloud sin tiempo | H2 archivo + documentar; no presentar como cloud |
| Compose EFT no probado | Probar primero; si falla, entregar compose P3 que sí funciona |
| Split de microservicios | No hacerlo si pone en riesgo Angular/IDaaS/BD |
| Video 80 % | Grabarlo antes de seguir puliendo código |

---

## 8. Checklist final de entrega

### P3
- [x] Compose P3 probado (equivalente con Podman y red host; ver `docs/VERIFICACION_P3.md`).
- [x] Tópicos, productor, consumidor, admin y lag demostrados.
- [x] `clean verify` OK (38 tests).
- [ ] Repo y enlace enviados (el repo ya está publicado en GitHub).

### 1.5 Resultado de la verificación (30-11-2026)

- Pedido normal 1001 → `PROCESADO` y evento `PEDIDO_PROCESADO`.
- Pedido con cliente `error` 1002 → `FALLIDO`, NACK sin requeue y 1 mensaje en `pedidos.dlq`.
- Pedido `TEMPORAL` 1003 → reintento 1/3 y luego `PROCESADO`.
- Kafka: `pedidos-creados` y `pedidos-alertas` con 3 particiones y retención 7 días.
- Consumer groups: `minipedidos-kafka-consumidores` (2 miembros, lag 0) y `minipedidos-alertas-consumidores` (lag 0).
- Admin: crear tópico 201, retención 3 días → `259200000`, eliminar 200, sin token 403.
- Panel Kafka `/admin/index.html` → 200.
- Evidencia completa en `docs/VERIFICACION_P3.md`.

### EFT
- [ ] Backend compila y tests OK.
- [ ] Angular compila y rutas funcionan.
- [ ] Login IDaaS + JWT funcionando.
- [ ] BD cloud con CRUD.
- [ ] Compose Rabbit clúster.
- [ ] Compose Kafka 3 ZK + 3 brokers + UI.
- [ ] Rabbit + DLQ + admin demostrados.
- [ ] Kafka + admin demostrados.
- [ ] README de ambos repos.
- [ ] Video individual grabado y subido.
- [ ] Enlaces enviados a AVA y al correo.

---

## 9. Repositorios y estado de verificación

| Componente | Repositorio |
|---|---|
| P3 (backend Rabbit + Kafka) | <https://github.com/EmersonPuebla/p3_minipedidos> |
| EFT backend | <https://github.com/EmersonPuebla/eft_minipedidos> |
| EFT frontend Angular | <https://github.com/EmersonPuebla/eft_minipedidos_frontend> |

Verificado en este entorno:

- [x] `./mvnw clean verify` → 38 tests, BUILD SUCCESS.
- [x] `pnpm build` → bundle Angular generado sin errores.
- [x] Backend arranca con H2 y sin Rabbit/Kafka.
- [x] `GET /api/pedidos`, `/api/db/pedidos`, `/api/eventos`, `/api/salud` → 200.
- [x] `POST /api/db/pedidos` sin JWT → 401 (Spring Security activo).
- [x] `/` y `/admin/index.html` → 200.

Pendiente de probar con Docker/Keycloak real:

- [ ] `docker compose -f docker-compose-eft.yml up -d` (3 Rabbit + 3 ZK + 3 Kafka + Postgres + Keycloak).
- [ ] Login en Angular y escritura con JWT de Keycloak.
- [ ] Persistencia real en PostgreSQL (o Neon).
- [ ] Consumer lag con los dos grupos (`minipedidos-kafka-consumidores`, `minipedidos-alertas-consumidores`).
- [ ] Video de defensa.
