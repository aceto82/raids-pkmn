# Spec Delta

## ADDED Requirements

### Requirement: Crear gimnasios desde el frontend
El frontend SHALL ofrecer una pantalla de creación de gimnasios con nombre, dirección, ciudad y coordenadas elegidas en un mapa. Al enviar un formulario válido, SHALL crear el gimnasio y confirmar que quedó pendiente de aprobación.

#### Scenario: Crear un gimnasio válido
- **WHEN** un usuario autenticado completa el formulario con nombre, dirección, ciudad y una coordenada elegida en el mapa y envía
- **THEN** el frontend crea el gimnasio y muestra una confirmación indicando que quedó pendiente de aprobación

#### Scenario: Formulario de creación incompleto
- **WHEN** un usuario intenta enviar el formulario sin nombre, sin ciudad o sin coordenada elegida
- **THEN** el frontend no envía la petición y señala los campos obligatorios faltantes

#### Scenario: Límite diario de creación alcanzado
- **WHEN** un usuario envía el formulario y el backend responde que superó el límite diario de creación
- **THEN** el frontend muestra el mensaje de error del backend y el formulario conserva sus valores

#### Scenario: Coordenada fuera de rango
- **WHEN** el usuario introduce una latitud fuera de [-90, 90] o una longitud fuera de [-180, 180]
- **THEN** el frontend rechaza el envío y señala el campo de coordenada inválido

### Requirement: Elegir la ubicación en el mapa
El formulario de gimnasio SHALL permitir elegir la ubicación haciendo clic en un mapa interactivo, mostrando un marcador en el punto elegido que se puede arrastrar para afinar la coordenada.

#### Scenario: Elegir la ubicación con un clic en el mapa
- **WHEN** un usuario hace clic en el mapa del formulario
- **THEN** el formulario adopta la coordenada del clic y muestra un marcador en ese punto

#### Scenario: Afinar la ubicación arrastrando el marcador
- **WHEN** un usuario arrastra el marcador del mapa a otra posición
- **THEN** el formulario actualiza la coordenada a la nueva posición del marcador

#### Scenario: Campos numéricos y mapa sincronizados
- **WHEN** el usuario edita la latitud o la longitud en los campos numéricos
- **THEN** el mapa reubica el marcador en la coordenada indicada

#### Scenario: Dirección y ciudad desde la coordenada
- **WHEN** el usuario fija la ubicación en el mapa y el servicio de geocodificación inversa encuentra una dirección
- **THEN** el formulario rellena automáticamente la dirección y la ciudad, manteniéndolas editables

#### Scenario: Sin dirección disponible para la coordenada
- **WHEN** el usuario fija la ubicación en el mapa y no se encuentra dirección para esa coordenada
- **THEN** el formulario conserva los valores actuales de dirección y ciudad sin mostrar error

### Requirement: Mis gimnasios con estado
El frontend SHALL mostrar los gimnasios creados por el usuario autenticado indicando su estado (`PENDIENTE`, `ACTIVO` o `INACTIVO`).

#### Scenario: Ver mis gimnasios
- **WHEN** un usuario autenticado abre la vista de sus gimnasios
- **THEN** el frontend muestra únicamente los gimnasios que creó, cada uno con su estado visible

#### Scenario: Mis gimnasios vacío
- **WHEN** un usuario autenticado que no ha creado ningún gimnasio abre la vista de sus gimnasios
- **THEN** el frontend muestra un estado vacío sin errores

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

### Requirement: Identidad y rol del usuario en el frontend
El frontend SHALL conocer la identidad y los roles del usuario autenticado para mostrar solo las acciones que le corresponden.

#### Scenario: Usuario admin ve acciones de administración
- **WHEN** un usuario autenticado con rol `admin` navega la aplicación
- **THEN** el frontend muestra la entrada al panel de administración

#### Scenario: Usuario común no ve acciones de administración
- **WHEN** un usuario autenticado sin rol `admin` navega la aplicación
- **THEN** el frontend no muestra la entrada al panel de administración

#### Scenario: Usuario sin sesión no ve acciones de creación
- **WHEN** un visitante sin sesión autenticada abre la aplicación
- **THEN** el frontend no muestra acciones de creación ni de administración
