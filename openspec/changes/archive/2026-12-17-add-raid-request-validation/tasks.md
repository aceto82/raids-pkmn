# Tasks

## 1. Dependencia y modelo de petición

- [x] 1.1 Añadir `spring-boot-starter-validation` a `backend/pom.xml` (versión gestionada por el parent Boot 4.1.1); verificar con `mvn -q compile` sin errores de resolución
- [x] 1.2 Anotar `RaidCreateRequest` con las restricciones del design (decisión 5): `@NotNull` en `gymId`, `nivelId`, `raidTime` y `gymColor`; `@NotBlank` + `@Size(max = 255)` en `bossName`; `@Size(max = 10)` en `gymColor`; `@Positive` en `bossId`; `@Size(max = 2)` en `bossTypes`; `@Min(1) @Max(6)` en `round`; `@Min(1) @Max(20)` en `initialConfirmed`; verificar con `mvn -q compile` y revisar que el javadoc del record sigue describiendo el contrato

## 2. Capa web y tests de validación

- [x] 2.1 Añadir `@Valid` al parámetro `@RequestBody` de `RaidController.create`; verificar con `mvn -q compile`
- [x] 2.2 Añadir en `RaidExceptionHandler` un handler de `MethodArgumentNotValidException` que devuelva 400 con `ErrorResponse(status, message)` usando el mensaje de la violación más relevante (design decisión 2); verificar que el handler compila y que un test manual del advice devuelve el cuerpo `{status: 400, message: ...}`
- [x] 2.3 Crear tests `@WebMvcTest(RaidController)` con `RaidService` mockeado que cubran los escenarios del spec delta (cuerpos con campo obligatorio ausente, `round` fuera de 1–6, `initialConfirmed` fuera de 1–20, `bossId` no positivo, `bossName` > 255, `gymColor` nulo o > 10, más de 2 tipos de jefe): cada caso espera 400 con `ErrorResponse` y que el servicio no llegue a invocarse; verificar con `mvn test` en verde
- [x] 2.4 Documentar en el README la respuesta 400 por cuerpo inválido en la sección de la API de raids; verificar que la documentación coincide con el comportamiento del handler (misma forma `ErrorResponse`)

## 3. Verificación de integración

- [x] 3.1 Ejecutar la suite completa del backend (`mvn test`) con el stack de desarrollo levantado: las pruebas existentes (que usan el PostgreSQL de desarrollo) y las nuevas pasan juntas; verificar salida en verde sin regresiones
- [x] 3.2 Comprobación manual contra el stack en ejecución (`dev.sh`): publicar un `POST /api/v1/raids` con un cuerpo inválido (p. ej. `round: 9`) y confirmar 400 con mensaje; pedir al usuario el usuario de pruebas de Keycloak con el que autenticarse (no usar credenciales escritas en el repo)

## Workflow follow-up

- Revisar el change implementado y archivarlo (`openspec archive`) cuando se cumplan los requisitos de revisión del proyecto, sincronizando los specs como en los cambios anteriores.
- Verificar el resultado archivado (specs actualizados en `openspec/specs/raid-service/`).