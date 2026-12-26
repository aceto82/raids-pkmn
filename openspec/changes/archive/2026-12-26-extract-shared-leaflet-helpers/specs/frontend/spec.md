# Spec Delta

## ADDED Requirements

### Requirement: Liberar el mapa de cercanía al salir de la lista de gimnasios
El mapa de cercanía SHALL liberar sus recursos al destruirse y no SHALL
inicializarse si la destrucción ocurre mientras el mapa aún se está cargando.

#### Scenario: Desactivar el filtro de cercanía con el mapa ya cargado
- **WHEN** el usuario desactiva «Cerca de mí» con el mapa de cercanía ya inicializado
- **THEN** el mapa y sus marcadores se liberan y no queda ningún mapa activo

#### Scenario: Desactivar el filtro mientras el mapa de cercanía se carga
- **WHEN** el usuario desactiva «Cerca de mí» antes de que el mapa de cercanía termine de cargarse
- **THEN** no se inicializa ningún mapa sobre el contenedor abandonado
