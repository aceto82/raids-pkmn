# Proposal

## Why

La búsqueda de texto de gimnasios (`search`) interpola el término del usuario
directamente en un patrón `LIKE` (`"%" + search + "%"`) sin escapar los
caracteres especiales `%`, `_` y `\`. Una búsqueda `%` devuelve todos los
gimnasios del filtro y `_` actúa como comodín de un carácter, en vez de
buscar esos caracteres literalmente. Es un bug de corrección (hallazgo 3 del
informe `revisiones/2026-12-23-informe-revision-backend.md`): no hay
inyección SQL porque las consultas son parametrizadas, pero el resultado de
la búsqueda es incorrecto y predecible de explotar como abuso menor.

## What Changes

- La búsqueda de texto sobre nombre y dirección de gimnasios tratará `%`,
  `_` y `\` como caracteres literales en ambas rutas: el listado general
  (`Specification` Criteria) y el filtrado por cercanía (consulta JPQL
  `searchNearbyWithSearch`).
- No cambia el contrato de la API: mismos parámetros, misma paginación y
  misma insensibilidad a mayúsculas. Solo se corrige la semántica de los
  caracteres especiales.
- Se añaden tests unitarios del patrón generado y escenarios de integración
  que fijan el comportamiento literal.

## Capabilities

### New Capabilities

<!-- Ninguna: se corrige el comportamiento de una capacidad existente. -->

### Modified Capabilities

- `gym-service`: la búsqueda de texto (`search`) SHALL tratar `%`, `_` y `\`
  como caracteres literales en el listado general y en el filtrado por
  cercanía.

## Impact

- Código afectado:
  - `backend/src/main/java/com/raids/pkmn/gym/adapter/out/persistence/GymRepositoryAdapter.java`
    (construcción del patrón en `searchNearby` y en el `Specification`).
  - `backend/src/main/java/com/raids/pkmn/gym/adapter/out/persistence/GymJpaRepository.java`
    (cláusula `ESCAPE` en `searchNearbyWithSearch`).
- Tests afectados: `GymRepositoryAdapterTest` y `GymControllerTest`.
- Sin cambios en frontend, migraciones, dependencias ni configuración.
