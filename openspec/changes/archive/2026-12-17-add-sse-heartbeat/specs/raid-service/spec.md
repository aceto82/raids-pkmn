# Spec Delta

## ADDED Requirements

### Requirement: Heartbeat periódico en el stream SSE
El sistema SHALL enviar un comentario heartbeat a todos los clientes conectados al stream SSE aproximadamente cada 30 segundos. El heartbeat SHALL ser un comentario SSE —ignorado por los clientes `EventSource`— y NO un evento de dominio: los clientes conectados SHALL seguir recibiendo únicamente los eventos de dominio del stream.

#### Scenario: Heartbeat enviado a los clientes conectados
- **WHEN** transcurre el intervalo de heartbeat y hay clientes con el stream abierto
- **THEN** todos los clientes conectados reciben un comentario heartbeat que su cliente `EventSource` ignora, sin que se genere ningún evento de dominio

#### Scenario: Heartbeat sin suscriptores
- **WHEN** transcurre el intervalo de heartbeat y no hay clientes conectados al stream
- **THEN** el heartbeat no tiene efecto y no se produce ningún error

### Requirement: Retiro de clientes con conexión muerta del stream SSE
Cuando el envío del heartbeat a un cliente falle porque su conexión está muerta, el sistema SHALL retirar ese cliente del registro de suscritos para que no acumule recursos del servidor. Los demás clientes conectados SHALL seguir recibiendo eventos de dominio con normalidad.

#### Scenario: Cliente con conexión muerta retirado del registro
- **WHEN** el heartbeat intenta enviar datos a un cliente cuya conexión TCP está muerta y el envío falla
- **THEN** ese cliente se retira del registro de suscritos y deja de consumir recursos del servidor

#### Scenario: Clientes sanos afectados por la limpieza
- **WHEN** un cliente con conexión muerta es retirado del registro durante un heartbeat
- **THEN** los clientes restantes siguen recibiendo eventos de dominio con normalidad
