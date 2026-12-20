# Tasks

## 1. Actualización de versión

- [x] 1.1 Actualizar `backend/pom.xml`: cambiar la versión de `spring-boot-starter-parent` de `4.0.0` a `4.1.1` — verificar con `mvn help:evaluate -Dexpression=project.parent.version -q -DforceStdout` que la salida es `4.1.1`
- [x] 1.2 Verificar que el BOM resuelve todas las dependencias declaradas (webmvc, spring-data-commons, test starters) sin conflictos de versión — ejecutar `mvn -q dependency:resolve` y confirmar cero errores

## 2. Compilar y migrar según lo encontrado

- [x] 2.1 Ejecutar `mvn clean compile` en 4.1.1 — si la compilación falla por APIs deprecadas en 4.0 y eliminadas en 4.1, aplicar el rename/fix mínimo en `backend/src/main/java` y recompilar; si compila limpio, no se necesitan cambios de código
- [x] 2.2 Ejecutar `mvn clean test` — los 17 tests existentes deben pasar con cero fallos; si un test falla por un cambio de comportamiento o API de 4.1 (p. ej. config de Jackson, MockMvc), aplicar el fix mínimo en el código de test o principal y re-ejecutar

## 3. Verificación en runtime

- [x] 3.1 Arrancar la app (`mvn spring-boot:run`) y verificar que la API de Gym se comporta de forma idéntica: `GET /api/v1/gyms` → 200 con 6 items + metadatos de paginación, `GET /api/v1/gyms?city=Madrid&level=5` → filtrado, `GET /api/v1/gyms/1` → 200 detalle, `GET /api/v1/gyms/999` → 404 JSON — luego detener la app

## 4. Revisión de documentación

- [x] 4.1 Hacer grep en la documentación del proyecto (`README.md`, `backend/src/main/java/com/raids/pkmn/gym/README.md`, `AGENTS.md`) buscando una versión de Spring Boot hardcodeada — actualizar solo si se menciona una; si no, sin cambios