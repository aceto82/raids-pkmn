# Design

## Context

`RaidReadService.listActiveNearby` (transacción `readOnly`, aislamiento por
defecto) resuelve en tres lecturas separadas: ids de gimnasios `ACTIVO` dentro
del radio, raids activas de esos gimnasios y datos de gimnasio por id (también
filtrados por `ACTIVO` en `GymRepositoryAdapter.findAllByIds`). Un cambio de
estado de administrador entre la primera y la tercera lectura hace que un
gimnasio ya no se resuelva; `distanceKm` devuelve `null` y el
`Comparator.comparingDouble` desenvuelve el `null` → `NullPointerException`.
Ver `proposal.md` (Why) y el delta de spec de `raid-service` para el
comportamiento exigido.

## Goals / Non-Goals

**Goals:**

- Que el filtro de cercanía nunca falle por un gimnasio que deja de ser
  `ACTIVO` a mitad de consulta: esas raids se descartan y los totales reflejan
  el subconjunto restante.
- Ordenar por cercanía reutilizando las distancias ya calculadas, sin
  recalcular Haversine en el comparador.

**Non-Goals:**

- Cambiar el aislamiento transaccional o hacer la resolución en una sola
  consulta (no se toca `GymDirectory` ni los repositorios).
- Cambiar el comportamiento de los listados sin filtro ni de `toDetailViews`
  (que ya tolera gimnasios no resueltos en la respuesta).

## Decisions

1. **Descartar, no conservar con `null`.** Las raids cuyo gimnasio no se
   resolvió se filtran justo después de `findAllByIds`, antes de calcular
   distancias y ordenar. Es consistente con que `findIdsWithinRadius` ya
   excluye gimnasios no `ACTIVO`: si el gym se desactivó, la raid ya no
   pertenece al subconjunto. Alternativa descartada: conservar con
   `distanceKm: null` (el assembler lo soportaría), pero una raid de un gym
   desactivado seguiría apareciendo en el filtro de cercanía.
2. **Distancias precalculadas y comparador sobre el mapa.** Se construye
   `distanceKmByRaid` solo para las raids conservadas y el sort compara
   `distanceKmByRaid.get(raid.getId())` (valores no nulos por construcción
   tras el filtro), con los mismos desempates: hora establecida y luego id.
   Esto elimina el cálculo duplicado y el riesgo de unboxing.
3. **El filtro se aplica antes de paginar.** Los totales y la paginación se
   calculan sobre el subconjunto ya filtrado, igual que hoy sobre el
   subconjunto del radio.

## Risks / Trade-offs

- [Una raid puede desaparecer de una respuesta si su gym se desactiva a mitad
  de consulta] → Aceptado: es el comportamiento decidido y coincide con la
  semántica de visibilidad `ACTIVO`; la siguiente consulta ya lo reflejará.
- [El filtro depende de `findAllByIds` como fuente de verdad de actividad] →
  Es la misma fuente que hoy alimenta las vistas; no se introduce una nueva
  regla de visibilidad.
