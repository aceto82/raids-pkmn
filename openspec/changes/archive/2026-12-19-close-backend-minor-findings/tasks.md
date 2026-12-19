# Tasks

## 1. Validar `gymColor` contra los valores permitidos (punto 8)

- [x] 1.1 Añadir `@Pattern(regexp = "blue|red|yellow|white")` a `gymColor` en `RaidCreateRequest`; verificar con `mvn test -Dtest=RaidCreateRequestValidationTest` que los casos existentes (nulo, >10 caracteres) siguen pasando.
- [x] 1.2 Ampliar `RaidCreateRequestValidationTest` (y `RaidControllerTest` si aplica) con casos de color inválido (`"morado"`, `"BLUE"`, cadena vacía): esperar 400 con mensaje de error y que la raid no se persiste; verificar que los nuevos tests pasan.

## 2. Simplificar la condición de `GymService.search` (punto 10)

- [x] 2.1 Reducir la condición a `if (hasSearch)` eliminando la cláusula muerta `(hasCity && search != null)`; verificar que `GymServiceTest` pasa sin cambios de comportamiento.
- [x] 2.2 Añadir a `GymServiceTest` el caso `search` en blanco + ciudad (debe filtrar solo por ciudad, sin usar la ruta de búsqueda); verificar que el test pasa y fija el comportamiento.

## 3. Índice compuesto en `raid(created_by, raid_time)` (punto 11)

- [x] 3.1 Crear la migración `V4__index_raid_created_by_time.sql` con `CREATE INDEX idx_raid_created_by_time ON raid (created_by, raid_time)`; verificar que Flyway la aplica al arrancar (tests de integración con Testcontainers / `mvn test`) y que la consulta `countByCreatedByAndRaidTimeAfter` sigue funcionando.

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa del backend (`mvn test`) y verificar que queda en verde.

## Workflow follow-up

- Tras revisar el change, actualizar `revisiones/2026-12-18-informe-revision.md` marcando los puntos 8, 10 y 11 como cerrados (y el 9 como resuelto por `decouple-raid-service`), o archivar el change y dejar constar en la nota posterior del informe.
- Archivar el change cuando la revisión del proyecto lo requiera.