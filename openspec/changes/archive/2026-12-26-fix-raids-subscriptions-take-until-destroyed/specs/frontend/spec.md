# Spec Delta

## ADDED Requirements

### Requirement: Limpieza al destruir de las peticiones de la lista de raids

El sistema SHALL cancelar las peticiones de confirmación y de borrado en vuelo
cuando el usuario abandona la lista de raids antes de que se resuelvan, sin
actualizar el store ni mostrar notificaciones después de la destrucción del
componente.

#### Scenario: Confirmación en vuelo al abandonar la lista

- **WHEN** el usuario confirma o quita la asistencia de una raid y navega a otra
  pantalla antes de que el servidor responda
- **THEN** el sistema descarta la respuesta sin actualizar la lista ni mostrar
  ninguna notificación después de la destrucción del componente

#### Scenario: Borrado en vuelo al abandonar la lista

- **WHEN** el usuario elimina una raid y navega a otra pantalla antes de que el
  servidor responda
- **THEN** el sistema descarta la respuesta sin restaurar ni actualizar la lista
  ni mostrar ninguna notificación después de la destrucción del componente

### Requirement: Protección del borrado contra el doble clic

El sistema SHALL ignorar los clics adicionales sobre el control de eliminar
mientras un borrado de esa raid ya está en vuelo, de modo que se envíe una sola
petición de borrado por raid.

#### Scenario: Doble clic sobre el control de eliminar

- **WHEN** el usuario hace clic dos veces sobre el control de eliminar de una
  raid antes de que el servidor responda
- **THEN** el sistema envía una única petición de borrado y muestra como máximo
  una notificación de resultado
