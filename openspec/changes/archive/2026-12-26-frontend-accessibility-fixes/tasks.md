# Tasks

## 1. Tarjeta de gimnasio

- [x] 1.1 Eliminar el `(click)` y `matRipple` del `mat-card` raíz de `gym-card.component.html`, quitar el `stopPropagation()` del botón "Seleccionar" y el `MatRippleModule` del componente si ya no se usa; verificar que el botón "Seleccionar" sigue emitiendo `selected` una sola vez y que el clic en el cuerpo de la tarjeta no emite nada
- [x] 1.2 Trasladar la retroalimentación visual en `gym-card.component.scss`: eliminar hover de elevación, pulsación y `cursor: pointer` de `.gym-card`; añadir hover y pulsación a `.gym-select`; verificar que la tarjeta ya no se eleva al pasar el mouse y el botón sí responde
- [x] 1.3 Actualizar `gym-card.component.spec.ts`: el clic en `.gym-card` ya no emite `selected`, el botón "Seleccionar" emite una sola vez y el botón de coordenadas sigue copiando sin emitir; verificar con `pnpm test` (Vitest) que el spec queda en verde

## 2. Tarjeta de raid

- [x] 2.1 Eliminar `tabindex`, `(keydown.enter)`, `(click)` y `aria-label` del `mat-card` raíz de `raid-card.component.html`; verificar que la tarjeta ya no es enfocable ni responde a clic ni a Enter
- [x] 2.2 Añadir el botón "Ver mapa" (`mat-icon-button`, icono `place`, `matTooltip` y `aria-label` "Ver mapa") en `.raid-footer-actions` emitiendo `openMap` directamente, sin `stopPropagation`; verificar que pulsa abre el modal y que confirmar/copiar/eliminar siguen sin abrirlo
- [x] 2.3 Eliminar la regla `.raid-card:focus-visible` y el `cursor: pointer` de `raid-card.component.scss`; verificar que la tarjeta ya no muestra foco ni cursor de puntero
- [x] 2.4 Actualizar `raid-card.component.spec.ts`: el clic en `.raid-card` y el `keydown` Enter ya no emiten `openMap`, el botón "Ver mapa" sí lo emite, y los tests de confirmar/copiar/eliminar siguen en verde; verificar con `pnpm test`

## 3. Header

- [x] 3.1 Convertir la marca de `header.component.html` en `<a class="brand" routerLink="/" aria-label="Raids PKMN — ir al inicio">` conservando el SVG y el nombre; verificar que la marca es enfocable por teclado y navega al inicio con Enter/Espacio
- [x] 3.2 Ajustar `header.component.scss` para que `.brand` se comporte como enlace (sin subrayado ni color heredado) y actualizar `header.component.spec.ts` si asertaba sobre el `div`; verificar con `pnpm test`

## 4. Mapas

- [x] 4.1 Cambiar `role="application"` por `role="region"` en los contenedores de `gym-map-picker.component.ts` y `nearby-gyms-map.component.ts`, conservando los `aria-label`; verificar que el mapa se anuncia como región y sigue operable con flechas y `+/-`
- [x] 4.2 Verificar que los marcadores del mapa de cercanía son enfocables y que Enter/Espacio muestran el nombre del gimnasio; si Leaflet no lo cubre, habilitarlo explícitamente (`keyboard: true` en el marcador) y documentarlo en el componente; verificar con el spec del componente y revisión manual
- [x] 4.3 Eliminar `frameborder="0"` de los iframes de `raid-form.component.html` y `raid-map-modal.component.html`, conservando sus `title`; verificar que los mapas se siguen incrustando sin errores de CSP

## 5. Estilos globales de accesibilidad

- [x] 5.1 Añadir en `src/styles.css` el bloque `@media (prefers-reduced-motion: reduce)` que neutralice las transiciones de `.gym-card`, `.gym-select`, `.raid-card`, `.meta-copy` y los elementos con transición de tema; verificar que con la preferencia activa no hay elevaciones ni pulsaciones animadas
- [x] 5.2 Añadir en `src/styles.css` la regla `:focus-visible` global para `.gym-select`, `.meta-copy` y `.brand` con el contorno `2px solid var(--rp-accent)` y `outline-offset: 2px`; verificar que el foco por teclado es visible en cada control

## 6. Verificación final

- [x] 6.1 Ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos quedan en verde
- [x] 6.2 Ejecutar la suite completa de tests del frontend y verificar que todo queda en verde
- [x] 6.3 Migrar los selectores e2e que identificaban la tarjeta de raid por su `aria-label` eliminado (`gym-flow`, `raid-lifecycle`, `realtime`, `permissions`, `nearby-filter`) a texto visible mediante un helper común `raidCard(page, bossName, gymName)` en `e2e/helpers/`; verificar con grep que no queda ningún selector `[aria-label="Raid de ..."]` en `e2e/`
- [x] 6.4 Crear `e2e/tests/keyboard-a11y.spec.ts` que verifique la operabilidad por teclado (seleccionar gimnasio, modal de mapa, marca del header, marcador de cercanía) y que el clic en el cuerpo de las tarjetas no ejecuta esas acciones, con limpieza de las raids creadas; verificar que el spec compila y sigue las convenciones de la suite (helper `raidCard`, `deleteRaidsByName`, geolocalización simulada)
- [x] 6.5 Ejecutar la suite e2e afectada (`keyboard-a11y`, `gym-flow`, `raid-lifecycle`, `realtime`, `permissions`, `nearby-filter`) contra el stack local; verificar que todos los tests quedan en verde

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
