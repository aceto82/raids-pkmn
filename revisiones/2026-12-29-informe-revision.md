# Informe de revisión — 2026-12-29

Revisión del proyecto completo (backend Spring Boot 4.1.1 / Java 21, frontend
Angular 22, E2E Playwright, Docker Compose, CI y OpenSpec), centrada en buenas
prácticas y deuda técnica, siguiendo las convenciones de `AGENTS.md` y los
skills del repo.

**Alcance y método:** inspección estática del código (estructura, arquitectura,
imports entre capas, configuración, migraciones, tests y CI) más verificación de
los hallazgos de las revisiones previas (`2026-12-23` backend y `2026-12-26`
frontend). No se modificó ningún archivo durante la revisión, salvo este
informe.

**Quality gates verificados el 2026-12-29:**

| Comprobación | Resultado |
|---|---|
| `pnpm format:check` (frontend) | ✅ Verde — todos los archivos cumplen Prettier |
| `pnpm lint` (frontend) | ✅ Verde — todos los archivos pasan linting |
| `mvn test` (backend) | ⚠️ No re-ejecutado en esta revisión (suite con Testcontainers/Docker); la evidencia procede de los reportes previos y de la inspección estática |
| Suite E2E Playwright | ⚠️ No re-ejecutada en esta revisión |

## Veredicto

El proyecto está en muy buen estado y es de los más disciplinados en este
stack. La mayoría de los hallazgos de las revisiones previas
(`revisiones/2026-12-23-informe-revision-backend.md` y
`revisiones/2026-12-26-informe-revision-frontend.md`) ya están **resueltos y
verificados** en el código actual. La deuda restante es mayormente de
despliegue y de casos borde, no estructural.

## ✅ Lo que está bien hecho (no tocar)

- **Arquitectura hexagonal-lite por features** (`raid`, `gym`, `pokemon`,
  `level`, `user`): puertos en `application/port/out/`, comandos
  `<Accion>Command`, servicios devuelven views propias, adapters de salida como
  únicos conocedores de JPA/otra feature. Sin `TODO`/`FIXME`, sin `any`, sin
  imports `../`, todos los componentes `OnPush` + standalone.
- **Backend endurecido**: Flyway + `ddl-auto: validate`, virtual threads,
  `Clock` inyectado en servicios, `@Validated` en `SecurityProperties` /
  `PokemonProperties`, `LIKE` escapado con `ESCAPE '\'`
  (`GymRepositoryAdapter`), gate JaCoCo (90% líneas / 75% ramas, 85% en
  dominio), `SharedPostgres` singleton, `ProblemDetail` + OpenAPI, Actuator
  solo `health`, sesión `SameSite=Lax` + HttpOnly, CSRF deshabilitado en
  `/api/**` con justificación documentada.
- **SSE con backpressure**: cola por suscriptor, `max-subscribers: 500`, 503 al
  saturar, eventos tras commit (`AFTER_COMMIT`), `probing` +
  `asObservable()` en `RaidRealtimeService`, `takeUntilDestroyed` en los
  componentes.
- **Frontend**: zoneless, `httpResource` para estado de servidor, 3
  `SignalStore` con specs colocalizadas, Leaflet compartido
  (`shared/utils/leaflet.ts`), `PAGE_SIZE` / `deriveCities` centralizados,
  `effect()` solo en los sitios documentados como excepción, rutas lazy,
  budgets de build (1 MB / 4 kB por estilo).
- **Proceso**: 115 cambios OpenSpec archivados y **cero activos**, CI separada
  por backend/frontend/E2E con caché, `concurrency` y artefactos solo en
  fallo, imágenes fijadas (`postgres:18.0`, `keycloak:26.8.0`), `.env` fuera
  del repo.

## 🔴 P1 — Corregir pronto

### 1. No hay forma de desplegar la app (sin Dockerfile ni compose de producción)

`docker-compose.yml` solo levanta infraestructura de desarrollo (Keycloak + 2
Postgres). No existe `Dockerfile` para el backend ni para el frontend, ni un
compose que los incluya, ni job de build/publish en CI. Hoy el despliegue
depende de `./mvnw spring-boot:run` + `ng serve`.

**Sugerencia:** `backend/Dockerfile` multi-stage (Maven → JRE 21 slim) y
`frontend/Dockerfile` (build con pnpm → Nginx sirviendo `dist/`), más un
`docker-compose.prod.yml` que cablee backend/frontend/Keycloak con
`depends_on: condition: service_healthy` y variables obligatorias sin
defaults. Es el único hueco grande antes de producción real.

### 2. `RaidController` depende directamente de un adapter de salida

`raid/adapter/in/web/RaidController.java:31,154` inyecta
`RaidEventStreamRegistry` (`adapter/out/streaming`) y devuelve
`Optional<SseEmitter>` desde el registro. Es la única violación de la
dirección `adapter.in → application` en todo el backend, y el tipo web
`SseEmitter` fuga al adapter de salida.

**Sugerencia:** introducir un puerto `RaidEventStream` en
`application/port/out/` (p. ej. `Optional<StreamHandle> subscribe()` con un
handle opaco) y que el controller traduzca el handle a `SseEmitter`; o mover
la suscripción a `RaidReadService`. Pequeño, pero es el ejemplo que rompe la
regla que el resto del código cumple.

## 🟡 P2 — Deuda técnica

| # | Hallazgo | Evidencia / sugerencia |
|---|---|---|
| 3 | **Límites anti-spam con check-then-act** (race bajo concurrencia) | `RaidWriteService.MAX_ACTIVE_RAIDS_PER_USER = 20`, `GymWriteService.MAX_GYMS_PER_DAY = 20`: contar e insertar no es atómico. Si es anti-spam blando, documentarlo explícitamente en el código; si es garantía, usar bloqueo pesimista o constraint único. |
| 4 | **Sin headers de seguridad explícitos** | `KeycloakSecurityConfig` no configura `headers()`: se depende de los defaults de Spring Security. Añadir `headers()` explícito (frame-options, content-type-options, referrer-policy) y `HSTS` cuando el despliegue sea HTTPS. |
| 5 | **Sin umbral de cobertura en el frontend** | `angular.json` no define `coverage` ni thresholds en el builder de unit tests; el backend sí tiene gate JaCoCo. Añadir `coverage: true` + umbrales (p. ej. líneas 80%) en CI para que no decaiga silenciosamente. |
| 6 | **`PokemonDataLoader` (363 líneas) mezcla responsabilidades** | Cliente HTTP paginado de PokeAPI + tipos + snapshot de respaldo + reintento/backoff en una sola clase. Al tocarla, extraer un `PokeApiClient` (fetch/retry) del loader (snapshot + merge en memoria). El `Thread.sleep` en `sleepInterruptibly` es aceptable en un job de arranque, pero queda fuera del `Scheduler`. |
| 7 | **CI sin red de seguridad de dependencias** | No hay Dependabot/Renovate, ni `schedule:` en los workflows, ni CodeQL/dependency-review. Con Spring Boot 4.1.1 y Angular 22 recién salidos, conviene automatizar PRs de actualización y un escaneo semanal. Las credenciales E2E literales en `e2e-ci.yml` están documentadas como desechables — migrarlas a `secrets.*` cuando el repo sea privado. |
| 8 | **Sin observabilidad más allá de `health`** | No hay métricas (Micrometer/Prometheus), logging estructurado ni tracing. Correcto para instancia única, pero antes de escalar (y si SSE deja de ser in-memory) conviene exponer `prometheus` y un `requestId` correlacionado. |
| 9 | **Keycloak sin `restart: unless-stopped`** | Los dos Postgres lo tienen; Keycloak no. Un reinicio del contenedor lo deja caído hasta intervención manual. |

## 🟢 P3 — Higiene menor

- **19 casts `as`** en código de producción (p. ej. `gyms.component.ts`,
  `format.service.ts`): revisar si son inevitables o si `httpResource<T>` ya
  tipa la respuesta; el AGENTS los restringe.
- **`GymRepositoryAdapter` (262 líneas) y `RaidReadService` (229)** concentran
  varias consultas; al tocarlos, considerar extraer el builder de
  `Specification` compartido.
- **Componentes grandes**: `raids.component.ts` (412 líneas) y
  `gyms.component.ts` (378) aún orquestan mucho; no es urgente, pero si
  crecen, extraer el listado a un componente hijo como ya se hizo con
  `raid-card` / `gym-card`.
- **Higiene local**: `frontend/dist/` ocupa 237 MB en disco (ignorado por git,
  pero conviene limpiar) y `revisiones/` acumula informes de proceso — decidir
  si se conserva como historial o se mueve a `docs/`.
- **Rama `feature/revisiones` sin mergear a `main`**: el trabajo de share
  público y perfil está ahí; al cerrar la revisión, mergear para no bifurcar
  el historial.

## 🎯 Roadmap sugerido

1. **Esta semana:** P1.1 (Dockerfiles + compose prod) — desbloquea cualquier
   despliegue real.
2. **Próximo cambio:** P1.2 (puerto SSE) + P2.4 (headers explícitos) — arreglos
   pequeños, riesgo cero.
3. **Cuando toque tocar esas áreas:** P2.3 (documentar/ endurecer límites),
   P2.5 (cobertura frontend), P2.6 (split de `PokemonDataLoader`), P2.7
   (Dependabot + schedule).
4. **Antes de escalar a varias instancias:** P2.8 (métricas/tracing) y revisar
   SSE in-memory y `RaidCleanupJob` (ya documentado como limitación de
   instancia única).
