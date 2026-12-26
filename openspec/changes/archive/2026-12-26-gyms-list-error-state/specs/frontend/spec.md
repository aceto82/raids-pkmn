# Spec Delta

## MODIFIED Requirements

### Requirement: Mis gimnasios con estado
El frontend SHALL mostrar los gimnasios creados por el usuario autenticado indicando su estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`).

#### Scenario: Ver mis gimnasios
- **WHEN** un usuario autenticado abre la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios que creó, cada uno con su estado visible

#### Scenario: Mis gimnasios vacío
- **WHEN** un usuario autenticado que no ha creado ningún gimnasio abre la vista de sus gimnasios
- **THEN** el frontend muestra un estado vacío sin errores

#### Scenario: Fallo al cargar mis gimnasios
- **WHEN** la petición de gimnasios del usuario falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios

### Requirement: Panel de administración de gimnasios
El frontend SHALL ofrecer, solo a usuarios con rol `admin`, un panel para listar todos los gimnasios filtrando por estado, aprobarlos, inactivarlos o reactivarlos, y editar sus campos.

#### Scenario: Admin lista gimnasios por estado
- **WHEN** un usuario con rol `admin` abre el panel y filtra por estado `PENDIENTE`
- **THEN** el frontend muestra únicamente los gimnasios `PENDIENTE`

#### Scenario: Admin aprueba un gimnasio
- **WHEN** un usuario con rol `admin` aprueba un gimnasio `PENDIENTE` desde el panel
- **THEN** el gimnasio queda `ACTIVO` y el panel refleja el nuevo estado

#### Scenario: Admin inactiva y reactiva un gimnasio
- **WHEN** un usuario con rol `admin` inactiva un gimnasio `ACTIVO` y luego lo reactiva
- **THEN** el panel refleja cada cambio de estado (`INACTIVO` y de nuevo `ACTIVO`)

#### Scenario: Admin edita los campos de un gimnasio
- **WHEN** un usuario con rol `admin` edita nombre, dirección, ciudad o coordenadas de un gimnasio desde el panel
- **THEN** el frontend guarda los cambios y el gimnasio conserva su estado

#### Scenario: Usuario sin rol admin no accede al panel
- **WHEN** un usuario autenticado sin rol `admin` intenta abrir el panel de administración
- **THEN** el frontend no muestra el panel y lo redirige fuera de la ruta de administración

#### Scenario: Fallo al cargar la lista del panel
- **WHEN** la petición de gimnasios del panel falla
- **THEN** el frontend muestra un estado de error distinguible del estado vacío, sin mostrar la lista vacía como si no hubiera gimnasios con el filtro aplicado
