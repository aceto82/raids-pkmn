# Design

## Context

El estado del listado de gimnasios (`search`, `page`, `gyms`, `totalPages`) vive como señales locales en `GymsComponent`. Al navegar a `/formato` el componente se destruye y al volver se recreate: el constructor re-dispara `loadGyms()` y el scroll vuelve a 0. El proyecto ya usa un servicio de señales simple (`GymSelectionService`) como precedente de estado compartido, pero no tiene NgRx instalado. Ver proposal.md para la motivación.

## Goals / Non-Goals

**Goals:**
- Conservar entre navegaciones: texto del filtro, página actual, lista de gimnasios de esa página, total de páginas y posición de scroll.
- Restaurar el estado al volver sin re-fetch (opción A confirmada por el usuario).
- Restaurar el scroll de forma suave (`behavior: 'smooth'`).

**Non-Goals:**
- No se migra `GymSelectionService` al store (queda como está).
- No hay re-fetch en background ni TTL de cache (opción A: datos tal cual se conservaron).
- No se cachea más de una página a la vez (single-slot: la última vista).
- No se persiste en `localStorage`/sessionStorage: el estado vive solo en memoria durante la sesión.

## Decisions

### 1. `@ngrx/signals` (signalStore) en lugar de un servicio de señales simple
El usuario pidió explícitamente NgRx SignalStore. `@ngrx/signals` es el paquete ligero (sin `@ngrx/store`, sin effects/redux): signals, computed, `patchState`, lifecycle hooks. Alternativa descartada: extender `GymSelectionService` con más señales — menos alineado con la petición del usuario y menos estructurado.

### 2. Single-slot cache: un solo estado de "última vista"
El store guarda un único snapshot (`search`, `page`, `gyms`, `totalPages`, `scrollY`). Alternativa descartada: cache keyed por `(search, page)` — permitiría volver a una página previa sin re-fetch, pero complica la invalidación y el usuario pidió explícitamente "la lista de gym de esa página".

### 3. Restauración sin re-fetch (opción A)
Si el store tiene datos (`hasCache`), el componente los pinta directamente y no llama al servidor. Alternativa descartada: stale-while-revalidate — más fresco pero introduce parpadeo y lógica de reconciliación; el usuario eligió A.

### 4. Scroll: guardar en `scrollY` dentro de `select()`, restaurar en `afterNextRender`
- Guardar: `select(gym)` escribe `window.scrollY` en el store **antes** de `router.navigate`. Se descartó guardarlo en `ngOnDestroy` y con un listener continuo de `window:scroll`: al activarse la ruta el DOM del listado se reemplaza y el navegador ajusta (clampa) el scroll a 0 **antes** de que el componente se destruya, y un listener continuo guardaría ese 0 (descubierto durante la verificación E2E).
- Restaurar: en `afterNextRender` (cuando el DOM ya tiene altura suficiente) se ejecuta `window.scrollTo({ top: scrollY, behavior: 'smooth' })`. `afterNextRender` en lugar de `ngAfterViewInit` porque el grid puede renderizar después y la altura del documento aún no es correcta.

### 5. Invalidación
- Búsqueda nueva → reset a página 0, fetch, `patchState` con resultados frescos (requisito existente del spec: "Búsqueda reinicia la paginación").
- Cambio de página → fetch, `patchState` con la lista y `totalPages` frescos.
- Error de fetch → el estado conservado no se toca (se mantiene la última vista válida); `error` es señal local del componente.

### 6. `loading`/`error` siguen siendo señales locales
Solo tienen sentido durante un fetch real; no se guardan en el store.

## Risks / Trade-offs

- [Datos potencialmente stale al volver] → Aceptado por el usuario (opción A). La lista de gimnasios cambia poco; si se quiere frescura futura se puede agregar re-fetch en background sin cambiar el spec.
- [Scroll suave puede no llegar del todo si la página aún crece] → `afterNextRender` + el grid renderiza de forma síncrona una vez pintados los `gyms` cacheados; riesgo bajo.
- [Recarga completa de página (F5) pierde el estado] → Fuera de alcance: el estado es de sesión en memoria, no persistido.