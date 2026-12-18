# Spec Delta

## ADDED Requirements

### Requirement: Limpieza al destruir del estado async del listado de gimnasios

El sistema SHALL cancelar las búsquedas y peticiones pendientes del listado de gimnasios cuando el usuario abandona la pantalla antes de que se resuelvan, sin realizar peticiones huérfanas ni actualizar el estado después de la destrucción del componente.

#### Scenario: Navegación durante una búsqueda debounced pendiente

- **WHEN** el usuario escribe un término de búsqueda en el listado de gimnasios y navega a otra pantalla antes de que expire el debounce
- **THEN** el sistema no dispara la petición de búsqueda pendiente ni actualiza ningún estado tras la destrucción del componente

#### Scenario: Respuesta en vuelo al abandonar el listado

- **WHEN** el usuario navega a otra pantalla mientras una petición del listado de gimnasios está en vuelo
- **THEN** el sistema descarta la respuesta sin actualizar la lista ni los estados de carga o error después de la destrucción del componente