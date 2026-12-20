# api-error-handling Specification

## Purpose

Define el contrato de las respuestas de error expuestas por la API del backend: todo
error responde con una shape JSON estándar `{status, message}` para que el frontend
pueda tratarlo de forma uniforme, incluidos los errores de acceso denegado y los
errores inesperados.

## Requirements

### Requirement: Forma estándar de error en toda la API
El sistema SHALL responder todo error que produzca la API —códigos 4xx y 5xx— con un
cuerpo JSON que incluya el código de estado HTTP y un mensaje legible para el usuario
(`ErrorResponse`), de modo que el cliente pueda mostrar el mensaje sin conocer la
excepción original.

#### Scenario: Recurso inexistente
- **WHEN** un cliente autenticado pide una raid que no existe
- **THEN** la respuesta es 404 con cuerpo `{"status": 404, "message": <descriptivo>}`

#### Scenario: Petición inválida
- **WHEN** un cliente autenticado crea una raid con un cuerpo que incumple las validaciones
- **THEN** la respuesta es 400 con cuerpo `{"status": 400, "message": <descriptivo>}`

### Requirement: Acceso denegado responde 403 con la forma estándar
Cuando un usuario autenticado intente una operación reservada a otro usuario —como
eliminar una raid creada por otra persona— el sistema SHALL responder 403 con la forma
estándar de error, incluyendo un mensaje que explique el motivo de la denegación. El
mensaje SHALL NOT quedar perdido en un cuerpo de error genérico del contenedor.

#### Scenario: Eliminar una raid ajena
- **WHEN** un usuario autenticado que no es el creador elimina una raid activa
- **THEN** la respuesta es 403 con cuerpo `{"status": 403, "message": <motivo de la denegación>}` y la raid permanece intacta

### Requirement: Errores inesperados responden 500 sin filtrar detalles internos
Cuando ocurra una excepción inesperada durante el tratamiento de una petición, el
sistema SHALL responder 500 con la forma estándar de error y un mensaje genérico que
NO incluya detalles internos de la excepción, y SHALL registrar la excepción real en
los logs del servidor para su diagnóstico. Una excepción inesperada no SHALL
degradarse a un 4xx con su mensaje interno.

#### Scenario: Excepción inesperada durante una petición
- **WHEN** el tratamiento de una petición autenticada lanza una excepción no prevista por la API
- **THEN** la respuesta es 500 con cuerpo `{"status": 500, "message": <genérico>}` sin detalles internos, y la excepción real queda registrada en los logs del servidor

#### Scenario: La excepción inesperada no se convierte en 4xx
- **WHEN** una excepción inesperada de tipo programación (p. ej. un argumento ilegal) se produce al tratar una petición
- **THEN** la respuesta es 500 con mensaje genérico, no un 400 con el mensaje interno de la excepción