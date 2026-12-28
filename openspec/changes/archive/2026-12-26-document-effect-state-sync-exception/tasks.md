# Tasks

## 1. Documentación de la excepción

- [x] 1.1 Añadir a `AGENTS.md` (convenciones frontend) la regla de uso de `effect()`: derivar con `computed`/`linkedSignal` por defecto y reservar `effect()` para emitir `output()` tras resolver un recurso async, `patchValue` sobre un `FormGroup` desde una señal y sincronizar `httpResource → store` cuando el store admite mutaciones imperativas (SSE, optimistas, cache de restore). Verificación: la regla aparece en `AGENTS.md` y coincide con el requisito añadido a la spec `frontend`.
- [x] 1.2 Reforzar el comentario del `effect()` en `frontend/src/app/features/raids/raids.component.ts` indicando que es la excepción documentada (store con mutaciones imperativas SSE/optimistas) y no deuda pendiente. Verificación: el comentario cita la excepción y el comportamiento del componente no cambia.
- [x] 1.3 Reforzar el comentario del `effect()` en `frontend/src/app/features/gyms/gyms.component.ts` indicando que es la excepción documentada (sincronización `httpResource → store` de la cache de restore). Verificación: el comentario cita la excepción y el comportamiento del componente no cambia.
- [x] 1.4 Reforzar el comentario del `effect()` en `frontend/src/app/features/pokemons/pokemon-search/pokemon-search.component.ts` indicando que es un side-effect legítimo (emisión del detalle resuelto). Verificación: el comentario cita la excepción y el comportamiento del componente no cambia.
- [x] 1.5 Reforzar el comentario del `effect()` en `frontend/src/app/features/gyms/gym-form/gym-form.component.ts` indicando que es un side-effect legítimo (`patchValue` desde `editingGym`). Verificación: el comentario cita la excepción y el comportamiento del componente no cambia.

## 2. Verificación

- [x] 2.1 Ejecutar `pnpm format:check` y `pnpm lint` en `frontend/` y verificar que queden en verde tras los cambios de comentarios. Verificación: ambos comandos terminan sin errores.
- [x] 2.2 Ejecutar `openspec validate document-effect-state-sync-exception` y verificar que el change es válido. Verificación: la validación pasa sin errores.
