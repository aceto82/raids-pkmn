# Design

## Context

Ver `proposal.md` (sección Why). Estado verificado en el código:

- `application.yml` es la única fuente de configuración (`application.properties` ya no existe). Declara `app.security.allowed-origins` y `app.security.frontend-origin` (ambos con placeholder de ENV y default `http://localhost:4200`), y `pokemon.api.*` (base-url, page-size, connect-timeout, read-timeout); `pokemon.data.*` no está declarado en el yml (solo defaults en los `@Value`).
- El parseo de `allowed-origins` (`split(",") + map(trim) + filter(hasText)`) está triplicado: `ReturnUrlFilter` (constructor), `KeycloakSecurityConfig.corsConfigurationSource` (bean method) y `HomeController.parseOrigins` (método privado).
- Resolución dividida del origen del frontend: logout usa `frontend-origin`; `HomeController` usa el primer `allowed-origins` + fallback hardcodeado `http://localhost:4200`. El default `localhost:4200` vive en 3 sitios (yml, `@Value` de KeycloakSecurityConfig, hardcode de HomeController).
- `PokemonDataLoader`: 7 `@Value` en el constructor (9 parámetros en total); `KeycloakSecurityConfig` tiene 2 `@Value` más de `spring.security.oauth2.*` (fuera de alcance).
- Tests: solo `ReturnUrlFilterTest` construye clases afectadas directamente; `PokemonDataLoaderTest` usa el constructor package-private; el resto son `@SpringBootTest` property-driven.

## Goals / Non-Goals

**Goals:**

- Consumo tipado y único de `app.security.*` y `pokemon.*` vía `@ConfigurationProperties` (el yml y las ENV siguen siendo la fuente de los valores; no cambian de claves).
- Una sola resolución del origen del frontend: home, logout y CORS consistentes ante cualquier combinación de configuración.
- Eliminar las tres copias de parseo y el fallback hardcodeado.

**Non-Goals:**

- Los 2 `@Value` de `spring.security.oauth2.*` (namespace de Spring; bindarlos bajo `app.security` sería semánticamente incorrecto).
- Cambios en claves de configuración o en las ENV (mismas claves, mismo comportamiento esperado).
- Paginación/exception handling (ya cerrados en cambios anteriores).

## Decisions

### D1. `SecurityProperties` en `com.raids.pkmn.security`

Record `@ConfigurationProperties(prefix = "app.security")` con `List<String> allowedOrigins` (Spring bindea el string con comas automáticamente via conversión) y `String frontendOrigin`. Vive junto a sus consumidores (`ReturnUrlFilter`, `KeycloakSecurityConfig`); `HomeController` (paquete `web`) ya depende de `security` (importa `ReturnUrlFilter.SESSION_ATTRIBUTE`), así que no hay acoplamiento nuevo.

### D2. Resolución del origen del frontend (opción 1 confirmada)

`resolvedFrontendOrigin()` = `frontendOrigin` explícito (no vacío) ?: primer `allowedOrigins` ?: `http://localhost:4200` (constante en un único sitio). Consecuencia en `application.yml`: `frontend-origin` pasa a default **vacío** (`${APP_SECURITY_FRONTEND_ORIGIN:}`) — si mantuviera el default `localhost:4200`, la resolución nunca vería el campo vacío y el split-brain persistiría al configurar solo `allowed-origins`. Con el default vacío:
- Sin configurar nada → `allowed-origins` default `localhost:4200` → resuelto `localhost:4200` (igual que hoy).
- Solo `allowed-origins=https://app.example.com` → resuelto `https://app.example.com` → home + logout + CORS consistentes.
- `frontend-origin` explícito → override para home y logout.

### D3. `PokemonProperties` anidado en `com.raids.pkmn.pokemon.data`

Record `@ConfigurationProperties(prefix = "pokemon")` con anidados `Api` (baseUrl, pageSize, connectTimeout, readTimeout, refreshOnStartup) y `Data` (resource, typesResource): un solo bean inyectable en `PokemonDataLoader` (constructor de 9 parámetros → 4: ResourceLoader, ObjectMapper, PokemonProperties, RestClient). `Duration` se bindea automáticamente desde `2s`/`5s`.

**Defaults en el yml**: las claves `pokemon.data.*` (hoy solo con default en los `@Value`) se declaran en `application.yml` con los valores actuales (`classpath:pokemons.json`, `classpath:pokemon-types.json`) — el yml queda como fuente única de los defaults (coherente con D2 y con "el yml es la fuente"). Si faltaran claves obligatorias, el bind da `null` y el loader falla de forma visible al arrancar (fail-fast: un catálogo sin recurso es un error de configuración que debe fallar ruidosamente, como ya hace `loadSnapshot`).

### D4. `@EnableConfigurationProperties` explícito en la aplicación principal

`@EnableConfigurationProperties({SecurityProperties.class, PokemonProperties.class})` en la clase de arranque. La alternativa `@ConfigurationPropertiesScan` se probó y **falla en los slices `@WebMvcTest`**: el escaneo del registrar queda sujeto a los `TypeExcludeFilters` del slice, que descartan los records `@ConfigurationProperties` (no son componentes web), y `ReturnUrlFilter` (un `Filter`, sí incluido por el slice) se queda sin su dependencia (`RaidCreateRequestValidationTest`, 11 errores de contexto). El registro explícito vía `EnableConfigurationPropertiesRegistrar` no pasa por el escaneo de componentes y funciona tanto en la aplicación completa como en los slices (verificado).

### D5. Bean CORS de `KeycloakSecurityConfig`

El bean `corsConfigurationSource` recibe `SecurityProperties` como parámetro del método `@Bean` (Spring inyecta beans en parámetros de métodos `@Bean`, igual que hoy recibe el string con `@Value`). El logout usa `resolvedFrontendOrigin()`. Los 2 `@Value` de `spring.security.oauth2.*` se quedan como están (Non-Goal).

## Risks / Trade-offs

- [Regresión de binding (claves ENV o relaxed binding)] → Las claves y ENV no cambian; los tests `@SpringBootTest` (property-driven) verifican que el contexto arranca y funciona.
- [`pokemon.data.*` fail-fast si falta la clave] → Claves declaradas en el yml (D3); el fail-fast es el comportamiento correcto ante configuración incompleta.
- [`ReturnUrlFilterTest` y `PokemonDataLoaderTest` se rompen al cambiar constructores] → Tareas de adaptación explícitas (3.1, 3.2).
- [El default vacío de `frontend-origin` sorprende a quien lea el yml] → Comentario en el yml explicando la resolución (D2).

## Migration Plan

Sin cambios de despliegue: mismas claves y ENV; el yml solo ajusta el default de `frontend-origin` y añade `pokemon.data.*`. Rollback: revert del commit.

## Open Questions

Ninguna: la decisión de resolución (D2) y el alcance (C1: A + B) están confirmados.
