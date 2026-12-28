# Proposal

## Why

Seis componentes mantienen `template` y `styles` inline, contra la convención
del repo de externalizar a `.html`/`.scss` cuando crecen. El caso extremo es
`raid-card` (507 líneas; estilos de ~5 kB), que excede el budget por defecto
de estilos de Angular (`anyComponentStyle`, warning a 3 kB) en cada build de
producción. Además, el `angular.json` solo declara budgets parciales en
`production` (faltan entradas estándar como `anyComponentScript`), sin un
conjunto explícito y completo de budgets de build.

## What Changes

- Externalizar `template` y `styles` a archivos `.html` y `.scss` colocalizados
  en los seis componentes: `raid-card`, `gym-card`, `pager`, `list-state`,
  `type-pill` y `raid-map-modal`, usando `templateUrl` y `styleUrl` en el
  decorador. Contenido preservado byte a byte (sin cambios de markup, clases
  ni valores).
- Declarar en `angular.json` el conjunto de budgets de la configuración
  `production` con los valores estándar de Angular que soporta la toolchain
  instalada: `initial` (calibrado a 1MB/2.5MB) y `anyComponentStyle`
  (3kB/4kB).
- Fuera de alcance: `gym-map-picker` y `nearby-gyms-map` (ya usan `styleUrl`
  y template de una línea) y `app.component` (template trivial de 6 líneas).
- Sin cambios de comportamiento observable, de API ni de backend; los specs
  de componentes deben seguir verdes sin cambios de expectativas.

## Capabilities

### New Capabilities

<!-- Ninguna: refactorización interna sin comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: la presentación de raids, gimnasios y los componentes
     compartidos ya está especificada en `frontend` y no cambia. -->

## Impact

- `frontend/src/app/features/raids/raid-card/raid-card.component.ts` (+ nuevos
  `.html`/`.scss`), `frontend/src/app/features/gyms/gym-card/gym-card.component.ts`
  (+ nuevos `.html`/`.scss`) y `frontend/src/app/features/raids/raid-map-modal.component.ts`
  (+ nuevos `.html`/`.scss`).
- `frontend/src/app/shared/ui/pager/pager.component.ts`,
  `frontend/src/app/shared/ui/list-state/list-state.component.ts` y
  `frontend/src/app/shared/ui/type-pill/type-pill.component.ts` (+ nuevos
  `.html`/`.scss`).
- `frontend/angular.json`: conjunto de budgets estándar en la configuración
  `production` del proyecto `raids-pkmn-frontend`.
- Gates: `pnpm format`, `pnpm lint`, `pnpm test` y `pnpm build` (sin warnings
  ni errores de budget) en `frontend/`.
