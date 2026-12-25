# Design

## Context

Ver `proposal.md` (Why) y el delta de `pokemon-service`. Estado actual: `PokemonDataLoader` (`pokemon/adapter/out/catalog`) carga el snapshot empaquetado en `@PostConstruct` y refresca una única vez tras el arranque desde un `ApplicationReadyEvent` en un thread virtual; `refreshFromPokeApi()` captura `RuntimeException`, registra un warning y conserva el snapshot, sin reintentos. La configuración vive en `PokemonProperties.Api` (`refresh-on-startup`, timeouts, `page-size`) bindeada desde `application.yml`. `@EnableScheduling` ya está activo en la clase principal y existe el precedente `RaidCleanupJob` (`raid/adapter/out/scheduling`, `@Scheduled(fixedRate, initialDelay)`). La estructura por features del proyecto (ver `AGENTS.md`) ubica los jobs en `adapter/out/scheduling/` y las reglas de refresco en el adapter de catálogo.

## Goals / Non-Goals

**Goals:**

- Refresco periódico acotado (por defecto 6 h) y reintentos con backoff ante fallos transitorios, sin reiniciar la aplicación.
- Mantener el invariante de arranque: snapshot local inmediato, arranque nunca dependiente de la PokeAPI, reemplazo atómico del catálogo.
- Configuración tipada y desactivable en tests, sin dependencias nuevas.

**Non-Goals:**

- Refrescar el mapeo estático `id→tipos` ni hacer `volatile` a `typesById` / capturar `NumberFormatException` en `loadTypesById` (fixes puntuales separados, fuera de alcance).
- Métricas/actuator para el refresco, persistencia del catálogo o refresco disparado por eventos de la PokeAPI.
- Cambios de API REST o de frontend.

## Decisions

### 1. Job periódico en `out/scheduling`, loader como único punto de refresco

Nuevo `PokemonCatalogRefreshJob` en `pokemon/adapter/out/scheduling/` con un método `@Scheduled` que delega en `PokemonDataLoader.refreshFromPokeApi()` (mismo patrón que `RaidCleanupJob` → `RaidWriteService`). El refresco inicial vía `ApplicationReadyEvent` + thread virtual se mantiene intacto en el loader.

*Alternativa descartada:* `@Scheduled` dentro de `PokemonDataLoader` — mezcla infraestructura de scheduling en el adapter de catálogo y dificulta probar el timing; además el job separado hace testeable la delegación sin disparar el scheduler.

### 2. `fixedDelay` con `initialDelay` igual al intervalo

`@Scheduled(fixedDelayString = "${pokemon.api.refresh-interval:6h}", initialDelayString = "${pokemon.api.refresh-interval:6h}")`: el intervalo se mide desde el fin del ciclo anterior (no se acumulan ejecuciones si un refresco tarda), y el primer disparo periódico ocurre una ventana después del arranque porque el refresco inicial ya cubre ese momento. `fixedRate` se descartó por no garantizar separación entre ciclos lentos.

### 3. Reintentos dentro de `refreshFromPokeApi`, backoff exponencial acotado

El bucle de reintentos envuelve la obtención completa del Pokédex (`fetchFromPokeApi()`): un ciclo fallido a mitad de paginación no deja catálogo parcial (el reemplazo solo ocurre al éxito total, como hoy). Parámetros: `maxAttempts` (por defecto 3) e `initialBackoff` (por defecto 5 s); el intervalo entre intentos se duplica (5 s, 10 s, 20 s) con multiplicador constante 2 en código, no configurable, para no ensanchar la superficie de configuración. La espera usa `Thread.sleep`; si el hilo se interrumpe, se restaura el flag de interrupción y se aborta el ciclo conservando el catálogo. Al agotar los intentos se registra un warning con el último error y se conserva el último catálogo válido. Un catálogo vacío sigue siendo fallo (`IllegalStateException` actual) y también se reintenta: es indistinguible de un fallo transitorio desde el loader.

### 4. Guarda anti-solapamiento en el loader

Un `AtomicBoolean` en `PokemonDataLoader` protege `refreshFromPokeApi()` tanto desde el refresco inicial como desde el job: si ya hay un refresco en curso, la invocación solapada se descarta con un log de debug y no inicia una segunda obtención. La guarda vive en el loader (no en el job) porque es el único punto común de ambas vías; un `synchronized` bloquearía el thread virtual del arranque y el del scheduler en vez de descartar.

### 5. Configuración: renombre del flag y propiedades nuevas

`PokemonProperties.Api` pasa a exponer `refreshEnabled` (antes `refreshOnStartup`), `refreshInterval: Duration`, `maxAttempts: int` e `initialBackoff: Duration`, con defaults en `application.yml` (`true`, `6h`, `3`, `5s`). El flag gobierna ambas vías: el listener de arranque y el job consultan la misma propiedad. El renombre es **BREAKING** solo para quien sobreescriba la clave: hay que actualizar las 8 ocurrencias `pokemon.api.refresh-on-startup=false` en tests `@SpringBootTest` (hermeticidad) y la referencia en `application.yml`. Se prefirió un solo flag sobre dos independientes para evitar combinaciones incoherentes (p. ej. refresco inicial sin periódico en tests).

### 6. Pruebas

`PokemonDataLoaderTest` con `MockRestServiceServer`: (a) fallo 500 seguido de éxito → catálogo actualizado tras reintento, con `initialBackoff` mínimo en las propiedades de test; (b) fallos en todos los intentos → se conserva el snapshot; (c) segundo refresco concurrente descartado por la guarda. Test del job invocando directamente su método programado contra un loader real enlazado al mock server (sin depender del scheduler de Spring), verificando que delega y que con `refresh-enabled=false` no refresca. Los tests existentes de snapshot y de fallo único se mantienen.

## Risks / Trade-offs

- [El scheduler de Spring usa un pool limitado de threads; un ciclo con reintentos ocupa uno hasta ~35 s + fetch] → Mitigación: timeouts de conexión/lectura ya configurados acotan cada intento y el backoff total es acotado; si en el futuro se añaden más jobs, valorar un `TaskScheduler` con pool dedicado.
- [Refrescar cada 6 h no detecta cambios de Pokédex de forma inmediata] → Aceptado: el catálogo de la PokeAPI cambia raramente y el intervalo es configurable.
- [El renombre del flag rompe despliegues que sobreescriban `refresh-on-startup`] → Mitigación: documentado como BREAKING en la proposal; el rollback es volver a la clave anterior o fijar `refresh-enabled=false`.
- [Reintentar un catálogo vacío o un error de paginación permanente consume 3 ciclos de fetch] → Aceptado: el coste es acotado y el último catálogo válido se conserva; distinguir errores permanentes requeriría clasificar respuestas que hoy no se inspeccionan.

## Migration Plan

1. Merge con la nueva configuración por defecto (refresco habilitado, 6 h, 3 intentos): no requiere pasos de despliegue.
2. Quien sobreescriba `pokemon.api.refresh-on-startup` debe migrar a `pokemon.api.refresh-enabled` (mismo valor).
3. Rollback: desactivar con `pokemon.api.refresh-enabled=false` restaura el comportamiento de solo snapshot, o revertir el change.

## Open Questions

Ninguna pendiente: los valores por defecto (6 h, 3 intentos, 5 s) y la ubicación del job se confirmaron durante la exploración.
