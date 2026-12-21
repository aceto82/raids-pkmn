# Design

## Context

Ver `proposal.md` — Why y What Changes. Estado actual (verificado en el código):

- `raid/port` + `raid/adapter` ya aíslan `gym`, `level` y `pokemon`: son los
  únicos que conocen sus entidades y repositorios JPA.
- `RaidService` (342 líneas) inyecta `RaidJpaRepository` y
  `RaidConfirmationJpaRepository` concretos, devuelve `RaidResponse` /
  `RaidPageResponse`, importa `GymResponse`, `LevelResponse` y
  `GpsCoordinates`, publica con `ApplicationEventPublisher` y concentra las
  reglas de ventana (`isActive`, `validateSchedule`) y el mapeo de respuestas.
- `RaidCreateCommand.from(...)` importa `raid.web.RaidCreateRequest`
  (dependencia inversa `service -> web`).
- `raid/service` aloja infraestructura: `RaidCleanupJob` (`@Scheduled`),
  `RaidEventListener` (`@TransactionalEventListener`) y
  `RaidEventStreamRegistry` (`SseEmitter`).
- `Raid` y `RaidConfirmation` son entidades JPA anémicas (solo getters).
- El frontend espera en `raid_created` el mismo JSON que `RaidResponse`
  (`frontend/src/app/service/raid-realtime.service.ts`), por lo que el
  formato del cable SSE no puede cambiar.

Restricciones: Java 21 + Spring Boot 4; sin cambio de API, de payloads ni de
base de datos; la prescripción de `AGENTS.md` se reemplaza por la estructura
resultante (decidido en la exploración).

## Goals / Non-Goals

**Goals:**

- Aplicación (`domain` + `application`) sin dependencias de Spring Data, JPA,
  tipos web ni de otras features: solo puertos propios.
- Dos servicios de aplicación (escritura y lectura) con responsabilidades
  separadas.
- Dominio con comportamiento: las reglas de ventana y de ciclo de vida viven
  en el agregado/política de dominio, no en el servicio.
- Un único lugar por tipo de conocimiento ajeno: adapters de entrada para web,
  de salida para persistencia, directorios, streaming y scheduling.

**Non-Goals:**

- No migrar `gym`, `level` ni `pokemon` a la nueva estructura (quedan como
  están; migran solo si el coste es bajo). `AGENTS.md` prescribe el patrón
  para features nuevas y para `raid` como referencia.
- No introducir un modelo de persistencia separado de la entidad JPA ni
  puertos de entrada por caso de uso (un método público por caso de uso en
  cada servicio basta en esta iteración).
- No cambiar el frontend, las migraciones Flyway ni el `GlobalExceptionHandler`.

## Decisions

### 1. Paquetes: `domain`, `application`, `adapter`

```
com.raids.pkmn.raid
├── domain/
│   ├── Raid.java, RaidConfirmation.java, RaidConfirmationId.java
│   ├── RaidSchedule.java            # política de ventanas (ver decisión 4)
│   └── exception/                   # excepciones de dominio
├── application/
│   ├── RaidWriteService.java
│   ├── RaidReadService.java
│   ├── RaidCreateCommand.java       # sin factoría desde web
│   ├── RaidDetailView.java          # vista de salida de aplicación (ver decisión 3)
│   └── port/out/
│       ├── RaidRepository.java, RaidConfirmationRepository.java
│       ├── RaidEventPublisher.java
│       ├── GymDirectory, LevelDirectory, PokemonDirectory + *View
│       └── RaidPage.java            # página propia de aplicación (ver decisión 5)
└── adapter/
    ├── in/web/
    │   ├── RaidController.java, RaidCreateRequest.java
    │   ├── RaidResponse.java, RaidPageResponse.java, RaidSprites.java
    │   └── RaidResponseAssembler.java
    ├── out/persistence/             # RaidJpaRepository, RaidConfirmationJpaRepository
    ├── out/directory/               # *DirectoryAdapter
    ├── out/streaming/               # RaidEvent, RaidEventListener,
    │                                # RaidEventStreamRegistry, RaidEventPublisherAdapter
    └── out/scheduling/              # RaidCleanupJob -> RaidWriteService
```

Alternativa descartada: renombrar a `infrastructure/` con subpaquetes
`in`/`out` sin `adapter/`. Se mantiene `adapter/` porque ya existe y porque
`AGENTS.md` ya usa ese vocabulario; el cambio es de contenido, no de nombre.

### 2. Entidad JPA = agregado (dominio ligero)

`Raid` y `RaidConfirmation` se mueven a `domain/` conservando sus anotaciones
JPA y su constructor. Ganan comportamiento: `isActive(now)`,
`canBeDeletedBy(username)`, `isExpired(now)`. La alternativa (dominio 100%
puro con modelo JPA duplicado) se descartó: duplicaría ~15 campos y el riesgo
de divergencia superaría el beneficio en una feature sin subdominios ricos.

### 3. La aplicación devuelve vistas propias, no DTOs web

`RaidWriteService` y `RaidReadService` devuelven `RaidDetailView` (record de
`application/`: datos del agregado + `GymView`/`LevelView`/`PokemonView` +
`confirmedCount`/`confirmedByMe`) y, para el listado,
`RaidPage<RaidDetailView>`. El mapeo a `RaidResponse` (incluido
`GymView -> GymResponse`, `LevelView -> LevelResponse` y
`PokemonView -> RaidSprites`) vive en `adapter/in/web/RaidResponseAssembler`,
invocado por `RaidController`. `RaidCreateCommand` queda como record plano; la
factoría desde `RaidCreateRequest` se mueve a un método privado del
controlador (o a un método estático en `adapter/in/web`).

La misma vista alimenta el SSE: `RaidEvent.Created` (en
`adapter/out/streaming`) transporta `RaidDetailView` y el registry lo
serializa con un payload de cable propio del adapter de streaming, con JSON
idéntico al actual. Se acepta duplicar el mapeo de cable en dos adapters de
salida/entrada (web y streaming) antes que compartir un assembler entre
adapters (acoplamiento adapter->adapter) o que la aplicación conozca
`RaidResponse`. Los tests existentes de controlador y SSE fijan el formato.

### 4. Reglas de ventana en el dominio

`domain/RaidSchedule` agrupa las constantes y la política: `ACTIVE_WINDOW`
(20 min), `MAX_SCHEDULE_AHEAD` (3 h), `RETENTION` (24 h) y
`validatePublication(raidTime, now)`, que lanza
`InvalidRaidScheduleException`. `Raid.isActive(now)` delega en esa política.
Las excepciones de dominio se mueven a `domain/exception/` sin cambiar tipos
ni mensajes; `GlobalExceptionHandler` no se toca.

### 5. Puertos de persistencia propios, sin tipos de Spring Data

`application/port/out/RaidRepository` y `RaidConfirmationRepository` declaran
solo las operaciones que usan los servicios, con tipos propios
(`RaidPage<T>` para listados; `java.util` para el resto). Los adapters de
`out/persistence` implementan los puertos y traducen
`Pageable`/`Page`/`@Query` al repositorio JPA existente (que se conserva
tal cual, solo cambia de paquete). Los métodos de consulta específicos
(`findByRaidTimeAfter`, `countByCreatedByAndRaidTimeAfter`,
`findByRaidTimeBefore`, `insertIfAbsent`, etc.) se conservan; el adapter los
expone tras la interfaz del puerto. Con esto, `RaidWriteService` y
`RaidReadService` dejan de importar `org.springframework.data.*` y
`org.springframework.dao.*` (la traducción de
`DataIntegrityViolationException` a `RaidNotFoundException` se mantiene en el
servicio de escritura, que ya conoce la regla de negocio; el adapter de
confirmaciones devuelve `int` de filas insertadas como hoy).

### 6. Dos servicios de aplicación

- `RaidWriteService`: `create`, `confirm`, `unconfirm`, `delete`,
  `cleanupExpired`. Inyecta `RaidRepository`, `RaidConfirmationRepository`,
  `GymDirectory`, `LevelDirectory`, `PokemonDirectory` y
  `RaidEventPublisher`.
- `RaidReadService`: `listActive` (resolución en lote de gimnasios, niveles,
  pokémon y conteos, tal como hoy). Inyecta `RaidRepository`,
  `RaidConfirmationRepository`, `GymDirectory`, `LevelDirectory` y
  `PokemonDirectory`.

`RaidCleanupJob` pasa a depender de `RaidWriteService`; `RaidController`
inyecta ambos servicios y el registry de streaming. `RaidEventPublisher`
(salida) se implementa en `out/streaming` sobre
`ApplicationEventPublisher`, conservando la difusión `AFTER_COMMIT` vía
`RaidEventListener`.

### 7. `AGENTS.md` se reemplaza, no se parchea

La sección de estructura backend pasa a prescribir `domain`/`application`/
`adapter` con estas reglas: (1) la aplicación no importa Spring Data, JPA ni
tipos web; (2) los puertos de salida viven en `application/port/out` y los
adapters los implementan; (3) la entidad JPA es el agregado del dominio; (4)
el mapeo de DTOs y la validación viven en `adapter/in/web`; (5) la
infraestructura (scheduler, eventos, SSE) vive en `adapter/out/*`; (6) el
acceso cruzado a otra feature pasa por puertos propios con views propias.
`gym`, `level` y `pokemon` se declaran transitoriamente no conformes hasta
su migración oportunista.

## Risks / Trade-offs

- [Regresión de comportamiento por mover clases] → Mitigación: refactor en
  pasos (mover paquetes → puertos → servicios → dominio), ejecutando la
  suite de backend tras cada paso; sin cambios de API ni de esquema.
- [El mapeo de cable SSE se duplica entre web y streaming] → Mitigación:
  tests de controlador y de registry fijan el JSON de `raid_created`;
  `RaidResponseAssembler` y el payload SSE se prueban contra los mismos
  fixtures.
- [Puertos de persistencia con `RaidPage` propio añaden traducción] →
  Mitigación: la traducción es de una sola línea en el adapter; el puerto
  queda desacoplado de Spring Data y testeable con fakes.
- [`AGENTS.md` prescribe una estructura que `gym`/`level`/`pokemon` aún no
  cumplen] → Mitigación: se documenta como migración pendiente explícita,
  no como deuda silenciosa.

## Migration Plan

1. Mover paquetes (`git mv`) sin cambiar código: `entity` → `domain`,
   `port` → `application/port/out`, `service` → `application` (aún un solo
   servicio), `repository` → `adapter/out/persistence`, `web`/`response` →
   `adapter/in/web`, infra de `service` → `adapter/out/*`.
2. Introducir puertos de persistencia y `RaidEventPublisher`; adaptar los
   servicios para inyectarlos; mover la factoría del comando al controlador.
3. Dividir en `RaidWriteService`/`RaidReadService` y mover reglas de ventana
   al dominio.
4. Introducir `RaidDetailView` y `RaidResponseAssembler`; actualizar
   controlador y registry SSE.
5. Reescribir `AGENTS.md` (sección backend) con la nueva prescripción.
6. Ejecutar la suite completa de backend y, como verificación de contrato,
   los tests E2E existentes sin tocar el frontend.

Rollback: revertir los commits del change; no hay cambios de esquema ni de
API, así que no se requiere migración de datos ni despliegue coordinado.
