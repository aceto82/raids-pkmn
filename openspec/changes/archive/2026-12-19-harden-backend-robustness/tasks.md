# Tasks

## 1. Manejo de errores (puntos 6 y 7 del informe)

- [x] 1.1 Mover el javadoc huérfano (`GlobalExceptionHandler.java:97-98`) a
  `handleInvalidRaidRequest` y actualizar el javadoc de la clase para reflejar los
  handlers 403/500 que se añaden en 1.2/1.3. Verificación: el comentario de
  "Validaciones de negocio de raids" queda sobre `handleInvalidRaidRequest` y no hay
  javadocs apilados en el archivo.
- [x] 1.2 Añadir `@ExceptionHandler(AccessDeniedException.class)` → 403 con
  `ErrorResponse` y el mensaje real de la excepción. Verificación: el test de
  `RaidControllerTest` de eliminación por no-creador pasa y además afirma la shape del
  body (`$.status == 403`, `$.message` descriptivo) con `jsonPath`.
- [x] 1.3 Añadir `@ExceptionHandler(Exception.class)` → 500 con `ErrorResponse` de
  mensaje genérico + `log.error` de la excepción real, con guarda que preserva el
  status de las excepciones de framework que implementan
  `org.springframework.web.ErrorResponse` (404/405/400… en vez de 500). Verificación:
  test que fuerza una excepción inesperada en un endpoint y afirma 500 + shape +
  mensaje genérico (sin detalles internos), y test de regresión de que una ruta
  inexistente sigue respondiendo 404 (no 500).

## 2. Actuator (punto 4 del informe)

- [x] 2.1 Añadir la dependencia `spring-boot-starter-actuator` a `backend/pom.xml` y
  la sección `management` a `application.yml` (`exposure.include: health`,
  `health.show-details: never`, `health.probes.enabled: true`). Verificación:
  `mvn -q compile` pasa y la aplicación arranca con `/actuator/health` mapeado.
- [x] 2.2 Permitir `/actuator/health` y `/actuator/health/**` sin sesión en
  `KeycloakSecurityConfig` (matcher `PathPatternRequestMatcher` + `permitAll` antes
  de `anyRequest().authenticated()`). Verificación: test de integración con
  MockMvc sin sesión — `GET /actuator/health` responde 200 `{"status":"UP"}` sin
  detalles de componentes, y `GET /actuator/metrics` sin sesión NO responde 200 con
  datos operativos.

## 3. Virtual threads (punto 5 del informe)

- [x] 3.1 Habilitar `spring.threads.virtual.enabled: true` en `application.yml` y
  cambiar el thread de refresco del catálogo en `PokemonDataLoader` de `new Thread` a
  `Thread.ofVirtual()` (conservando nombre descriptivo y single-flight). Verificación:
  la suite completa pasa y el arranque de la aplicación muestra el refresco del
  catálogo ejecutándose (log existente) sin errores.

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa (`mvn test` en `backend/`, Testcontainers + H2)
  y verificar que queda en verde con 0 fallos. Smoke manual: arrancar la aplicación y
  comprobar con curl que `GET /actuator/health` sin sesión responde 200 y
  `GET /api/v1/raids` sin sesión responde 401 (no 302 al login).