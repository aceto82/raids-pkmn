# Design

## Context

Ver `proposal.md` (Why). Estado actual relevante:

- `GymCardComponent` (`frontend/src/app/features/gyms/gym-card/`): el
  `mat-card` raíz tiene `(click)` y `matRipple`; el botón "Seleccionar"
  reemite con `stopPropagation()`. La tarjeta ya es parcialmente operable por
  teclado vía ese botón, pero el clic en el cuerpo y el hover elevan la
  tarjeta como si fuera interactiva.
- `RaidCardComponent` (`frontend/src/app/features/raids/raid-card/`): el
  `mat-card` raíz es enfocable (`tabindex="0"`, `(keydown.enter)`,
  `aria-label`) y contiene botones anidados (confirmar, copiar, eliminar).
  Ya tiene `:focus-visible` propio en su SCSS.
- `HeaderComponent` (`frontend/src/app/shell/header/`): la marca es un
  `<div routerLink>`; el resto de la navegación usa `<button routerLink>`.
- Mapas Leaflet (`gym-map-picker`, `nearby-gyms-map`): contenedores con
  `role="application"` creados vía `createLeafletMap` en
  `shared/utils/leaflet.ts`. Leaflet habilita navegación por teclado por
  defecto (flechas y `+/-`); el picker sincroniza con campos numéricos de
  latitud/longitud.
- Estilos globales: `src/styles.css` (base) y `src/styles/theme.scss`
  (tema Material). No hay ningún `@media (prefers-reduced-motion)` ni regla
  global de `:focus-visible`.

## Goals / Non-Goals

**Goals:**

- Toda acción de las tarjetas (seleccionar gimnasio, abrir el mapa de una
  raid) se ejecuta desde botones nativos, sin contenedores interactivos.
- La marca del header es un enlace enfocable.
- Los mapas Leaflet dejan de usar `role="application"` y son operables por
  teclado (desplazamiento, zoom, marcadores accionables).
- Foco visible en los controles propios y respeto de
  `prefers-reduced-motion` en los estilos globales.

**Non-Goals:**

- No se añade auditoría automatizada de accesibilidad (ni axe ni reglas de
  lint de templates): el cambio corrige los hallazgos y cubre el
  comportamiento con los specs unitarios existentes.
- No se cambia la apariencia visual de las tarjetas más allá de quitar los
  efectos de interactividad del contenedor.
- No se tocan los componentes de Material ni los formularios (sus controles
  ya son nativos/accesibles).

## Decisions

### D1: Solo botones nativos en las tarjetas (opción B)

Se descarta `role="button"` + `keydown` en el contenedor de la tarjeta
(opción A): anidar botones dentro de un elemento con rol botón viola la
regla de ARIA de no anidar interactividad, y la tarjeta de raid ya contiene
tres botones. Con B, `GymCardComponent` pierde el `(click)` del raíz (el
botón "Seleccionar" ya existe) y `RaidCardComponent` pierde
`tabindex`/`(keydown.enter)`/`(click)`/`aria-label` y gana un botón "Ver
mapa" en `.raid-footer-actions`, junto a copiar/eliminar. El botón sigue el
patrón de los existentes: `mat-icon-button`, icono `place`, `matTooltip` y
`aria-label` "Ver mapa". Como el contenedor ya no tiene handler de clic, el
nuevo botón emite `openMap` directamente, sin `stopPropagation` ni
`$event` (a diferencia de `delete`/`toggleConfirm`).

### D2: La retroalimentación visual pasa del contenedor al botón

El hover de elevación y la pulsación de `.gym-card` dejaban de tener sentido
sin clic en el cuerpo: se eliminan de `.gym-card` (y su `matRipple`), y se
añade hover/pulsación al botón `.gym-select`. En `raid-card` se elimina la
regla `.raid-card:focus-visible` (la tarjeta ya no es enfocable) y el
`cursor: pointer` del contenedor; los botones `mat-icon-button` conservan su
foco de Material.

### D3: Marca del header como `<a routerLink>`

Se reemplaza el `<div class="brand" routerLink="/">` por
`<a class="brand" routerLink="/" aria-label="Raids PKMN — ir al inicio">`.
El SVG interno ya tiene `role="img"` y `aria-label`; el enlace queda
enfocable y activable con Enter/Espacio sin JS adicional.

### D4: `role="region"` en los contenedores Leaflet

`role="application"` se reserva para widgets que replican una aplicación
completa; Leaflet no lo necesita. Ambos contenedores pasan a
`role="region"` conservando su `aria-label`. La navegación por teclado ya
viene de Leaflet (`keyboard: true` por defecto); se verifica que los
marcadores del mapa de cercanía sean enfocables y que Enter/Espacio muestren
el nombre (Leaflet asigna `tabindex="0"` a los iconos de marcador por
defecto). En el picker, los campos numéricos de latitud/longitud ya actúan
como alternativa no dependiente del mapa.

### D5: Iframes sin `frameborder`

Se elimina `frameborder="0"` de `raid-form` y `raid-map-modal`: el atributo
está obsoleto en HTML y el borde ya está controlado por CSS. Ambos iframes
conservan su `title` accesible.

### D6: Bloque global de accesibilidad en `src/styles.css`

En el archivo base global se añade:

- `@media (prefers-reduced-motion: reduce)`: `transition: none !important`
  y `animation: none !important` sobre los selectores de animación propios
  (`.gym-card`, `.gym-select`, `.raid-card`, `.meta-copy` y los elementos
  con transición de tema). Se prefiere acotar a los selectores propios
  antes que un `*` global, para no pisar las transiciones internas de
  Material.
- Regla `:focus-visible` global para los controles propios no cubiertos por
  Material (`.gym-select`, `.meta-copy`, `.brand`), con el mismo contorno
  que ya usa `raid-card` (`2px solid var(--rp-accent)`,
  `outline-offset: 2px`).

### D7: Verificación automatizada de teclado en la suite e2e

La revisión manual por teclado se reemplaza por un spec Playwright
(`e2e/tests/keyboard-a11y.spec.ts`) que opera los flujos principales solo con
teclado (seleccionar gimnasio, abrir el modal de mapa, navegar desde la
marca, nombre del gimnasio en el marcador de cercanía) y verifica que el clic
en el cuerpo de las tarjetas no los ejecuta. Alternativa descartada: la
revisión manual — no es reproducible ni corre en CI.

Consecuencia de la eliminación del `aria-label` de la tarjeta de raid (D1):
cinco specs e2e (`gym-flow`, `raid-lifecycle`, `realtime`, `permissions`,
`nearby-filter`) identificaban las cards por ese atributo. Se migran a
identificación por texto visible — nombre del jefe en `.raid-boss-name` y
nombre del gimnasio en la card — mediante un helper común
`raidCard(page, bossName, gymName)` en `e2e/helpers/`. Alternativa
descartada: conservar el `aria-label` como hook de test; en un elemento
genérico no interactivo las asistencias técnicas no lo anuncian, de modo que
sería un hook engañoso.

## Risks / Trade-offs

- [Usuarios de ratón acostumbrados a clicar en cualquier parte de la
  tarjeta] → Mitigación: los botones "Seleccionar" y "Ver mapa" son
  visibles y ocupan el mismo espacio que antes; el cambio es solo de
  objetivo de clic, no de funcionalidad.
- [Los marcadores Leaflet no resulten accionables por teclado en la
  práctica (foco no visible o Enter sin efecto)] → Mitigación: se verifica
  en los tests de los componentes de mapa y en la revisión manual; si
  Leaflet no lo cubre, se asigna `keyboard: true` explícito en la creación
  del marcador y se documenta en el task correspondiente.
- [El bloque de `prefers-reduced-motion` acotado deja fuera alguna
  transición futura] → Mitigación: la regla se documenta en `styles.css`
  como punto único; cualquier transición nueva de tarjetas/botones debe
  revisarse contra ella (sin test automatizado por ahora).

## Migration Plan

Sin migración de datos ni de API. El cambio se despliega con el frontend
normal. Rollback: revertir el commit del change; no hay estado persistido
afectado.

## Open Questions

Ninguna bloqueante: el icono del botón "Ver mapa" (`place`) y la etiqueta
exacta del enlace de la marca pueden ajustarse en implementación sin
cambiar los specs.
