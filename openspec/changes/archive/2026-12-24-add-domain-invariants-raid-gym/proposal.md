# Proposal

## Why

Los constructores de `Raid` y `Gym` son asignación pura y toda la validación
de entrada vive en Bean Validation del borde web (hallazgo P2.6 del informe de
revisión backend de 2026-12-23). Cualquier caller que no pase por el
controller —un servicio futuro, un test, un job— puede crear entidades
inválidas, y la BD no tiene `CHECK` que lo impida. El caso más concreto es
`bossTypes`: solo se limita el tamaño de la lista (`@Size(max = 2)`), sin
validar los elementos, de modo que duplicados, blancos, tipos inventados o
elementos con comas llegan al CSV persistido.

## What Changes

- `Raid` y `Gym` validan sus invariantes en el constructor y en sus
  mutadores (`updateDetails`, `changeStatus`): nulos, blancos, rangos y
  longitudes espejo de los límites de BD ya declarados en la capa web.
- `Raid` recibe `bossTypes` como lista, la normaliza (recorta espacios,
  deduplica preservando orden) y rechaza elementos nulos, en blanco, con
  coma, más de 2 tipos o CSV resultante mayor que 100 caracteres. El
  vocabulario de tipos queda abierto (no se cierra a los 18 tipos conocidos).
- Las violaciones de invariantes lanzan excepciones de dominio
  (`InvalidRaidException`, `InvalidGymException`) que el
  `GlobalExceptionHandler` traduce a HTTP 400, en vez de degradarse a 500.
- La validación de Bean Validation en los DTO web se conserva como primera
  línea: los guards del dominio son defensa en profundidad, no un reemplazo.
- Sin cambios de contrato de la API para entradas válidas ni de esquema de
  base de datos.

## Capabilities

### New Capabilities

Ninguna.

### Modified Capabilities

- `raid-service`: los cuerpos de creación de raid inválidos en el dominio
  (tipos de jefe malformados, `gymColor` no permitido, rangos de ronda y
  confirmados, etc.) se rechazan con 400 aunque lleguen desde un caller que
  no pase por la validación web, y `bossTypes` se normaliza al persistir.
- `gym-service`: la creación y la moderación (edición de campos y cambio de
  estado) garantizan los invariantes del gimnasio en el dominio, rechazando
  datos inválidos con 400 en vez de persistirlos.

## Impact

- Backend: `raid/domain/Raid.java`, `gym/domain/Gym.java`, nuevas
  excepciones en `domain/exception/`, `shared/web/GlobalExceptionHandler`,
  y `RaidWriteService` (deja de hacer `String.join` de `bossTypes`).
- Tests: nuevo `RaidTest`, ampliación de `GymTest` y ajustes en
  `RaidWriteServiceTest`/`GymWriteServiceTest` si cambia la firma del
  constructor de `Raid`.
- Sin cambios en frontend, migraciones Flyway ni dependencias.
