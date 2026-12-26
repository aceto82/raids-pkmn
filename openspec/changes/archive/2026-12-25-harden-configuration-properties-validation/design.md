# Design

## Context

Ver `proposal.md` (motivo) y `revisiones/2026-12-23-informe-revision-backend.md`
(hallazgo #12). Estado actual: `SseProperties` ya usa `@Validated` + `@Min(1)` como
patrón de referencia; `SecurityProperties` y `PokemonProperties` son records con
`@ConfigurationProperties` sin validación. `spring-boot-starter-validation` ya está en el
`pom`, por lo que no se agregan dependencias. La validación con `@Validated` solo aplica al
bind de Spring: la construcción directa de los records (tests unitarios) la bypassa.

## Goals / Non-Goals

**Goals:**

- Fallo de arranque con error de configuración claro ante `app.security.*` o `pokemon.*`
  ausentes/inválidos.
- Cerrar el wildcard de headers CORS con credenciales.
- Mantener intactos los defaults de `application.yml` y el comportamiento de arranque válido.

**Non-Goals:**

- Cambios en la API REST, en el frontend o en la resolución de `resolvedFrontendOrigin()`
  (solo se estrecha su entrada: `allowedOrigins` ya no puede ser nula/vacía vía bind).
- Validar la sintaxis de URLs (`baseUrl`, orígenes) más allá de no blank; no se introduce
  un validador custom.
- Otros hallazgos del informe (Clock, dominios anémicos, SSE, etc.).

## Decisions

### D1. `@Validated` + Bean Validation en los records de propiedades

Agregar `@Validated` (de `org.springframework.validation.annotation`) a
`SecurityProperties` y `PokemonProperties`, con restricciones Jakarta en los componentes del
record. Es el mismo patrón que `SseProperties` y el recomendado por la skill
`java-springboot` (`references/configuration.md`): el bind falla al arrancar en vez de
propagar valores inválidos. Alternativa descartada: validar manualmente en cada consumidor
(fragil, ya ocurrió con `ReturnUrlFilter`).

### D2. `allowedOrigins` obligatoria y no vacía; `frontendOrigin` opcional

`allowedOrigins` con `@NotNull` + `@NotEmpty` y elementos no blank. `frontendOrigin` sin
restricción: su default vacío es intencional (`application.yml` + fallback de
`resolvedFrontendOrigin()`). Con `allowedOrigins` garantizada, el fallback a
`DEFAULT_FRONTEND_ORIGIN` solo queda como defensa residual, sin cambios de comportamiento
para configuraciones válidas. Alternativa descartada: tolerar vacío y blindar consumidores,
porque dejaría la seguridad (orígenes CORS y `returnUrl`) dependiente de guardias dispersas.

### D3. `PokemonProperties` estricto con cascada `@Valid`

`api` y `data` con `@NotNull` + `@Valid` para que la validación cascadee a los records
anidados. En `Api`: `baseUrl` `@NotBlank`, `pageSize` `@Positive`, `connectTimeout`,
`readTimeout`, `refreshInterval` e `initialBackoff` `@NotNull` + `@PositiveDuration`
(restricción propia en `shared/validation`: el `@Positive` de Jakarta solo acepta tipos
numéricos y Hibernate Validator lanza HV000030 con `Duration`), `maxAttempts` `@Min(1)`.
En `Data`: `resource` `@NotBlank`. El clamp `Math.max(1, ...)` de
`PokemonDataLoader` se elimina: con `@Min(1)` ya no puede recibir `0` vía bind, y mantenerlo
ocultaría el error que la validación debe exponer. Alternativa descartada: solo
`@NotNull`/`@NotBlank` (dejaría `pageSize=0` o `maxAttempts=0` arrancando degradado).

### D4. CORS con headers explícitos

`allowedHeaders` pasa de `List.of("*")` a `List.of("Accept", "Content-Type")`: son los
únicos headers que el frontend envía (verificado en `frontend/src`: `Accept` en el servicio
de geocoding y `Content-Type` implícito en los JSON; la sesión va por cookie, sin
`Authorization`). Se conservan `allowCredentials(true)`, métodos y `maxAge`. Si el frontend
necesita un header nuevo, se agrega explícitamente a la lista — cambio visible y revisable,
no un wildcard silencioso.

### D5. Guardia defensiva en `ReturnUrlFilter` (defensa en profundidad)

El constructor pasa `allowedOrigins == null ? List.of() : allowedOrigins`. Con D2 el bind ya
garantiza no nulo, pero la construcción directa (tests existentes) bypassa la validación y la
guardia evita un NPE sin costo. No sustituye a D1/D2: solo cubre el camino no-Spring.

### D6. Pruebas de fail-fast a nivel de contexto

Las pruebas unitarias actuales construyen los records directamente y no ejercen la
validación. Se agregan pruebas con `ApplicationContextRunner` (o equivalente de slice) que
bindean una propiedad inválida (lista vacía, `pageSize=0`, `maxAttempts=0`, `Duration`
ausente) y verifican que el contexto falle al arrancar, más un caso válido que arranque.
Las pruebas existentes de `ReturnUrlFilter`, `PokemonDataLoader` y
`PokemonCatalogRefreshJob` se mantienen sin cambios de comportamiento.

## Risks / Trade-offs

- [Un despliegue con `APP_SECURITY_ALLOWED_ORIGINS` vacío o sin la ENV pasa de arrancar
  degradado a no arrancar] → Mitigación: es el comportamiento buscado (fail-fast) y el
  default de `application.yml` cubre el desarrollo local; documentado como BREAKING en la
  proposal.
- [La validación de records depende de cómo Bean Validation mapea las anotaciones de
  componentes a parámetros del constructor] → Mitigación: `SseProperties` ya demuestra el
  patrón en este proyecto; las pruebas de D6 verifican el fallo real de arranque, no solo la
  presencia de anotaciones.
- [Un header nuevo del frontend quedaría bloqueado por CORS] → Mitigación: lista explícita
  versionada en `KeycloakSecurityConfig`; el preflight de navegador lo hace visible de
  inmediato en desarrollo.

## Migration Plan

Sin migración de datos ni de API. Despliegue: publicar el backend; los entornos con
configuración válida no requieren cambios. Rollback: revertir el cambio (los defaults de
`application.yml` siguen siendo válidos).
