# Tasks

## 1. Arranque snapshot-first

- [ ] 1.1 Modificar `PokemonDataLoader.load()` (`@PostConstruct`): cargar solo el mapa de tipos y el snapshot (eliminar el bloque try/catch que intenta PokeAPI primero; `loadSnapshot()` sigue lanzando `IllegalStateException` si el recurso falta). Verificación: compila.
- [ ] 1.2 Eliminar el camino lazy muerto en `getPokemons()` (devolver la referencia directamente; documentar el invariante "no null tras `@PostConstruct`" en el javadoc). Verificación: compila.

## 2. Refresco asíncrono desde PokeAPI

- [ ] 2.1 Hacer la referencia al catálogo intercambiable de forma segura (`volatile` o `AtomicReference`) (design D3).
- [ ] 2.2 Añadir `refreshFromPokeApi()` (reutiliza `fetchFromPokeApi()`; al éxito reemplazo atómico + `log.info` con el conteo de registros; al fallo `log.warn` conservando el snapshot, design D4) y un `@EventListener(ApplicationReadyEvent)` que consulte la propiedad `pokemon.api.refresh-on-startup` (default `true`) y ejecute el refresco en un único hilo daemon dedicado (design D2). Verificación: compila.

## 3. Tests y verificación

- [ ] 3.1 Adaptar `PokemonDataLoaderTest`: el arranque (`load()`) ya no espera requests HTTP (snapshot); añadir tests del refresco — éxito reemplaza el catálogo y fallo conserva el snapshot (MockRestServiceServer invocando `refreshFromPokeApi()` directamente).
- [ ] 3.2 Añadir `properties = "pokemon.api.refresh-on-startup=false"` a los 6 tests `@SpringBootTest` existentes (`KeycloakSecurityConfigTest`, `SessionCookieAttributesTest`, `PokemonControllerTest`, `NivelesControllerTest`, `RaidConfirmationJpaRepositoryTest`, `RaidControllerTest`) para hermeticidad (design D6). Verificación: los tests no hacen llamadas de red.
- [ ] 3.3 Backend completo en verde: `mvn -B -ntp test`.
