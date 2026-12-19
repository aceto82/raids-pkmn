## Purpose

Define la estructura de monorepo de la aplicación Raids PKMN, separando el backend (Java/Spring Boot) del frontend (Angular) en directorios desplegables independientes.

## Requirements

### Requirement: Backend y frontend separados en directorios distintos
El sistema SHALL organizar la aplicación con el backend y el frontend en directorios distintos en la raíz del repositorio, de modo que cada parte sea una unidad desplegable independiente.

#### Scenario: Directorio de backend presente
- **WHEN** un desarrollador inspecciona la raíz del repositorio
- **THEN** el código fuente del backend vive bajo un directorio dedicado `backend/` con su propia configuración de build

#### Scenario: Directorio de frontend presente
- **WHEN** un desarrollador inspecciona la raíz del repositorio
- **THEN** el código fuente del frontend vive bajo un directorio dedicado `frontend/` con su propia configuración de build

### Requirement: El backend usa Java 21 y Spring Boot 4
El backend SHALL estar construido con Java 21 y Spring Boot 4.

#### Scenario: La configuración de build del backend declara el stack
- **WHEN** un desarrollador inspecciona la configuración de build del backend
- **THEN** apunta a Java 21 y Spring Boot 4

### Requirement: El frontend usa Angular 22
El frontend SHALL estar construido con Angular 22.

#### Scenario: La configuración de build del frontend declara el stack
- **WHEN** un desarrollador inspecciona la configuración de build del frontend
- **THEN** apunta a Angular 22

### Requirement: El manifiesto de la aplicación documenta el stack
El repositorio SHALL contener un manifiesto de la aplicación (p. ej. `agents.md`) que describe el stack y el propósito de la aplicación para los agentes que trabajan en el proyecto.

#### Scenario: El manifiesto existe y describe el stack
- **WHEN** un agente lee el manifiesto de la aplicación
- **THEN** describe el stack del backend (Java 21, Spring Boot 4) y el stack del frontend (Angular 22) y el propósito de la aplicación

### Requirement: El backend consolida su configuración en un único archivo
El backend SHALL mantener toda su configuración de Spring Boot en un único archivo
`application.yml` dentro de `backend/src/main/resources/`, y SHALL NOT mantener un archivo
`application.properties` en paralelo. Los valores configurables mediante variables de
entorno (`RAIDS_DB_*`, `KEYCLOAK_*`, `APP_SECURITY_*`) SHALL conservar su resolución mediante
placeholders dentro del mismo archivo YAML.

#### Scenario: Único archivo de configuración
- **WHEN** un desarrollador inspecciona `backend/src/main/resources/`
- **THEN** encuentra un único `application.yml` con la configuración de servidor, datasource,
  JPA/Flyway, OAuth2 y catálogo Pokémon, y no existe `application.properties`

#### Scenario: La consolidación no cambia el comportamiento
- **WHEN** el backend arranca con el `.env` del repositorio y las variables de entorno de
  desarrollo
- **THEN** la configuración resuelta es equivalente a la que proporcionaban conjuntamente
  `application.yml` y `application.properties` antes de la consolidación (mismos valores y
  mismos overrides por variable de entorno)
