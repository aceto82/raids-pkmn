# Tasks

## 1. Validación de `SecurityProperties` y CORS

- [x] 1.1 Agregar `@Validated` y restricciones a `SecurityProperties` (`allowedOrigins` no nula, no vacía y con elementos no blank; `frontendOrigin` sin restricción) y verificar que el bind válido de `application.yml` sigue funcionando
- [x] 1.2 Agregar guardia defensiva `null -> List.of()` en el constructor de `ReturnUrlFilter` y verificar que `ReturnUrlFilterTest` sigue en verde
- [x] 1.3 Reemplazar `allowedHeaders: ["*"]` por `List.of("Accept", "Content-Type")` en `KeycloakSecurityConfig` y verificar que el bean CORS se crea con credenciales y orígenes configurados
- [x] 1.4 Agregar prueba de contexto (`ApplicationContextRunner` o slice) que verifique el fallo de arranque con `allowedOrigins` ausente/vacía y con un elemento en blanco, y el arranque OK con configuración válida

## 2. Validación de `PokemonProperties`

- [x] 2.1 Agregar `@Validated` con cascada `@Valid` y restricciones estrictas a `PokemonProperties` (`Api`/`Data`: `@NotBlank`, `@NotNull`, `@Positive` para enteros, `@Min(1)`, `@PositiveDuration` propia en `shared/validation` para `Duration` — el `@Positive` de Jakarta no los acepta: HV000030) y verificar que el bind válido de `application.yml` sigue funcionando
- [x] 2.2 Eliminar el clamp `Math.max(1, ...)` de `PokemonDataLoader` (redundante con `@Min(1)`) y verificar que `PokemonDataLoaderTest` y `PokemonCatalogRefreshJobTest` siguen en verde
- [x] 2.3 Agregar prueba de contexto que verifique el fallo de arranque con `baseUrl`/`resource` ausentes, `pageSize` o `maxAttempts` no positivos y timeout ausente o no positivo, y el arranque OK con configuración válida

## 3. Verificación

- [x] 3.1 Ejecutar la suite de tests del backend y verificar que no hay regresiones (`./mvnw test` o equivalente)
- [x] 3.2 Ejecutar `openspec validate harden-configuration-properties-validation --strict` y verificar que el cambio es válido
