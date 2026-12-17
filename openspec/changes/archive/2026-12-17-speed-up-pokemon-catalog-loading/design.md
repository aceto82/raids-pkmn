# Design

## Context

Ver `proposal.md` (sección Why). Estado verificado en `pokemon/data/PokemonDataLoader.java`:

- `@PostConstruct load()` carga el mapa de tipos (recurso local) e intenta `fetchFromPokeApi()` (~14 páginas secuenciales vía `RestClient`, connect-timeout 2s / read-timeout 5s por llamada); ante `RuntimeException` cae a `loadSnapshot()` (recurso empaquetado `pokemon.data.resource`, default `classpath:pokemons.json`).
- `getPokemons()` hace `if (pokemons == null) load()`: camino lazy muerto en producción (`@PostConstruct` siempre inicializa; si el snapshot también falla, el arranque falla y la app nunca sirve).
- Constructor con 6 `@Value` (fuera de alcance — punto 4 del informe) y constructor package-private para tests con `RestClient` inyectado (hoy `MockRestServiceServer`).
- Los 6 tests `@SpringBootTest` cargan el contexto completo → hoy hacen llamadas de red reales a PokeAPI en su arranque (o caen al snapshot si no hay red). `PokemonDataLoaderTest` es unitario: llama a `load()` directamente con expectations sobre MockRestServiceServer.
- El snapshot (`src/main/resources/pokemons.json`) tiene la misma forma que el catálogo derivado de la API (id, nombre, tipos, `spriteUrl`, `sprites` con `front_default`/`front_shiny`).

## Goals / Non-Goals

**Goals:**

- Arranque rápido y hermético: cero red en el camino crítico (snapshot local).
- Refresco desde PokeAPI después del arranque, aislado: al éxito reemplazo atómico del catálogo; al fallo se conserva el snapshot.
- Eliminar el camino lazy muerto (invariante explícito: catálogo no null tras `@PostConstruct`).

**Non-Goals:**

- Caché del catálogo en BD con refresh programado (opción mayor; ver Open Questions).
- `@ConfigurationProperties` para los 6 `@Value` del constructor (punto 4 del informe, change aparte).
- Refresh periódico (solo hay uno tras cada arranque).
- Virtual threads (punto 6 del informe, change aparte).

## Decisions

### D1. Snapshot-first en el arranque

`@PostConstruct` queda como: tipos + snapshot (ambas lecturas locales). El snapshot pasa de fallback a fuente inmediata; su forma es idéntica a la del catálogo derivado de la API, así que la API no cambia. `loadSnapshot()` sigue lanzando `IllegalStateException` si el recurso falta (el arranque falla igual que hoy — un snapshot corrupto debe fallar ruidosamente).

### D2. Refresco asíncrono con `ApplicationReadyEvent` + hilo dedicado

Nuevo método `refreshFromPokeApi()` (reutiliza `fetchFromPokeApi()`, mismo `RestClient` → mockeable) invocado desde un `@EventListener(ApplicationReadyEvent)` que lo ejecuta en un único hilo daemon dedicado. Se descarta `@Async`/`@EnableAsync` (infraestructura para un solo trabajo) y virtual threads (consideración aparte, punto 6 del informe).

### D3. Intercambio atómico del catálogo

La referencia al catálogo pasa a `volatile` (o `AtomicReference`): el refresco reemplaza la lista entera al éxito. `fetchFromPokeApi()` ya lanza `IllegalStateException` con catálogo vacío (guarda existente) → ante API vacía o fallida se conserva el snapshot.

### D4. Fallo del refresco: conservar snapshot, sin reintento

`log.warn` con el motivo y se sigue sirviendo el snapshot. Sin reintentos: el siguiente arranque reintenta; mientras tanto el snapshot basta (hoy ya es el fallback).

### D5. Eliminar el camino lazy muerto

`getPokemons()` devuelve la referencia directamente; el javadoc documenta el invariante (no null tras `@PostConstruct`). Se elimina la rama `if (pokemons == null) load()` (código muerto no thread-safe).

### D6. Hermeticidad de los tests: propiedad `pokemon.api.refresh-on-startup`

Propiedad nueva (default `true`) que el listener consulta antes de refrescar. Los 6 tests `@SpringBootTest` la desactivan con `properties = "pokemon.api.refresh-on-startup=false"`: evita llamadas de red en segundo plano durante los tests y canjeos de catálogo a mitad de ejecución (que podrían cambiar `totalElements` y volver flakys las aserciones). Los tests unitarios del loader invocan `refreshFromPokeApi()` directamente con MockRestServiceServer.

## Risks / Trade-offs

- [El catálogo puede estar "en snapshot" los primeros segundos tras el arranque] → Misma forma y datos (el snapshot es una copia reciente del Pokédex); la ventana es corta y el endpoint queda disponible de inmediato (mejor que hoy, que bloquea el arranque).
- [Refresco en segundo plano durante tests] → Desactivado vía propiedad en los `@SpringBootTest` (D6).
- [Superficie de configuración adicional] → Una bandera con default seguro y documentada en javadoc.
- [Snapshot envejece con el tiempo] → Igual que hoy (ya es el fallback); el refresco de cada arranque lo alinea con la API cuando hay red. Refresh periódico/BD = evolución futura.

## Migration Plan

Desplegable único, sin estado ni migración de datos. Rollback: revert del commit.

## Open Questions

- ¿Refresh periódico o caché en BD si el catálogo necesita actualizarse sin deploy? No bloquea nada aquí: el snapshot-first ya resuelve el arranque.
