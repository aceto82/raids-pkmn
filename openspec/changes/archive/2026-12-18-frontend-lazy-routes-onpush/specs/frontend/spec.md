# Spec Delta

## ADDED Requirements

### Requirement: Redirección de rutas desconocidas
La aplicación SHALL redirigir cualquier URL que no corresponda a una ruta registrada a la página de inicio, en lugar de mostrar una página en blanco sin contenido ni mensaje.

#### Scenario: URL inválida navega al inicio
- **WHEN** el usuario navega a una URL que no coincide con ninguna ruta registrada (por ejemplo `/ruta-inexistente`)
- **THEN** la aplicación lo redirige a la página de inicio y muestra el listado de gimnasios

#### Scenario: Ruta raíz sin cambios
- **WHEN** el usuario navega a la ruta raíz
- **THEN** la aplicación muestra el listado de gimnasios, igual que antes de la redirección de rutas desconocidas