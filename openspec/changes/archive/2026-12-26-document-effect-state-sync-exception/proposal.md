# Proposal

## Why

El informe de revisión frontend de 2026-12-26 señaló que cuatro sitios usan `effect()` para sincronizar estado (`httpResource → store` en `raids`/`gyms`, emisión de detalle en `pokemon-search` y `patchValue` en `gym-form`), un uso que las buenas prácticas reservan a side-effects. La revisión determinó que no son deuda equivalente: dos son side-effects genuinos sobre APIs imperativas y uno (raids) no admite derivación pura porque el store recibe mutaciones imperativas de SSE y actualizaciones optimistas. Sin constancia escrita, cada revisión futura volverá a marcarlos como hallazgo o alguien los "refactorizará" rompiendo D3/D4/D5. Este change documenta la excepción y cierra el punto sin tocar comportamiento.

## What Changes

- Añadir a la spec `frontend` un requisito que delimita cuándo `effect()` es aceptable: emitir un `output()` al resolver un recurso async, escribir un `FormGroup` imperativo desde una señal y sincronizar `httpResource → store` cuando el store admite mutaciones imperativas que un `computed` sobrescribiría; fuera de esos casos, el estado derivado se expresa con `computed`/`linkedSignal`.
- Registrar la misma regla en `AGENTS.md`, en la sección de convenciones frontend.
- Reforzar el comentario de los cuatro sitios existentes (`raids.component.ts`, `gyms.component.ts`, `pokemon-search.component.ts`, `gym-form.component.ts`) indicando que son la excepción documentada por este change, no deuda pendiente.
- Sin cambios de comportamiento, de API ni de tests: no se refactoriza ningún `effect()`.

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `frontend`: se añade un requisito sobre el uso permitido de `effect()` para sincronizar estado (excepción documentada frente a la derivación con `computed`/`linkedSignal`).

## Impact

- Solo documentación y comentarios: `openspec/specs/frontend/spec.md` (vía delta), `AGENTS.md` y cuatro comentarios en `frontend/src/app/features/`.
- No afecta a backend, E2E, dependencias ni a ningún flujo de usuario.
