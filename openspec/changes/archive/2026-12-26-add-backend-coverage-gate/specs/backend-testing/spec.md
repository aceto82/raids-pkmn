# Spec Delta

## ADDED Requirements

### Requirement: Gate de cobertura JaCoCo en la ejecución de tests
La ejecución de la suite de tests del backend SHALL hacer cumplir un gate de
cobertura JaCoCo: la cobertura global (bundle) de líneas SHALL ser de al menos
90% y la de ramas de al menos 75%, y una ejecución por debajo de esos umbrales
SHALL fallar la build. El gate SHALL ejecutarse dentro de la misma fase que la
suite, de modo que `mvn test` y el workflow de CI lo hagan cumplir sin pasos
adicionales.

#### Scenario: Cobertura por encima de los umbrales
- **WHEN** un desarrollador ejecuta `mvn test` con la suite completa y la
  cobertura global alcanza o supera 90% de líneas y 75% de ramas
- **THEN** la ejecución completa pasa, incluido el gate de cobertura

#### Scenario: Cobertura por debajo de los umbrales
- **WHEN** un cambio reduce la cobertura global por debajo del 90% de líneas o
  del 75% de ramas
- **THEN** la ejecución de `mvn test` falla, reportando el umbral incumplido

#### Scenario: Gate en CI sin pasos extra
- **WHEN** el workflow de CI ejecuta `mvn test` sobre un push o pull request
- **THEN** el gate de cobertura se evalúa como parte de esa ejecución y un
  incumplimiento reporta el workflow como fallido

### Requirement: Piso de cobertura para los paquetes de dominio
Los paquetes de dominio del backend (`..domain..`) SHALL mantener una cobertura
de líneas de al menos 85% como piso por paquete, evaluada en la misma ejecución
que el gate global. La clase de arranque de la aplicación SHALL quedar excluida
de la medición del gate.

#### Scenario: Dominio por encima del piso
- **WHEN** la suite se ejecuta y cada paquete de dominio alcanza o supera 85%
  de cobertura de líneas
- **THEN** el piso por paquete se considera cumplido

#### Scenario: Dominio por debajo del piso
- **WHEN** un cambio reduce algún paquete de dominio por debajo del 85% de
  cobertura de líneas
- **THEN** la ejecución de `mvn test` falla aunque la cobertura global siga
  por encima de sus umbrales

### Requirement: Cobertura directa de jobs, adapters y listener de raids
Los componentes de la feature `raid` que actúan como puentes entre capas SHALL
tener tests directos: el job de limpieza de retención, el adapter de
persistencia y el listener de eventos. El test del job SHALL verificar la
delegación en el servicio de escritura; el del adapter SHALL verificar la
traducción de paginación y la emisión del advisory lock; y el del listener SHALL
verificar la difusión al stream y que el evento solo se difunde tras el commit
de la transacción.

#### Scenario: Job de limpieza delega en el servicio
- **WHEN** el job de limpieza de retención se ejecuta
- **THEN** el servicio de escritura se invoca para eliminar las raids
  expiradas

#### Scenario: Adapter traduce paginación y emite el lock
- **WHEN** el adapter de persistencia de raids consulta con paginación o
  bloquea la creación por usuario
- **THEN** la página se traduce al tipo propio de la aplicación y el advisory
  lock se emite contra la base de datos

#### Scenario: Listener difunde solo tras commit
- **WHEN** un evento de raid llega al listener dentro de una transacción
- **THEN** la difusión al stream ocurre únicamente tras el commit exitoso y
  nunca para eventos publicados fuera de una transacción
