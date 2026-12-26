# Spec Delta

## ADDED Requirements

### Requirement: Liberar el mapa al salir del formulario de gimnasio
El mapa interactivo del formulario de gimnasio SHALL liberar sus recursos al
dejarse de usar, y no SHALL inicializarse si la salida ocurre mientras el mapa
aún se está cargando.

#### Scenario: Salir del formulario con el mapa ya cargado
- **WHEN** el usuario cierra o navega fuera del formulario con el mapa ya inicializado
- **THEN** el mapa y sus listeners se liberan y no queda ningún mapa activo

#### Scenario: Salir del formulario mientras el mapa se carga
- **WHEN** el usuario cierra o navega fuera del formulario antes de que el mapa termine de cargarse
- **THEN** no se inicializa ningún mapa sobre el contenedor abandonado
