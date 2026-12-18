# Design

## Context

Ver `proposal.md` (sección Why). Estado verificado en el código:

- `GymController` y `PokemonController` aceptan `page`/`size` sin tope y los pasan a `PageRequest.of(page, size)` en sus servicios. El listado de raids no está paginado (fuera de alcance).
- Tres `@RestControllerAdvice` globales sin acotar (`GymExceptionHandler`, `PokemonExceptionHandler`, `RaidExceptionHandler`). Hoy no colisionan porque atienden tipos disjuntos, pero `GymExceptionHandler` gobierna toda la app "por accidente" y su javadoc lo documenta; `RaidExceptionHandler` declara dependencias implícitas de él.
- `GymExceptionHandler` mapea `IllegalArgumentException` → 400 con `ex.getMessage()`: es el único responsable del 400 de paginación negativa y de las validaciones de raid.
- `RaidService` lanza `IllegalArgumentException` genérica en 5 sitios (referencia de gimnasio/nivel inexistente, hora obligatoria, hora fuera de ventana) — única fuente de IAE en `src/main`.
- `ErrorResponse` vive en `com.raids.pkmn.gym.response` y lo importan pokemon y raid. El frontend lee `error.message` (`gym.component.ts`), porque el shape `{status, message}` es contrato.

## Goals / Non-Goals

**Goals:**

- Un único punto de entrada para el manejo de errores de la API (`GlobalExceptionHandler`).
- Contrato de paginación acotado (`size` ≤ 100) y validación explícita de parámetros inválidos.
- Excepciones de dominio propias en lugar de `IllegalArgumentException` genérica.
- `ErrorResponse` en un paquete compartido, con el shape JSON intacto.

**Non-Goals:**

- Migración a `ProblemDetail` (RFC 9457): cambiaría el shape del error (`detail`/`title` en vez de `message`) y exige cambio coordinado en frontend. Queda como evolución futura.
- Paginación del listado de raids (no lo tiene hoy; su lista está acotada por ventana temporal).
- `@ConfigurationProperties` para las propiedades de la app (punto 4 del informe, change aparte).
- Desacoplar features vía fachadas (punto 9 del informe).

## Decisions

### D1. Clamp en vez de rechazo para `size` grande

`MAX_PAGE_SIZE = 100`; un `size` mayor se recorta (`Math.min`). Alternativas consideradas: rechazar con 400 (rompería clientes tolerantes y no aporta valor — el cliente quería "todos"), o `PageableHandlerMethodArgumentResolver.setMaxPageSize` (exige refactorizar los parámetros `int page, int size` a `Pageable`; más invasivo de lo que vale). Los valores negativos SÍ se rechazan (D2) porque son error del cliente, no exceso.

### D2. Validación explícita de parámetros: `@Min` + `@Validated` + handler de `ConstraintViolationException`

`@Min(0)` en `page` y `@Min(1)` en `size` (o `@Min(0)` según se prefiera; la decisión fina vive en los tasks) con `@Validated` en los controllers; el `GlobalExceptionHandler` traduce `ConstraintViolationException` a 400 con mensaje descriptivo. Esto preserva el comportamiento observable actual (400 en paginación negativa) que hoy sale del handler genérico de IAE. Alternativas: chequeo manual en el controller (mismo resultado, más código) o normalizar negativos a defaults (cambia el comportamiento observable: 200 en vez de 400).

### D3. `GlobalExceptionHandler` único en `com.raids.pkmn.shared.web`

Sustituye a los tres advices actuales (se borran). Declara handlers explícitos para: las tres `NotFoundException` → 404; `MethodArgumentNotValidException` → 400 (mensaje de la primera violación, como hoy); `ConstraintViolationException` → 400; y las excepciones de dominio de raid (D4) → 400.

**No** se unifica bajo una `sealed interface DomainNotFoundException` como propone el informe: Java exige que las subclases permitidas de una clase sellada estén en el mismo paquete (la app corre en el classpath, sin módulos), y las tres `NotFoundException` viven en `gym.exception`, `pokemon.exception` y `raid.exception`. Moverlas a shared sería un refactor mayor sin beneficio real para tres tipos. Alternativa descartada: mantener tres advices con `assignableTypes` acotando (deja el boilerplate duplicado y el `ErrorResponse` cross-feature).

### D4. Excepciones de dominio de raid en `com.raids.pkmn.raid.exception`

- `InvalidRaidScheduleException`: hora obligatoria y hora fuera de la ventana (misma familia de validación; el mensaje viaja como parámetro).
- `UnknownGymException` y `UnknownNivelException`: referencia inexistente al crear (hoy IAE con "El gimnasio no existe"/"El nivel no existe"). Se mantienen en 400 (comportamiento observable actual), no se reutilizan las `GymNotFoundException`/`NivelNotFoundException` porque mapearían a 404 y cambiarían el contrato.

El `GlobalExceptionHandler` las cubre en un único `@ExceptionHandler({InvalidRaidScheduleException.class, UnknownGymException.class, UnknownNivelException.class})` → 400 con `ex.getMessage()` (los mensajes actuales se preservan).

### D5. `ErrorResponse` → `com.raids.pkmn.shared.response`, shape intacto

`{status, message}` sin cambios: el frontend lee `error.message` y no se toca frontend en este change. `ProblemDetail` queda como evolución futura (Non-Goal).

### D6. Constante `MAX_PAGE_SIZE` en el paquete compartido

Fuente única de verdad para los dos controllers (evita duplicar el 100 y la lógica de clamp). Vive en `com.raids.pkmn.shared.web` junto al handler.

### D7. Eliminar el mapeo genérico `IllegalArgumentException` → 400

Una IAE inesperada pasa a 500 (semántica correcta; hoy se filtraría su mensaje interno como 400). Auditoría realizada: la única fuente de IAE en `src/main` es `RaidService` (sustituida por D4); la validación de paginación queda cubierta por D2. Riesgo asumido y cubierto por tests.

## Risks / Trade-offs

- [Eliminar IAE→400 podría dejarsin cobertura errores que hoy dan 400] → Auditado: sin otras fuentes en main; los 400 actuales (paginación negativa, cuerpos inválidos, horarios) quedan cubiertos por handlers explícitos + tests.
- [El clamp cambia el significado de `size=1000000` (devuelve 100 en vez de fallar)] → Documentado en los specs delta; los metadatos reflejan el tamaño efectivo.
- [`ConstraintViolationException` no se traduce solo: requiere handler explícito] → El `GlobalExceptionHandler` lo declara y un test lo verifica.
- [Nuevo paquete `shared` podría convertirse en vertedero] → Contenido: solo manejo de errores y tope de paginación; ninguna lógica de feature.

## Migration Plan

Desplegable único, sin migración de datos ni de estado. Orden interno: crear `shared` (ErrorResponse + handler + constante) → adaptar controllers/services → borrar los tres advices viejos → adaptar tests. Rollback: revert del commit (no hay estado que migrar).

## Open Questions

- ¿Migrar a `ProblemDetail` (RFC 9457) cuando el frontend lo permita? No bloquea nada aquí: el shape `{status, message}` se mantiene.
