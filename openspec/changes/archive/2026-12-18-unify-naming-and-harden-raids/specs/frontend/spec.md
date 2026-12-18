# Spec Delta — frontend

## MODIFIED Requirements

### Requirement: Pantalla de raids convocadas
El sistema SHALL exponer una pantalla `/raids`, accesible desde la navegación principal, que liste las raids activas del backend con paginación en servidor (`page` y `size`) y un paginador. Cada raid SHALL mostrarse en una tarjeta con jefe (imagen, nombre, indicadores shiny/oscuro), nivel, gimnasio (nombre y dirección), hora y confirmados. Sin raids activas SHALL mostrarse un estado vacío. Los eventos del stream SSE SHALL seguir actualizando la lista visible sin recargar la pantalla.

#### Scenario: Ver raids activas
- **WHEN** un usuario autenticado abre la pantalla de raids
- **THEN** la app muestra una tarjeta por cada raid activa de la primera página con sus datos principales y un paginador si hay más de una página

#### Scenario: Navegar entre páginas de raids
- **WHEN** un usuario pulsa en la página siguiente del paginador de raids
- **THEN** la app consulta el backend con la nueva página y muestra sus raids activas

#### Scenario: Sin raids activas
- **WHEN** la pantalla de raids se abre y no hay raids activas
- **THEN** la app muestra un estado vacío con un mensaje indicando que no hay raids convocadas

#### Scenario: Navegación a raids
- **WHEN** un usuario navega por la aplicación
- **THEN** existe un enlace de navegación que lleva a la pantalla de raids