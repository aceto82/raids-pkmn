# Design

## Context

Ver `proposal.md` — Why. Estado actual verificado en el código:

- Los tres controllers (`RaidController`, `GymController`, `PokemonController`) declaran `@Min(0)` en `size` y luego recortan con `Math.min(size, Pagination.MAX_PAGE_SIZE)`, lo que preserva el `0`.
- Los caminos JPA (`RaidRepositoryAdapter`, `GymRepositoryAdapter`) pasan el `size` a `PageRequest.of(page, size)`, que exige `size >= 1` y lanza `IllegalArgumentException`; `GlobalExceptionHandler` la degrada a 500.
- Los caminos en memoria enmascaran el caso con guardas explícitas `size == 0 ? 0 : …` para `totalPages` (`RaidReadService.listActiveNearby`, `PokemonCatalogAdapter.page`), devolviendo 200 con `totalElements > 0` y `totalPages = 0`.
- Los negativos ya se rechazan con 400 vía `@Validated` + `ConstraintViolationException` → `GlobalExceptionHandler`, y las specs de gym/pokemon ya lo exigen; `raid-service` no lo documentaba.
- La validación pertenece al borde web según las convenciones del proyecto (hexagonal lite): los servicios y puertos asumen `size >= 1` y no revalidan.

## Goals / Non-Goals

**Goals:**

- Una única semántica de `size=0` en los tres listados: HTTP 400, coherente con los negativos.
- Eliminar los guardas `size == 0` muertos en los caminos en memoria para que no quede un segundo contrato implícito.
- Cubrir el comportamiento con tests de controller en los tres features.

**Non-Goals:**

- Cambiar defaults (20), el tope `Pagination.MAX_PAGE_SIZE` (100) ni el clamp superior.
- Añadir validación defensiva de `size` en servicios, puertos o adapters: el borde web es el único punto de entrada de estos parámetros.
- Cambios de frontend (nunca envía `size=0`).
- Tratar `size=0` como "solo conteo" ni como alias del default: ambas alternativas fueron descartadas (ver Decisions).

## Decisions

### 1. Rechazar con 400 elevando el mínimo a 1 en el borde web

Cambiar `@Min(0)` por `@Min(1)` en el parámetro `size` de los tres controllers. El mecanismo ya existe y está probado: `@Validated` + `ConstraintViolationException` → 400 con mensaje descriptivo, sin tocar `GlobalExceptionHandler`.

Alternativas descartadas:

- **Aceptar como "solo conteo"** (200 con `content` vacío y `totalElements` real): obligaría a arreglar también los caminos JPA para no lanzar en `PageRequest`, y dejaría un contrato atípico (`totalPages = 0` con elementos totales positivos) que ningún cliente de paginación estándar puede navegar.
- **Clamp de 0 al default (20)**: silencia un error del cliente y es asimétrico con el rechazo de negativos; además, el clamp superior ya existe para un fin distinto (tope de protección, no corrección de entrada inválida).

### 2. Eliminar los guardas `size == 0` en los caminos en memoria

Una vez que el borde web garantiza `size >= 1`, los ternarios `size == 0 ? 0 : …` en `RaidReadService.listActiveNearby` y `PokemonCatalogAdapter.totalPages` quedan inalcanzables vía HTTP. Se eliminan para que el cálculo de `totalPages` sea la fórmula única `ceil(totalElements / size)` y no sobreviva una segunda semántica de `size=0` en el código.

### 3. Deltas de spec diferenciados por capability

- `gym-service` y `pokemon-service`: `MODIFIED` del requisito existente, añadiendo `size=0` a los parámetros inválidos y al escenario ya presente.
- `raid-service`: `ADDED` de un requisito nuevo, porque su requisito de listado no contemplaba parámetros de paginación inválidos; introducirlo como requisito propio evita reescribir su bloque completo.

## Risks / Trade-offs

- [Un cliente externo que dependiera del 200 con `size=0` (conteo vacío) o del 500 rompe] → Mitigación: no hay tal cliente en el frontend y el comportamiento anterior no era un contrato utilizable (página innavegable o error de servidor); el cambio es explícitamente **BREAKING** en la propuesta.
- [Quedan guardas `size == 0` en código que se cree alcanzable] → Mitigación: la tarea de limpieza va en el mismo grupo que el cambio de `@Min`, y `grep` de verificación sobre `size == 0` en `backend/src/main` debe quedar vacío.
- [Un servicio invocado internamente con `size=0` seguiría fallando] → Aceptado: los únicos llamantes son los controllers; la validación en el borde es la convención del proyecto.

## Migration Plan

Sin migración de datos ni despliegue coordinado: el cambio es solo de validación en la API. Rollback: revertir el commit; el comportamiento previo se restaura íntegro.

## Open Questions

Ninguna.
