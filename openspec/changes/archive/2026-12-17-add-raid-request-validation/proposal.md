# Proposal

## Why

La API de creación de raids no valida ningún campo del cuerpo: un `POST` con
`bossName` o `gymColor` nulos llega a la base de datos y falla contra las columnas
`NOT NULL` (`DataIntegrityViolationException` → **500 con stack trace**), y valores
como `round: -3` o `initialConfirmed: -99` se persisten sin resistencia produciendo
**201 con datos basura** (conteos de confirmados que pueden quedar negativos). El
frontend limita los campos (ronda 1–6, confirmados 1–20) pero el backend no impone
ningún límite, de modo que cualquier cliente que no sea la propia UI puede corromper
el estado. Es el hallazgo B1 del informe de revisión consolidado
(`revisiones/2026-12-16-informe-revision-consolidado.md`).

## What Changes

- Añadir la dependencia `spring-boot-starter-validation` al backend (hoy no existe,
  así que Bean Validation ni siquiera podría funcionar).
- Anotar `RaidCreateRequest` con restricciones coherentes con el esquema de la base
  de datos y los límites del frontend:
  - `@NotNull` en `gymId`, `nivelId` y `raidTime`.
  - `@NotBlank` + `@Size(max = 255)` en `bossName` (columna `VARCHAR(255)`).
  - `@NotNull` + `@Size(max = 10)` en `gymColor` (columna `VARCHAR(10)`); **no** se
    valida contra los colores conocidos del frontend (decisión adoptada: solo
    longitud y presencia).
  - `@Positive` en `bossId`.
  - `@Size(max = 2)` en `bossTypes` (el esquema documenta como máximo 2 tipos).
  - `@Min(1)` + `@Max(6)` en `round` y `@Min(1)` + `@Max(20)` en `initialConfirmed`
    (mismos límites que el formulario del frontend).
- Añadir `@Valid` al parámetro `@RequestBody` de `RaidController.create`.
- Añadir un handler de `MethodArgumentNotValidException` que devuelva **400** con el
  `ErrorResponse(status, message)` estándar del proyecto: el frontend lee
  `e.error.message` para el snackbar, y la respuesta por defecto de Spring (hoy
  `ProblemDetail`) perdería el mensaje. La unificación global de handlers a
  `ProblemDetail` queda fuera de este change.
- La validación de la ventana horaria (`RaidService.validateSchedule`) **se mantiene
  en el servicio**: compara contra el reloj del servidor y es una regla de dominio,
  no de formato del cuerpo. `@NotNull` en `raidTime` solo cubre el null.
- Tests de validación con `@WebMvcTest` y el servicio mockeado: verifican los 400 sin
  necesidad de PostgreSQL (independientes del hallazgo B2/Testcontainers).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `raid-service`: nuevo requirement que exige rechazar con **400** los cuerpos de
  creación de raid que incumplan las restricciones de los campos (ausencia de campos
  obligatorios, valores fuera de rango o de longitud). El requirement existente
  "Crear raid con validación de horario" no cambia su comportamiento observable
  (la ventana horaria sigue devolviendo 400 igual que hoy).

## Impact

- **Backend** (`backend/`):
  - `pom.xml`: nueva dependencia `spring-boot-starter-validation`.
  - `raid/web/RaidCreateRequest.java`: anotaciones de restricción.
  - `raid/web/RaidController.java`: `@Valid` en `create`.
  - `raid/web/RaidExceptionHandler.java` (o advice equivalente): handler de
    `MethodArgumentNotValidException` → 400 `ErrorResponse`.
  - Tests nuevos `@WebMvcTest` (no requieren base de datos).
- **API**: los cuerpos inválidos pasan de 500/201-basura a **400** con
  `{"status": 400, "message": "..."}`. No es breaking para clientes bien formados
  (la UI actual ya envía cuerpos válidos y ya interpreta `error.message`).
- **Frontend**: sin cambios.
- **Base de datos**: sin cambios (las restricciones son a nivel de API; los
  `NOT NULL`/longitudes existentes se mantienen como última línea de defensa).