# Proposal

## Why

`PokemonDataLoader` carga el catálogo de ~1300 Pokémon de la PokeAPI de forma bloqueante en `@PostConstruct` (~14 páginas HTTP secuenciales, con connect-timeout de 2s y read-timeout de 5s por llamada): el arranque depende de la red externa y puede tardar minutos en el peor caso antes de caer al snapshot empaquetado. Además, el camino lazy de `getPokemons()` (`if (pokemons == null) load()`) no es thread-safe —aunque en producción es código muerto porque `@PostConstruct` siempre inicializa el catálogo— y el snapshot se usa solo como fallback en vez de como fuente inmediata.

## What Changes

- El arranque pasa a ser **snapshot-first**: `@PostConstruct` carga el snapshot empaquetado (lectura local, instantánea, sin red) y el catálogo queda disponible de inmediato.
- **Refresco asíncrono desde la PokeAPI** después del arranque (`ApplicationReadyEvent` en un hilo dedicado): al éxito, el catálogo en memoria se reemplaza de forma atómica con el Pokédex completo; al fallar, se conserva el snapshot y se loguea un warning (la app sigue sirviendo).
- La referencia al catálogo pasa a ser intercambiable de forma segura (referencia `volatile`/`AtomicReference`) y se elimina el camino lazy muerto de `getPokemons()`.
- Las URLs de sprites siguen derivándose determinísticamente del identificador (sin cambios) y el mapa de tipos se carga igual en el arranque (lectura local de recurso empaquetado).
- **No hay cambios** en la forma de la API, en el frontend ni en el shape de las respuestas.
- Fuera de alcance: caché del catálogo en BD con refresh programado (opción mayor), `@ConfigurationProperties` para los 6 `@Value` del constructor (punto 4 del informe, change aparte), refresh periódico (solo hay uno tras el arranque).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `pokemon-service`: el requirement "Catálogo de Pokémon desde PokeAPI" cambia de "cargar desde la PokeAPI al arrancar" a "cargar el snapshot al arrancar y refrescar de forma asíncrona desde la PokeAPI después del arranque".

## Impact

- **Backend — código**: `PokemonDataLoader` (carga del arranque, refresco asíncrono, referencia atómica del catálogo, eliminación del camino lazy); posible nueva clase colaboradora para el refresco si se prefiere separar responsabilidades (decisión en design).
- **Tests**: adaptar `PokemonDataLoaderTest` (arranque ya no hace red; el refresco es mockeable vía el `RestClient` inyectado) y verificar que los `@SpringBootTest` que levanten el contexto no disparen llamadas de red no esperadas durante el refresco.
- **API/frontend**: sin cambios observables salvo que el catálogo pueda estar "en snapshot" durante los primeros segundos tras el arranque (misma forma y mismos sprites; la PokeAPI solo añade registros nuevos que el snapshot ya contiene en su mayoría).
- **Operación**: el arranque deja de fallar o degradarse por lentitud de PokeAPI; un deploy en entorno sin red arranca con el snapshot inmediatamente.
