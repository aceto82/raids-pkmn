# Tasks

## 1. Backend — catálogo de ciudades (feature `gym`)

- [x] 1.1 Añadir `findCities()` al puerto `GymRepository` y su query
  `SELECT DISTINCT city … ORDER BY city ASC` en `GymJpaRepository`, implementada en
  `GymRepositoryAdapter`; verificar con un test del adapter que devuelve ciudades
  distintas y ordenadas
- [x] 1.2 Exponer `GymReadService.listCities()` y el handler
  `GET /api/v1/gyms/cities` en `GymController` devolviendo un arreglo de strings;
  verificar con un test web que responde 200 con la lista ordenada, 401 sin
  autenticación y que la ruta no colisiona con `GET /gyms/{id}`
- [x] 1.3 Ejecutar la suite de tests del backend y verificar que todo queda en verde
  (`./mvnw test` o el comando habitual del proyecto)

## 2. Backend — filtrar raids por ciudad (feature `raid`)

- [x] 2.1 Añadir `findIdsByCity(city)` a `GymDirectory` y su implementación en
  `GymDirectoryAdapter` delegando en `GymReadService`/`GymRepository` (query por
  ciudad sobre `gym`); verificar con un test que devuelve los ids de esa ciudad y una
  lista vacía para una ciudad sin gimnasios
- [x] 2.2 Añadir `findByRaidTimeAfterAndGymIdIn` (filtrado por `raidTime` y
  `gymId IN`, paginado y ordenado igual que `findByRaidTimeAfter`) al puerto
  `RaidRepository`, su implementación en `RaidRepositoryAdapter` y la query en
  `RaidJpaRepository`; verificar con un test de servicio que la paginación se aplica
  sobre el subconjunto filtrado y que una ciudad sin gyms produce página vacía sin
  consultar raids
- [x] 2.3 Aceptar `city` opcional en `RaidController.listActive` y propagarlo por
  `RaidReadService.listActive`; verificar con un test web que `?city=` restringe el
  listado, que sin `city` el comportamiento no cambia y que sigue exigiendo
  autenticación
- [x] 2.4 Ejecutar la suite de tests del backend y verificar que todo queda en verde

## 3. Frontend — selector de ciudad en gimnasios

- [x] 3.1 Añadir `listCitiesRequest()` en `GymsService` y extender
  `GymsComponent` con un `mat-select` de ciudad cableado al estado de consulta
  (combinable con `search`, reinicia a la página 0); verificar con un test del
  componente que al elegir ciudad se consulta con `city` y `page=0`
- [x] 3.2 Mostrar un aviso de error cuando la carga de ciudades falla, en lugar de un
  selector vacío; verificar con un test del componente que el error se informa
- [x] 3.3 Ejecutar `pnpm format`, `pnpm lint` y los tests del frontend en
  `frontend/` y verificar que quedan en verde

## 4. Frontend — selector de ciudad en raids

- [x] 4.1 Añadir el descriptor de ciudades y el parámetro `city?` en
  `RaidsService.listRaidsRequest`, y un `mat-select` de ciudad en `RaidsComponent`
  que reinicie a la página 0 al cambiar; verificar con un test del componente que se
  consulta con `city` y `page=0`
- [x] 4.2 Asegurar que los eventos SSE no insertan en la lista visible raids cuya
  `gym.city` no coincida con el filtro activo, y que sí actualizan las que sí
  coinciden; verificar con un test del componente/store para ambos casos
- [x] 4.3 Ejecutar `pnpm format`, `pnpm lint` y los tests del frontend en
  `frontend/` y verificar que quedan en verde

## 5. Integración

- [x] 5.1 Verificar de punta a punta con una sesión autenticada de Keycloak (pedir al
  usuario las credenciales; no usar credenciales asumidas ni registrarlas): abrir
  ambas pantallas, filtrar por ciudad, combinar con búsqueda en gimnasios y comprobar
  que los metadatos de paginación reflejan el subconjunto filtrado
- [x] 5.2 Ejecutar `openspec validate add-city-catalog-and-filters` y verificar que el
  change valida sin errores

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
- Verificar el resultado archivado.
