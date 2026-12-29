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
El workflow SHALL ejecutar la suite de tests unitarios del frontend como una única ejecución supervisada (watch desactivado) en un solo proceso Node sobre un DOM emulado (`jsdom`), sin aprovisionar ningún browser: el workflow SHALL NOT descargar Chrome ni cablear `CHROME_BIN`, ni exigir cambios en la configuración de tests del proyecto más allá del builder de tests de `angular.json`.

#### Scenario: Suite en un runner limpio
- **WHEN** el workflow ejecuta los tests en un runner sin navegador instalado previamente
- **THEN** la suite se ejecuta completa en un solo proceso Node sobre `jsdom`, sin descargar ni usar ningún browser

#### Scenario: Ejecución supervisada
- **WHEN** el paso de tests se ejecuta en CI
- **THEN** la suite corre una única vez y el paso termina con un código de salida (no queda en modo watch ni bloquea el run)

#### Scenario: Suite fallida
- **WHEN** algún test unitario falla en CI
- **THEN** el workflow reporta estado fallido (rojo) en el push o PR correspondiente

### Requirement: Gate de cobertura en la ejecución de tests unitarios
La ejecución de la suite de tests unitarios del frontend SHALL generar un reporte de cobertura y hacer cumplir un umbral global de cobertura de líneas de al menos 80% sobre el código medido. Una ejecución por debajo del umbral SHALL fallar, de modo que la cobertura no decaiga silenciosamente. El umbral SHALL aplicarse de forma global (no por archivo) y SHALL evaluarse dentro de la misma ejecución de tests, sin pasos adicionales en el workflow de CI ni en la invocación local de tests.

#### Scenario: Cobertura por encima del umbral
- **WHEN** un desarrollador ejecuta la suite de tests unitarios completa y la cobertura global de líneas alcanza o supera el 80%
- **THEN** la ejecución completa pasa, incluido el gate de cobertura

#### Scenario: Cobertura por debajo del umbral
- **WHEN** un cambio reduce la cobertura global de líneas por debajo del 80%
- **THEN** la ejecución de tests falla, reportando el umbral incumplido

#### Scenario: Gate en CI sin pasos extra
- **WHEN** el workflow de CI ejecuta el paso de tests unitarios sobre un push o pull request
- **THEN** el gate de cobertura se evalúa como parte de esa ejecución y un incumplimiento reporta el workflow como fallido