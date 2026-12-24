# Spec Delta

## ADDED Requirements

### Requirement: Invariantes de la raid garantizados en el dominio
El sistema SHALL rechazar la creación de una raid cuyos campos incumplen los
invariantes del dominio, independientemente de la capa por la que entre la
petición.

#### Scenario: Identificador de jefe no positivo
- **WHEN** se intenta crear una raid con `bossId` menor o igual que cero
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Ronda o confirmados iniciales fuera de rango
- **WHEN** se intenta crear una raid con `round` fuera de 1–6 o
  `initialConfirmed` fuera de 1–20
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Color de gimnasio no permitido
- **WHEN** se intenta crear una raid con un `gymColor` distinto de `blue`,
  `red`, `yellow` o `white`
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Nombre del jefe ausente o demasiado largo
- **WHEN** se intenta crear una raid con `bossName` en blanco o de más de
  255 caracteres
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Referencias o instantes ausentes
- **WHEN** se intenta crear una raid sin `gymId`, sin `levelId`, sin
  `createdBy`, sin `raidTime` o sin `createdAt`
- **THEN** la respuesta es HTTP 400 y la raid no se crea

### Requirement: Normalización y validación de los tipos de jefe
El sistema SHALL normalizar `bossTypes` al crear una raid y rechazar los
valores malformados en vez de persistirlos.

#### Scenario: Tipos con espacios y duplicados
- **WHEN** se crea una raid con tipos como `[" fire ", "fire", "flying"]`
- **THEN** la respuesta es HTTP 201 y los tipos persistidos son `fire` y
  `flying`, sin espacios ni duplicados

#### Scenario: Tipo en blanco o nulo
- **WHEN** se crea una raid con un elemento de `bossTypes` en blanco o nulo
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Tipo con coma
- **WHEN** se crea una raid con un elemento de `bossTypes` que contiene una
  coma
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Demasiados tipos o CSV demasiado largo
- **WHEN** se crea una raid con más de 2 tipos o cuyo CSV de tipos supera
  los 100 caracteres
- **THEN** la respuesta es HTTP 400 y la raid no se crea

#### Scenario: Tipos ausentes
- **WHEN** se crea una raid sin `bossTypes`
- **THEN** la respuesta es HTTP 201 y la raid se crea sin tipos
