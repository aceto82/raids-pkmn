# Proposal

## Why

`RaidReadService` y `RaidWriteService` consultan la hora del sistema directamente
con `OffsetDateTime.now()` en 6 sitios, sin un `Clock` inyectable. Las decisiones
de ventana temporal (ventana activa de 20 minutos, publicación hasta 3 horas por
delante y retención de 24 horas, gobernadas por `RaidSchedule`) quedan así
acopladas al reloj real: los tests deben construir fixtures relativos a
`OffsetDateTime.now()` y no pueden fijar un instante para probar los bordes de
forma determinista. `GymWriteService` ya resolvió el problema con un parámetro
`Clock`, pero con un constructor de test *package-private* y un
`Clock.systemUTC()` hardcodeado en producción, sin bean en el contexto.

## What Changes

- Nuevo bean `Clock` en configuración compartida (`shared/config`), con
  `Clock.systemDefaultZone()` para preservar la semántica actual de
  `OffsetDateTime.now()` (zona del JVM) sin cambiar instantes ni offsets
  observables.
- `RaidReadService` y `RaidWriteService` reciben el `Clock` por su único
  constructor y reemplazan los 6 `OffsetDateTime.now()` por
  `OffsetDateTime.now(clock)`. Sin cambio de comportamiento, API REST ni
  persistencia.
- Los tests unitarios de ambos servicios fijan el reloj (instante fijo vía
  `Clock`) y dejan de depender de `OffsetDateTime.now()` en las fixtures, de
  modo que los bordes de ventana queden cubiertos de forma determinista.
- `GymWriteService` queda fuera de alcance: migrarlo al bean compartido es un
  follow-up opcional, no necesario para cerrar este hallazgo.

## Capabilities

### New Capabilities

<!-- Ninguna. -->

### Modified Capabilities

<!-- Ninguna: el cambio no modifica comportamiento a nivel de spec. Las
requisitos de `raid-service` (ventanas, límites, confirmación) se mantienen
idénticos; solo cambia cómo se provee el "ahora". El change opta por no
generar delta de specs mediante `skip_specs: true`. -->

## Impact

- Backend: `RaidReadService`, `RaidWriteService` y sus tests unitarios, más
  una nueva configuración compartida de `Clock`. Sin dependencias nuevas ni
  cambios en controllers, puertos, dominio ni migraciones.
- Sin impacto en frontend ni en la API REST.
- Hallazgo #5 del informe `revisiones/2026-12-23-informe-revision-backend.md`.
