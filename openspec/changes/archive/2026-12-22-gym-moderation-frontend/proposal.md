# Proposal

## Why

El backend ya permite crear gimnasios con moderación (nace `PENDIENTE`, solo `ACTIVO` es público, cuota de 20/día y moderación por rol `admin`), pero el frontend no expone ninguna de esas vías: el usuario no puede proponer un gym ni el administrador revisarlo. Sin UI, la moderación no existe para nadie.

## What Changes

- **Creación de gimnasios**: nueva pantalla en subruta de `gyms` con formulario (nombre, dirección, ciudad) y **mapa interactivo de Leaflet con tiles de OpenStreetMap** para elegir la ubicación con un clic (marcador arrastrable; los campos numéricos quedan como alternativa); al enviar, crea el gym en `PENDIENTE` y muestra confirmación o el error de cuota (429) / validación.
- **Mis gyms**: nueva pantalla que lista los gimnasios creados por el usuario autenticado (`GET /api/v1/gyms/mine`) con badge de estado (`PENDIENTE`/`ACTIVO`/`INACTIVO`).
- **Panel de administración**: nueva pantalla restringida a rol `admin` que lista todos los gyms filtrando por estado, aprueba/inactiva/reactiva (`PUT /{id}/status`) y edita campos reutilizando el formulario de creación prellenado (`PUT /{id}`).
- **Conocimiento del rol en cliente**: servicio de usuario actual sobre `GET /api/v1/me` que alimenta la visibilidad de acciones y protege la ruta de administración con un guard de rol.
- **Modelo y servicio de gyms**: el modelo `Gym` incorpora `status`, `createdBy` y `createdAt`; `GymsService` gana escrituras (crear, cambiar estado, editar) además de las consultas existentes. El listado público de gyms no cambia de comportamiento.

## Capabilities

### New Capabilities

<!-- Ninguna: todo el comportamiento de la interfaz pertenece al capability existente `frontend`. -->

### Modified Capabilities

- `frontend`: creación de gimnasios con mapa de coordenadas, vista "mis gyms" con estado, panel de administración con filtro por estado y edición, y reconocimiento del rol del usuario autenticado para mostrar acciones y proteger rutas.

## Impact

- **Frontend**: feature `gyms` — subrutas lazy `nuevo`, `mios` y `admin`, componentes de formulario y panel, guard de rol y servicio de usuario actual; header con entradas de navegación según rol. Sin cambios en el listado público, el formulario de raid ni el stream en tiempo real.
- **API consumida**: `POST /api/v1/gyms`, `GET /api/v1/gyms/mine`, `GET /api/v1/gyms/admin`, `PUT /api/v1/gyms/{id}/status`, `PUT /api/v1/gyms/{id}`, `GET /api/v1/me` (todas ya implementadas en el backend).
- **E2E**: cobertura Playwright del flujo crear → aprobar con usuario administrador de pruebas (credenciales por variables de entorno, nunca versionadas).
