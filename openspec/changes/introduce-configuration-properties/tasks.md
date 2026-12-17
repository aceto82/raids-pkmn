# Tasks

## 1. Propiedades de seguridad (`app.security`)

- [x] 1.1 Crear el record `SecurityProperties` en `com.raids.pkmn.security` (`@ConfigurationProperties(prefix = "app.security")`, design D1): `List<String> allowedOrigins`, `String frontendOrigin` y el método derivado `resolvedFrontendOrigin()` = `frontendOrigin` explícito ?: primer `allowedOrigins` ?: constante `http://localhost:4200` (design D2). Verificación: compila.
- [x] 1.2 En `ReturnUrlFilter`, inyectar `SecurityProperties` y usar `allowedOrigins()` directamente (eliminar el `@Value` y el parseo manual). Verificación: compila.
- [x] 1.3 En `KeycloakSecurityConfig`, el bean `corsConfigurationSource` usa `SecurityProperties.allowedOrigins()` (parámetro del método `@Bean`, design D5) y el logout usa `resolvedFrontendOrigin()`; eliminar los 2 `@Value` de `app.security` (conservar los de `spring.security.oauth2.*`). Verificación: compila.
- [x] 1.4 En `HomeController`, inyectar `SecurityProperties`; eliminar `parseOrigins` y el fallback hardcodeado; `defaultFrontendOrigin` = `resolvedFrontendOrigin()`. Verificación: compila.
- [x] 1.5 En `application.yml`, `frontend-origin` pasa a default vacío (`${APP_SECURITY_FRONTEND_ORIGIN:}`) con comentario explicativo de la resolución (design D2); añadir `@EnableConfigurationProperties({SecurityProperties.class, PokemonProperties.class})` a la aplicación principal (design D4). Verificación: compila y los tests de security (`KeycloakSecurityConfigTest`, `ReturnUrlFilterTest`, `SessionCookieAttributesTest`) siguen en verde.

## 2. Propiedades de Pokémon (`pokemon.*`)

- [x] 2.1 Crear el record `PokemonProperties` en el paquete `pokemon.data` (`@ConfigurationProperties(prefix = "pokemon")`) con anidados `Api` (baseUrl, pageSize, connectTimeout, readTimeout, refreshOnStartup) y `Data` (resource, typesResource) (design D3); declarar en `application.yml` las claves `pokemon.data.resource` y `pokemon.data.types-resource` con los valores actuales (`classpath:pokemons.json`, `classpath:pokemon-types.json`). Verificación: compila.
- [x] 2.2 En `PokemonDataLoader`, el constructor público recibe `PokemonProperties` (más ResourceLoader, ObjectMapper y RestClient): eliminar los 7 `@Value` y construir el `RestClient` desde las propiedades (design D3). Verificación: compila.

## 3. Tests y verificación

- [x] 3.1 Adaptar `ReturnUrlFilterTest` al nuevo constructor (construir `SecurityProperties` en vez del string).
- [x] 3.2 Adaptar `PokemonDataLoaderTest.newLoader` al constructor nuevo (construir `PokemonProperties` con pageSize 2 y refresh desactivado).
- [x] 3.3 Backend completo en verde: `mvn -B -ntp test`.
