# Proposal

## Why

Varios controles del frontend no son operables por teclado ni se anuncian
correctamente a asistencias técnicas: la tarjeta de gimnasio y la de raid
dependen del clic sobre el contenedor (sin `tabindex`, `keydown` ni rol en la
de gimnasio; solo `Enter` en la de raid), la marca del header es un `<div>`
no enfocable, los mapas Leaflet usan `role="application"` sin alternativa
explícita, y no existe soporte para `prefers-reduced-motion` ni indicadores
de foco visibles en los controles propios. Los usuarios que navegan por
teclado o lector de pantalla no pueden seleccionar un gimnasio, abrir el mapa
de una raid ni volver al inicio desde la marca, y los usuarios sensibles al
movimiento no pueden desactivar las transiciones.

## What Changes

- **Tarjeta de gimnasio (`GymCardComponent`)**: se elimina el clic sobre la
  tarjeta entera (`(click)`, ripple y cursor). El botón nativo "Seleccionar"
  pasa a ser el único disparador de la selección; el botón de coordenadas
  conserva su comportamiento. La retroalimentación visual se traslada del
  contenedor al botón.
- **Tarjeta de raid (`RaidCardComponent`)**: se eliminan `tabindex`,
  `(keydown.enter)`, `(click)` y `aria-label` del contenedor (ya no es
  interactivo) y se añade un botón nativo "Ver mapa" (icono + `aria-label` y
  tooltip) en las acciones del pie, que pasa a ser la única vía para abrir el
  modal de mapa.
- **Header**: la marca pasa de `<div routerLink>` a `<a routerLink="/">`
  enfocable y activable con teclado, con etiqueta accesible.
- **Mapas Leaflet** (`GymMapPickerComponent`, `NearbyGymsMapComponent`): los
  contenedores pierden `role="application"` y pasan a `role="region"` con su
  `aria-label`; se mantiene la navegación por teclado de Leaflet y se verifica
  que los marcadores sean enfocables y accionables con teclado. El picker
  conserva los campos numéricos de latitud/longitud como alternativa no
  dependiente del mapa.
- **Iframes de mapa** (`raid-form`, `raid-map-modal`): se elimina el atributo
  obsoleto `frameborder="0"` (los `title` accesibles ya existen).
- **Estilos globales**: bloque `@media (prefers-reduced-motion: reduce)` que
  neutraliza transiciones y animaciones, y regla `:focus-visible` global para
  los controles propios no cubiertos por Angular Material (botón
  "Seleccionar", botón de coordenadas, marca del header).
- **Tests**: se actualizan los specs de ambas tarjetas y del header para
  verificar que el clic en el contenedor ya no emite nada y que los botones
  nativos sí lo hacen.
- **Verificación e2e**: nuevo spec Playwright (`keyboard-a11y`) que opera los
  flujos principales solo con teclado y verifica que el clic en el cuerpo de
  las tarjetas no los ejecuta; los selectores e2e que dependían del
  `aria-label` de la tarjeta de raid (eliminado) migran a texto visible
  mediante un helper común.

## Capabilities

### New Capabilities

Ninguna. Los cambios afectan comportamiento de capacidades ya existentes.

### Modified Capabilities

- `frontend`: se modifican los requisitos de retroalimentación de las
  tarjetas de gimnasio, de apertura del modal de mapa desde la tarjeta de
  raid, y de elección de ubicación / mapa de cercanía; se añaden requisitos
  de operabilidad por teclado, foco visible y respeto de
  `prefers-reduced-motion`.
- `e2e-testing`: se añade el requisito de verificación automatizada de la
  operabilidad por teclado de los flujos principales.

## Impact

- **Código afectado**: `gym-card` (html/ts/scss/spec), `raid-card`
  (html/ts/scss/spec), `header` (html/scss/spec), `gym-map-picker`,
  `nearby-gyms-map`, `raid-form` y `raid-map-modal` (html), estilos globales
  de tema.
- **Sin cambios de API ni de backend**; no se introducen dependencias nuevas.
- **Cambio de comportamiento visible**: hacer clic en el cuerpo de una
  tarjeta ya no selecciona el gimnasio ni abre el modal de mapa; la acción
  pasa a los botones explícitos de cada tarjeta.
