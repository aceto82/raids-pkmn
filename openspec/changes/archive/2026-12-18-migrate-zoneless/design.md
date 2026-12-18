# Design

## Context

Ver el origen en `proposal.md` (Why). Estado actual verificado en el código:

- `app.config.ts:11`: `provideZoneChangeDetection({ eventCoalescing: true })`; `angular.json:19,87`: `zone.js` en polyfills de build y de test; `package.json:30`: dependencia `zone.js ~0.15.0`.
- La app es signals-first sin excepciones: cero `NgZone`, cero `ChangeDetectorRef`/`markForCheck`/`detectChanges` en código de producción, cero async pipe en templates.
- Todos los callbacks asíncronos mutan señales (verificado):
  - `gyms.component.ts:114` — debounce de búsqueda con `setTimeout` → actualiza señales del store/listado.
  - `raids.component.ts:66` — polling de 60 s con `setInterval` → `load()` actualiza señales.
  - `raid-realtime.service.ts:116,157` — reconnect y batch de eventos SSE con `setTimeout` → mutan señales (`isConnected`, cola de eventos).
- Divergencia de testing: `pokemon-search.component.spec.ts:51` ya usa `provideZonelessChangeDetection()`; el resto de specs hereda la config de la app (zone).
- Dependencia de zone en tests: `gyms.component.spec.ts` usa `fakeAsync`/`tick` (6 tests), que requiere `zone.js/testing`. El resto de specs que controlan tiempo (`raid-realtime.service.spec.ts`) ya usa `jasmine.clock()`, independiente de zone.
- Angular 22: `provideZonelessChangeDetection()` es la API estable; la best practice del skill `angular-developer` es "zoneless & async-first" también en testing.

## Goals / Non-Goals

**Goals:**

- Correr la app (build, dev y test) bajo `provideZonelessChangeDetection()` con zone.js eliminado del proyecto.
- Mantener el comportamiento observable idéntico (misma UI, mismos flujos).
- Dejar la base de change detection alineada con la arquitectura signals-first y con lo que ya hacen parte de los specs.

**Non-Goals:**

- No se migra a `ChangeDetectionStrategy.OnPush` (hallazgo frontend 3 del informe): es una decisión independiente; zoneless no la exige porque las señales marcan sus vistas vinculadas automáticamente. Puede hacerse después y de forma incremental.
- No se adopta `httpResource()`/`resource()` (hallazgo frontend 7): ver Decisión 3.
- No se toca backend, API ni infraestructura.

## Decisions

### Decisión 1: `provideZonelessChangeDetection()` directo, sin fase intermedia

Reemplazar `provideZoneChangeDetection({ eventCoalescing: true })` por `provideZonelessChangeDetection()` en un solo paso.

- **Por qué:** la app ya cumple los prerequisitos (señales en todo el estado, sin `NgZone`, sin async pipe). No hay código "puente" que proteger.
- **Alternativas consideradas:**
  - *Mantener zone con `eventCoalescing`*: statu quo; conserva overhead de CD y la dependencia sin beneficio.
  - *Migración incremental por ruta/componente*: innecesaria; zoneless es una decisión de aplicación entera (el provider es global), no se puede activar por feature.

### Decisión 2: Eliminar zone.js por completo, migrando el spec con `fakeAsync`

Quitar `zone.js` de `package.json` y de ambos polyfills de `angular.json` (build y test). `gyms.component.spec.ts` es el único archivo que depende de `fakeAsync`/`tick`: migrarlo al patrón `jasmine.clock()` que ya usa `raid-realtime.service.spec.ts` (instalar clock en `beforeEach`, `uninstall` en `afterEach`, `tick(ms)` para el debounce de 400 ms, `fixture.detectChanges()` donde haga falta render).

- **Por qué:** dejar `zone.js/testing` como polyfill de test conservador mantendría dos modelos de change detection conviviendo en la suite y una dependencia legacy viva; el skill `angular-developer` (testing-fundamentals) establece la filosofía zoneless & async-first para los tests. Además `jasmine.clock()` ya es un patrón existente en el repo, así que la migración es alineación, no invención.
- **Alternativas consideradas:**
  - *Conservar `zone.js` solo como devDependency para `fakeAsync`*: rejected — mezcla modelos, mantiene la dependencia y contradice la dirección del proyecto.
  - *Reemplazar el debounce del spec con delays reales (`async`/`await` + 400 ms)*: rejected — hace la suite más lenta y menos determinista que `jasmine.clock()`.

### Decisión 3: Diferir la adopción de `httpResource()` a un change separado

El informe (frontend 7) recomienda reemplazar las tripletas `loading`/`error`/`data` + `subscribe` por `httpResource()`, que está diseñado para el modelo zoneless. Se decide **no incluirlo aquí**.

- **Por qué:** mantiene este change mínimo, verificable y con rollback trivial (un revert). Mezclarlo obligaría a validar dos ejes a la vez (motor de CD + gestión de estado async). La migración zoneless no bloquea ni compite con `httpResource`: ambos son independientes y el segundo encaja después sobre la base zoneless.
- **Sinergia registrada:** cuando se haga el change de `httpResource`, la base zoneless ya estará lista y no habrá que rehacer nada de este change.

### Decisión 4: Alinear los specs al provider real de la app

`pokemon-search.component.spec.ts` pasa de proveer `provideZonelessChangeDetection()` explícitamente a heredar la config de la app (o a proveer la misma config global), eliminando la divergencia test-vs-producción. El resto de specs no cambia salvo lo indicado en la Decisión 2.

## Risks / Trade-offs

- **[Riesgo] Algún flujo depende sin que se vea de los parches de zone** (p. ej. un callback de Material o del navegador que mute estado no reactivo). → *Mitigación:* verificación manual de los flujos completos (login/logout, listado y búsqueda de gimnasios, formulario y publicación de raid, actualización en vivo por SSE, mapa) antes de cerrar el change; los specs existentes cubren la mayor parte.
- **[Riesgo] Specs que asumen CD síncrona tras `tick`** (gyms) pueden fallar por scheduling asíncrono del renderer zoneless. → *Mitigación:* ejecutar la suite completo (`pnpm test`) tras la migración; añadir `detectChanges()` explícitos donde el test renderice.
- **[Trade-off] Se pierde `fakeAsync` como herramienta cómoda** para tests futuros con timers. →*Aceptado:* el repo ya tiene el patrón `jasmine.clock()` y la filosofía de testing del skill apunta a async-first.
- **[Riesgo] Regresión de performance "a la inversa"** (improbable): zoneless añade el scheduler, pero elimina el parcheo global. → *Mitigación:* nada que hacer; es el beneficio esperado del change.

## Migration Plan

1. Cambiar el provider en `app.config.ts` y los polyfills en `angular.json`; quitar `zone.js` de `package.json` y actualizar lockfile (`pnpm install`).
2. Migrar `gyms.component.spec.ts` de `fakeAsync` a `jasmine.clock()`; alinear `pokemon-search.component.spec.ts`.
3. `pnpm test` verde; `pnpm format` y `pnpm lint` en verde (exigencia de AGENTS.md antes de commitear frontend).
4. Prueba manual de los flujos listados en Risks (autenticación contra Keycloak con el usuario de pruebas acordado con el usuario, nunca credenciales del repo).
5. Commit único revertible. **Rollback:** `git revert` del commit (provider + polyfills + dependencia + specs); no hay migración de datos ni impacto en backend.