# Spec Delta

## ADDED Requirements

### Requirement: Submenú de gimnasios en el header
El header SHALL agrupar las acciones de gimnasios de autenticados — «Crear
gimnasio» y «Mis gimnasios» — en un único submenú desplegable abierto desde
un disparador de icono, en lugar de botones sueltos. El submenú SHALL
desplegarse solo cuando el usuario tiene sesión y SHALL llevar a las mismas
rutas que hoy: creación de gimnasio y listado de los gimnasios del usuario.
Un visitante sin sesión SHALL no ver el disparador ni el submenú.

#### Scenario: Abrir el submenú de gimnasios
- **WHEN** un usuario autenticado pulsa el disparador de gimnasios del header
- **THEN** se despliega un menú con las opciones «Crear gimnasio» y «Mis gimnasios»

#### Scenario: Crear gimnasio desde el submenú
- **WHEN** un usuario autenticado elige «Crear gimnasio» en el submenú de gimnasios
- **THEN** la app navega a la pantalla de creación de gimnasio

#### Scenario: Mis gimnasios desde el submenú
- **WHEN** un usuario autenticado elige «Mis gimnasios» en el submenú de gimnasios
- **THEN** la app navega a la pantalla de sus gimnasios

#### Scenario: Sin sesión no hay submenú de gimnasios
- **WHEN** un visitante sin sesión autenticada navega la aplicación
- **THEN** el header no muestra el disparador de gimnasios ni sus opciones

### Requirement: Raids convocadas junto a Inicio en el header
El header SHALL colocar la acción «Raids convocadas» inmediatamente junto a
la acción «Inicio», como parte de la navegación principal de primer nivel,
disponible desde cualquier pantalla.

#### Scenario: Raids convocadas junto a Inicio
- **WHEN** un usuario navega por la aplicación
- **THEN** el header muestra «Raids convocadas» junto a «Inicio», antes de las acciones de gimnasios, administración y tema

#### Scenario: Navegar a raids desde el header
- **WHEN** un usuario pulsa «Raids convocadas» en el header
- **THEN** la app navega a la pantalla de raids

### Requirement: Avatar de usuario con submenú de perfil y cierre de sesión
El header SHALL mostrar, al final de la barra, un avatar circular con la
primera letra en mayúscula del nombre de usuario de la sesión. El avatar
SHALL abrir un submenú con «Actualizar perfil» y, debajo, «Cerrar sesión»:
la primera navega a `/perfil` y la segunda conserva el cierre de sesión
actual (endpoint de logout del backend). Sin sesión SHALL no haber avatar
ni submenú, y SHALL no quedar botón de cierre de sesión suelto.

#### Scenario: Avatar con la inicial del usuario
- **WHEN** un usuario autenticado navega la aplicación
- **THEN** el header muestra al final un círculo con la primera letra en mayúscula de su nombre de usuario

#### Scenario: Abrir el submenú del avatar
- **WHEN** un usuario autenticado pulsa su avatar
- **THEN** se despliega un menú con «Actualizar perfil» y, debajo, «Cerrar sesión»

#### Scenario: Actualizar el perfil desde el avatar
- **WHEN** un usuario autenticado elige «Actualizar perfil» en el submenú del avatar
- **THEN** la app navega a la pantalla `/perfil`

#### Scenario: Cerrar sesión desde el submenú del avatar
- **WHEN** un usuario autenticado elige «Cerrar sesión» en el submenú del avatar
- **THEN** la app llama al endpoint de logout del backend

#### Scenario: Sin sesión no hay avatar
- **WHEN** un visitante sin sesión autenticada navega la aplicación
- **THEN** el header no muestra avatar ni submenú de usuario
