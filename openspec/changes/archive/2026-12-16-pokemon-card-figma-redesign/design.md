# Design

## Context

La card del jefe vive en `gym.component.ts` (bloque `.boss`): sprite de 80px, nombre y checkboxes Shiny/Oscuro. El backend (`PokemonDataLoader`) carga el catálogo desde `/pokemon` de PokeAPI (solo nombre + id) y deriva las URLs de sprite determinísticamente (`sprites/pokemon/{id}.png` y `shiny/{id}.png`), con fallback a un snapshot empaquetado (`pokemons.json`, 1351 registros). El número de Pokédex ya es el `id` actual; los tipos no existen en el modelo. Ver proposal.md para la motivación y los delta specs para el comportamiento esperado.

Restricciones: el arranque no debe fallar ni volverse lento por PokeAPI; el texto generado (`FormatService`) no cambia; los toggles Shiny/Oscuro se conservan.

## Goals / Non-Goals

**Goals:**
- Card del jefe según el diseño de Figma (nodo `679-12481`) sin el icono de corazón, con número de Pokédex, pills de tipos y panel de color con marca de agua.
- Sprites (normal y shiny) desde `other/official-artwork/` del repositorio de sprites de PokeAPI.
- Tipos disponibles en lista y detalle, incluso con el snapshot de fallback.

**Non-Goals:**
- No cambiar el texto generado ni el formato del texto copiado.
- No mostrar tipos en el autocomplete de búsqueda (solo nombre).
- No regenerar el mapa de tipos automáticamente ante nuevas generaciones (mantenimiento manual ocasional).

## Decisions

### D1. Origen de los tipos: mapeo estático `id→tipos` empaquetado
Se genera una sola vez desde PokeAPI un recurso `pokemon-types.json` (id → lista de tipos, nombres en inglés como los devuelve la API) empaquetado en `src/main/resources`, que `PokemonDataLoader` combina con el catálogo. El snapshot `pokemons.json` se regenera incluyendo los tipos y las nuevas URLs de sprite.

Alternativas descartadas:
- *Fetch bajo demanda en el detalle + caché*: funciona, pero la card dependería de PokeAPI en tiempo de selección y el snapshot de fallback seguiría sin tipos.
- *Fetch de `/pokemon/{id}` para los 1351 al arrancar*: ~1300 peticiones extra, arranque lento y frágil.

El mapeo estático es determinista, de coste cero en arranque y cubre el fallback. Su coste (regenerar el JSON cuando salgan Pokémon nuevos) es bajo y raro.

### D2. URLs de sprite: official-artwork con shiny en subruta
Base nueva `.../sprites/pokemon/other/official-artwork/{id}.png`; shiny en `.../other/official-artwork/shiny/{id}.png`. Se cambia la constante `SPRITES_BASE_URL` y la composición de shiny en `PokemonDataLoader`; el contrato de respuesta (`front_default`/`front_shiny`) no cambia, solo el valor.

Riesgo: algunos ids carecen de official-artwork. Mitigación: `onerror` en la imagen del frontend cae al sprite clásico (`sprites/pokemon/{id}.png`), que siempre existe.

### D3. Iconos de tipos: partir `tipos.svg` en 18 SVGs + mapa tipo→color
`tipos.svg` es una lámina plana de 7874×145 con los 18 iconos en fila (orden confirmado por el usuario: water, dragon, electric, fairy, ghost, fire, ice, grass, bug, fighting, normal, dark, steel, rock, psychic, ground, poison, flying). Se segmenta por huecos del canal alfa y se emite un SVG por icono con `viewBox` recortado hacia `frontend/src/app/assets/type-icons/<tipo>.svg`.

El mapa `tipo→color` en el frontend toma el fill de cada icono como color del tipo; de ahí salen: fondo de la pill, fondo del panel lateral, tinte de fondo de la card (versión clara) y la marca de agua (icono del tipo ampliado al ~60% del panel con opacidad baja, como el mockup).

### D4. Card sin corazón y con toggles conservados
El diseño de Figma incluye un corazón de favorito arriba a la derecha; se omite por indicación del usuario. Los checkboxes Shiny/Oscuro actuales se mantienen junto al nombre (fuera del panel visual), porque el texto generado los usa.

## Risks / Trade-offs

- [Official-artwork inexistente para algún id] → fallback `onerror` al sprite clásico en el frontend.
- [Mapa estático queda desactualizado con nuevas generaciones] → regeneración documentada como tarea puntual; el snapshot incluye tipos para que el fallback nunca quede peor.
- [Límite de llamadas del MCP de Figma (plan Starter)] → los iconos ya están disponibles en `tipos.svg` aportado por el usuario; no se depende más del MCP.
- [Tinte de fondo de la card ilegible en tema claro/oscuro] → usar tintes de alta luminosidad derivados del color del tipo, como el mockup (fondo verde claro con texto oscuro), y validar en ambos temas.

## Migration Plan

1. Desplegar backend primero: la API es aditiva (`types`) y las URLs cambian de valor sin romper contrato.
2. Desplegar frontend después (consume `types` y los nuevos assets).
3. Rollback: ambos despliegues son reversibles de forma independiente; el frontend antiguo ignora el campo extra `types`.