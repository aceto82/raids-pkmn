# Spec Delta

## ADDED Requirements

### Requirement: Difusión SSE no bloqueada por clientes lentos
La difusión de eventos y el heartbeat SHALL entregarse de forma que un suscriptor que no consume no retrase la entrega a los demás suscriptores ni bloquee la operación que originó el evento.

#### Scenario: Cliente lento no retrasa a los demás
- **WHEN** un suscriptor no consume los mensajes que le llegan y otro suscriptor está conectado y consumiendo
- **THEN** el suscriptor que consume recibe los eventos de dominio con normalidad sin esperar al cliente lento

#### Scenario: La operación que origina el evento no espera a los clientes
- **WHEN** una operación de raid llega a commit mientras algún suscriptor no consume
- **THEN** la operación se completa y responde sin esperar a que ese suscriptor reciba el evento

### Requirement: Cola acotada por suscriptor
Cada suscriptor SHALL tener una cola de entrega de capacidad configurada (default 32 mensajes) por la que se le entregan los eventos de dominio y los heartbeats, en el orden en que fueron encolados.

#### Scenario: Entrega en orden por suscriptor
- **WHEN** varios eventos de dominio y heartbeats se encolan para un mismo suscriptor
- **THEN** el suscriptor los recibe en el mismo orden en que fueron encolados

#### Scenario: Cola sin suscriptores
- **WHEN** se difunde un evento y no hay suscriptores conectados
- **THEN** la difusión no tiene efecto y no se produce ningún error

### Requirement: Desconexión de suscriptores que no consumen
Cuando la cola de un suscriptor esté llena porque no consume, el sistema SHALL desconectarlo del registro y cerrar su conexión para que no acumule recursos ni bloquee a los demás. Los demás suscriptores SHALL seguir recibiendo eventos con normalidad.

#### Scenario: Suscriptor con cola llena es desconectado
- **WHEN** se intenta entregar un mensaje a un suscriptor cuya cola está llena por no consumir
- **THEN** ese suscriptor se retira del registro y su conexión se cierra

#### Scenario: Desconexión por cola llena no afecta a los demás
- **WHEN** un suscriptor es desconectado por tener la cola llena
- **THEN** los suscriptores restantes siguen recibiendo eventos de dominio con normalidad

#### Scenario: Suscriptor desconectado por cola llena deja de recibir
- **WHEN** un suscriptor fue desconectado por tener la cola llena y se difunde un evento posterior
- **THEN** el suscriptor desconectado no recibe el evento y no se produce ningún error

### Requirement: Límite global de suscriptores del stream SSE
El sistema SHALL admitir como máximo un número configurable de suscriptores simultáneos al stream (default 500). Al alcanzarse el límite, abrir el stream SHALL rechazarse con HTTP 503 sin crear una conexión nueva.

#### Scenario: Suscripción dentro del límite
- **WHEN** un cliente autenticado abre el stream y el número de suscriptores es inferior al límite
- **THEN** el sistema acepta la suscripción y el cliente recibe el stream de eventos

#### Scenario: Suscripción al alcanzar el límite
- **WHEN** un cliente autenticado abre el stream y ya hay suscriptores hasta el límite
- **THEN** la respuesta es HTTP 503 y no se crea ninguna conexión adicional

#### Scenario: Hueco liberado por una desconexión
- **WHEN** un suscriptor se desconecta y otro cliente abre el stream
- **THEN** el sistema acepta la nueva suscripción dentro del límite
