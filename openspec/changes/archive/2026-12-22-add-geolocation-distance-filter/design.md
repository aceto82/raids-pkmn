# Design

## Context

La motivación está en `proposal.md`. Estado actual relevante:

- `Gym` ya persiste `latitude`/`longitude` (`double`) en PostgreSQL; no hay PostGIS ni
  índices espaciales.
- `Raid` no tiene coordenadas propias: referencia gimnasios por `gym_id`. El filtrado de
  raids por ciudad ya resuelve esto vía `GymDirectory.findIdsByCity` +
  `findByRaidTimeAfterAndGymIdIn` (filtro antes de paginar).
- `GymView` (feature gym) y `GymView` (port del feature raid) ya exponen coordenadas,
  tanto en aplicación como en la respuesta web (`GymResponse` trae `coordinates`; el
  modal de mapa de raids ya las usa).
- Frontend: listados con `httpResource`, stores `@ngrx/signals` por feature
  (`GymsListStore`, `RaidListStore`), filtros de ciudad ya excluyentes con la búsqueda,
  y filtrado por ciudad de eventos SSE hecho en el cliente.

## Goals / Non-Goals

**Goals:**

- Filtro opcional por distancia (Haversine) en `GET /api/v1/gyms` y `GET /api/v1/raids`
  con radio elegido por el usuario (10/25/40/55 km).
- Orden por cercanía y campo `distanceKm` en las respuestas cuando el filtro está activo.
- Toggle "Cerca de mí" en ambos listados con manejo de permisos de geolocalización.

**Non-Goals:**

- No se migra a PostGIS ni se cambian imágenes de Docker.
- No se persiste la ubicación del usuario en el servidor (ni en logs de petición).
- No se filtra el stream SSE en el servidor: el filtrado de eventos en tiempo real por
  distancia es cliente, igual que el de ciudad.
- No se cambia el comportamiento sin filtro (órdenes, respuestas y paginación actuales).

## Decisions

### 1. Haversine en JPQL en lugar de PostGIS

La distancia se calcula con la fórmula Haversine expresada en una consulta JPQL sobre
las columnas `latitude`/`longitude` existentes. Alternativa descartada: PostGIS daría
índices espaciales, pero exige cambiar la imagen de PostgreSQL, migrar columnas a
`geography(Point,4326)` y mantiene una dependencia de infraestructura desproporcionada
para un catálogo de gimnasios del orden de miles de filas. El error del modelo esférico
(<0.5%) es irrelevante a 55 km.

### 2. Orden y paginación en SQL; `distanceKm` calculado en Java

La consulta de gyms filtra y ordena por la expresión Haversine en la base (necesario
para que la paginación sea por cercanía correcta). El valor mostrado de `distanceKm` se
calcula en la capa de aplicación con una función pura a partir de las coordenadas de la
entidad/view ya resueltas, evitando proyecciones DTO en JPQL. La misma función pura se
reutiliza para raids: `RaidReadService` ya resuelve los `GymView` de la página (con
lat/lng), así que la distancia se deriva ahí sin consulta extra.

### 3. Raids: ids de gimnasios dentro del radio, reutilizando el patrón de ciudad

Se agrega `findIdsWithinRadius(lat, lng, radiusKm)` al port `GymDirectory` del feature
raid (implementado por `GymDirectoryAdapter`, que delega en el repositorio del feature
gym) y `RaidReadService` pagina con `findByRaidTimeAfterAndGymIdIn`, igual que el filtro
por ciudad. Alternativa descartada: desnormalizar coordenadas en la tabla `raid` —
duplicaría datos y exigiría migración y backfill, sin beneficio a esta escala. La lista
de ids sin acotar (como la de ciudad) es aceptable porque el radio máximo (55 km) acota
el catálogo de gyms.

### 4. Validación en el borde web

- `radiusKm`: lista blanca `{10, 25, 40, 55}`; cualquier otro valor → 400.
- `lat` ∈ [-90, 90], `lng` ∈ [-180, 180]; fuera de rango → 400.
- Los tres parámetros (`lat`, `lng`, `radiusKm`) son all-or-nothing: si falta alguno →
  400 con mensaje descriptivo.
- Cuando hay filtro de distancia, `city` se ignora (la UI los excluye; la API no falla
  por recibir ambos).

### 5. `distanceKm` opcional en las respuestas

`GymResponse` y `RaidResponse` agregan un campo `distanceKm` nullable, presente solo
cuando el filtro de distancia está activo. Así la forma de respuesta sin filtro no
cambia y los clientes antiguos no se ven afectados. Se redondea a 1 decimal.

### 6. Frontend: store de ubicación compartido + servicio de geolocalización

Se crea un store `@ngrx/signals` de ubicación (posición, radio activo con default 40 km,
estado de permiso) y un servicio que envuelve `navigator.geolocation.getCurrentPosition`
convertido a promesa/observable. Los stores de listado (`GymsListStore`, `RaidListStore`)
consumen ese estado: activo → los `httpResource` agregan `lat`/`lng`/`radiusKm` y el
selector de ciudad se deshabilita; inactivo → comportamiento actual. La geolocalización
requiere contexto seguro: si `navigator.geolocation` no existe o el permiso es denegado,
el toggle se deshabilita con aviso (estado `denied`/`unavailable` del store).

### 7. SSE filtrado en el cliente por distancia

El payload de raid ya trae las coordenadas del gimnasio (las usa el modal de mapa). Con
el filtro de distancia activo, el cliente descarta eventos SSE cuya distancia Haversine
al punto del filtro supere el radio, igual que ya hace con el filtro por ciudad. Se
reutiliza la misma función de distancia del frontend.

## Risks / Trade-offs

- [Haversine sin índice espacial: consulta fila por fila] → Catálogo actual del orden
  de miles de filas: milisegundos. Si el catálogo creciera a escala continental, la
  ruta de evolución es PostGIS (decisión 1 documenta el trade-off).
- [Precisión de la geolocalización del navegador (WiFi/IP) puede ser de decenas de
  metros a kilómetros] → La distancia es orientativa; se muestra con 1 decimal y el
  usuario puede ajustar el radio. No se promete exactitud.
- [Lista de gym ids sin acotar en el filtro de raids] → Igual que el filtro por ciudad
  ya en producción; el radio máximo acota el subconjunto. Aceptable.
- [Permiso de ubicación denegado repetidamente: el navegador deja de preguntar] → El
  store marca `denied` y deshabilita el toggle con aviso; el resto del flujo (ciudad,
  búsqueda) funciona sin cambios.
- [Contexto no seguro (HTTPS requerido para geolocation)] → Estado `unavailable`:
  toggle deshabilitado con aviso; en desarrollo local (`localhost`) funciona.
- [El usuario ve raids cercanas pero el SSE trae raids lejanas] → Filtrado cliente
  (decisión 7) cubre el hueco de forma consistente con el filtro por ciudad.

## Migration Plan

Sin cambios de base de datos ni de infraestructura. Se despliegan backend y frontend
jointly; el rollback es revertir el despliegue (los endpoints nuevos son aditivos: un
backend nuevo con frontend viejo sigue funcionando, y viceversa el filtro simplemente
no se ofrece).

## Open Questions

(ninguna)