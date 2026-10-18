# Proposal

## Why

`GymController` (un record) concentra cuatro responsabilidades: parseo de parámetros HTTP, construcción de paginación, dispatch de consultas al repositorio y mapeo a DTOs. Esto viola SRP y hace que la lógica de uso no sea unit-testeable sin levantar el contexto web. Se refactoriza para separar la lógica de negocio en una clase de servicio, siguiendo principios SOLID.

## What Changes

- Convierte `GymController` de record a clase con responsable único: parsear params HTTP, delegar al service, mapear a DTOs.
- Añade `GymService` (`@Service`, clase concreta en `com.raids.pkmn.gym.service`) que posee la lógica de uso: construcción de `PageRequest`, dispatch de los filtros city/level al repositorio, y `findById` con `GymNotFoundException`.
- El service devuelve objetos de dominio (`Page<GymInfoRecord>`, `GymInfoRecord`); el mapeo a DTOs (`GymResponse`, `GymPageResponse` — siguen siendo records) permanece en la capa web.
- Añade `GymServiceTest` unitario (4 combinaciones de filtros + found/not-found).
- **Sin cambios de comportamiento observable**: misma API, mismas respuestas JSON, mismos códigos HTTP.

## Capabilities

### New Capabilities

<!-- None — refactor interno, sin cambio de comportamiento (skip_specs) -->

### Modified Capabilities

<!-- None — la spec `gym-service` no cambia -->

## Impact

- Backend: `GymController.java` (record → clase, delega al service), nuevo `GymService.java`, nuevo `GymServiceTest.java`. Sin cambios en `GymRepository`, `GymRepositoryImpl`, `GymDataLoader` ni DTOs.
- Tests de integración MockMvc existentes: intactos (ven HTTP idéntico).
- API REST: sin breaking changes.
