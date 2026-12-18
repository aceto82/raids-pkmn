# Tasks

## 1. PagerComponent (extraer y unificar paginación)

- [x] 1.1 Crear `component/shared/pager/pager.component.ts` standalone con `OnPush`, inputs `$page`/`$totalPages`, output `$pageChange` y las computeds de ventana/gaps (`pageWindow`, `hasLeadingGap`, `hasTrailingGap`) derivadas de los inputs; verificar que compila (`pnpm build` o `ng build` sin errores).
- [x] 1.2 Crear `pager.component.spec.ts` con tests de ventana de números, gaps inicial/final, chevrons deshabilitados en bordes y emisión de `$pageChange`; verificar que `pnpm test` pasa con el spec nuevo.
- [x] 1.3 Reemplazar el paginador de `gyms.component.ts` (markup + computeds + estilos `.pager*`) por `<app-pager>` con su señal `page` y handler de `pageChange`; verificar que `gyms.component.spec.ts` pasa conservando sus asserts de comportamiento de paginación (los que testeaban markup interno se reubican en 1.2, no se borran).
- [x] 1.4 Reemplazar el paginador de `raids.component.ts` por `<app-pager>`; verificar que `raids.component.spec.ts` pasa y que navegar páginas sigue llamando al servicio con el `page` correcto.

## 2. TypePillComponent (extraer y estandarizar pastilla de tipo)

- [x] 2.1 Crear `component/shared/type-pill/type-pill.component.ts` standalone con `OnPush` e input tipado `string` (los modelos `Pokemon.types`/`Raid.bossTypes` son `string[]`, así los callers no llevan casts), resolviendo color/texto/etiqueta/icono desde `pokemon-type-colors.ts` (sin modificar ese módulo) y con los estilos `.type-pill*` unificados en la variante citada (gap 6px, font-size 0.85rem, icono 24px — la geometría del `gym`); verificar compilación.
- [x] 2.2 Crear `type-pill.component.spec.ts` con tests de color de texto, etiqueta e icono por tipo (casos representativos de los 18 tipos, incl. contraste claro/oscuro vía `typeTextColor`); verificar que `pnpm test` pasa.
- [x] 2.3 Reemplazar el markup duplicado del `type-pill` en `raids.component.ts` (incl. sus estilos inline `.type-pill*` y los métodos wrapper `typeColor`/`typeTextColor`/`typeIcon`/`typeLabel` que dejan de usarse) por `<app-type-pill>`; verificar que `raids.component.spec.ts` pasa.
- [x] 2.4 Reemplazar el markup del `type-pill` en `gym.component.ts` por `<app-type-pill>` y eliminar sus wrappers muertos; verificar que `gym.component.spec.ts` pasa y hacer verificación manual en ambos temas (claro/oscuro) de que la pastilla se ve igual o mejor con la variante unificada.

## 3. RaidCardComponent (extraer tarjeta de raid)

- [x] 3.1 Crear `component/raids/raid-card/raid-card.component.ts` standalone con `OnPush`, input `raid: Raid` y outputs `openMap`/`delete`/`toggleConfirm` (reenviando el `$event` original para `stopPropagation`); mover dentro el markup de la card (badges Shiny/Oscuro/clima, chips, panel de sprite, datos del gym, footer) usando `DatePipe` para la hora en lugar de un método propio (locale por defecto del app con formato `h:mm a`, idéntico al `formatTime` actual; el locale `es` no está registrado y CLDR renderizaría "p. m." en vez de "PM"); verificar compilación.
- [x] 3.2 Crear `raid-card.component.spec.ts` con tests de render (nombre, badges condicionales, chips de nivel/ronda, confirmados) y de los tres outputs incluyendo `stopPropagation` en delete/confirm; verificar que `pnpm test` pasa.
- [x] 3.3 Reemplazar el bloque de la tarjeta en el `@for` de `raids.component.ts` por `<app-raid-card>` manteniendo `track raid.id`, `[style.--rp-boss-tint]` y `aria-label` en el caller o dentro del card según dónde viva el elemento clickeable; mover los estilos `.raid-*`/`.badge*`/`.chip*` al card; verificar que `raids.component.spec.ts` pasa íntegro (incl. tests SSE y rollback) y que `formatTime` de `RaidsComponent` queda eliminado si ya no se usa.

## 4. Templates y styles separados en los monolitos

- [x] 4.1 Mover el template de `gyms.component.ts` a `gyms.component.html` y sus styles a `gyms.component.scss`; verificar que `pnpm test` y el build pasan sin cambios de comportamiento.
- [x] 4.2 Mover el template de `raids.component.ts` a `raids.component.html` y sus styles a `raids.component.scss`; verificar build y tests.
- [x] 4.3 Mover el template de `gym.component.ts` a `gym.component.html` y sus styles a `gym.component.scss`; verificar build y tests.

## 5. Verificación integral

- [x] 5.1 Ejecutar `pnpm test`, `pnpm lint` y `pnpm format:check` en `frontend/` y verificar que los tres quedan en verde; revisar en navegador (ambos temas) las páginas de gimnasios, raids y formulario: paginación, pastillas de tipo y tarjetas de raid sin regresiones visuales ni de interacción (click, teclado, tooltips).

## 6. Fase 2 opcional (fuera del criterio de cierre)

- [x] 6.1 (Opcional) Extraer `GymCardComponent` (`component/gyms/gym-card/`) con input `gym` y output `selected` (renombrado desde `select` para no chocar con el evento DOM nativo, regla `@angular-eslint/no-output-native`), incluyendo el botón de copiar coordenadas; tests propios (`gym-card.component.spec.ts`) y ajustes en `gyms.component.spec.ts`.
- [x] 6.2 (Opcional) Extraer `ListStateComponent` (loading/error/empty con inputs de icono/mensaje/hint) para `gyms` y `raids`; tests propios (`list-state.component.spec.ts`).

## Workflow follow-up

- Archivo el change cuando la revisión del proyecto lo requiera (ver `/opsx:verify` o el flujo de archive del proyecto).