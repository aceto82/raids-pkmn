# niveles-service Specification

## Purpose

Exponer una API REST para consultar la lista de niveles de incursión de Pokémon GO (número de nivel, descripción e icono), para que el frontend pueda seleccionar el nivel de la raid.

## Requirements

### Requirement: Listar niveles de incursión
El sistema SHALL exponer un endpoint GET que devuelva la lista de niveles de incursión disponibles.

#### Scenario: Listar todos los niveles
- **WHEN** un usuario autenticado realiza GET `/api/v1/niveles`
- **THEN** la respuesta es HTTP 200 con la lista de niveles de incursión

#### Scenario: Cada nivel incluye número de nivel
- **WHEN** un usuario autenticado consulta la lista de niveles
- **THEN** cada nivel incluye un identificador (`id`), el número de nivel (`nivel`), la descripción (`descripcion`) y el icono (`icono`)

#### Scenario: El número de nivel coincide con el nivel de raid del gimnasio
- **WHEN** un usuario consulta la lista de niveles y un gimnasio tiene `raidLevel` 3
- **THEN** existe un nivel en la lista cuyo campo `nivel` es 3, de modo que el frontend pueda prellenar el nivel del gimnasio

#### Scenario: Autenticación requerida
- **WHEN** un cliente sin sesión realiza GET `/api/v1/niveles`
- **THEN** la respuesta es HTTP 401 Unauthorized

### Requirement: Catálogo de niveles disponible al inicio
El sistema SHALL exponer el catálogo de niveles de incursión disponible al arrancar la aplicación, sin depender de servicios externos en tiempo de ejecución.

#### Scenario: Lista de niveles disponible al inicio
- **WHEN** la aplicación arranca
- **THEN** el endpoint `/api/v1/niveles` devuelve una lista no vacía de niveles