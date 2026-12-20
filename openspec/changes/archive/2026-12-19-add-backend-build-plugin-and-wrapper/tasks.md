# Tasks

## 1. Plugins de build en `pom.xml`

- [x] 1.1 Declarar `spring-boot-maven-plugin` en una nueva sección `<build><plugins>` de `backend/pom.xml` (versión y repackage gestionados por el parent); verificar con `mvn package` que se genera un fat jar repackaged (manifiesto con `Main-Class` de Spring Boot y contenido `BOOT-INF/` en `target/`).
- [x] 1.2 Añadir `jacoco-maven-plugin` con `prepare-agent` (fase `initialize`) y `report` (fase `test`, para que `mvn test`-alone genere el reporte); verificar que `mvn test` produce `backend/target/site/jacoco/index.html` con datos de cobertura.

## 2. Wrapper Maven y documentación

- [x] 2.1 Generar el wrapper con `mvn wrapper:wrapper` en `backend/`; verificar que `./mvnw -v` imprime la versión de Maven y que `dev.sh` detecta `backend/mvnw` (lógica existente, sin tocar el script).
- [x] 2.2 Actualizar `README.md`: quitar «no hay wrapper `mvnw`» de requisitos previos (línea 84) y documentar `./mvnw` para ejecutar en local (`./mvnw spring-boot:run`) y empaquetar (`./mvnw package`); verificar que el README no queda con notas obsoletas sobre el wrapper.

## 3. Verificación de integración

- [x] 3.1 Ejecutar la suite completa a través del wrapper (`./mvnw test` en `backend/`) y verificar que queda en verde (156 tests) y que el reporte JaCoCo se genera en la misma ejecución.

## Workflow follow-up

- Tras revisar el change, actualizar `revisiones/2026-12-18-informe-revision.md` marcando los puntos 2 y 25 como cerrados (o archivar el change y dejar constar en la nota posterior del informe).
- Follow-up opcional fuera de este change: CI usando `./mvnw` (requiere delta de `backend-testing`, que nombra `mvn test`) y separación failsafe si la suite crece.
- Archivar el change cuando la revisión del proyecto lo requiera.