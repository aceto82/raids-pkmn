# Tasks

## 1. DTOs del modelo

- [x] 1.1 Crear `Record GpsCoordinates(double latitude, double longitude)` en `com.raids.pkmn.gym.model` y verificar que compila — valida la estructura de record anidado
- [x] 1.2 Crear `record GymInfoRecord(Long id, String name, String address, String city, Integer raidLevel, GpsCoordinates coordinates)` y verificar la compilación — valida el modelo de dominio principal

## 2. Cargador de datos de gyms (JSON)

- [x] 2.1 Crear `src/main/resources/gyms.json` con al menos 3 entradas de gyms realistas (name, address, city, raidLevel, coordinates) y verificar que es JSON válido — se parsea con `jq . gyms.json`
- [x] 2.2 Crear la clase `GymDataLoader` que lee `gyms.json` del classpath usando `Resources/ResourceLoader` al arrancar, lo deserializa a `List<GymInfoRecord>` y devuelve la lista — verificar con un test unitario que con un recurso mock devuelve exactamente 3 items
- [x] 2.3 Registrar `GymDataLoader` como un `@Component` o `@Bean` de Spring para que se cargue automáticamente al arrancar — verificar que `ApplicationReadyEvent` se dispara sin errores

## 3. Repositorio de gyms (en memoria)

- [x] 3.1 Crear la interfaz `GymRepository` con los métodos: `findAll(Pageable pageable)`, `findAllByCity(String city, Pageable pageable)`, `findAllByRaidLevel(Integer level, Pageable pageable)`, `findAllByCityAndLevel(String city, Integer level, Pageable pageable)`, `findById(Long id)` — verificar que compila contra los tipos de retorno `Page<T>` de Spring Data
- [x] 3.2 Implementar `GymRepositoryImpl` respaldado por un `List<GymInfoRecord>` en memoria poblado por `GymDataLoader`, implementando todos los métodos del repositorio con Java Streams y filtrado — verificar que los tests unitarios cubren: todos los items, filtro por ciudad, filtro por nivel, filtros combinados, no encontrado por ID

## 4. Controlador de gyms (REST)

- [x] 4.1 Crear `GymController` con `@RequestMapping("/api/v1/gyms")` e implementar los endpoints GET `/` (lista con paginación + params opcionales city/level) y GET `/{id}` de detalle — verificar con Spring MVC `MockMvc` o `@SpringBootTest`
- [x] 4.2 Crear el manejo de errores de `GymController`: `@ExceptionHandler` o `@RestControllerAdvice` para devolver JSON HTTP 404 para gym no encontrado, y 400 para params de paginación inválidos — verificar el escenario 404 con `MockMvc`

## 5. DTOs de respuesta

- [x] 5.1 Crear `response GymResponse(GymInfoRecord)` mapeando record → JSON (todos los campos, sin wrapper anidado de GymInfoRecord) — verificar que la salida de serialización JSON coincide con la spec
- [x] 5.2 Crear `response GymPageResponse(Page<GymResponse>)` con estructura paginada: array content, totalPages, totalElements, pageNumber, pageSize — verificar que la forma del JSON coincide con el requisito de metadatos de paginación de la spec

## 6. Tests de integración

- [x] 6.1 Escribir un `@SpringBootTest` estilo `@DataJpaTest` para `GET /api/v1/gyms` sin filtros → verificar HTTP 200 con todos los items
- [x] 6.2 Escribir un `@SpringBootTest` para `GET /api/v1/gyms?city=Madrid` → verificar que solo se devuelven los items de la ciudad coincidente
- [x] 6.3 Escribir un `@SpringBootTest` para `GET /api/v1/gyms?level=5` → verificar que solo se devuelven los items de nivel 5
- [x] 6.4 Escribir un `@SpringBootTest` para `GET /api/v1/gyms?city=Tokyo&level=3` → verificar que se aplican ambos filtros
- [x] 6.5 Escribir un `@SpringBootTest` para `GET /api/v1/gyms/999` → verificar HTTP 404
- [x] 6.6 Escribir un `@SpringBootTest` para `GET /api/v1/gyms?page=1&size=10` → verificar que los metadatos de paginación son correctos

## 7. Validación y documentación

- [x] 7.1 Ejecutar `mvn clean test` y verificar que todos los tests pasan — revisar la salida de los tests para cero fallos
- [x] 7.2 Verificar que `GET /api/v1/gyms` responde con `200 OK` usando `curl localhost:8080/api/v1/gyms` — verificar que la salida de curl es JSON válido con los campos esperados
- [x] 7.3 Añadir un breve snippet de README en `backend/src/main/java/com/raids/pkmn/gym/README.md` documentando los endpoints de la API de Gym y las formas esperadas de request/response — verificar que el documento es autocontenido

## Seguimiento del workflow

- Archivar el change cuando se satisfagan los requisitos de revisión del proyecto.
- Verificar el resultado archivado en la spec principal.