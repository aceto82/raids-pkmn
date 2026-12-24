# Design

## Context

Motivación en `proposal.md`. Estado actual: `Raid` (`raid/domain/Raid.java`)
y `Gym` (`gym/domain/Gym.java`) son entidades JPA con constructores de
asignación pura; los mutadores `Gym.updateDetails`/`changeStatus` tampoco
validan. La única validación es Bean Validation en los DTO web
(`RaidCreateRequest`, `CreateGymRequest`, `UpdateGymRequest`) y la política
temporal `RaidSchedule`. Los commands de aplicación son records planos y los
servicios los pasan tal cual al constructor, salvo `RaidSchedule` y las
comprobaciones de existencia. La BD no tiene `CHECK` que respalde los rangos.
El `GlobalExceptionHandler` mapea excepciones de dominio conocidas a 400 y
todo lo demás a 500, así que un guard con `IllegalArgumentException` sin
manejo explícito degradaría errores de entrada a 500.

## Goals / Non-Goals

**Goals:**

- Invariantes de `Raid` y `Gym` garantizados en constructor y mutadores,
  para cualquier caller, no solo el controller.
- `bossTypes` normalizado una sola vez (trim + deduplicación) y persistido
  como CSV válido; `RaidWriteService` deja de hacer `String.join` a ciegas.
- Violaciones de invariantes → HTTP 400 con mensaje descriptivo, nunca 500.

**Non-Goals:**

- Cerrar `bossTypes` a los 18 tipos conocidos (el catálogo de tipos viene
  de datos externos; vocabulario abierto por ahora).
- Value objects (`BossTypes`, `GymColor`, `GpsCoordinates` validados) y
  refactors de la firma de persistencia: los guards viven en la entidad.
- Mover la validación de horario fuera de `RaidSchedule`, tocar la
  validación web existente ni añadir `CHECK` a las migraciones.
- Cambios de frontend o de contrato para entradas válidas.

## Decisions

### 1. Guards en la entidad, no value objects

Los constructores públicos y los mutadores validan antes de asignar y
lanzan una excepción de dominio. El constructor protegido de JPA queda sin
guards: las filas ya persistidas pasaron los guards al crearse y la
re-hidratación no debe fallar por datos históricos.

Alternativas descartadas: value objects dedicados (costo/beneficio no
justificado para campos escalares; se reevalúa si un campo crece en
complejidad) y reforzar solo la capa web (no protege a otros callers, que
fue el hallazgo).

### 2. `bossTypes` entra como lista al constructor de `Raid`

El constructor recibe `List<String> bossTypes` (nulo → vacío, preservando
el comportamiento actual del servicio), recorta, rechaza nulos/blancos/
elementos con coma, deduplica preservando orden, exige ≤ 2 tipos y CSV
≤ 100 caracteres, y almacena el CSV resultante. La lectura sigue siendo
`splitTypes` en los servicios, que ya tolera el formato normalizado.

Alternativa descartada: validar el CSV ya unido en el constructor — el
`String.join` del servicio seguiría siendo el único punto de normalización
y un caller distinto podría construir el CSV inválido.

### 3. Excepciones de dominio dedicadas, mapeadas a 400

Nuevas `InvalidRaidException` y `InvalidGymException` en
`domain/exception/`, siguiendo el patrón de `InvalidRaidScheduleException`,
añadidas al handler de 400 de `GlobalExceptionHandler`. Se prefieren a
`IllegalArgumentException` genérica para no depender de un handler amplio
que podría enmascarar errores de programación como 400.

### 4. Límites espejo de BD y de la capa web, sin duplicar la ventana horaria

Los guards usan los mismos límites ya declarados: `bossName` ≤ 255,
`round` 1–6, `initialConfirmed` 1–20, `gymColor` en la lista cerrada de 4,
`name`/`address` ≤ 255, `city` ≤ 100, latitud -90..90 y longitud -180..180
(finitas). Los textos se recortan (`trim`) antes de validar y almacenar.
La ventana de publicación sigue en `RaidSchedule.validatePublication`: es
una regla dependiente del reloj, no un invariante estático de la entidad.

### 5. Bean Validation web se conserva

Los guards no sustituyen a los DTO web: la capa web sigue rechazando con
400 y mensajes por campo antes de tocar servicios, y el dominio actúa
como segunda línea. Duplicar los límites es deliberado y barato.

## Risks / Trade-offs

- [Cambiar la firma del constructor de `Raid` rompe tests que lo usan
  directo] → Actualizar `RaidWriteServiceTest`, `RaidReadServiceTest` y
  demás tests que construyen `Raid` con CSV; el cambio es mecánico y se
  cubre con la suite completa.
- [Un guard demasiado estricto rechaza datos históricos válidos al
  re-hidratar] → Solo los constructores públicos y los mutadores guardan;
  el constructor de JPA no valida.
- [Duplicación de límites web/dominio diverge en el futuro] → Los límites
  viven en un solo sitio por capa y el `design` fija que ambos espejan BD;
  un cambio de límite debe tocar ambos (y la migración si aplica).

## Migration Plan

Cambio puramente de código, sin migración ni despliegue especial:
implementar guards, excepciones y handler, ajustar callers y tests,
ejecutar la suite backend. Rollback: revertir el commit; no hay estado
persistido nuevo que deshacer.
