# Design

## Context

El módulo `pokemon` del backend carga un catálogo estático (`backend/src/main/resources/pokemons.json`, 26 entradas) en memoria al arrancar mediante `PokemonDataLoader`. Sus URLs de sprites apuntan a rutas inexistentes del repositorio de sprites de PokeAPI (404). Ver propuesta en `proposal.md`. La PokeAPI (`https://pokeapi.co/api/v2`) ofrece:

- `GET /pokemon?limit=&offset=`: lista paginada de ~1351 entradas con solo `name` y `url` (sin búsqueda por nombre).
- `GET /pokemon/{id}`: detalle con sprites, types, etc.
- Sprites deterministas por id: `https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/{id}.png` y `.../sprites/pokemon/shiny/{id}.png`.

Restricciones: sin Redis (decisión del usuario), sin cambios en frontend ni en la base de datos, sin dependencias nuevas.

## Goals / Non-Goals

**Goals:**
- Catálogo completo (Pokédex nacional) cargado desde PokeAPI al arrancar.
- Sprites con URLs válidas derivadas del id.
- Arranque resiliente: fallback a snapshot empaquetado si PokeAPI no responde.
- Endpoints, repositorio, servicio y frontend intactos.

**Non-Goals:**
- Caché externa (Redis) ni caché por petición.
- Refresco programado del catálogo sin reiniciar (queda como evolución futura).
- Búsqueda en la PokeAPI (no existe endpoint de búsqueda; se sigue filtrando en memoria).
- Persistir Pokémon en PostgreSQL.
- Cambiar el modelo de datos (`Long id`, `name`, `sprites`).

## Decisions

### D1. Carga al arrancar con `RestClient` y paginación
`PokemonDataLoader` se reescribe para consultar `GET {base-url}/pokemon` de forma paginada (tamaño de página configurable, por defecto 100 → ~14 requests) y construir la lista inmutable. Se usa `RestClient` (incluido en spring-web, sin dependencias nuevas) con timeouts configurables.
**Alternativa descartada**: un solo request con `limit` muy alto — la API puede rechazar o degradar; la paginación es el contrato documentado.

### D2. Sprites derivados del id, sin llamar al detalle
Las URLs `front_default`/`front_shiny` se construyen a partir del id numérico con el patrón determinista del repositorio de sprites.
**Alternativa descartada**: llamar `GET /pokemon/{id}` por cada Pokémon (1351 requests, latencia y rate-limit) — innecesario porque el patrón es estable y verificable.
**Alternativa descartada**: leer las URLs del propio JSON de PokeAPI — el list endpoint solo devuelve `name` y `url`.

### D3. Fallback: snapshot empaquetado regenerado
`pokemons.json` se regenera desde la PokeAPI (id, name y sprites con las URLs correctas) y queda empaquetado como fallback de arranque. Si la PokeAPI no responde, el loader carga el snapshot y loguea un warning; el arranque nunca falla por esto.
**Alternativa descartada**: fallar el arranque — la disponibilidad de la app no debe depender de un servicio externo.

### D4. Configuración
Nueva propiedad `pokemon.api.base-url` (por defecto `https://pokeapi.co/api/v2`), más timeouts y tamaño de página. La propiedad existente `pokemon.data.resource` pasa a apuntar al snapshot de fallback (misma ruta `classpath:pokemons.json`).
**Alternativa descartada**: hardcodear la URL — facilita apuntar a un mirror o a pruebas.

### D5. Sin caché ni refresco programado
El catálogo vive en el heap y se refresca solo al reiniciar la aplicación.
**Alternativa descartada**: `@Scheduled` + Redis/Caffeine — el usuario descartó Redis; el refresco programado se puede añadir después sin cambiar el contrato de specs.

## Risks / Trade-offs

- [PokeAPI caída o lenta al arrancar] → Fallback a snapshot empaquetado (D3); timeouts configurables para no bloquear el arranque de forma indefinida.
- [Snapshot de fallback desactualizado] → Aceptable: es solo respaldo; se regenera manualmente cuando se publique el change.
- [Catálogo completo incluye Pokémon no usados en raids] → Aceptado por decisión del usuario; búsqueda en memoria cubre el subconjunto relevante.
- [Dependencia de GitHub para renderizar sprites en el cliente] → Comportamiento actual, fuera del alcance de este change.
- [Nombres en inglés de la PokeAPI] → Sin cambio respecto al JSON actual; búsqueda case-insensitive igual que hoy.

## Migration Plan

1. Implementar el loader nuevo y regenerar `pokemons.json` (snapshot) con un script único.
2. Desplegar el backend; verificar en arranque que el catálogo carga (~1351) y que los sprites resuelven 200.
3. Rollback: revertir el commit (el loader anterior y el JSON antiguo vuelven a estar vigente; no hay cambios de esquema ni de datos persistentes).

## Open Questions

- (Ninguna bloqueante) Añadir refresco programado del catálogo en el futuro queda abierto, pero no cambia specs ni tasks de este change.