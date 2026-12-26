# Spec Delta — raid-service

## ADDED Requirements

### Requirement: Limpieza de retención acotada en memoria

La limpieza de retención SHALL eliminar las raids expiradas y sus confirmaciones mediante borrado por conjunto en la base de datos, filtrado por `raid_time`, sin cargar en memoria las entidades expiradas ni materializar la lista de sus identificadores. La cantidad de raids eliminadas SHALL reflejar únicamente el número de raids borradas, independientemente del volumen de raids expiradas acumuladas.

#### Scenario: Limpieza con muchas raids expiradas

- **WHEN** el job de limpieza se ejecuta y existen miles de raids cuya hora establecida ocurrió hace más de 24 horas
- **THEN** todas esas raids y sus confirmaciones se eliminan de la base de datos sin que la aplicación cargue las entidades expiradas ni construya una lista de identificadores en memoria

#### Scenario: Limpieza sin raids expiradas

- **WHEN** el job de limpieza se ejecuta y ninguna raid supera la retención de 24 horas
- **THEN** no se elimina ninguna raid ni confirmación y el conteo de eliminadas es cero

#### Scenario: Limpieza preserva raids dentro de la retención

- **WHEN** el job de limpieza se ejecuta y algunas raids tienen una hora establecida hace más de 24 horas y otras dentro de ese plazo
- **THEN** solo se eliminan las raids expiradas y sus confirmaciones, y las raids dentro de la retención quedan intactas
