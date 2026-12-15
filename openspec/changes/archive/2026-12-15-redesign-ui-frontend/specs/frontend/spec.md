# Spec Delta

## MODIFIED Requirements

### Requirement: Listar y buscar gimnasios
El sistema SHALL mostrar una página inicial que liste los gimnasios obtenidos del backend en una cuadrícula responsiva, permitiendo buscarlos por nombre o dirección. Cada tarjeta de gimnasio SHALL mostrar un acento visual discreto del color del equipo del gimnasio.

#### Scenario: Listar gimnasios
- **WHEN** un usuario autenticado abre la página inicial
- **THEN** la app muestra los gimnasios disponibles (nombre, dirección, ciudad y coordenadas) en una cuadrícula de una columna en pantallas estrechas y de dos columnas en pantallas anchas

#### Scenario: Buscar gimnasio por nombre
- **WHEN** un usuario escribe un término en el campo de búsqueda
- **THEN** la app muestra solo los gimnasios cuyo nombre o dirección contiene ese término, sin distinguir mayúsculas de minúsculas

#### Scenario: Sin coincidencias
- **WHEN** un usuario escribe un término que no coincide con ningún gimnasio
- **THEN** la app muestra un mensaje de "no hay resultados" con un icono y una presentación visual cuidada

#### Scenario: Acento de color del equipo
- **WHEN** la página inicial muestra las tarjetas de gimnasio
- **THEN** cada tarjeta muestra un indicador visual discreto (punto o borde de acento) con el color de acento del tema, ya que el modelo de gimnasio no expone el color del equipo

## ADDED Requirements

### Requirement: Retroalimentación visual interactiva en los gimnasios
El sistema SHALL dar retroalimentación visual al usuario cuando interactúa con las tarjetas de gimnasio: al pasar el mouse sobre una tarjeta y al hacer click en ella.

#### Scenario: Hover sobre una tarjeta de gimnasio
- **WHEN** el usuario pasa el mouse sobre una tarjeta de gimnasio
- **THEN** la tarjeta eleva su sombra y se desplaza ligeramente hacia arriba con una transición suave, indicando que es interactiva

#### Scenario: Click en una tarjeta de gimnasio
- **WHEN** el usuario hace click sobre una tarjeta de gimnasio
- **THEN** la tarjeta muestra un efecto de pulsación (ripple y/o reducción temporal de escala) antes de ejecutar la acción de seleccionar

#### Scenario: Sin retroalimentación en dispositivos táctiles
- **WHEN** el usuario usa la aplicación en un dispositivo sin mouse
- **THEN** la tarjeta sigue respondiendo al toque con el efecto de pulsación, sin efectos de hover bloqueantes