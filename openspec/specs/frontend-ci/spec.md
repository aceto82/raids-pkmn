# frontend-ci Specification

## Purpose

Define el contrato de verificación continua del frontend: qué quality gates (lint, format, tests unitarios y build de producción) ejecuta CI en cada push a la rama principal y en cada pull request, y cómo se aprovisiona el entorno de ejecución (toolchain y browser) sin configuración adicional en el proyecto.

## Requirements

### Requirement: CI ejecuta los quality gates del frontend en cada push
El repositorio SHALL incluir un workflow de CI que ejecute los quality gates del frontend — lint (`pnpm lint`), verificación de formato (`pnpm format:check`), tests unitarios (`pnpm test`) y build de producción (`pnpm build`) — en cada push a la rama principal y en cada pull request, sobre un runner Linux que use las versiones de toolchain declaradas por el proyecto (pnpm según el campo `packageManager`, dependencias exactas del lockfile).

#### Scenario: Push a la rama principal
- **WHEN** se hace push de un commit a `main`
- **THEN** el workflow se ejecuta y reporta el resultado de los cuatro gates

#### Scenario: Pull request abierto o actualizado
- **WHEN** se abre o actualiza un pull request
- **THEN** el workflow se ejecuta sobre el código del PR

#### Scenario: Gate fallido
- **WHEN** cualquiera de los cuatro gates falla en CI
- **THEN** el workflow reporta estado fallido (rojo) en el push o PR correspondiente

#### Scenario: Dependencias exactas
- **WHEN** el workflow instala las dependencias
- **THEN** usa las versiones exactas del lockfile (`--frozen-lockfile`), de modo que CI y entorno local resuelven los mismos paquetes

### Requirement: Los tests unitarios corren headless sin configuración adicional del proyecto
El workflow SHALL ejecutar la suite de tests unitarios del frontend como una única ejecución supervisada (watch desactivado) sobre un browser headless que el runner aprovisiona por sí mismo: SHALL descargar Chrome en el runner y cablearlo al ejecutor de tests mediante la variable de entorno `CHROME_BIN`, sin exigir cambios en la configuración de tests del proyecto (builder de `angular.json` o `karma.conf`).

#### Scenario: Suite en un runner limpio
- **WHEN** el workflow ejecuta los tests en un runner sin navegador instalado previamente
- **THEN** descarga Chrome, lo cablea vía `CHROME_BIN` y la suite se ejecuta completa en modo headless con el launcher `ChromeHeadlessNoSandbox` del builder de test (sin servidor X ni sandbox del sistema)

#### Scenario: Ejecución supervisada
- **WHEN** el paso de tests se ejecuta en CI
- **THEN** la suite corre una única vez y el paso termina con un código de salida (no queda en modo watch ni bloquea el run)

#### Scenario: Suite fallida
- **WHEN** algún test unitario falla en CI
- **THEN** el workflow reporta estado fallido (rojo) en el push o PR correspondiente