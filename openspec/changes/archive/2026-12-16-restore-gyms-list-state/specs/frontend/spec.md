# Spec Delta

## ADDED Requirements

### Requirement: Conservación del estado del listado de gimnasios entre navegaciones
El sistema SHALL conservar el estado de la última vista del listado de gimnasios cuando el usuario navega al formulario de la raid y vuelve: el texto del filtro de búsqueda, la página actual, la lista de gimnasios de esa página, el total de páginas y la posición de scroll. Al volver al listado, el sistema SHALL restaurar ese estado sin volver a solicitar la lista de gimnasios al servidor.

#### Scenario: Restaurar filtro y paginación al volver
- **WHEN** un usuario busca un término, navega a una página distinta de la 0, selecciona un gimnasio y vuelve al listado desde el formulario
- **THEN** el listado muestra el mismo término de búsqueda, la misma página activa, la misma lista de gimnasios y el mismo total de páginas que tenía antes de navegar, sin una nueva petición de listado al servidor

#### Scenario: Restaurar la posición de scroll suavemente
- **WHEN** el usuario vuelve al listado habiendo desplazado el scroll antes de navegar al formulario
- **THEN** el sistema desplaza la vista a la posición de scroll guardada de forma suave (scroll animado), no instantánea

#### Scenario: Primera visita sin estado guardado
- **WHEN** un usuario abre el listado por primera vez en la sesión, sin haber navegado antes al formulario
- **THEN** el sistema carga la primera página normalmente desde el servidor

### Requirement: Actualización del estado conservado al filtrar o paginar
El sistema SHALL actualizar el estado conservado del listado cuando el usuario cambia el término de búsqueda o navega a otra página: el cambio de búsqueda SHALL resetear a la página 0 y SHALL reemplazar el estado conservado con los resultados frescos del servidor; el cambio de página SHALL reemplazar el estado conservado con la lista y el total de páginas frescos del servidor.

#### Scenario: Nueva búsqueda reemplaza el estado conservado
- **WHEN** un usuario vuelve al listado con estado conservado y escribe un nuevo término de búsqueda
- **THEN** la app vuelve a la página 0, consulta al servidor con el nuevo término y reemplaza el estado conservado (filtro, página, lista y total de páginas) con los resultados nuevos

#### Scenario: Cambio de página reemplaza la lista conservada
- **WHEN** un usuario vuelve al listado con estado conservado y pulsa un número de página distinto de la actual
- **THEN** la app consulta al servidor por esa página y reemplaza el estado conservado con la lista y el total de páginas de esa página