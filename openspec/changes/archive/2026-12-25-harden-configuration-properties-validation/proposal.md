# Proposal

## Why

`SecurityProperties` y `PokemonProperties` se bindean sin validación (a diferencia de
`SseProperties`), así que una configuración ausente o inválida no falla al arrancar: propaga
`null`/`0` hasta los consumidores (`ReturnUrlFilter`, `KeycloakSecurityConfig`,
`PokemonDataLoader`), donde se manifiesta como NPE o degradación silenciosa en vez de un error
de configuración claro. El hallazgo #12 del informe de revisión backend
(`revisiones/2026-12-23-informe-revision-backend.md`) lo documenta, junto con el
`allowedHeaders: ["*"]` del CORS con credenciales.

## What Changes

- `SecurityProperties` (`app.security.*`): agregar `@Validated` y exigir `allowedOrigins`
  no nula y no vacía, con elementos no blank. `frontendOrigin` sigue siendo opcional (vacío
  por defecto, resuelto por `resolvedFrontendOrigin()`).
- `PokemonProperties` (`pokemon.*`): agregar `@Validated` con cascada `@Valid` a los records
  anidados `Api` y `Data` y restricciones estrictas: `baseUrl` y `data.resource` no blank,
  `pageSize` positivo, timeouts/`refreshInterval`/`initialBackoff` no nulos y positivos,
  `maxAttempts` >= 1. Eliminar el clamp defensivo `Math.max(1, ...)` de `PokemonDataLoader`,
  que queda redundante.
- CORS en `KeycloakSecurityConfig`: reemplazar `allowedHeaders: ["*"]` por la lista explícita
  que usa el frontend (`Accept`, `Content-Type`), manteniendo credenciales y orígenes
  configurados.
- `ReturnUrlFilter`: guardia defensiva `null -> List.of()` al construir, para que la
  construcción directa (p. ej. en tests, que bypassa la validación del bind) no pueda
  producir NPE.
- Pruebas de fail-fast a nivel de contexto de Spring (bind inválido -> fallo de arranque) para
  ambas propiedades, más los tests existentes de `ReturnUrlFilter`, `PokemonDataLoader` y
  `PokemonCatalogRefreshJob` sin cambios de comportamiento.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio endurece comportamiento ya cubierto por capabilities existentes. -->

### Modified Capabilities

- `backend-api-security`: la configuración de seguridad (`app.security.*`) se valida al
  arrancar (orígenes permitidos obligatorios y no vacíos) y el CORS solo permite los headers
  explícitos que usa el frontend, en vez del wildcard.
- `pokemon-service`: la configuración del catálogo (`pokemon.*`) se valida al arrancar; una
  configuración ausente o inválida impide el arranque en vez de fallar aguas abajo o degradar
  en silencio.

## Impact

- Backend únicamente; sin cambios de API REST ni de frontend.
- Archivos: `security/SecurityProperties.java`, `security/ReturnUrlFilter.java`,
  `security/KeycloakSecurityConfig.java`,
  `pokemon/adapter/out/catalog/PokemonProperties.java`,
  `pokemon/adapter/out/catalog/PokemonDataLoader.java` y tests nuevos/colocalizados.
- Sin dependencias nuevas: `spring-boot-starter-validation` ya está en el `pom`.
- **BREAKING** (solo para despliegues mal configurados): arrancar sin
  `APP_SECURITY_ALLOWED_ORIGINS` válido o con cualquier clave `pokemon.*` obligatoria
  ausente/inválida pasa a fallar en el arranque en vez de arrancar degradado.
