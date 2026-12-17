# Design

## Context

Ver proposal.md — Why (F3 del informe 2026-12-16 + limpieza derivada, todo verificado contra el código actual). Piezas implicadas:

- `RaidResponse` (backend) expone `spriteUrl`/`shinySpriteUrl` planos, compuestos por `RaidService` desde `PokemonInfoRecord` (`pokemon.spriteUrl()` y `pokemon.sprites().frontShiny()`). El endpoint de pokémon ya usa la forma anidada `sprites: {front_default, front_shiny}` (record `PokemonSprites` en `pokemon.model`).
- Frontend: `Raid` con campos planos + switch en `raids.component`; `gym.component` con fallback "clásico" que construye URLs desde el id (`spriteBroken` → `onSpriteError`); modelo `Pokemon` con campo `spriteUrl` muerto (el backend no lo envía en el detalle).
- F3: 4 llamadas + 3 imports de `ɵbypassSanitizationTrustResourceUrl` en gym.component (×2), raids.component (×1), raid-map-modal.component (×1).
- Los sprites no se persisten: se resuelven del catálogo (`PokemonDataLoader`, URLs determinísticas CDN fijo + id numérico) al componer cada respuesta.

## Goals / Non-Goals

**Goals**

- Un solo patrón de sprite en la aplicación: objeto `sprites` con `front_default`/`front_shiny`, leído directamente por el componente (switch shiny sobre los dos campos, sin campos planos ni construcción de URLs en el cliente).
- Migrar la sanitization de resource URLs a la API pública `DomSanitizer`.
- Comportamiento observable estable a nivel de spec: shiny → ilustración oficial shiny; no shiny → ilustración oficial normal; sin datos de catálogo → icono fallback (raids).

**Non-Goals**

- Tocar el endpoint de pokémon (`pokemon-service`): ya tiene la forma correcta y su spec la gobierna.
- Fachada `PokemonApi` para desacoplar `RaidService` de `pokemon.model` (hallazgo #9 del informe): fuera de alcance; este change no profundiza el acoplamiento (D1) pero no lo elimina.
- Indicador visual de error de imagen en gym (D4): se acepta imagen rota en el edge caso; no se añade UI nueva.

## Decisions

### D1. Record dedicado `RaidSprites` en `raid.response` (no reusar `PokemonSprites`)

Record de dos campos `frontDefault`/`frontShiny` con `@JsonProperty("front_default")`/`@JsonProperty("front_shiny")`, en el paquete `com.raids.pkmn.raid.response` junto a `RaidResponse`. Misma forma JSON que el endpoint de pokémon (consistencia para el frontend).

Por qué dedicado y no reusar `pokemon.model.PokemonSprites`: el contrato de respuesta de raid queda autocontenido en su feature y no se añade un import más de `raid.response` → `pokemon.model` (el informe #9 ya señala el acoplamiento entre features como deuda; no conviene profundizarlo). La duplicación es mínima (dos campos). `RaidService` sigue leyendo `pokemon.sprites()` para componer el record (acoplamiento preexistente, no ampliado en la capa de contrato).

Alternativa descartada: reusar `PokemonSprites` (un record menos, pero el contrato de raid dependería del modelo interno de otra feature).

### D2. Frontend reusea la interface `PokemonSprites` en `models/raid.ts`

`Raid.sprites: PokemonSprites | null`, importando la interface existente de `models/pokemon.ts`. En TypeScript los models son tipos compartidos sin fronteras de módulo que proteger (a diferencia de los paquetes Java del D1); una sola fuente para la forma `{front_default, front_shiny}` evita duplicar el shape.

### D3. Semántica de null

`RaidResponse.sprites` es `null` cuando el pokemon del jefe no existe en el catálogo (hoy `spriteUrl`/`shinySpriteUrl` ya pueden ser null — mismo comportamiento, misma forma de null). El frontend: `spriteUrl(raid)` devuelve `null` → el template ya muestra el icono fallback (`raid-sprite-fallback`). En gym no aplica null: el catálogo siempre provee `sprites` (loader en vivo y snapshot lo garantizan) y el modelo `Pokemon.sprites` es no-null.

### D4. Eliminar el mecanismo `spriteBroken` de gym por completo

Tras quitar el fallback clásico, `spriteBroken`, `onSpriteError`, el binding `(error)` del template y el reset al cambiar de pokemon quedan muertos: se eliminan todos. Cambio de comportamiento aceptado en el edge caso: si la ilustración oficial fallara al cargar, no hay imagen de repuesto (imagen rota). Justificación: las URLs son CDN estable con shape verificado, ningún spec cubre el fallback, y el spec exige "ilustración oficial" — quitarlo acerca la implementación al spec.

### D5. Orden de aplicación: sanitización primero, sprites después

La migración F3 (`ɵbypass...` → `DomSanitizer` inyectado) es mecánica y verificable por sí sola (suite verde sin cambios de comportamiento). Los cambios de forma de sprites reescriben los mismos computados (`bossSprite`, `spriteUrl`): aplicados encima del código ya migrado, evitan reescribir dos veces las mismas líneas y mantienen cada commit con un solo propósito.

### D6. Quitar `Pokemon.spriteUrl` del modelo frontend

Campo muerto: `PokemonResponse` (backend) no lo envía en el detalle (solo `sprites`), y ningún código lo lee (verificado con grep). Quitarlo elimina una contradicción entre el modelo y la API real. `PokemonSummary.spriteUrl` se mantiene: el backend sí lo envía en el listado de pokémon (endpoint no tocado).

## Risks / Trade-offs

- [Cambio de contrato de `/api/v1/raids*` (campos planos → anidados)] → único consumidor es este frontend, actualizado en el mismo change; sin datos persistidos ni otros clientes.
- [Tests frontend con fixtures de raids que usan los campos planos] → actualizar fixtures y aserciones en los spec files afectados (task dedicada).
- [Imagen rota en gym si la ilustración oficial fallara al cargar (D4)] → aceptado: edge caso con CDN estable, sin cobertura de spec; si molestara, follow-up con placeholder (no UI nueva en este change).
- [Duplicación `RaidSprites`/`PokemonSprites` (D1)] → aceptado a cambio de fronteras de feature limpias; dos campos, bajo costo.

## Migration Plan

No aplica: sin datos persistidos de sprites (se resuelven del catálogo al responder) y sin otros consumidores del contrato. Rollback = revert de los commits (backend y frontend son atómicos por feature en este change).

## Open Questions

(ninguna)
