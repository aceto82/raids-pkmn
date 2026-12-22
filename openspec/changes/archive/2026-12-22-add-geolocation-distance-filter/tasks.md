# Tasks

## 1. Backend — filtro por distancia en gyms

- [x] 1.1 Agregar la consulta Haversine al repositorio de gyms: nuevo método en `GymRepository` (puerto del feature gym) y `GymJpaRepository`/`GymRepositoryAdapter` que filtre por `<= radiusKm` y ordene por distancia ascendente (JPQL con la expresión Haversine sobre `latitude`/`longitude`, combinable con búsqueda de texto). Verificación: tests del adapter/puerto que cubran filtrado, orden y combinación con búsqueda.
- [x] 1.2 Exponer la búsqueda por distancia en `GymReadService` con una función pura de distancia (Haversine en Java, 1 decimal) para el campo `distanceKm`. Verificación: tests unitarios de la función de distancia (casos conocidos, redondeo) y del caso de uso.
- [x] 1.3 Agregar `distanceKm` nullable a `GymResponse` y mapearlo en `GymResponseAssembler` solo cuando el filtro está activo. Verificación: test de ensambler/JSON que confirme ausencia del campo sin filtro y presencia con filtro.
- [x] 1.4 Agregar `lat`, `lng` y `radiusKm` a `GET /api/v1/gyms` con validación en el borde: all-or-nothing, `radiusKm` ∈ {10, 25, 40, 55}, `lat` ∈ [-90, 90], `lng` ∈ [-180, 180]; violaciones → 400 con mensaje descriptivo. Verificación: tests web (MockMvc) de los casos válidos, 400 por radio inválido, coordenadas fuera de rango y parámetros incompletos.

## 2. Backend — filtro por distancia en raids

- [x] 2.1 Agregar `findIdsWithinRadius(lat, lng, radiusKm)` al puerto `GymDirectory` del feature raid e implementarlo en `GymDirectoryAdapter` delegando en el feature gym (reutilizando la consulta del 1.1 en variante ids-only). Verificación: tests del adapter que cubran ids dentro/fuera del radio.
- [x] 2.2 Ampliar `RaidReadService.listActive` para el filtro por distancia: resolver ids de gimnasios dentro del radio antes de paginar (patrón del filtro por ciudad), ordenar por distancia ascendente y calcular `distanceKm` por raid desde los `GymView` ya resueltos de la página. Verificación: tests del servicio (subconjunto filtrado, metadatos del subconjunto, orden por cercanía, radio sin raids → página vacía).
- [x] 2.3 Agregar `distanceKm` nullable a `RaidResponse`/`RaidDetailView` y mapearlo en `RaidResponseAssembler` solo con el filtro activo. Verificación: test de ensambler/JSON.
- [x] 2.4 Agregar `lat`, `lng` y `radiusKm` a `GET /api/v1/raids` con la misma validación del 1.4 (all-or-nothing, lista blanca de radios, rango de coordenadas → 400). Verificación: tests web (MockMvc) de los casos válidos y de error.

## 3. Frontend — geolocalización compartida

- [x] 3.1 Crear el servicio de geolocalización (`GeolocationService`) que envuelva `navigator.geolocation.getCurrentPosition` y exponga el estado del permiso (idle/granted/denied/unavailable). Verificación: spec del servicio con permiso concedido, denegado y API no disponible.
- [x] 3.2 Crear el store `@ngrx/signals` de ubicación (posición actual, `radiusKm` con default 40, estado de permiso). Verificación: spec del store (cambio de radio resetea paginación, transiciones de estado de permiso).
- [x] 3.3 Crear la utilidad de distancia Haversine en TypeScript (1 decimal) reutilizable por stores y tarjetas. Verificación: spec con casos conocidos y redondeo.

## 4. Frontend — listado de gimnasios

- [x] 4.1 Conectar el filtro de cercanía en `GymsListStore` y `GymsService`: estado activo/radio, parámetros `lat`/`lng`/`radiusKm` en la petición, reset de paginación al cambiar filtro o radio. Verificación: specs del store y del servicio.
- [x] 4.2 Agregar a la plantilla el control "Cerca de mí" con selector de radio (10/25/40/55), deshabilitar el selector de ciudad con el filtro activo, mostrar aviso cuando el permiso esté denegado/no disponible, y mostrar `distanceKm` en `gym-card` solo con el filtro activo. Verificación: specs del componente (toggle, permiso denegado, exclusión con ciudad, distancia visible/ausente).

## 5. Frontend — listado de raids

- [x] 5.1 Conectar el filtro de cercanía en `RaidListStore` y `RaidsService`: parámetros `lat`/`lng`/`radiusKm`, reset de paginación y exclusión mutua con el filtro por ciudad. Verificación: specs del store y del servicio.
- [x] 5.2 Filtrar en el cliente los eventos SSE de raids nuevas por la distancia activa (descartar raids cuyo gimnasio supere el radio, reutilizando la utilidad del 3.3). Verificación: spec de `RaidListStore`/componente con raid dentro y fuera del radio.
- [x] 5.3 Agregar el control "Cerca de mí" con selector de radio a la pantalla de raids, deshabilitar el selector de ciudad con el filtro activo, mostrar aviso de permiso denegado/no disponible, y mostrar `distanceKm` en `raid-card` solo con el filtro activo. Verificación: specs del componente.

## 6. Verificación integral

- [x] 6.1 Ejecutar la suite completa del backend (`./mvnw test` en `backend/`) y verificar que queda en verde.
- [x] 6.2 Ejecutar `pnpm format`, `pnpm lint` y `pnpm test` en `frontend/` y verificar que todo queda en verde.
- [x] 6.3 Verificación manual E2E: levantar el stack, pedir al usuario el usuario de pruebas de Keycloak con el que autenticarse, activar "Cerca de mí" en ambos listados, cambiar radios y confirmar filtrado, orden por cercanía, distancia en tarjetas y que el flujo por ciudad sigue funcionando.