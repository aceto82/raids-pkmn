# Design

## Context

Ver `proposal.md` (Why) y la delta de `pokemon-service`. Estado actual: `PokemonDataLoader` carga `typesById` en `@PostConstruct` (`load()`) a partir de `classpath:pokemon-types.json` y lo lee en `toPokemonInfo` durante el refresco asíncrono desde la PokeAPI. `loadTypesById()` captura solo `IOException` y convierte cada clave con `Long.valueOf(key)` dentro de un `forEach`, por lo que una clave no numérica propaga `NumberFormatException` y aborta el arranque. El campo `typesById` no es `volatile`, a diferencia de `pokemons`.

## Goals / Non-Goals

**Goals:**

- Garantizar la visibilidad de `typesById` entre el hilo de arranque y los hilos de refresco.
- Que una clave no numérica en el recurso de tipos nunca aborte el arranque ni deseche las claves válidas.

**Non-Goals:**

- Refrescar el mapeo de tipos para Pokémon nuevos (fuera de alcance, decidido en `periodic-pokemon-catalog-refresh`).
- Cambios en el formato del recurso de tipos ni en la API REST.

## Decisions

### 1. `volatile` en `typesById`, no `final`

El campo pasa a `private volatile Map<Long, List<String>> typesById = Map.of();` con el mismo comentario de justificación que `pokemons`. Se descartó `final`: `load()` es un método `@PostConstruct` que asigna tras la construcción, y un blank final no puede asignarse fuera del constructor (análisis de asignación definitiva de Java), lo que obligaría a mover la carga al constructor y acoplarlo a `ResourceLoader`/`ObjectMapper` en un punto distinto al actual. `volatile` expresa exactamente la garantía buscada (escritura única visible a todos los hilos) sin cambiar la estructura.

*Verificación:* es una garantía del modelo de memoria de la JVM, no observable por comportamiento; se verifica por inspección de código y por los tests existentes de arranque/refresco. No se añade test de reflexión sobre el modificador.

### 2. Tolerancia por clave en `loadTypesById`

La conversión de claves se hace por entrada: si `Long.valueOf(key)` lanza `NumberFormatException`, se registra un warning con la clave y se omite esa entrada, continuando con el resto. Se descartó capturar `NumberFormatException` alrededor de todo el método (devolvería `Map.of()` y perdería los tipos de todas las claves válidas por una sola clave defectuosa) y descartó validar el recurso en tiempo de build (el recurso es empaquetado, pero la tolerancia en runtime protege también a despliegues con el recurso sustituido). El `catch (IOException)` actual se mantiene: recurso ausente o ilegible sigue devolviendo `Map.of()` sin fallar el arranque.

### 3. Pruebas

Test unitario en `PokemonDataLoaderTest` con un recurso de tipos propio de test (claves válidas y no numéricas mezcladas) usando `DefaultResourceLoader` y un recurso de test en `src/test/resources`: `load()` no lanza y el catálogo resultante incluye los tipos de las claves válidas. Se reutiliza el snapshot de test existente (`test-pokemons.json`, bulbasaur) para que la aserción sobre tipos sea directa.

## Risks / Trade-offs

- [Una clave no numérica sigue siendo un error de datos silencioso si el warning se ignora] → Aceptado: el warning registra la clave exacta; el arranque nunca debe fallar por un recurso de tipos parcial.
- [`volatile` no protege frente a escrituras concurrentes (solo visibilidad)] → Sin riesgo real: `typesById` se escribe una sola vez en `@PostConstruct` y solo se lee después; la guarda es de consistencia, no de concurrencia.

## Migration Plan

Ninguno: cambio interno sin configuración ni API. Rollback: revertir el commit.

## Open Questions

Ninguna pendiente.
