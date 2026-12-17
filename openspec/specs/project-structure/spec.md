## Purpose

Defines the monorepo layout of the Raids PKMN application, separating the backend (Java/Spring Boot) from the frontend (Angular) into independent deployable directories.

## Requirements

### Requirement: Backend and frontend are separated into distinct directories
The system SHALL organize the application with the backend and frontend in distinct directories at the repository root, so each part is an independent deployable unit.

#### Scenario: Backend directory present
- **WHEN** a developer inspects the repository root
- **THEN** the backend source lives under a dedicated `backend/` directory with its own build configuration

#### Scenario: Frontend directory present
- **WHEN** a developer inspects the repository root
- **THEN** the frontend source lives under a dedicated `frontend/` directory with its own build configuration

### Requirement: Backend uses Java 21 and Spring Boot 4
The backend SHALL be built with Java 21 and Spring Boot 4.

#### Scenario: Backend build configuration declares the stack
- **WHEN** a developer inspects the backend build configuration
- **THEN** it targets Java 21 and Spring Boot 4

### Requirement: Frontend uses Angular 22
The frontend SHALL be built with Angular 22.

#### Scenario: Frontend build configuration declares the stack
- **WHEN** a developer inspects the frontend build configuration
- **THEN** it targets Angular 22

### Requirement: Application manifest documents the stack
The repository SHALL contain an application manifest (e.g. `agents.md`) describing the stack and the purpose of the application for agents working on the project.

#### Scenario: Manifest exists and describes the stack
- **WHEN** an agent reads the application manifest
- **THEN** it describes the backend stack (Java 21, Spring Boot 4) and frontend stack (Angular 22) and the application's purpose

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
