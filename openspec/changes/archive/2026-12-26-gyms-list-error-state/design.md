# Design

## Context

Ambos componentes (`AdminGymsComponent`, `MyGymsComponent`) leen su listado
con `httpResource<Gym[]>` y el template solo ramifica sobre `isLoading()` y
`hasValue() && value().length === 0`. En estado de error, `httpResource`
expone `error()` y `value()` puede lanzar, por lo que el `@else` actual
evalúa la lista en un estado inválido. El resto de listados del frontend
(`GymsComponent`, `RaidsComponent`) ya resuelven esto con `ListStateComponent`
(`shared/ui/list-state`), que centraliza las variantes `loading` / `error` /
`empty`. Ver `proposal.md` para la motivación.

## Goals / Non-Goals

**Goals:**

- Distinguir visualmente el error de petición del estado vacío en ambas
  vistas, reutilizando el componente compartido ya existente.
- Que el `@else` de la lista sea inalcanzable en estado de error.

**Non-Goals:**

- Migrar los estados `loading` / vacío actuales a `ListStateComponent`
  (quedan como están; el cambio se limita a la rama de error).
- Botón de reintento, manejo de errores de mutaciones (`changeStatus`) ni
  cambios de API, backend o estilos.
- Refactorizar la duplicación de estructura entre las dos vistas.

## Decisions

1. **Rama `gyms.error()` entre `isLoading()` y la rama de vacío.** Es el
   orden que ya usan `gyms` y `raids` (`loading → error → empty → lista`).
   Alternativa descartada: comprobar `status() === 'error'` con un computed
   en el componente; innecesario, `error()` ya es una signal del recurso y
   la guarda en el template basta. Con la rama insertada antes del `@else`,
   `gyms.value()` solo se evalúa cuando hay valor (o `undefined`, cubierto
   por el `?? []` existente).
2. **`ListStateComponent` con `variant="error"`, `icon="cloud_off"` y
   mensaje en español propio de cada vista.** Reutiliza la variante y el
   ícono de los listados existentes; cada vista nombra su lista
   («gimnasios» / «tus gimnasios»). No se pasa `hint`: el componente lo
   trata como opcional y los listados de referencia no lo usan en error.
3. **Sin reintento.** `ListStateComponent` no expone acción de reintento;
   añadirla solo para estas dos vistas rompería la paridad con `gyms` /
   `raids`. El usuario puede recargar o cambiar el filtro, que ya
   re-dispara el recurso en `admin-gyms`.
4. **Tests con `HttpTestingController` y `flush(null, { status: 500 })`.**
   Mismo patrón que el caso de error de `gyms.component.spec.ts`: tras el
   fallo se verifica que el texto muestra el mensaje de error y no el de
   vacío. No se mockea el componente compartido: se renderiza real, como
   en las demás specs.

## Risks / Trade-offs

- [Un error transitorio durante una recarga (`reload()` tras `changeStatus`)
  muestra el estado de error en lugar de la lista anterior] → Aceptado:
  es el mismo comportamiento de `gyms`/`raids` y es preferible mostrar el
  fallo a una lista potencialmente obsoleta; el siguiente cambio de filtro
  o recarga restaura el estado.
- [El mensaje de error es genérico y no distingue 4xx de 5xx] → Aceptado:
  paridad con los listados existentes; el detalle de la petición ya se
  registra en consola por `HttpClient`.
