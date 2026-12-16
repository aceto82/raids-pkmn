# Design

## Context

See proposal.md - Why. El formulario vive en `frontend/src/app/component/gym/gym.component.ts`; el texto se genera en `FormatService` (`buildFormat` / `buildBossLine`) a partir del contrato `RaidFormData` (`frontend/src/app/models/raid-form.ts`). Hoy `weather` es `string` (texto libre) y `buildBossLine` solo recibe `RaidFormData`, sin los tipos del jefe. El card del jefe muestra `pokemon()?.name` tal cual lo devuelve la API (minúsculas).

## Goals / Non-Goals

**Goals:**
- Clima como checkbox booleano que se traduce en iconos de la línea de jefe.
- Iconos de clima derivados de los tipos del jefe, máximo dos, deduplicados.
- Pulidos: emojis solo en el formato, nombre con mayúscula inicial, snackbar cerrable.

**Non-Goals:**
- Cambios de backend/API.
- Selector de clima específico (el usuario no indica qué clima hay; solo si está potenciado).
- Cambiar los emojis de color existentes en la línea de gimnasio del formato.

## Decisions

### D1. `weather: string` → `weatherBoosted: boolean` en `RaidFormData`

El checkbox no captura qué clima hay, así que el campo pasa a booleano (`weatherBoosted`). Se elimina la línea `Clima:` de `buildFormat`. Alternativa descartada: mantener un enum de climas — añadiría un selector que el usuario no pidió.

### D2. Los tipos del jefe viajan en `RaidFormData`

`buildBossLine(data)` solo recibe `RaidFormData`, por eso se añade `bossTypes: string[]` (claves de tipo en inglés, como las usa `POKEMON_TYPE_COLORS`/`POKEMON_TYPE_LABELS`). El componente los setea en `onPokemonSelected` a partir del `Pokemon` seleccionado. Alternativa descartada: pasar el `Pokemon` completo a `FormatService` — acoplaría el servicio de formato al modelo de Pokémon.

### D3. Tabla tipo → icono de clima (constante en `raid-form.ts` o módulo de clima)

Mapa `Record<string, string>` con las claves de tipo en inglés y el emoji del clima:

| Clima | Icono | Tipos |
|---|---|---|
| Soleado/despejado | ☀️ | grass, fire, ground |
| Parcialmente nublado | ⛅ | normal, rock |
| Cielo cubierto | ☁️ | fairy, fighting, poison |
| Viento | 🌬️ | flying, dragon, psychic |
| Lluvia | 🌧️ | water, electric, bug |
| Niebla | 🌫️ | dark, ghost |
| Nieve | ❄️ | ice, steel |

Tabla confirmada por el usuario (jugador de Pokémon GO) en la conversación de exploración.

### D4. Composición de la línea de jefe

Orden: `Jefe: {Nombre}` + ` oscuro` (si aplica) + ` ✨` (si shiny) + ` ⬆️{iconos}` (si `weatherBoosted`). Los iconos se derivan de `bossTypes` (máximo dos; un Pokémon tiene ≤2 tipos), deduplicando cuando ambos tipos comparten clima (p. ej. fire+grass → `⬆️☀️` una sola vez). Tipos desconocidos o ausentes se ignoran: si no hay ningún icono reconocible, solo se muestra `⬆️`.

### D5. Mayúscula inicial en un único punto

Se capitaliza al seleccionar el jefe en `onPokemonSelected` (`bossNameControl.setValue(capitalize(pokemon.name))`), de modo que el card (`pokemonName()`) y el formato (`data.bossName`) heredan la forma correcta sin duplicar la lógica. El nombre se muestra tal cual lo devuelve la búsqueda; no se usa `titlecase` completo (los nombres compuestos como "Mr. Mime" o "Nidozan" no se ven afectados porque solo se toca el primer carácter).

### D6. Emojis fuera del `mat-select` de color

Los `<mat-option>` pasan a `"Amarillo"`, `"Azul"`, `"Rojo"`, `"Blanco"` sin prefijo emoji. `GYM_COLOR_EMOJI` no se toca: sigue alimentando la línea `Gimnasio: {nombre} {emoji}` del formato.

### D7. Snackbar cerrable

`snackBar.open('Texto copiado al portapapeles', 'Cerrar', { duration: ... })`: pasar una acción de texto a `MatSnackBar.open` añade el botón de cierre estándar de Material. Se mantiene la duración actual por defecto (o se fija explícitamente, p. ej. 5000 ms).

## Risks / Trade-offs

- [Emoji 🌬️/🌫️ renderizan distinto en WhatsApp/Discord] → Son los emoji estándar de clima; se aceptan como son la convención más legible en texto plano. No hay alternativa mejor en texto copiable.
- [`bossTypes` vacío si el jefe no se selecciona] → El formulario exige jefe válido para generar; además `buildBossLine` degrada a solo `⬆️` sin iconos.
- [Deduplicación oculta dos iconos esperados] → Decisión explícita del diseño (D4); si se prefieren dos iconos repetidos, es un cambio de una línea.

## Migration Plan

Sin migración: cambio solo de frontend, sin datos persistentes ni API. Rollback = revert del commit.