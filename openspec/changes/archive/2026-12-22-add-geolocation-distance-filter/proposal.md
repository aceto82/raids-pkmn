# Proposal

## Why

Hoy el usuario solo puede acotar el listado de raids y gimnasios por ciudad; no existe
manera de responder "¿qué hay cerca de mí?". Con la geolocalización del navegador se
puede oferecer un filtro opcional por radio (elegido por el usuario: 10, 25, 40 o 55 km),
mostrando la distancia a cada resultado y ordenando por cercanía, que es la pregunta más
frecuente al convocar una raid.

## What Changes

- Nuevos parámetros opcionales `lat`, `lng` y `radiusKm` en `GET /api/v1/gyms` y
  `GET /api/v1/raids`. `radiusKm` solo acepta 10, 25, 40 o 55; coordenadas o radio
  inválidos se rechazan con 400.
- Filtrado por distancia con la fórmula de Haversine sobre las columnas `latitude` /
  `longitude` ya existentes (sin PostGIS ni cambios de infraestructura).
- Cuando el filtro de distancia está activo, los resultados se ordenan por cercanía
  (distancia ascendente) y cada gimnasio/raid incluye un campo `distanceKm` (1 decimal).
  Sin el filtro, la respuesta y el orden actuales no cambian.
- En raids, el filtrado se resuelve antes de paginar: gimnasios dentro del radio vía
  `GymDirectory` (mismo patrón que el filtro por ciudad) y paginación sobre ese
  subconjunto.
- Frontend: toggle "Cerca de mí" en los listados de gimnasios y raids que solicita
  permiso de geolocalización (`navigator.geolocation`), selector de radio 10/25/40/55 km
  y visualización de la distancia en las tarjetas. El filtro de cercanía y el selector de
  ciudad son excluyentes en la UI.
- Si el permiso de geolocalización es denegado o la geolocalización no está disponible
  (contexto no seguro), el toggle se deshabilita con un aviso y el resto del flujo
  (filtro por ciudad, búsqueda) sigue funcionando igual.
- Los eventos SSE de raids nuevas se filtran en el cliente por la distancia activa, de
  la misma forma que ya se filtra por ciudad (el payload de raid ya trae las
  coordenadas del gimnasio).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `gym-service`: nuevo filtrado opcional por distancia (Haversine) en el listado de
  gimnasios, con orden por cercanía y campo `distanceKm` cuando el filtro está activo.
- `raid-service`: nuevo filtrado opcional por distancia en el listado de raids activas,
  resuelto sobre los gimnasios dentro del radio antes de paginar, con orden por cercanía
  y campo `distanceKm` cuando el filtro está activo.
- `frontend`: toggle "Cerca de mí" con geolocalización y selector de radio en los
  listados de gimnasios y raids, distancia visible en las tarjetas, exclusión mutua con
  el filtro por ciudad y filtrado de eventos SSE por distancia activa.

## Impact

- **Backend** (`gym`, `raid`): controllers (nuevos query params validados), servicios de
  lectura, puertos de salida (`GymRepository`, `GymDirectory`/`GymView` del feature
  raid) y adapters de persistencia con la consulta Haversine. Las respuestas
  `GymResponse` y `RaidResponse` agregan `distanceKm` opcional.
- **Frontend** (`features/gyms`, `features/raids`): stores de listado (nuevo estado de
  ubicación/radio), servicios HTTP (query params), tarjetas (distancia), toggle de
  geolocalización y manejo de permisos.
- **Base de datos**: sin cambios (las coordenadas de gimnasios ya existen; no se usa
  PostGIS).
- **Dependencias**: ninguna nueva.
- **Seguridad**: los endpoints siguen requiriendo autenticación de Keycloak; la
  geolocalización es opcional y no se persiste en el servidor.