# Spec Delta

## MODIFIED Requirements

### Requirement: Listar y buscar gimnasios
El sistema SHALL mostrar una página inicial que liste los gimnasios obtenidos del backend en una cuadrícula responsiva paginada en servidor con 8 registros por página, permitiendo buscarlos por nombre o dirección contra todo el catálogo (búsqueda en servidor) y mantener el filtrado por ciudad disponible en la API. Cada tarjeta de gimnasio SHALL mostrar un acento visual discreto del color del equipo del gimnasio.

#### Scenario: Listar gimnasios
- **WHEN** un usuario autenticado abre la página inicial
- **THEN** la app muestra los gimnasios de la primera página (nombre, dirección, ciudad y coordenadas) en una cuadrícula de una columna en pantallas estrechas y de dos columnas en pantallas anchas

#### Scenario: Buscar gimnasio por nombre
- **WHEN** un usuario escribe un término en el campo de búsqueda
- **THEN** la app muestra los gimnasios de todo el catálogo cuyo nombre o dirección contiene ese término, sin distinguir mayúsculas de minúsculas

#### Scenario: Búsqueda reinicia la paginación
- **WHEN** un usuario escribe un término de búsqueda estando en una página distinta de la 0
- **THEN** la app vuelve a la página 0 de los resultados de búsqueda

#### Scenario: Sin coincidencias
- **WHEN** un usuario escribe un término que no coincide con ningún gimnasio
- **THEN** la app muestra un mensaje de "no hay resultados" con un icono y una presentación visual cuidada

#### Scenario: Acento de color del equipo
- **WHEN** la página inicial muestra las tarjetas de gimnasio
- **THEN** cada tarjeta muestra un indicador visual discreto (punto o borde de acento) con el color de acento del tema, ya que el modelo de gimnasio no expone el color del equipo

## ADDED Requirements

### Requirement: Paginación de la lista de gimnasios
El sistema SHALL cargar la lista de gimnasios paginada en servidor con 8 registros por página y mostrar un paginador según el diseño de referencia: ventana de hasta 5 números de página, página activa resaltada como cuadrado relleno, raya separadora, total de páginas y chevron anterior/siguiente deshabilitados en los extremos. El paginador SHALL ocultarse cuando haya una sola página.

#### Scenario: Ocho registros por defecto
- **WHEN** el usuario abre la página inicial
- **THEN** la app solicita 8 gimnasios por página y el paginador muestra el total de páginas disponible

#### Scenario: Navegar por número de página
- **WHEN** el usuario pulsa un número de página del paginador
- **THEN** la lista muestra los gimnasios de esa página y el número activo queda resaltado

#### Scenario: Chevron anterior y siguiente
- **WHEN** el usuario pulsa el chevron siguiente
- **THEN** la app avanza a la página siguiente; el chevron anterior/siguiente se deshabilita en la primera/última página

#### Scenario: Paginador oculto con una sola página
- **WHEN** el resultado de la búsqueda tiene una sola página o ninguna
- **THEN** la app no muestra el paginador