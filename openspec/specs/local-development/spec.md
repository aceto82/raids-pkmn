## Purpose

Proporciona un script `dev.sh` en la raíz del repositorio para ejecutar el backend, el frontend o ambos en desarrollo local. El script es una herramienta de desarrollo: arranca el backend de Spring Boot y el dev server de Angular, y no compila ni despliega artefactos de producción.

## Requirements

### Requirement: dev.sh puede ejecutar el backend
El sistema SHALL proporcionar un script `dev.sh` en la raíz del repositorio que pueda arrancar el backend de forma independiente.

#### Scenario: Ejecutar solo el backend
- **WHEN** un usuario ejecuta `dev.sh backend`
- **THEN** el script arranca el backend y no arranca el frontend

### Requirement: dev.sh puede ejecutar el frontend
El sistema SHALL proporcionar un script `dev.sh` en la raíz del repositorio que pueda arrancar el frontend de forma independiente.

#### Scenario: Ejecutar solo el frontend
- **WHEN** un usuario ejecuta `dev.sh frontend`
- **THEN** el script instala las dependencias del frontend y arranca el dev server sin arrancar el backend

### Requirement: dev.sh puede ejecutar ambas partes a la vez
El sistema SHALL proporcionar una forma de que `dev.sh` ejecute el backend y el frontend juntos en una única invocación.

#### Scenario: Ejecutar ambos
- **WHEN** un usuario ejecuta `dev.sh all`
- **THEN** el script arranca el backend en segundo plano (con logging a `.dev/backend.log`) y el dev server del frontend en primer plano
- **AND** detener el script (Ctrl+C) también detiene el backend

### Requirement: dev.sh documenta y valida el uso
El sistema SHALL hacer que `dev.sh` reporte su uso esperado y falle de forma graceful ante argumentos inválidos o ausentes.

#### Scenario: Argumento inválido o ausente
- **WHEN** un usuario ejecuta `dev.sh` sin argumentos o con un target no soportado
- **THEN** el script imprime su uso y sale con un código de salida distinto de cero