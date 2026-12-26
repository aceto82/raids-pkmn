# Design

## Context

`raid-card` (507 líneas, template de 137 líneas y estilos de 223 líneas),
`gym-card`, `pager`, `list-state`, `type-pill` y `raid-map-modal` declaran
`template` y `styles` inline. El resto de componentes ya usa
`templateUrl`/`styleUrl` con archivos colocalizados. `angular.json` define
`budgets` solo en la configuración `production` (initial 1MB/2.5MB y
`anyComponentStyle` 3kB/4kB); `development` no define budgets. Ver
`proposal.md` para el alcance.

## Goals / Non-Goals

**Goals:**

- Ningún componente del alcance conserva `template`/`styles` inline; el
  decorador usa `templateUrl`/`styleUrl`.
- `pnpm build` (producción) termina sin warnings ni errores de budget,
  incluyendo el que hoy genera `raid-card`.
- Un conjunto de budgets explícito en `production`, con los valores
  estándar de Angular que soporta la toolchain instalada.

**Non-Goals:**

- Cambios de markup, clases, valores CSS ni de comportamiento.
- Externalizar `gym-map-picker`/`nearby-gyms-map` (ya externalizados) ni
  `app.component` (template trivial).
- Endurecer el budget `initial` (1MB/2.5MB): está calibrado a la app real
  (Angular Material, Leaflet, fuentes); reducirlo es una tarea de
  rendimiento separada que requiere medir primero.
- Definir budgets en `development`: con optimización desactivada los
  tamaños no son comparables con los de producción.

## Decisions

### D1. Externalización mecánica, byte a byte (con consolidación CSS en `raid-card`)

El contenido del `template` y de `styles` se traslada sin reformatear a los
nuevos `.html`/`.scss` colocalizados (`<componente>.component.html` /
`<componente>.component.scss`), y el decorador pasa a `templateUrl` /
`styleUrl`. En `raid-map-modal`, el `styles: [...]` de un solo string se
convierte en un único `styleUrl`. Los comentarios de cabecera que hoy
explican el diseño dentro de los backticks de `styles` se conservan en el
`.scss`; los del `template` se conservan en el `.html` si los hubiera.
`pnpm format` se ejecuta al final sobre todo el árbol, como en el resto de
cambios.

**Excepción única — `raid-card`:** el budget `anyComponentStyle` (3 kB)
mide el CSS compilado y el estilo de `raid-card` excedía el umbral por
62 bytes **antes** del cambio (warning preexistente documentado en la
revisión de 2026-12-26); externalizar no lo modificaba. Para que el build
quede limpio se consolidaron dos grupos de reglas redundantes del `.scss`
sin cambiar comportamiento (mismas declaraciones por selector):

- `.badge, .chip` comparten `font-weight`, `border-radius` y `background`
  → regla agrupada + reglas específicas.
- `.raid-boss`, `.raid-boss-title`, `.raid-progress-top` y
  `.raid-footer-actions` comparten `display: flex; align-items: center`
  → regla agrupada + `gap`/`flex-wrap` por selector.

El CSS compilado pasa de ~3062 B a ~2965 B (margen ~35 B bajo el umbral).

- **Alternativa descartada:** aflojar el budget `anyComponentStyle` para
  `raid-card`: contradice el objetivo de budgets estándar y esconde el
  exceso real del componente.
- **Alternativa descartada:** dejar el warning preexistente: la task 3.1
  exige build sin warnings de budget.

- **Alternativa descartada:** externalizar solo `raid-card` y `gym-card`
  (los únicos con tamaño sustancial). Se externalizan los seis para dejar
  la convención uniforme en los componentes compartidos y de tarjetas;
  el costo es bajo y mecánico.

### D2. Conjunto estándar de budgets en `production`

```json
"budgets": [
  { "type": "initial", "maximumWarning": "1MB", "maximumError": "2.5MB" },
  { "type": "anyComponentStyle", "maximumWarning": "3kB", "maximumError": "4kB" }
]
```

- **Valores estándar de Angular:** `anyComponentStyle` 3kB/4kB es el valor
  canónico documentado por Angular; se conserva.
- **`initial` se mantiene calibrado:** bajarlo al estándar genérico
  (500kB/1MB) haría fallar el build sin trabajo de optimización previo;
  la justificación queda documentada aquí y endurecerlo queda fuera de
  alcance.
- **Solo `production`:** es la configuración optimizada donde los budgets
  tienen sentido; `development` no los declara.
- **Tipos disponibles en la toolchain instalada:** la schema de
  `@angular/build:application` de Angular 22 solo acepta `all`,
  `allScript`, `any`, `anyScript`, `anyComponentStyle`, `bundle` e
  `initial`. El conjunto canónico de la documentación (que incluye
  `anyComponentScript` 10kB/20kB) no es aplicable con esta versión: se
  intenta declarar y el schema lo rechaza. No se inventa un tipo
  alternativo: el conjunto queda en los tipos disponibles.

## Risks / Trade-offs

- [Un traslado con diferencias invisibles (espacios, comillas) altera el
  render] → Mitigación: mover el bloque textual tal cual y ejecutar los
  specs de los seis componentes; `pnpm lint` cubre los `.html` y
  `pnpm format:check` los `.scss`.
- [`pnpm build` revela un `anyComponentScript` sobre el umbral en
  `raid-card`] → Mitigación: decisión D2 — no aflojar el budget sin
  analizar; pausar y reportar.
- [Externalizar `type-pill`/`list-state` (pequeños) añade archivos sin
  beneficio práctico] → Aceptado: uniformidad de convención en
  `shared/ui`; el costo es un archivo por componente.

## Migration Plan

Refactorización en un solo cambio, sin despliegue intermedio: externalizar
los seis componentes, completar los budgets, ejecutar `pnpm format`,
`pnpm lint`, `pnpm test` y `pnpm build`. Rollback: revertir el commit; no
hay migración de datos ni cambios de API.
