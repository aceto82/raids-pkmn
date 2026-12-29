# Proposal

## Why

La mayoría de los componentes del frontend ya se externalizaron a `.html`/`.scss` y viven en su propia carpeta, pero dos componentes hijos quedaron co-localizados con su padre (`gym-map-picker` dentro de `gym-form/` y `raid-map-modal` en la raíz de `features/raids/`) y `gym-map-embed` sigue inline en `shared/ui/`, rompiendo la consistencia con sus hermanos. No es un problema de corrección — ambos hijos ya están externalizados y solo los usa su padre — pero la mezcla dificulta localizar archivos y predecir dónde crecerá cada componente. Este cambio normaliza la organización sin tocar comportamiento.

## What Changes

- Mover `gym-map-picker` a su propia carpeta `features/gyms/gym-form/gym-map-picker/` (`.ts`, `.html`, `.scss` y `.spec.ts`), actualizando el import de `gym-form.component.ts` al alias `@features/...` según `AGENTS.md`.
- Mover `raid-map-modal` a su propia carpeta `features/raids/raid-map-modal/` (`.ts`, `.html`, `.scss` y `.spec.ts`), actualizando el import de `raids.component.ts` al alias `@features/...`.
- Externalizar `gym-map-embed` a `shared/ui/gym-map-embed/` con `gym-map-embed.component.html` y `gym-map-embed.component.scss`, como sus hermanos de `shared/ui/`.
- Verificar que ningún `loadComponent` de rutas apunte a los archivos movidos (ninguno lo hace: los componentes de ruta no se mueven) y ajustar solo si apareciera algún caso.
- No se mueven los componentes de ruta de la raíz de las features (`gyms`, `raids`, `raid-form`, `user-profile`) ni se agrupa por tipo (`services/`, `guards/`, `stores/`): decisión tomada en exploración, porque `core/` ya agrupa por dominio y las raíces de feature tienen 1–6 artefactos sueltos.
- `shell/app.component` permanece inline (25 líneas, solo `<router-outlet>`).
- Sin cambios de comportamiento, API, rutas ni datos; solo reubicación de archivos e imports.

## Capabilities

### New Capabilities

<!-- Ninguna: refactor puro de organización de archivos. -->

### Modified Capabilities

<!-- Ninguna: ningún requisito de comportamiento cambia. Se declara `skip_specs: true` en `.openspec.yaml`. -->

## Impact

- Código afectado: `features/gyms/gym-form/`, `features/raids/`, `shared/ui/gym-map-embed/` y los specs colocalizados de los tres componentes.
- Imports afectados: `gym-form.component.ts` y `raids.component.ts` (de ruta relativa `./` a alias `@features/...`).
- Verificación: `pnpm format`, `pnpm lint` y la suite de tests del frontend en verde.
