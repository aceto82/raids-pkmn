# Spec Delta

## MODIFIED Requirements

### Requirement: Confirmación de asistencia por usuario
El sistema SHALL permitir que todo usuario autenticado confirme su asistencia a una raid activa y SHALL permitir quitar esa confirmación. La confirmación SHALL ser única por usuario y raid; la cantidad de confirmados de una raid SHALL ser el valor inicial registrado al crearse más el número de confirmaciones activas. No SHALL permitirse confirmar una raid inactiva o inexistente.

#### Scenario: Confirmar asistencia
- **WHEN** un usuario autenticado confirma su asistencia a una raid activa
- **THEN** la cantidad de confirmados de la raid incrementa en 1 y la respuesta es HTTP 200

#### Scenario: Quitar confirmación
- **WHEN** un usuario autenticado que confirmó asistencia quita su confirmación de una raid activa
- **THEN** la cantidad de confirmados de la raid decrementa en 1 y la respuesta es HTTP 200

#### Scenario: Sin doble conteo por usuario
- **WHEN** un usuario autenticado intenta confirmar dos veces su asistencia a la misma raid
- **THEN** la cantidad de confirmados incrementa una sola vez

#### Scenario: Confirmaciones concurrentes del mismo usuario
- **WHEN** el mismo usuario autenticado confirma su asistencia a la misma raid activa desde dos dispositivos a la vez (dos peticiones concurrentes)
- **THEN** ambas peticiones responden HTTP 200, la cantidad de confirmados incrementa una sola vez y queda una única confirmación para ese usuario y raid

#### Scenario: Confirmar raid inactiva o inexistente
- **WHEN** un usuario autenticado intenta confirmar asistencia a una raid inactiva o que no existe
- **THEN** la respuesta es HTTP 404 con un mensaje de error descriptivo
