# Spec Delta

## ADDED Requirements

### Requirement: Los eventos SSE se difunden únicamente tras el commit exitoso
El sistema SHALL difundir cada evento del stream SSE únicamente después del commit
exitoso de la transacción que originó el cambio (creación de una raid, confirmar o
quitar la confirmación de asistencia, y eliminación de una raid). Si la operación
termina en rollback, ningún cliente conectado recibe su evento.

#### Scenario: Operación revertida no notifica
- **WHEN** una operación que crearía, modificaría o eliminaría una raid termina en
  rollback (su transacción no llega a commit)
- **THEN** ningún cliente conectado recibe el evento de esa operación