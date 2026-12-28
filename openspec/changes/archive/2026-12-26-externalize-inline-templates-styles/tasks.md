# Tasks

## 1. Externalizar templates y estilos de tarjetas y modal

- [x] 1.1 Externalizar `raid-card` a `raid-card.component.html` y `raid-card.component.scss` (contenido byte a byte, decorador con `templateUrl`/`styleUrl`) y verificar que su spec pasa sin cambios de expectativas
- [x] 1.2 Externalizar `gym-card` a `gym-card.component.html` y `gym-card.component.scss` (contenido byte a byte) y verificar que su spec pasa sin cambios de expectativas
- [x] 1.3 Externalizar `raid-map-modal` a `raid-map-modal.component.html` y `raid-map-modal.component.scss` (convertir `styles: [...]` en un único `styleUrl`) y verificar que su spec pasa sin cambios de expectativas

## 2. Externalizar componentes compartidos

- [x] 2.1 Externalizar `pager` a `pager.component.html` y `pager.component.scss` (contenido byte a byte) y verificar que su spec pasa sin cambios de expectativas
- [x] 2.2 Externalizar `list-state` a `list-state.component.html` y `list-state.component.scss` (contenido byte a byte) y verificar que su spec pasa sin cambios de expectativas
- [x] 2.3 Externalizar `type-pill` a `type-pill.component.html` y `type-pill.component.scss` (conservando el comentario de cabecera del diseño en el `.scss`) y verificar que su spec pasa sin cambios de expectativas

## 3. Budgets estándar de build

- [x] 3.1 Declarar en `angular.json` (configuración `production`) el conjunto de budgets: `initial` 1MB/2.5MB (calibrado, sin cambio) y `anyComponentStyle` 3kB/4kB (estándar de la toolchain; `anyComponentScript` no es un tipo válido en Angular 22); consolidar las reglas redundantes del `.scss` de `raid-card` (D1) para entrar en budget, y verificar que `pnpm build` termina sin warnings ni errores de budget

## 4. Verificación de integración

- [x] 4.1 Verificar que ningún componente del alcance conserva `template:` o `styles:` inline y que `gym-map-picker`, `nearby-gyms-map` y `app.component` no fueron tocados
- [x] 4.2 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan verdes
- [x] 4.3 Ejecutar `pnpm test` en `frontend/` y verificar 0 fallos, sin reducir el número de tests respecto a la base

## Workflow follow-up

- Archivar el cambio tras satisfacer los requisitos de revisión del proyecto.
