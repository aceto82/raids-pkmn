# Proposal

## Why

Tres problemas relacionados verificados contra el código actual (hallazgo F3 del informe de revisión 2026-12-16 + limpieza derivada):

1. **API privada de Angular (F3)**: tres componentes usan `ɵbypassSanitizationTrustResourceUrl` (prefijo `ɵ` = API privada de `@angular/core`, puede renombrarse o eliminarse en cualquier minor sin aviso). El linter del repo no lo detecta (`eslint.config.js` no incluye regla alguna para imports `ɵ`; `pnpm lint` pasa), así que no hay red de seguridad: el riesgo es puramente de upgrade. El equipo de Angular no lo detecta. El equipo de Angular provee una API pública equivalente: `DomSanitizer.bypassSecurityTrustResourceUrl()`.

2. **Campos planos de sprite heredados**: `RaidResponse` (backend) expone `spriteUrl` + `shinySpriteUrl` planos y el frontend los troca en el cliente (`raid.bossShiny && raid.shinySpriteUrl ? ... : ...`). Es un residuo de la era en que la aplicación no tenía backend. El endpoint de pokémon ya expone la forma moderna: `sprites: {front_default, front_shiny}` anidado (record `PokemonSprites`). Unificar sobre esa forma deja un solo patrón en toda la aplicación.

3. **Fallback "clásico" muerto**: `gym.component` construye la URL del sprite clásico desde el id cuando la ilustración oficial falla al cargar (`spriteBroken` → URL construida en el cliente). Las URLs se construyen ahora en el backend (determinísticamente desde una constante + id numérico verificado), el catálogo siempre provee `sprites.front_default`/`front_shiny` (rutas en vivo y snapshot), y ningún spec cubre el fallback. Es el último residuo de construcción de URLs en el cliente.

Además, el modelo frontend `Pokemon` declara un campo `spriteUrl` plano que el backend **nunca envía** en el detalle (`PokemonResponse` solo trae `sprites`) y que nadie lee: campo muerto que contradice la API.

## What Changes

**Backend** (cambio de forma del contrato de `RaidResponse`; único consumidor: este frontend):

- Nuevo record `RaidSprites` (paquete `raid.response`) con la misma forma JSON que el endpoint de pokémon (`front_default`/`front_shiny` vía `@JsonProperty`). Decisión de diseño: record dedicado en vez de reusar `PokemonSprites` de `pokemon.model` para no profundizar el acoplamiento entre features (hallazgo #9 del informe); ver design.md.
- `RaidResponse`: campos `spriteUrl`/`shinySpriteUrl` → campo `sprites: RaidSprites` (null cuando el pokemon del catálogo no existe).
- `RaidService`: compone `RaidSprites` desde `pokemon.sprites()` en los dos sitios (listado y operación individual).
- Tests de backend adaptados a la forma anidada (`RaidServiceTest`; `RaidControllerTest` si aplica).

**Frontend**:

- Modelo `Raid`: `spriteUrl`/`shinySpriteUrl` → `sprites: PokemonSprites | null` (reusea la interface existente de `models/pokemon.ts`).
- `raids.component.spriteUrl(raid)`: lee `raid.bossShiny ? raid.sprites?.front_shiny : raid.sprites?.front_default` (null → icono fallback que ya existe).
- `gym.component`: quitar el fallback clásico y el mecanismo `spriteBroken`/`onSpriteError`/binding `(error)`/reset (queda muerto); `bossSprite` lee `p.sprites.front_default`/`front_shiny` directamente.
- `models/pokemon.ts`: quitar el campo muerto `Pokemon.spriteUrl`.
- **F3**: migrar las 4 llamadas a `ɵbypassSanitizationTrustResourceUrl` (gym.component ×2, raids.component ×1, raid-map-modal.component ×1) y sus 3 imports a `DomSanitizer.bypassSecurityTrustResourceUrl()` inyectado (`inject(DomSanitizer)`), API pública y estable, mismo comportamiento y mismo tipo `SafeResourceUrl`.

**Specs**: sin delta (`skip_specs: true`). Ningún spec gobierna la forma de los campos de `RaidResponse` ni el sanitization; los scenarios existentes ("Toggler shiny con ilustración oficial shiny", card del jefe con "sprite (ilustración oficial)") se siguen cumpliendo — de hecho quitar el fallback clásico acerca la implementación al spec (siempre ilustración oficial). El endpoint de pokémon (`pokemon-service`) no se toca.

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

(ninguna — cambio de implementación sin cambio de comportamiento observable a nivel de spec; `skip_specs: true` en `.openspec.yaml`)

## Impact

- **Backend**: `RaidResponse`, `RaidService`, nuevo `RaidSprites`, tests de raid. El contrato JSON de `/api/v1/raids*` cambia (campos planos → anidados); único consumidor: este frontend (mismo change).
- **Frontend**: `models/raid.ts`, `models/pokemon.ts`, `gym.component.ts`, `raids.component.ts`, `raid-map-modal.component.ts` (+ sus spec files).
- **Sin cambios**: endpoint de pokémon, backend de auth/SSE, datos persistidos (los sprites no se almacenan; se resuelven del catálogo al responder).
- **Verificación**: `mvn test` (backend), suite de frontend + `pnpm lint` + `pnpm format:check` (regla de AGENTS.md).
