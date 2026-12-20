## Purpose

Define la estructura de monorepo de la aplicación Raids PKMN, separando el backend (Java/Spring Boot) del frontend (Angular) en directorios desplegables independientes.

## ADDED Requirements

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