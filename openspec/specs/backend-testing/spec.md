# backend-testing Specification

## Purpose

Define el contrato de verificación del backend: cómo se ejecuta la suite de tests sin infraestructura preconfigurada (PostgreSQL efímero vía Testcontainers), cómo quedan cubiertas las migraciones de base de datos contra el motor real y cómo CI valida la suite en cada cambio.

## Requirements

### Requirement: La suite de tests se ejecuta sin infraestructura preconfigurada
El sistema SHALL permitir ejecutar la suite completa de tests del backend sin una base de datos preconfigurada ni servicios externos: los tests de integración SHALL usar un PostgreSQL efímero proporcionado por Testcontainers y el único prerrequisito de ejecución SHALL ser Docker disponible. Los tests de integración SHALL NOT depender del dataset de desarrollo (catálogos sembrados a mano ni raids residuales de usos previos).

#### Scenario: Suite en una máquina solo con Docker
- **WHEN** un desarrollador ejecuta `mvn test` en una máquina que solo tiene Docker (sin base de datos de desarrollo)
- **THEN** la suite se ejecuta completa y pasa, sin conexión a ninguna base de datos externa

#### Scenario: Base de datos de desarrollo inaccesible
- **WHEN** los tests de integración se ejecutan con la base de datos de desarrollo detenida o inalcanzable
- **THEN** los tests pasan porque no la conectan: el datasource se resuelve desde el contenedor efímero

### Requirement: Migraciones cubiertas contra el motor real de producción
El sistema SHALL aplicar las migraciones Flyway (V1–V3) sobre una base PostgreSQL fresca una vez por ejecución de la suite de tests de integración, reutilizando el mismo contenedor efímero durante toda la ejecución y dejando disponibles los catálogos sembrados (gimnasios y niveles) que los tests consumen. La imagen PostgreSQL del contenedor de tests SHALL coincidir con la utilizada por el stack de desarrollo, de modo que migraciones y dialecto se validen sobre el mismo motor que producción.

#### Scenario: Base fresca con migraciones y catálogo sembrado
- **WHEN** una ejecución de la suite arranca contra el contenedor efímero compartido
- **THEN** Flyway aplica V1–V3 y los catálogos quedan sembrados, permitiendo que los tests resuelvan gimnasios y niveles reales

#### Scenario: Aislamiento entre ejecuciones
- **WHEN** la suite se ejecuta dos veces seguidas
- **THEN** cada ejecución parte de una base limpia del contenedor, sin datos residuales de ejecuciones anteriores

### Requirement: Aislamiento entre clases de tests por limpieza de datos
Los tests de integración SHALL compartir un único contenedor PostgreSQL durante toda la ejecución de la suite, y las clases que escriben en la base SHALL limpiar los datos que crean (raids, confirmaciones y gimnasios no sembrados), preservando el catálogo sembrado por las migraciones, de modo que ningún test dependa de datos residuales de otra clase.

#### Scenario: Clase que escribe seguida de clase de solo lectura
- **WHEN** una clase de tests crea raids, confirmaciones o gimnasios y termina, y después se ejecuta una clase que solo lee el catálogo sembrado
- **THEN** la segunda clase observa únicamente el catálogo sembrado, sin filas residuales de la primera

#### Scenario: Fallo en un test que escribe
- **WHEN** un test que crea datos falla antes de completar su propia limpieza
- **THEN** la limpieza posterior de la clase elimina igualmente los datos creados por ese test

#### Scenario: Un solo arranque del contenedor por ejecución
- **WHEN** la suite completa se ejecuta con `mvn test`
- **THEN** el contenedor PostgreSQL se arranca una sola vez para todas las clases de integración

### Requirement: CI ejecuta la suite en cada push
El repositorio SHALL incluir un workflow de CI que ejecute la suite de tests del backend (`mvn test`) en cada push a la rama principal y en cada pull request, sobre un runner Linux con Java 21 y Docker disponibles.

#### Scenario: Push a la rama principal
- **WHEN** se hace push de un commit a `main`
- **THEN** el workflow se ejecuta y reporta el resultado de la suite

#### Scenario: Pull request abierto
- **WHEN** se abre o actualiza un pull request
- **THEN** el workflow se ejecuta sobre el código del PR

#### Scenario: Suite fallida
- **WHEN** la suite de tests falla en CI
- **THEN** el workflow reporta estado fallido (rojo) en el push o PR correspondiente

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