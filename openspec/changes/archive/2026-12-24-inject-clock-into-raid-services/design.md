# Design

## Context

Ver `proposal.md` (Why). Estado actual relevante:

- `RaidSchedule` ya es agnóstico al reloj: recibe `now` como parámetro
  (`isActive`, `validatePublication`) y define las constantes de ventana
  (`ACTIVE_WINDOW` 20 min, `MAX_SCHEDULE_AHEAD` 3 h, `RETENTION` 24 h). El
  único acoplamiento es quién produce ese `now`.
- `GymWriteService` tiene `private final Clock clock`, pero su constructor
  público `@Autowired` delega a `Clock.systemUTC()` y el constructor con
  `Clock` es *package-private* (solo tests). No existe bean `Clock`.
- `RaidReadServiceTest` y `RaidWriteServiceTest` usan `@InjectMocks` (sin
  construcción manual) y fixtures relativas a `OffsetDateTime.now()`.

## Goals / Non-Goals

**Goals:**

- Un único punto de provisión del reloj en producción, inyectado por
  constructor en ambos servicios de raid.
- Tests de raid con reloj fijo y bordes de ventana deterministas, sin
  romper el patrón `@InjectMocks` existente.
- Cero cambio de comportamiento observable (instantes, offsets, API, BD).

**Non-Goals:**

- Migrar `GymWriteService` al bean (follow-up opcional).
- Hacer el reloj configurable por propiedades/env; `systemDefaultZone()`
  basta y evita superficie nueva de configuración.
- Cambios en `RaidSchedule`, dominio, puertos ni controllers.

## Decisions

### 1. Bean `Clock` compartido + único constructor (no espejo de gym)

`shared/config/ClockConfig` expone un `@Bean Clock` y cada servicio lo
recibe por su único constructor. Alternativa descartada: replicar el patrón
de `GymWriteService` (constructor público delegando a `Clock.systemUTC()` +
constructor *package-private* para tests). Se descarta porque hardcodea el
reloj en producción, duplica constructores y obligaría a reescribir los
tests de raid a construcción manual, perdiendo `@InjectMocks`. Con un bean,
los tests pueden usar `@Mock Clock` y seguir con `@InjectMocks`.

### 2. `Clock.systemDefaultZone()` (no `systemUTC()`)

`OffsetDateTime.now()` sin argumento usa la zona por defecto del JVM; usar
`systemDefaultZone()` preserva exactamente ese comportamiento (mismo
instante y mismo offset). `systemUTC()` también sería correcto para las
comparaciones de instante, pero cambiaría el offset de los
`OffsetDateTime` producidos (p. ej. el `confirmedAt` persistido vía
`insertIfAbsent`), una diferencia observable sin beneficio.

### 3. Tests: `@Mock Clock` con stubbing de `instant()`/`getZone()`

`OffsetDateTime.now(clock)` delega en `clock.instant()` y `clock.getZone()`;
un mock sin stubbing devolvería `null` y lanzaría NPE. En `@BeforeEach` se
stubbea un instante fijo y la zona, y las fixtures usan una constante
`FIXED_NOW` derivada de ese instante en lugar de `OffsetDateTime.now()`.
Alternativa descartada: construcción manual con `Clock.fixed(...)` como en
`GymWriteServiceTest` — viable, pero innecesaria si el stubbing de `Clock`
deja intacto el resto del setup con `@InjectMocks`.

### 4. Alcance limitado a los 6 sitios de raid

Los 6 `OffsetDateTime.now()` de `RaidReadService` (2) y `RaidWriteService`
(4) pasan a `OffsetDateTime.now(clock)`; no hay otros en `main` fuera de
`GymWriteService`, que ya inyecta su `Clock`. `RaidCleanupJob` no lee el
reloj: delega en `cleanupExpired()`.

## Risks / Trade-offs

- [Stubbing incompleto de `Clock` en tests → NPE o `now` nulo] → Mitigación:
  un único helper de setup que stubbea `instant()` y `getZone()` juntos, y
  las fixtures derivan de `FIXED_NOW` (no de `OffsetDateTime.now()`).
- [Un segundo bean `Clock` o un constructor extra reintroduce ambigüedad de
  inyección] → Mitigación: un solo `@Bean` y un solo constructor por
  servicio; no añadir constructores delegantes.
- [Zona del JVM distinta entre entornos cambia el offset (no el instante)]
  → Mitigación: es el comportamiento actual que se preserva deliberadamente;
  las ventanas se comparan por instante, no por offset.

## Migration Plan

Sin migración de datos ni despliegue especial: cambio de código puro,
reversible con un revert del commit. Verificación: `mvn test` de los tests
unitarios de raid (y, si aplica, la suite completa). No requiere
coordinación con frontend.
