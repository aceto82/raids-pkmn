# Proposal

## Why

El backend usa Spring Boot 4.0.0, que ya recibió sus últimas correcciones en la rama 4.0.x. Spring Boot 4.1.1 es la versión estable actual (junio / agosto 2026) e incluye mejoras de rendimiento, actualizaciones de seguridad y soporte de configuración Jackson actualizado. Actualizar ahora mantiene el proyecto sobre una línea mantenida antes de que se acumule deuda de migración.

## What Changes

- Actualiza el parent de Maven `spring-boot-starter-parent` de `4.0.0` a `4.1.1` en `backend/pom.xml`.
- Permite las actualizaciones de dependencias gestionadas por el BOM (Spring Framework 7.1.x, Jackson 3.x, Tomcat, etc.) sin cambiar las dependencias declaradas.
- Corrige cualquier uso de API deprecada eliminada en 4.1 (las deprecaciones de 4.0 fueron removidas en 4.1) si el compilador o los tests lo señalan.
- Sin cambios de comportamiento observable en la API REST de gimnasios.

## Capabilities

### New Capabilities

<!-- None -->

### Modified Capabilities

<!-- None — la actualización no altera el comportamiento especificado de `gym-service` -->

## Impact

- Backend: solo `backend/pom.xml` (versión del parent) y, si la compilación lo requiere, ajustes menores en código fuente o `application.properties`.
- Frontend: sin cambios (no consume el número de versión de Spring Boot).
- Sin cambios de breaking en la API REST: los endpoints, responses y códigos de error se mantienen idénticos.
- Sin nuevas dependencias externas: el BOM de Spring Boot gestiona las versiones ya usadas.
