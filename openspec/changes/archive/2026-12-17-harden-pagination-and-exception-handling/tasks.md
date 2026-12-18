# Tasks

## 1. Excepciones de dominio de raid

- [x] 1.1 Crear en `com.raids.pkmn.raid.exception` las runtime exceptions `InvalidRaidScheduleException` (hora obligatoria y hora fuera de ventana; mensaje como parámetro), `UnknownGymException` y `UnknownNivelException` (design D4). Verificación: compila.

## 2. Paquete compartido `com.raids.pkmn.shared`

- [x] 2.1 Mover `ErrorResponse` de `com.raids.pkmn.gym.response` a `com.raids.pkmn.shared.response` sin cambiar el shape `{status, message}` (design D5); actualizar los imports de los handlers actuales y de los tests que lo referencien. Verificación: compila.
- [x] 2.2 Crear la constante `MAX_PAGE_SIZE = 100` en `com.raids.pkmn.shared.web` (design D6). Verificación: compila.
- [x] 2.3 Crear `GlobalExceptionHandler` en `com.raids.pkmn.shared.web` (design D3): 404 para `GymNotFoundException`, `PokemonNotFoundException` y `RaidNotFoundException`; 400 para `MethodArgumentNotValidException` (mensaje de la primera violación, como hoy), para `ConstraintViolationException` (design D2) y para las tres excepciones de dominio de raid en un único `@ExceptionHandler` (mensajes con `ex.getMessage()`). Sin handler genérico de `IllegalArgumentException` (design D7). Verificación: compila.

## 3. Controllers y servicio

- [x] 3.1 En `GymController`: `@Validated` en la clase, `@Min` en `page` y `size`, y clamp `Math.min(size, MAX_PAGE_SIZE)` antes de invocar al servicio (design D1). Verificación: compila.
- [x] 3.2 En `PokemonController`: los mismos cambios que 3.1. Verificación: compila.
- [x] 3.3 En `RaidService`, sustituir las 5 lanzamientos de `IllegalArgumentException` (referencia de gimnasio/nivel inexistente, hora obligatoria, hora fuera de ventana) por las excepciones de dominio, preservando los mensajes actuales. Verificación: compila.

## 4. Eliminar handlers antiguos

- [x] 4.1 Borrar `GymExceptionHandler`, `PokemonExceptionHandler` y `RaidExceptionHandler`; verificar con `grep` que no queda ninguna referencia (incluidos los javadoc que documentaban la dependencia implícita). Verificación: compila.

## 5. Tests y verificación

- [x] 5.1 Adaptar los tests existentes que dependan de los handlers antiguos o de la ubicación de `ErrorResponse` (`PokemonControllerTest`, `RaidControllerTest`, `RaidCreateRequestValidationTest` y los tests de gym que aplique).
- [x] 5.2 Añadir tests: 400 con mensaje descriptivo para `page`/`size` negativos en `/api/v1/gyms` y `/api/v1/pokemons`; clamp de `size=1000000` (máximo 100 elementos y metadatos con el tamaño efectivo); 400 con los mensajes actuales para raid con gimnasio/nivel inexistente, hora obligatoria ausente y hora fuera de ventana (vía `GlobalExceptionHandler`).
- [x] 5.3 Backend completo en verde: `mvn -B -ntp test`.
