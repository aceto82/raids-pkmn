# Design

## Context

El backend es una aplicación Spring Boot 4.0.0 (Java 21, Maven) con el paquete `com.raids.pkmn.gym` (API REST de gimnasios, datos en memoria desde `gyms.json`). Usa: `spring-boot-starter-webmvc`, `spring-data-commons` (Page/Pageable), Jackson 3 (`tools.jackson.*`) y starters de test con `@AutoConfigureMockMvc` (paquete Boot 4 `org.springframework.boot.webmvc.test.autoconfigure`). 17 tests pasan en 4.0.0. Ver proposal.md — Why.

## Goals / Non-Goals

**Goals:**
- Backend compilando y con todos los tests en verde sobre Spring Boot 4.1.1.
- API REST de gimnasios con comportamiento idéntico al actual.

**Non-Goals:**
- Cambios de funcionalidad o de la especificación `gym-service`.
- Actualizar el frontend o la versión de Java.
- Adoptar nuevas features de 4.1 (p. ej. gRPC, `InetAddressFilter`).

## Decisions

1. **Solo bump del parent POM** — La versión se controla únicamente en `spring-boot-starter-parent` (4.0.0 → 4.1.1); el BOM gestiona Spring Framework 7.1.x, Jackson 3.x y Tomcat. *Alternativa:* fijar versiones de dependencias individualmente — se descarta porque duplica el trabajo del BOM y complica upgrades futuros.

2. **Migrar por hallazgos, no proactivamente** — 4.1 elimina APIs que estaban deprecadas en 4.0 y actualiza propiedades Jackson. El código se mantendrá intacto hasta que `mvn clean test` señale deprecaciones/remociones; solo entonces se aplicará el ajuste mínimo (p. ej. renombrar una API). *Alternativa:* revisar todas las notas de migración y renombrar preventivamente — se descarta porque el código no usa ninguna API deprecada conocida y el enfoque por hallazgos mantiene el diff mínimo y verificable.

3. **La suite de tests existente es la verificación** — Los 17 tests (unit + integración MockMvc) capturan el contrato observable; no se añaden tests nuevos salvo que la migración exija cubrir un cambio.

## Risks / Trade-offs

[Risk] API usada removida en 4.1 → [Mitigación] La compilación y los tests fallan de forma visible; se corrige con el rename mínimo antes de merge.
[Trade-off] Dependencias gestionadas cambian de versión sin pin explícito → aceptable y deseable para un BOM de Boot; cualquier regresión se detecta con la suite completa.

## Migration Plan

Fase única: bump del parent + correcciones mínimas si las hay. Rollback: revert del commit de version bump (no hay cambios de datos ni de API).

## Open Questions

Ninguna.
