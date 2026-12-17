# Tasks

## 1. F3 — migrar la sanitización a la API pública de Angular

- [x] 1.1 En `gym.component.ts`, `raids.component.ts` y `raid-map-modal.component.ts`: eliminar los imports de `ɵbypassSanitizationTrustResourceUrl`, inyectar `DomSanitizer` (`private readonly sanitizer = inject(DomSanitizer)`, estilo signals del repo) y migrar las 4 llamadas a `sanitizer.bypassSecurityTrustResourceUrl(...)`. Verificación: `pnpm build` compila y la suite de frontend sigue verde (migración mecánica, sin cambio de comportamiento).

## 2. Backend — `sprites` anidado en `RaidResponse`

- [x] 2.1 Crear el record `RaidSprites` en `com.raids.pkmn.raid.response` (campos `frontDefault`/`frontShiny` con `@JsonProperty("front_default")`/`@JsonProperty("front_shiny")`, design D1) y cambiar `RaidResponse`: eliminar `spriteUrl`/`shinySpriteUrl`, añadir `sprites: RaidSprites` (nullable) y ajustar `RaidResponse.of(...)`. Verificación: compila.
- [x] 2.2 En `RaidService`, componer `RaidSprites` desde `pokemon.sprites()` en los dos sitios de composición (listado en lote y operación individual); `null` cuando el pokemon no existe en el catálogo (design D3). Verificación: compila.
- [x] 2.3 Adaptar los tests de backend a la forma anidada (`RaidServiceTest`; `RaidControllerTest` si referencia los campos planos). Verificación: `mvn test` en verde.

## 3. Frontend — modelo `sprites` + switch shiny directo + quitar fallback

- [x] 3.1 `models/raid.ts`: cambiar `spriteUrl`/`shinySpriteUrl` por `sprites: PokemonSprites | null` (reusea la interface de `models/pokemon.ts`, design D2). En `models/pokemon.ts`: quitar el campo muerto `Pokemon.spriteUrl` (design D6). Verificación: compila.
- [x] 3.2 `raids.component.ts` `spriteUrl(raid)`: `raid.bossShiny ? raid.sprites?.front_shiny : raid.sprites?.front_default` (null → null → icono fallback existente, design D3). Verificación: compila.
- [x] 3.3 `gym.component.ts`: `bossSprite` lee `p.sprites.front_default`/`front_shiny` directamente (switch shiny sobre los dos campos); eliminar el fallback clásico y el mecanismo `spriteBroken`/`onSpriteError`/binding `(error)` del template/reset al cambiar de pokemon (design D4). Verificación: compila.
- [x] 3.4 Actualizar los spec files de frontend afectados por la forma de los datos (fixtures de raids con `sprites`, aserciones de `bossSprite`/`spriteUrl`, casos del fallback eliminado en gym). Verificación: suite de frontend en verde.

## 4. Verificación general

- [x] 4.1 Backend: `mvn test` en verde. Frontend: suite completa + `pnpm lint` + `pnpm format:check` en verde (regla de AGENTS.md antes de commitear cambios del frontend). Build de producción (`pnpm build`) compila.
