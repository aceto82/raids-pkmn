# Spec Delta

## MODIFIED Requirements

### Requirement: Migraciones cubiertas contra el motor real de producción
El sistema SHALL aplicar las migraciones Flyway (V1–V3) sobre una base PostgreSQL fresca una vez por ejecución de la suite de tests de integración, reutilizando el mismo contenedor efímero durante toda la ejecución y dejando disponibles los catálogos sembrados (gimnasios y niveles) que los tests consumen. La imagen PostgreSQL del contenedor de tests SHALL coincidir con la utilizada por el stack de desarrollo, de modo que migraciones y dialecto se validen sobre el mismo motor que producción.

#### Scenario: Base fresca con migraciones y catálogo sembrado
- **WHEN** una ejecución de la suite arranca contra el contenedor efímero compartido
- **THEN** Flyway aplica V1–V3 y los catálogos quedan sembrados, permitiendo que los tests resuelvan gimnasios y niveles reales

#### Scenario: Aislamiento entre ejecuciones
- **WHEN** la suite se ejecuta dos veces seguidas
- **THEN** cada ejecución parte de una base limpia del contenedor, sin datos residuales de ejecuciones anteriores

## ADDED Requirements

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
