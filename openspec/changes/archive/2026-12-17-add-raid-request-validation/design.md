# Design

## Context

La API de raids acepta cualquier cuerpo en `POST /api/v1/raids`: el record
`RaidCreateRequest` no tiene anotaciones, el controller no lleva `@Valid` y el
proyecto no incluye `spring-boot-starter-validation` (ver proposal.md — Why).
Restricciones del estado actual que moldean el enfoque:

- El proyecto ya tiene un contrato de error estándar: `ErrorResponse(status, message)`
  devuelto por los `@RestControllerAdvice` existentes, y el frontend lee
  `e.error.message` para mostrar el error en un snackbar.
- `RaidService.validateSchedule` ya rechaza horas fuera de la ventana (ahora..+3h)
  con 400 comparando contra el reloj del servidor.
- Los límites de formulario del frontend (ronda 1–6, confirmados 1–20) no tienen
  equivalente en el backend.
- El esquema `V3__create_raid_tables.sql` marca `NOT NULL` en `boss_name`,
  `gym_color`, `raid_time` y longitudes (`VARCHAR(255)`, `VARCHAR(10)`); los
  incumplimientos hoy producen 500 (`DataIntegrityViolationException`).

## Goals / Non-Goals

**Goals:**

- Rechazar con 400 y mensaje descriptivo todo cuerpo de creación que incumpla las
  restricciones de campos, sin persistir la raid.
- Mantener el contrato de error observable (`ErrorResponse`) que ya consume el
  frontend.
- Tests de validación que no necesiten PostgreSQL (independientes del hallazgo B2).

**Non-Goals:**

- Unificar globalmente los exception handlers a `ProblemDetail` (roadmap semana 4
  del informe).
- Validar `gymColor` contra los colores conocidos del frontend (decisión adoptada:
  solo presencia y longitud máxima).
- Comprobar la existencia de `bossId` contra el catálogo de Pokémon (solo se exige
  positivo; la tabla `pokemon` es un catálogo local, no una autoridad de integridad
  con FK).
- Mover la validación de la ventana horaria a la capa web.
- Cambios en el frontend o en la base de datos.

## Decisions

1. **Dependencia `spring-boot-starter-validation`.** El starter de Spring Boot
   (versión gestionada por el parent 4.1.1) añade Hibernate Validator; sin él,
   Bean Validation no puede funcionar. Alternativa considerada: validar a mano en
   el servicio — descartada por replicar lo que el framework ya resuelve y por
   dejar el error fuera del punto de entrada.

2. **Cuerpo del 400: `ErrorResponse`, no `ProblemDetail`.** La respuesta por
   defecto de Spring para `MethodArgumentNotValidException` hoy tendría forma
   `ProblemDetail` (RFC 9457), donde el frontend perdería el mensaje (lee
   `error.message`) y mostraría el texto genérico. Se añade un handler de
   `MethodArgumentNotValidException` que devuelva `ErrorResponse(status, message)`
   con el mensaje de la violación más relevante, coherente con los 400 actuales
   (`IllegalArgumentException` vía `GymExceptionHandler`). Alternativa considerada:
   aceptar `ProblemDetail` y adaptar el frontend — descartada: mezclaría dos formatos
   de error en la misma API y adelantaría un cambio (la unificación global) que el
   informe planifica aparte.

3. **Ubicación del handler: `RaidExceptionHandler`.** El advice de raids ya
   documenta el manejo de errores de esta API y es global en la práctica; añadir
   ahí el handler de validación mantiene la pertenencia al dominio raid en vez de
   ensanchar `GymExceptionHandler` (cuyo ámbito es gimnasios) o crear un advice
   nuevo de una sola clase.

4. **`validateSchedule` se queda en `RaidService`.** La ventana horaria compara
   contra el reloj del servidor: es regla de dominio, ya está testeada y devuelve
   400. `@NotNull` en `raidTime` solo aporta fast-fail uniforme con el resto de
   campos. Alternativa considerada: validador custom de ventana en la capa web —
   descartada: movería lógica de reloj al formato del cuerpo sin beneficio
   observable.

5. **Restricciones espejo del esquema y del frontend.** `@NotNull` en `gymId`,
   `nivelId`, `raidTime` y `gymColor`; `@NotBlank` + `@Size(max = 255)` en
   `bossName`; `@Size(max = 10)` en `gymColor`; `@Positive` en `bossId`;
   `@Size(max = 2)` en `bossTypes`; `@Min(1) @Max(6)` en `round`; `@Min(1)
   @Max(20)` en `initialConfirmed`. Los rangos de `round`/`initialConfirmed`
   provienen de los límites del formulario (mismos valores), no del esquema (que
   solo exige `NOT NULL`).

6. **Tests con `@WebMvcTest(RaidController)` y `RaidService` mockeado.** Verifican
   el 400 por violación sin arrancar la base de datos, de modo que este change no
   depende del trabajo de Testcontainers del hallazgo B2. Alternativa considerada:
   `@SpringBootTest` — descartada: exige PostgreSQL externo sembrado (hallazgo B2).

## Risks / Trade-offs

- `gymColor` admite cualquier valor de ≤ 10 caracteres (p. ej. `"morado"`) → se
  persiste como dato basura. Aceptado por decisión explícita; si molesta, la
  migración a enum/`@Pattern` es additive y no rompe el contrato 400 existente.
- Los mensajes de violación los genera Hibernate Validator (en inglés por defecto
  salvo customización). Se aceptan los mensajes por defecto para este change;
  customizarlos a español queda como mejora futura no bloqueante.
- `bossId` positivo pero inexistente en el catálogo sigue produciendo 201 (sin FK
  que lo impida). Fuera de alcance; listado en Non-Goals para que no se confunda
  con un olvido.
- La dependencia nueva incrementa ligeramente el tamaño del artefacto → aceptable
  (Hibernate Validator ya es el validador estándar del ecosistema Spring).

## Migration Plan

Cambios aditivos y sin estado: no hay migración de datos ni pasos de despliegue
especiales. Rollback: revert del commit (la API vuelve a comportamiento anterior,
menos estricto).