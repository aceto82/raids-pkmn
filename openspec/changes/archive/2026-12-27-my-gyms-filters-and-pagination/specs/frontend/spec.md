# Spec Delta

## MODIFIED Requirements

### Requirement: Mis gimnasios con estado
El frontend SHALL mostrar los gimnasios creados por el usuario autenticado indicando su estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`). La vista SHALL filtrar por un término de búsqueda sobre nombre o dirección y por ciudad, y SHALL paginar el listado en servidor con 8 registros por página.

#### Scenario: Ver mis gimnasios
- **WHEN** un usuario autenticado abre la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios que creó, cada uno con su estado visible

#### Scenario: Mis gimnasios vacío
- **WHEN** un usuario autenticado que no ha creado ningún gimnasio abre la vista de sus gimnasios
- **THEN** el frontend muestra un estado vacío sin errores

#### Scenario: Fallo al cargar mis gimnasios
- **WHEN** la petición de gimnasios del usuario falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios

#### Scenario: Buscar mis gimnasios por nombre o dirección
- **WHEN** el usuario escribe un término de búsqueda en la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios propios cuyo nombre o dirección coinciden con el término

#### Scenario: Filtrar mis gimnasios por ciudad
- **WHEN** el usuario selecciona una ciudad en la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios propios de esa ciudad

#### Scenario: Combinar búsqueda y ciudad en mis gimnasios
- **WHEN** el usuario aplica simultáneamente un término de búsqueda y una ciudad
- **THEN** el frontend muestra únicamente los gimnasios propios que cumplen ambos criterios

#### Scenario: Cambio de filtro reinicia la paginación
- **WHEN** el usuario cambia el término de búsqueda o la ciudad estando en una página posterior a la primera
- **THEN** la vista vuelve a la primera página antes de mostrar los nuevos resultados

#### Scenario: Paginador de mis gimnasios
- **WHEN** el usuario tiene más de 8 gimnasios propios
- **THEN** el frontend muestra 8 gimnasios por página y permite navegar entre páginas conservando los filtros activos

#### Scenario: Fallo al cargar las ciudades de mis gimnasios
- **WHEN** la petición de ciudades de los propios gimnasios falla
- **THEN** el frontend muestra un aviso de error de ciudades sin impedir el resto de la vista
