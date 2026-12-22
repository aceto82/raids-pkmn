# Design

## Context

Ver `proposal.md` para la motivación. Estado actual relevante:

- Feature `gyms` con rutas lazy en la raíz (`''` → listado), `GymsService` que expone peticiones como `HttpResourceRequest` consumidas con `httpResource()`, store de lista (`GymsListStore`) y tarjetas `gym-card`. El modelo `Gym` aún no tiene `status`, `createdBy` ni `createdAt`.
- El backend ya expone el contrato completo de moderación y `GET /api/v1/me` (ver specs de `gym-moderation-backend`); el frontend no conoce roles ni usuario.
- Convenciones: zoneless, componentes standalone `OnPush`, signals; servidor con `httpResource`/`resource` y cliente con stores `@ngrx/signals`; formularios reactivos con `MatSnackBar` para feedback (patrón de `raid-form`); mapa OSM embebido vía `buildOsmEmbedUrl` + `DomSanitizer` (patrón de `raid-form`).

## Goals / Non-Goals

**Goals:**

- Tres subrutas lazy en la feature `gyms` (`nuevo`, `mios`, `admin`) sin tocar el listado público.
- Conocimiento del rol en cliente desde `GET /api/v1/me`, con guard y visibilidad de acciones coherentes.
- Un solo formulario de gym (crear/editar) con mapa OSM para fijar coordenadas.

**Non-Goals:**

- Cambios en el listado público, el formulario de raid ni el stream SSE.
- Edición/eliminación por el dueño de sus gyms pendientes.
- Autoalbergar los tiles de OSM: se usan los tiles públicos de OpenStreetMap (política de uso: atribución y tráfico razonable), sin servidor de tiles propio.

## Decisions

### 1. Subrutas dentro de `features/gyms`

`gyms.routes.ts` gana rutas hijas lazy `nuevo`, `mios` y `admin`, reutilizando el modelo y `GymsService` de la feature. Alternativa descartada: feature `gym-admin` separada, que duplicaría modelo y acceso HTTP. La ruta `admin` lleva `canActivate` con un guard de rol (decisión 3).

### 2. Escrituras con `HttpClient`, lecturas con `httpResource`

Las consultas (`/mine`, `/admin?status=`, `/me`) se exponen como `HttpResourceRequest` y se leen con `httpResource()`, igual que el listado. Las escrituras (`POST`, `PUT`) usan `HttpClient` con `firstValueFrom` dentro de manejadores de evento, igual que `RaidsService` al crear raids, y el resultado se refleja con signals locales + `MatSnackBar` (errores del backend, incluido el 429, se muestran con su mensaje). Alternativa descartada: `resource()` con mutaciones, que no encaja con el patrón de escritura ya establecido en la app.

### 3. Usuario actual y guard de rol

Un servicio `CurrentUserService` (en `core/http` junto a los interceptores) carga `GET /api/v1/me` con `httpResource` y expone signals `username` y `roles` (con `isAdmin` derivado). El guard de rol lee ese estado y redirige fuera de `admin` si no hay rol `admin`; el header y el listado consultan el mismo servicio para mostrar u ocultar entradas. Alternativa descartada: leer el rol solo en el componente, que dejaría la ruta accesible por URL directa.

### 4b. Geocodificación inversa con Nominatim

Al fijar la coordenada en el mapa, el formulario consulta el servicio de geocodificación inversa de OpenStreetMap (Nominatim) con *debounce* y rellena automáticamente dirección (calle + número, con distrito si viene) y ciudad, solo si el usuario no los ha editado manualmente. Sin respuesta o error, los campos se conservan. El nombre del gimnasio sigue siendo manual. La consulta respeta la política de uso de Nominatim (~1 petición/segundo, atribución).

### 4. Formulario único crear/editar con mapa interactivo de Leaflet

`GymFormComponent` (standalone, `ReactiveFormsModule`) sirve para crear y para editar: recibe un gym opcional y prellena los campos. Las coordenadas se fijan con un mapa interactivo de **Leaflet** con tiles de OpenStreetMap (librería `leaflet`, cargada solo en la ruta lazy del formulario): clic para colocar el marcador, arrastre para afinar, y sincronización bidireccional con los campos numéricos lat/lng validados en rango y el botón "usar mi ubicación" apoyado en el `GeolocationService` existente. Alternativa descartada (implementada primero): iframe de vista previa de OSM (`buildOsmEmbedUrl` + `DomSanitizer`), que no permite elegir el punto con el ratón.

### 5. Panel de administración con filtro y acciones directas

La pantalla `admin` lista por estado (selector de estado, `httpResource` parametrizado) y ofrece por fila: aprobar/inactivar/reactivar (`PUT /{id}/status`) y editar (navega al formulario prellenado). Tras cada acción, la lista se recarga y se confirma con snackbar. Alternativa descartada: edición inline en la fila, que duplicaría el formulario.

## Risks / Trade-offs

- [Guard asíncrono] → Si `/me` aún no resolvió cuando se evalúa la ruta, el guard podría redirigir a un admin válido. Mitigación: el guard espera la resolución del recurso antes de decidir; si la petición falla, se trata como sin sesión.
- [Tiles públicos de OSM] → La política de uso exige atribución y tráfico razonable; si el tráfico creciera, habría que autoalbergar tiles. Mitigación: atribución visible en el mapa y carga diferida solo en la ruta del formulario.
- [429 sin contador visible] → El usuario no ve cuántos le quedan del día. Mitigación: se muestra el mensaje del backend; no se añade contador (el backend no lo expone).

## Migration Plan

1. Desplegar el frontend junto con el backend ya publicado (sin cambios de API); el cambio es aditivo y reversible quitando las rutas nuevas.
2. Verificar E2E con usuario administrador de pruebas (variables de entorno) y usuario común, sin credenciales versionadas.

## Open Questions

- Ninguna bloqueante: rutas, mapa, vista de seguimiento y edición quedaron decididos en la exploración. El nombre exacto de la entrada de navegación en el header se fija en la implementación sin cambiar las specs.
