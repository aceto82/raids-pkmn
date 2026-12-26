# Proposal

## Why

Las vistas «Administrar gimnasios» y «Mis gimnasios» solo contemplan los estados
de carga y lista vacía de su `httpResource`: ante un fallo de la petición caen en
el `@else` con la lista vacía (y `gyms.value()` puede lanzar en estado de error),
así que un error de red o del servidor se muestra como si no hubiera gimnasios.
El resto de listados del frontend (`gyms`, `raids`) ya distinguen el error con
`ListStateComponent` en variante `error`; estas dos vistas quedaron fuera de ese
patrón (punto 3 del informe de revisión frontend de 2026-12-26).

## What Changes

- `AdminGymsComponent`: nueva rama `gyms.error()` en el template que muestra
  `ListStateComponent` con variante `error` (ícono `cloud_off` y mensaje de que
  no se pudo cargar la lista de gimnasios), antes de la rama de lista vacía y
  de la lista. El componente importa `ListStateComponent`.
- `MyGymsComponent`: misma rama `gyms.error()` con variante `error` y mensaje
  equivalente para la lista de gimnasios propios. El componente importa
  `ListStateComponent`.
- Los estados de carga y lista vacía existentes no cambian, ni se añade botón
  de reintento (el componente compartido no expone uno, igual que en los
  demás listados).
- Tests unitarios: un caso de error por componente que simula un fallo HTTP
  (500) y verifica que se muestra el estado de error sin caer en el estado
  vacío ni lanzar al evaluar el template.

## Capabilities

### New Capabilities

- Ninguna.

### Modified Capabilities

- `frontend`: los requisitos «Mis gimnasios con estado» y «Panel de
  administración de gimnasios» ganan un escenario de fallo de la petición:
  la vista muestra un estado de error distinguible del estado vacío en lugar
  de una lista vacía.

## Impact

- Frontend únicamente: `features/gyms/admin-gyms/` y `features/gyms/my-gyms/`
  (template, componente y spec de cada uno). Sin cambios de API, backend,
  estilos nuevos ni dependencias.
- Verificación: tests de los dos componentes, `pnpm format` y `pnpm lint` en
  `frontend/`.
