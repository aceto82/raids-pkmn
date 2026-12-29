# Spec Delta

## ADDED Requirements

### Requirement: Ruta pública de detalle de raid
La SPA SHALL exponer una ruta de detalle por id accesible sin sesión y sin enlace en el navbar, que carga la raid desde el endpoint público de detalle.

#### Scenario: Visitante sin sesión abre la vista de una raid
- **WHEN** un visitante sin sesión navega a la ruta pública de detalle de una raid activa
- **THEN** la vista se muestra sin redirección al login y sin que la ruta aparezca en el navbar

#### Scenario: Vista pública de una raid inexistente o inactiva
- **WHEN** un visitante abre la ruta pública de detalle de una raid inexistente o ya inactiva
- **THEN** la vista muestra un estado de no encontrada en vez de la card

### Requirement: Vista pública sin acciones de sesión
La vista pública SHALL reutilizar el diseño de la card de raid sin las acciones que requieren sesión: no muestra confirmar asistencia ni eliminar; conserva copiar formato y compartir.

#### Scenario: Card en modo público
- **WHEN** un visitante sin sesión ve la card de una raid en la vista pública
- **THEN** la card no muestra los botones de confirmar ni de eliminar, y muestra los de copiar y compartir

### Requirement: Mapa del gimnasio debajo de la card pública
La vista pública SHALL mostrar el mapa del gimnasio de la raid en línea, debajo de la card, centrado en las coordenadas del gimnasio.

#### Scenario: Mapa visible en la vista pública
- **WHEN** un visitante abre la vista pública de una raid activa
- **THEN** debajo de la card se muestra el mapa del gimnasio de la raid

### Requirement: Botón Compartir junto a copiar
La card de raid SHALL incluir un botón Compartir al lado del botón de copiar formato que comparte la URL pública de la raid (`/r/{id}`), usando la Web Share API cuando esté disponible y copiando la URL al portapapeles como alternativa.

#### Scenario: Compartir desde la card del listado
- **WHEN** el usuario pulsa Compartir en la card de una raid creada
- **THEN** se comparte o se copia la URL pública `/r/{id}` de esa raid

#### Scenario: Compartir sin Web Share API
- **WHEN** el usuario pulsa Compartir en un navegador sin Web Share API
- **THEN** la URL pública `/r/{id}` se copia al portapapeles y se informa al usuario

### Requirement: La vista pública no redirige a login por el stream
La vista pública SHALL no redirigir a login por fallos del stream de tiempo real cuando el visitante no tiene sesión.

#### Scenario: Visitante anónimo en la vista pública
- **WHEN** un visitante sin sesión permanece en la vista pública y el stream no está disponible por falta de sesión
- **THEN** la vista permanece visible sin redirección al login
