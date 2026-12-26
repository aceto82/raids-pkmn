# Spec Delta

## ADDED Requirements

### Requirement: Rechazar size cero en el listado de raids activas

El sistema SHALL rechazar con HTTP 400 y un mensaje de error descriptivo toda consulta al listado de raids activas con `size=0`, sin procesar la petición ni devolver metadatos de paginación inconsistentes.

#### Scenario: size cero rechazado
- **WHEN** un usuario autenticado consulta el listado de raids activas con `size=0`
- **THEN** la respuesta es HTTP 400 con un mensaje de error descriptivo y la petición no se procesa
