# Proposal

## Why

El informe de revisión de 2026-12-18 (`revisiones/2026-12-18-informe-revision.md`) dejó cuatro
hallazgos abiertos en el backend (puntos 8–11). Revisados contra el código actual, el punto 9
(búsqueda lineal en el catálogo Pokémon) quedó resuelto por el change `decouple-raid-service`
(resolución en lote vía `PokemonDirectory.findAllByIds`); los puntos 8, 10 y 11 siguen vigentes
y son de coste bajo:

- El endpoint `POST /api/v1/raids` acepta cualquier string de ≤10 caracteres en `gymColor`, de
  modo que valores basura (p. ej. `"morado"`) se persisten, aunque el frontend solo admite
  `blue|red|yellow|white`. Era un trade-off aplazado explícitamente en
  `add-raid-request-validation` («si molesta, la migración a enum/`@Pattern` es additive»).
- `GymService.search` tiene una rama muerta: la cláusula `(hasCity && search != null)` produce
  siempre el mismo resultado que la rama `findByCity` siguiente.
- La consulta del límite de 20 raids por usuario (`countByCreatedByAndRaidTimeAfter`) filtra
  por `created_by` + `raid_time` sin índice que la cubra; hoy la tabla se mantiene pequeña por
  la purga de 24 h, pero conviene blindarla antes de que crezca.

## What Changes

- **Validar `gymColor` contra los valores permitidos** (punto 8): añadir la restricción
  `@Pattern(regexp = "blue|red|yellow|white")` en `RaidCreateRequest`; los cuerpos con otro
  valor se rechazan con 400 antes de tocar la base de datos. Cierre del trade-off aplazado.
  Los valores fuera del conjunto pasaron de 201 a 400; el frontend (único cliente real) ya solo
  envía los cuatro colores, así que no hay impacto en clientes existentes.
- **Simplificar la condición de `GymService.search`** (punto 10): eliminar la cláusula muerta
  `(hasCity && search != null)`; comportamiento observable idéntico en todos los casos.
- **Índice compuesto `(created_by, raid_time)` en `raid`** (punto 11): nueva migración Flyway
  `V4`; ADDITIVE (sin cambio de datos), cubre la consulta del límite por usuario.

Fuera de alcance: la micro-optimización pendiente del punto 9 (mapa id→Pokémon en el loader para
lookup O(1)); una pasada por página sobre ~1300 entradas es despreciable y el hallazgo original
(pasadas múltiples) ya está resuelto.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: el requisito «Rechazar cuerpos de creación de raid inválidos con 400» añade
  que `gymColor` debe ser uno de `blue|red|yellow|white`; cualquier otro valor se rechaza con
  400 y la raid no se persiste.

Los puntos 10 y 11 no cambian comportamiento observable a nivel de spec (refactor interno e
índice de rendimiento) y no generan delta.

## Impact

- **Backend — código**: `RaidCreateRequest` (anotación `@Pattern`), `GymService.search`
  (simplificación de condición).
- **Backend — base de datos**: nueva migración `V4__index_raid_created_by_time.sql` (additive).
- **API**: `POST /api/v1/raids` responde 400 con `gymColor` fuera de `blue|red|yellow|white`.
- **Tests**: ampliar los tests de validación de `RaidCreateRequest`/`RaidController` con el caso
  de color inválido; test de `GymService` que fije el comportamiento de la búsqueda (sin cambio
  de resultado).
- **Frontend**: sin cambios.