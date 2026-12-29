# Design

## Context

`PokemonDataLoader` (`adapter/out/catalog/`, 362 líneas) concentra tres
responsabilidades: (1) snapshot empaquetado al arrancar (`load`,
`loadSnapshot`, `SnapshotPokemon`/`SnapshotSprites`); (2) cliente HTTP de la
PokeAPI (`buildRestClient`, `fetchPokemonRefs`, `fetchTypesFromPokeApi`,
records `PokeApi*`, `extractId`, `toPokemonInfo`); (3) orquestación del
refresco (`refreshFromPokeApi` con guarda `AtomicBoolean`,
`refreshWithRetries` con backoff, `sleepInterruptibly`, `refreshAfterStartup`
en thread virtual, campo `volatile pokemons`).

Los consumidores son mínimos: `PokemonCatalogAdapter` solo llama
`getPokemons()`, y `PokemonCatalogRefreshJob` (`@Scheduled` 6 h) llama
`refreshFromPokeApi()` en línea, por lo que HTTP y backoff hoy bloquean el
hilo del scheduler (sin `TaskScheduler` configurado, Spring usa un pool de un
hilo). El spec `pokemon-service` ya garantiza todo el comportamiento: ciclo
todo-o-nada, reintento del ciclo completo, no solape y fallback al snapshot.
Motivación en `proposal.md`.

## Goals / Non-Goals

**Goals:**

- Separar el acceso a la PokeAPI en un `PokeApiClient` testeable de forma
  aislada con `MockRestServiceServer`.
- Dejar el loader como dueño exclusivo del estado en memoria (snapshot +
  swap atómico + guarda) y de los disparadores.
- Que ningún `Thread.sleep` ni llamada HTTP bloquee el hilo del scheduler.

**Non-Goals:**

- Cambiar comportamiento observable, endpoints, `PokemonProperties` ni
  `application.yml`.
- Reintentos por petición, caché, circuit breaker o cliente HTTP distinto de
  `RestClient`.
- Mover el cliente fuera de `adapter/out/catalog/` ni crear un puerto de
  aplicación: es un detalle de infraestructura dentro del mismo adapter de
  salida (hexagonal lite: el loader ya es el adapter; el cliente es su
  colaborador interno).

## Decisions

### D1. Contrato del cliente: `fetchCatalog() → List<Pokemon>` con reintento de ciclo

El cliente hace todo el ciclo en un método: paginar `/pokemon`, invertir
`/type` (ordenado por `slot`), derivar sprites y mapear a `Pokemon`. El
reintento con backoff exponencial vive dentro del cliente: ante un
`RuntimeException` reintenta el ciclo completo hasta `maxAttempts` y, al
agotarlos, relanza la última excepción sin devolver un catálogo parcial.
`sleepInterruptibly` se mueve con él; si el hilo es interrumpido, restaura el
flag y propaga la interrupción como fallo del ciclo.

Alternativas descartadas:

- **Devolver refs + mapa de tipos y fusionar en el loader**: el loader
  seguiría dependiendo de la forma de la PokeAPI y el reintento de ciclo
  quedaría partido entre dos clases.
- **Reintento por petición**: un fallo tardío en `/type/{name}` ya no
  reiniciaría el ciclo, rompiendo la garantía todo-o-nada del spec.
- **Dos fetches sin reintento y retry en el loader**: contradice la
  separación pedida; el loader volvería a conocer la política de reintentos.

### D2. La guarda anti-solape y el swap se quedan en el loader

`refreshFromPokeApi()` conserva el `AtomicBoolean`: intenta adquirirlo, llama
`fetchCatalog()` y solo al éxito asigna el `volatile pokemons` (atómico, todo
o nada). Si `fetchCatalog()` lanza tras agotar reintentos, el loader loguea un
warning y conserva el catálogo anterior. La guarda protege la *escritura* del
estado, no el HTTP, así que no se mueve al cliente; el cliente debe ser
reentrante y no asumir exclusión.

### D3. El job despacha en un thread virtual; el loader no despacha

`PokemonCatalogRefreshJob.refreshCatalog()` verifica `refreshEnabled` y
arranca `Thread.ofVirtual().name("pokemon-catalog-refresh").start(loader::refreshFromPokeApi)`,
igual que `refreshAfterStartup()`. `refreshFromPokeApi()` sigue siendo
síncrono y público: el despacho vive en los dos puntos de disparo, no dentro
del loader. Alternativa descartada: inyectar un `Executor` — agrega un bean
de configuración para un único uso; el thread virtual ad-hoc ya es el patrón
establecido en el arranque. Con `fixedDelay`, el siguiente ciclo se programa
desde que el despacho retorna, no desde que el refresco termina; la guarda
sigue impidiendo solapes si un refresco dura más que el intervalo.

### D4. Construcción y seams de test

`PokeApiClient` es `@Component` en `adapter/out/catalog/`. Su constructor
`@Autowired` recibe `PokemonProperties` y construye el `RestClient`
(base URL, timeouts de conexión y lectura) — `buildRestClient` se mueve
íntegro. Un segundo constructor público `(PokemonProperties, RestClient)`
permite enlazar un `MockRestServiceServer` en tests, espejo del patrón actual
del loader. `PokemonDataLoader` pasa a inyectar el cliente:

```java
public PokemonDataLoader(ResourceLoader resourceLoader, ObjectMapper objectMapper,
                         PokemonProperties properties, PokeApiClient pokeApiClient)
```

El loader deja de recibir `RestClient` y de leer `pageSize`/`maxAttempts`/
`initialBackoff` (ahora del cliente). Los records `PokeApi*` y
`PokeApiTypeSlot` y las constantes `SPRITES_BASE_URL`, `POKEMON_URL_ID`,
`TYPE_PAGE_SIZE` migran al cliente; `SnapshotPokemon`/`SnapshotSprites` se
quedan en el loader.

### D5. División de tests

- **`PokeApiClientTest`** (nuevo): recibe los tests HTTP actuales del loader
  (paginación, inversión de tipos por `slot`, tipos vacíos, fallo de
  `/type/{name}`, fallo transitorio recuperado por reintento, catálogo vacío
  y mapa de tipos vacío como fallo, backoff de 1 ms en las propiedades de
  test). Verifica el resultado `List<Pokemon>` y que el fallo definitivo
  propaga la excepción sin devolver datos.
- **`PokemonDataLoaderTest`**: snapshot sin red, y refresco con un cliente
  *stub* (fake que devuelve una lista fija o lanza), incluido el test de
  guarda con un cliente que bloquea en un `CountDownLatch` para probar el
  descarte de la invocación solapada sin HTTP.
- **`PokemonCatalogRefreshJobTest`**: con cliente stub y `refreshEnabled`
  activo, espera de forma acotada (polling sobre `getPokemons()`) a que el
  thread virtual aplique el refresco; con `refreshEnabled=false`, verifica
  que el catálogo sigue siendo el snapshot y el cliente no se invoca.

## Risks / Trade-offs

- [El cliente traga el fallo tras los reintentos y devuelve el catálogo
  anterior o vacío] → Mitigación: `fetchCatalog()` **lanza** al agotar
  intentos; el único dueño del estado anterior es el loader. Un test verifica
  la propagación.
- [El despacho asíncrono del job hace los tests frágiles] → Mitigación:
  polling acotado con timeout en vez de aserciones inmediatas; el test de
  `refreshEnabled=false` sigue siendo determinista (sin despacho).
- [`Thread.sleep` en el cliente bloquea si alguien lo invoca desde un hilo de
  plataforma] → Mitigación: los dos únicos disparadores usan threads
  virtuales; el cliente no crea hilos propios.
- [Duplicar el constructor de test con `RestClient` en cliente y loader] →
  Mitigación: el loader ya no expone constructor con `RestClient`; solo el
  cliente lo hace.

## Migration Plan

Refactor sin despliegue especial: se implementa en un único change, sin
migración de datos ni de configuración. Rollback: revertir el commit; no hay
estado persistido ni cambios de API. Tras la implementación, ejecutar la
suite de `pokemon` (`PokemonDataLoaderTest`, `PokeApiClientTest`,
`PokemonCatalogRefreshJobTest`, `PokemonCatalogAdapterTest`) y la suite
completa del backend.
