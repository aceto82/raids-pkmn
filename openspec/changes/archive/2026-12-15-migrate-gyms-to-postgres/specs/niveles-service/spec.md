# Spec Delta

## MODIFIED Requirements

### Requirement: Catálogo de niveles disponible al inicio
El sistema SHALL exponer el catálogo de niveles de incursión persistido en PostgreSQL y sembrado mediante una migración Flyway, disponible al arrancar la aplicación sin depender de servicios externos en tiempo de ejecución.

#### Scenario: Lista de niveles disponible al inicio
- **WHEN** la aplicación arranca con la base de datos migrada
- **THEN** el endpoint `/api/v1/niveles` devuelve una lista no vacía de niveles activos

## REMOVED Requirements

### Requirement: Listar niveles de incursión
**Reason**: El catálogo cambia: los niveles ya no tienen campo numérico (incluyen MEGA y ELITE), se filtra por estado activo y los IDs pasan a UUID; los scenarios existentes (campo `nivel` numérico y coincidencia con `raidLevel` del gimnasio) dejan de aplicar.
**Migration**: El nuevo requisito "Listar niveles de incursión activos" cubre el listado con los nuevos campos y el filtro de estado.

## ADDED Requirements

### Requirement: Listar niveles de incursión activos
El sistema SHALL exponer un endpoint GET que devuelva la lista de niveles de incursión con estado activo, cada uno con identificador UUID, descripción, icono y estado.

#### Scenario: Listar todos los niveles activos
- **WHEN** un usuario autenticado realiza GET `/api/v1/niveles`
- **THEN** la respuesta es HTTP 200 con la lista de niveles de incursión con estado activo

#### Scenario: Cada nivel incluye sus campos
- **WHEN** un usuario autenticado consulta la lista de niveles
- **THEN** cada nivel incluye un identificador UUID (`id`), la descripción (`descripcion`), el icono (`icono`) y el estado (`estado`)

#### Scenario: Solo se devuelven los niveles activos
- **WHEN** el catálogo contiene un nivel con estado inactivo (por ejemplo "Nivel 2" con estado "I")
- **THEN** la respuesta del endpoint no incluye ese nivel

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/niveles`
- **THEN** la respuesta es HTTP 401 Unauthorized