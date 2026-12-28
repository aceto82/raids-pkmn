# Spec Delta

## ADDED Requirements

### Requirement: Iconos de marcador de Leaflet autohospedados

Las imágenes de los marcadores de los mapas Leaflet SHALL servirse desde el propio despliegue de la aplicación, sin depender de CDN externos en runtime. Los marcadores SHALL conservar su apariencia actual (pin estándar con sombra).

#### Scenario: Marcadores sin acceso a dominios externos

- **WHEN** la aplicación muestra un mapa con marcadores en un entorno sin acceso a dominios externos
- **THEN** los marcadores se renderizan correctamente desde las imágenes servidas por el propio despliegue

#### Scenario: Sin peticiones a CDN para los marcadores

- **WHEN** se carga cualquier mapa de la aplicación
- **THEN** no se realiza ninguna petición a dominios de terceros para las imágenes de los marcadores
