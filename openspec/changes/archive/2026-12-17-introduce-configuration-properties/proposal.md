# Proposal

## Why

La configuración `app.security.*` se consume como string crudo vía `@Value` y se parsea a mano en tres sitios (`ReturnUrlFilter`, el bean CORS de `KeycloakSecurityConfig` y `HomeController`) con la misma lógica `split(",") + trim + filter` triplicada. El origen del frontend se resuelve de dos maneras distintas —el logout usa `app.security.frontend-origin` y el home usa el primer `allowed-origins` con un fallback hardcodeado a `http://localhost:4200`—, de modo que configurar solo `allowed-origins` deja home y logout apuntando a orígenes diferentes. Además, `PokemonDataLoader` acumula 7 `@Value` en su constructor. `application.yml` (única fuente de configuración desde que `application.properties` desapareció) ya declara todas estas claves: falta consumirlas de forma tipada y única.

## What Changes

- Nuevo `SecurityProperties` (`@ConfigurationProperties(prefix = "app.security")`): `allowedOrigins` (`List<String>`; Spring bindea automáticamente el string separado por comas) y `frontendOrigin`, más un método derivado `resolvedFrontendOrigin()` = `frontend-origin` explícito ?: primer `allowed-origins` ?: `http://localhost:4200`.
- `ReturnUrlFilter`, `KeycloakSecurityConfig` (CORS y logout) y `HomeController` inyectan `SecurityProperties` en vez de parsear el string crudo; desaparecen las tres implementaciones de parseo y el fallback hardcodeado de `HomeController`.
- El default `http://localhost:4200` se consolida en un único sitio (la resolución). En `application.yml`, `frontend-origin` pasa a default vacío (`${APP_SECURITY_FRONTEND_ORIGIN:}`) para que la resolución del código aplique el fallback; las claves y las ENV (`APP_SECURITY_ALLOWED_ORIGINS`, `APP_SECURITY_FRONTEND_ORIGIN`) no cambian.
- Nuevo `PokemonProperties` (`@ConfigurationProperties(prefix = "pokemon")`) con anidados `api` (baseUrl, pageSize, connectTimeout, readTimeout, refreshOnStartup) y `data` (resource, typesResource); `PokemonDataLoader` pasa de 9 parámetros de constructor a ~4 y pierde sus 7 `@Value`.
- `@ConfigurationPropertiesScan` en la aplicación principal.
- Fuera de alcance: los 2 `@Value` de `spring.security.oauth2.*` (namespace de Spring; bindarlos bajo `app.security` sería semánticamente incorrecto) y la unificación `application.properties`/`application.yml` (ya resuelta: el archivo de properties ya no existe).
- Sin cambios de comportamiento observable en la API ni en el frontend.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

(ninguna: ningún spec gobierna el binding interno de configuración; este change es un refactor interno puro — `skip_specs: true`)

## Impact

- **Backend — código**: nuevos `SecurityProperties` (paquete `security`, junto a sus consumidores — `HomeController` ya depende de ese paquete) y `PokemonProperties` (paquete `pokemon`); se modifican `ReturnUrlFilter`, `KeycloakSecurityConfig`, `HomeController` y `PokemonDataLoader`; `@ConfigurationPropertiesScan` en la aplicación principal.
- **Configuración**: `application.yml` conserva todas las claves; solo cambia el default de `frontend-origin` a vacío (la resolución del código aplica el fallback). ENV sin cambios.
- **Tests**: `ReturnUrlFilterTest` se adapta (construye el filter con `SecurityProperties`); `PokemonDataLoaderTest.newLoader` se adapta; los tests `@SpringBootTest` son property-driven y no cambian.
- **API/frontend**: sin cambios observables.
