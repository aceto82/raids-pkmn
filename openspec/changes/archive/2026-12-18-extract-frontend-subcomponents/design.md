# Design

## Context

Ver referencia en `proposal.md` (Why). Estado actual verificado en el código (2026-12-18):

- Los 6 componentes usan `template:` y `styles:` inline; no existe ningún `.html`/`.scss` por componente (solo `src/styles/theme*.scss` globales).
- `gyms.component.ts` y `raids.component.ts` duplican el paginador: markup idéntico (~35 líneas, clases `.pager`, `.pager-chevron`, `.pager-dash`, `.pager-number`) y lógica idéntica verificada por diff (`pageWindow`, `hasLeadingGap`, `hasTrailingGap` como computeds sobre `page()`/`totalPages()`, más `gotoPage`).
- `gym.component.ts` y `raids.component.ts` duplican el markup del `type-pill` (misma estructura anidada) y envuelven en métodos propios las funciones puras ya centralizadas en `models/pokemon-type-colors.ts` (`typeColor`, `typeTextColor`, `typeIconUrl`, etiqueta). Los estilos `.type-pill*` difieren levemente entre ambos (gap 5px vs 6px, font-size 0.78 vs 0.85rem).
- El template de la raid en `raids.component.ts` (~90 líneas dentro del `@for`) es una unidad de presentación pura: depende de `raid` y de callbacks (`openMap`, `deleteRaid`, `toggleConfirm`, `formatTime`).
- Restricciones del proyecto (AGENTS.md + skills `angular-best-practices`): Angular 22, standalone, signals-first, `inject()`, control flow `@if`/`@for` con `track`, cero `any`, `ChangeDetectionStrategy.OnPush` como práctica recomendada, Prettier (`printWidth: 100`, `singleQuote: true`).

## Goals / Non-Goals

**Goals:**
- Eliminar la duplicación verificada (pager, type-pill, tarjeta de raid) en un único lugar por concepto.
- Dejar `RaidsComponent`, `GymsComponent` y `GymComponent` orquestando estado/SSE/paginación con templates separados en `.html`/`.scss`.
- Mantener el comportamiento observable idéntico: misma UX, mismos eventos, mismos tests de comportamiento (reubicados, no reescritos desde cero).

**Non-Goals:**
- No migrar a zoneless ni agregar `OnPush` a los componentes monolito (es el punto 2/3 de la revisión; change separado — los subcomponentes nuevos sí nacen `OnPush`).
- **Fase 2 opcional (`GymCardComponent`, `ListStateComponent`)**: Non-Goal original del plan; por decisión explícita del usuario se implementó dentro de este change (tasks 6.1/6.2 completadas), con specs propios en `component/gyms/gym-card/` y `component/shared/list-state/`. El criterio de cierre del change no la exigía.
- No tocar servicios, stores (`gyms-list.store.ts`), modelos, ni el backend.
- No cambiar contratos con el backend ni la forma de los datos (sigue llegándoles el shape de Spring `Page` mapeado en servicios).

## Decisions

### D1. Subcomponentes presentacionales con `input()`/`output()` y `OnPush`

Tres componentes standalone nuevos, todos `ChangeDetectionStrategy.OnPush`:

- **`PagerComponent`** (`component/shared/pager/`): `input.required<number>('$page')`, `input.required<number>('$totalPages')`, `output<number>('$pageChange')`. Las computeds de ventana/gaps (`pageWindow`, `hasLeadingGap`, `hasTrailingGap`) viven dentro, derivadas de los inputs. El caller mantiene su señal `page` y reacciona al output.
  - *Alternativa descartada*: dejar la ventana de números afuera y que el caller la pase como input — obliga a los dos callers a seguir duplicando lógica; el objetivo es eliminarla.
  - *Alternativa descartada*: pipe/directiva para el pager — no aplica, es markup con interacción.
- **`TypePillComponent`** (`component/shared/type-pill/`): `input.required<string>('type')` — `string` a secas y no `PokemonTypeName` porque los modelos (`Pokemon.types`, `Raid.bossTypes`) son `string[]` y así los callers no necesitan casts; los tipos desconocidos caen al fallback gris `#919AA2` con el nombre crudo. Color, texto y etiqueta se resuelven dentro llamando a las funciones puras existentes; el módulo de datos no cambia. Estilos: se unifica en una sola variante con la geometría citada (gap 6px / font-size 0.85rem / icono 24px), que corresponde a la del `gym`; la variante de `raids` (gap 5px / 0.78rem / icono 20px) cambia levemente al unificar — cambio cosmético documentado en la task de verificación.
  - *Alternativa descartada*: pipes puros (`typeColor`, `typeIcon`) + directiva de estilo — más barato pero deja el markup repetido en cada uso y los tests de presentación menos simples; el componente resuelve ambas cosas y es proyectable/testeable.
- **`RaidCardComponent`** (`component/raids/raid-card/`): `input.required<Raid>('raid')`, outputs `openMap`, `delete` (con el `$event` original para `stopPropagation`), `toggleConfirm`. Los badges (Shiny/Oscuro/clima), chips y panel de sprite viajan dentro (son de un solo uso); `formatTime` se pasa como entrada de presentación o el card usa `DatePipe` — decisión de implementación: usar `DatePipe` dentro del card con formato `h:mm a` y el locale por defecto del app (el locale `es` no está registrado en `app.config.ts` y los datos CLDR renderizarían «p. m.» en vez de «PM»), y eliminar el método duplicado de `RaidsComponent` (cierra de paso el hallazgo menor de hora duplicada en ese template).
  - *Alternativa descartada*: `RaidBadgesComponent` aparte — los badges no se reutilizan fuera de la card; extraerlos hoy sería abstracción prematura.

### D2. Ubicación: `component/shared/` para lo reutilizado, junto a la feature para lo específico

`shared/pager` y `shared/type-pill` los usan 2 features; `raids/raid-card` solo `raids`. La estructura por features del proyecto (`component/<feature>/`) se preserva; `shared/` aloja lo cross-feature. No se crea un barrel `index.ts` innecesario (imports directos, consistente con el estilo actual).

### D3. Templates y styles a archivos separados

Cada componente afectado pasa a `templateUrl` + `styleUrls` (o `styleUrl` único). Reglas `.pager*`, `.type-pill*` se mueven a los componentes dueños y se eliminan de los inline styles de callers. Los tokens `--rp-*` y el lenguaje visual fractal no cambian.

### D4. Estrategia de tests

- Nuevos specs: `pager.component.spec.ts` (ventana de números, gaps, disabled en bordes, output `pageChange`), `type-pill.component.spec.ts` (color/texto/etiqueta por tipo), `raid-card.component.spec.ts` (render de badges/chips y outputs con `$event`).
- Los specs de callers (`gyms`, `raids`, `gym`) conservan sus tests de comportamiento; los que testeaban el paginador o el markup de la pill se reubican en los specs nuevos en vez de duplicarse. El `FakeEventSource` y los tests SSE de `raids.component.spec.ts` no se tocan.
- Verificación final: `pnpm test` ( Karma/Jasmine headless) + `pnpm lint` + `pnpm format:check` en verde.

## Risks / Trade-offs

- [Regresión visual al unificar estilos de `.type-pill` (la variante de `raids` cambia levemente: 0.78→0.85rem, icono 20→24px)] → Verificación manual en ambos temas (claro/oscuro) tras la extracción; el cambio es cosmético y se documenta en la task.
- [Los specs de callers pueden quedar con tests que ya no aplican o perder cobertura de presentación] → Mover, no borrar: cada test reubicado mantiene su assert; `pnpm test` en verde es criterio de cierre.
- [OnPush en `RaidCardComponent` con datos que llegan por SSE puedan quedar obsoletos] → El input `raid` es una señal inmutable reemplazada por el `@for` de `RaidsComponent` (track por `raid.id`); OnPush se re-evalúa al cambiar la referencia, igual que hoy. Los tests SSE de raids cubren el resync.
- [Riesgo bajo de alcance: la fase 2 opcional (GymCard/ListState) podría colarse] → Tasks marcadas explícitamente como opcionales/fase 2; el criterio de cierre del change no las incluye.