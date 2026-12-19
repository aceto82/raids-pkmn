## Purpose

Proporciona un script `deploy.sh` en la raíz del repositorio para desplegar el backend, el frontend o ambos a la vez mediante un simple contrato de CLI.

## ADDED Requirements

### Requirement: deploy.sh puede desplegar el backend
El sistema SHALL proporcionar un script `deploy.sh` en la raíz del repositorio que pueda desplegar el backend de forma independiente.

#### Scenario: Desplegar solo el backend
- **WHEN** un usuario ejecuta `deploy.sh backend`
- **THEN** el script despliega el backend y no despliega el frontend

### Requirement: deploy.sh puede desplegar el frontend
El sistema SHALL proporcionar un script `deploy.sh` en la raíz del repositorio que pueda desplegar el frontend de forma independiente.

#### Scenario: Desplegar solo el frontend
- **WHEN** un usuario ejecuta `deploy.sh frontend`
- **THEN** el script despliega el frontend y no despliega el backend

### Requirement: deploy.sh puede desplegar ambas partes a la vez
El sistema SHALL proporcionar una forma de que `deploy.sh` despliegue el backend y el frontend juntos en una única invocación.

#### Scenario: Desplegar ambos
- **WHEN** un usuario ejecuta `deploy.sh all` (o una flag combinada equivalente)
- **THEN** el script despliega tanto el backend como el frontend

### Requirement: deploy.sh documenta y valida el uso
El sistema SHALL hacer que `deploy.sh` reporte su uso esperado y falle de forma graceful ante argumentos inválidos o ausentes.

#### Scenario: Argumento inválido o ausente
- **WHEN** un usuario ejecuta `deploy.sh` sin argumentos o con un target no soportado
- **THEN** el script imprime su uso y sale con un código de salida distinto de cero