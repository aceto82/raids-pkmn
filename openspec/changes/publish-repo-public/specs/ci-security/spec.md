# Spec Delta

## Purpose

Define la red de seguridad automatizada del repositorio: análisis estático de
seguridad, revisión de dependencias en pull requests, actualizaciones
automáticas de dependencias y ejecuciones programadas de CI que detectan
deriva de toolchain y de runner entre ejecuciones humanas.

## ADDED Requirements

### Requirement: Análisis de seguridad automatizado con CodeQL
El repositorio SHALL ejecutar análisis CodeQL sobre el código Java y
JavaScript/TypeScript en cada push a la rama principal, en cada pull request y
en una ejecución programada semanal, publicando los resultados como alertas de
seguridad del repositorio.

#### Scenario: Push a la rama principal
- **WHEN** se hace push de un commit a `main`
- **THEN** el análisis CodeQL se ejecuta y publica sus resultados en el
  repositorio

#### Scenario: Pull request con código nuevo
- **WHEN** se abre o actualiza un pull request
- **THEN** el análisis CodeQL se ejecuta sobre el código del PR

#### Scenario: Ejecución programada semanal
- **WHEN** llega el horario semanal programado
- **THEN** el análisis CodeQL se ejecuta aunque no haya habido cambios

### Requirement: Revisión de dependencias en pull requests
El repositorio SHALL revisar las dependencias introducidas o modificadas por
cada pull request, señalando las que tengan vulnerabilidades conocidas o
licencias no permitidas, antes de que el cambio se fusione.

#### Scenario: PR que añade una dependencia vulnerable
- **WHEN** un pull request introduce una dependencia con una vulnerabilidad
  conocida
- **THEN** la revisión de dependencias reporta el hallazgo en el PR

#### Scenario: PR sin cambios de dependencias
- **WHEN** un pull request no modifica el manifiesto ni el lockfile de
  dependencias
- **THEN** la revisión de dependencias completa sin hallazgos

### Requirement: Actualizaciones automáticas de dependencias
El repositorio SHALL abrir automáticamente pull requests de actualización de
dependencias para los ecosistemas Maven, npm y GitHub Actions, de forma
semanal y agrupando cambios menores y de parche por ecosistema.

#### Scenario: Nueva versión de parche disponible
- **WHEN** existe una nueva versión de parche de una dependencia de Maven o
  npm
- **THEN** se abre un pull request de actualización agrupado por ecosistema

#### Scenario: Nueva acción de GitHub actualizada
- **WHEN** existe una nueva versión de una acción usada en los workflows
- **THEN** se abre un pull request de actualización de la acción

#### Scenario: Actualización de major no automática
- **WHEN** solo existe una nueva versión mayor de una dependencia
- **THEN** no se abre un pull request automático de esa actualización

### Requirement: Ejecuciones programadas de los workflows de CI
Los workflows de CI del repositorio SHALL ejecutarse además en un horario
semanal programado, no solo ante push o pull request, para detectar deriva de
toolchain y de runner entre ejecuciones humanas.

#### Scenario: Horario semanal sin cambios recientes
- **WHEN** llega el horario semanal programado y no hubo pushes recientes
- **THEN** los workflows de CI se ejecutan de todos modos

#### Scenario: Deriva detectada por el schedule
- **WHEN** una ejecución programada falla por un cambio en el runner o en una
  herramienta externa
- **THEN** el fallo se reporta como un run fallido visible en el repositorio
