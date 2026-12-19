# Tasks

## 1. Capa de servicio

- [x] 1.1 Crear `com.raids.pkmn.gym.service.GymService` como una clase `@Service` concreta con un único constructor que inyecta `GymRepository`, exponiendo `Page<GymInfoRecord> search(String city, Integer level, int page, int size)` que construye `PageRequest.of(page, size)` y despacha las 4 combinaciones de filtros al repositorio — verificar que compila con `mvn -q clean compile`
- [x] 1.2 Añadir `GymInfoRecord getGym(Long id)` a `GymService` devolviendo `repository.findById(id).orElseThrow(() -> new GymNotFoundException(id))` — el servicio lanza la excepción de dominio; el mapeo HTTP se queda en `GymExceptionHandler`

## 2. Refactor del controlador

- [x] 2.1 Convertir `GymController` de record a una `final class` con `private final GymService gymService` y un único constructor inyectado por Spring, manteniendo `@RestController`/`@RequestMapping("/api/v1/gyms")` y `DEFAULT_PAGE_SIZE` — verificar la compilación
- [x] 2.2 Reducir los endpoints a delegación: `listGyms` parsea los params y llama a `gymService.search(...)`, luego `GymPageResponse.from(...)`; `getGym` llama a `gymService.getGym(id)` luego `GymResponse.from(...)` — verificar que no queda ningún import de `GymRepository` en el controlador (`grep GymRepository backend/src/main/java/com/raids/pkmn/gym/web/GymController.java` no encuentra nada)

## 3. Tests

- [x] 3.1 Crear `GymServiceTest` (unit, `GymRepository` mockeado con Mockito) cubriendo: sin filtros → `findAll`, solo ciudad → `findAllByCity`, solo nivel → `findAllByRaidLevel`, ambos → `findAllByCityAndLevel`, `getGym` encontrado → devuelve el record, `getGym` ausente → lanza `GymNotFoundException` — verificar con `mvn test -Dtest=GymServiceTest`
- [x] 3.2 Ejecutar `mvn clean test` — todos los tests existentes (17 + los nuevos tests de servicio) deben pasar con cero fallos y cero cambios en `GymControllerIntegrationTest`, `GymRepositoryImplTest`, `GymDataLoaderTest`

## 4. Verificación en runtime

- [x] 4.1 Arrancar la app y verificar un comportamiento de API idéntico byte a byte: `GET /api/v1/gyms` → 200 con 6 items, `?city=Madrid&level=5` → 1 item, `?city=Tokyo&level=3` → 1 item, `/1` → 200 detalle, `/999` → 404 JSON — luego detener la app