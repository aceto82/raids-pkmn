# niveles-service Specification

## Purpose

Exponer una API REST para consultar la lista de niveles de incursión de Pokémon GO activos (identificador UUID, descripción, icono y estado), persistidos en PostgreSQL, para que el frontend pueda seleccionar el nivel de la raid.

## Requirements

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

### Requirement: Catálogo de niveles disponible al inicio
El sistema SHALL exponer el catálogo de niveles de incursión persistido en PostgreSQL y sembrado mediante una migración Flyway, disponible al arrancar la aplicación sin depender de servicios externos en tiempo de ejecución.

#### Scenario: Lista de niveles disponible al inicio
- **WHEN** la aplicación arranca con la base de datos migrada
- **THEN** el endpoint `/api/v1/niveles` devuelve una lista no vacía de niveles activos