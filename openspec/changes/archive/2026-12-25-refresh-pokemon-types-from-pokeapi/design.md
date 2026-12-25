# Design

## Context

Ver `proposal.md` — Why. Estado actual en `PokemonDataLoader`:

- `load()` (`@PostConstruct`) carga `typesById` desde `pokemon-types.json` (1351 entradas) y el catálogo desde `pokemons.json`; sin red en el camino crítico.
- `fetchFromPokeApi()` pagina solo `/pokemon` y `toPokemonInfo()` toma los tipos de `this.typesById` con `getOrDefault(id, List.of())`; `refreshWithRetries()` reintenta el ciclo entero y conserva el estado anterior ante fallo.
- `PokemonCatalogRefreshJob` (cada 6 h, `refresh-enabled`) y el refresco inicial en thread virtual delegan en `refreshFromPokeApi()`, con guarda anti-solapamiento.

Verificación contra la PokeAPI vigente: el listado `/pokemon` tiene 1351 entradas; los 21 endpoints `/type/*` (listados vía `GET /type`) cubren exactamente los mismos 1351 ids, cada uno con 1–2 tipos y `slot` recuperable. `unknown` y `shadow` no aportan Pokémon.

## Goals / Non-Goals

**Goals:**

- Que todo refresco exitoso deje `pokemons` y `typesById` consistentes entre sí, incluidos ids nuevos y correcciones de tipos.
- Mantener el arranque sin red y el fallback estático intactos.
- Reutilizar la semántica actual de reintentos, backoff, guarda anti-solapamiento y reemplazo atómico.

**Non-Goals:**

- Cambios en la API REST, el frontend ni la programación del refresco periódico.
- Persistir el mapa de tipos (sigue en memoria, `volatile`).
- Eliminar el snapshot estático de tipos ni regenerar `pokemon-types.json` automáticamente.
- Paralelizar la obtención de tipos (no necesario con ~35 llamadas por ciclo).

## Decisions

### D1. Inversión de `/type` en vez de detalle por Pokémon

El refresco obtiene primero `GET /type?limit=100` (un solo listado) y luego `GET /type/{id}` por cada tipo, invirtiendo `pokemon[]` (`{pokemon: {name, url}, slot}`) a `id → tipos` ordenados por `slot`. Alternativas descartadas:

- **Detalle `GET /pokemon/{id}` por cada entrada**: 1351 llamadas por ciclo y 1351 en el primer refresco tras una generación; solo el delta de ids nuevos sería barato, pero nunca propagaría correcciones de tipos ya conocidos.
- **Regenerar el recurso estático offline**: no resuelve el problema, porque el refresco en runtime seguiría usando el mapa hasta el próximo despliegue.

### D2. Reemplazo conjunto todo o nada

El ciclo construye un `Map<Long, List<String>>` local y una lista de `Pokemon` local usando ese mapa (nunca `this.typesById` durante la obtención); solo al completar listado y tipos se asignan ambos campos `volatile`. Si cualquier llamada falla, la excepción sale de la obtención, `refreshWithRetries()` reintenta el ciclo entero y se conserva el estado anterior. Una tolerancia parcial por tipo (como la de claves no numéricas del snapshot) se descartó: un tipo caído dejaría silenciosamente a sus Pokémon sin un tipo, peor que conservar el estado completo anterior.

### D3. Vacío de tipos como fallo, id ausente como degradación

Si la inversión produce un mapa vacío (p. ej. `/type` responde sin Pokémon), el ciclo se considera fallido, en línea con la guarda existente de catálogo vacío. En cambio, un id del listado ausente del union de `/type/*` se sirve con `List.of()`, igual que hoy, sin invalidar el ciclo.

### D4. Sin nueva configuración

Se reutilizan `pokemon.api.base-url` y el `RestClient` existente (timeouts ya configurados). El listado de tipos usa `limit=100`, suficiente para los 21 tipos actuales; no se añade propiedad nueva.

## Risks / Trade-offs

- [Un fallo transitorio en un solo `/type/*` retrasa todos los tipos hasta el siguiente ciclo] → Mitigado por el retry/backoff existente (3 intentos, backoff exponencial); el coste es aceptar tipos algo más viejos, nunca inconsistentes.
- [La PokeAPI añade un tipo nuevo] → El listado `/type` lo descubre en el siguiente ciclo; no requiere cambio de código ni de configuración.
- [Tests con `MockRestServiceServer` deben mockear el listado y los `/type/*` en cada escenario de refresco] → Se centraliza el mock en un helper del test; los escenarios de fallo ya cubren la conservación del estado anterior.

## Migration Plan

Sin migración de datos ni despliegue especial: el cambio es solo en memoria y en el ciclo de refresco. Rollback: revertir el cambio restaura el comportamiento anterior (tipos estáticos tras el refresco), sin efectos persistentes.

## Open Questions

Ninguna: las decisiones que afectan a la spec y a la descomposición en tareas quedaron resueltas en la exploración previa al cambio.
