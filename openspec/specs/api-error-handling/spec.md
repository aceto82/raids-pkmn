# api-error-handling Specification

## Purpose

Define el contrato de las respuestas de error expuestas por la API del backend: todo
error responde con una shape JSON estándar `{status, message}` para que el frontend
pueda tratarlo de forma uniforme, incluidos los errores de acceso denegado y los
errores inesperados.

## Requirements

### Requirement: Forma estándar de error en toda la API
El sistema SHALL responder todo error que produzca la API —códigos 4xx y 5xx— con un
cuerpo JSON en forma `ProblemDetail` (RFC 9457) que incluya el código de estado HTTP
(`status`) y un mensaje legible para el usuario (`detail`), de modo que el cliente
pueda mostrar el mensaje sin conocer la excepción original.

#### Scenario: Recurso inexistente
- **WHEN** un cliente autenticado pide una raid que no existe
- **THEN** la respuesta es 404 con cuerpo `ProblemDetail` cuyo `status` es 404 y cuyo `detail` es descriptivo

#### Scenario: Petición inválida
- **WHEN** un cliente autenticado crea una raid con un cuerpo que incumple las validaciones
- **THEN** la respuesta es 400 con cuerpo `ProblemDetail` cuyo `status` es 400 y cuyo `detail` es descriptivo

### Requirement: Acceso denegado responde 403 con la forma estándar
Cuando un usuario autenticado intente una operación reservada a otro usuario —como
eliminar una raid creada por otra persona— el sistema SHALL responder 403 con la forma
estándar de error (`ProblemDetail`), incluyendo un `detail` que explique el motivo de
la denegación. El mensaje SHALL NOT quedar perdido en un cuerpo de error genérico del
contenedor.

#### Scenario: Eliminar una raid ajena
- **WHEN** un usuario autenticado que no es el creador elimina una raid activa
- **THEN** la respuesta es 403 con cuerpo `ProblemDetail` cuyo `detail` explica el motivo de la denegación y la raid permanece intacta

### Requirement: Errores inesperados responden 500 sin filtrar detalles internos
Cuando ocurra una excepción inesperada durante el tratamiento de una petición, el
sistema SHALL responder 500 con la forma estándar de error (`ProblemDetail`) y un
`detail` genérico que NO incluya detalles internos de la excepción, y SHALL registrar
la excepción real en los logs del servidor para su diagnóstico. Una excepción
inesperada no SHALL degradarse a un 4xx con su mensaje interno.

#### Scenario: Excepción inesperada durante una petición
- **WHEN** el tratamiento de una petición autenticada lanza una excepción no prevista por la API
- **THEN** la respuesta es 500 con cuerpo `ProblemDetail` cuyo `detail` es genérico, sin detalles internos, y la excepción real queda registrada en los logs del servidor

#### Scenario: La excepción inesperada no se convierte en 4xx
- **WHEN** una excepción inesperada de tipo programación (p. ej. un argumento ilegal) se produce al tratar una petición
- **THEN** la respuesta es 500 con `detail` genérico, no un 400 con el mensaje interno de la excepción

### Requirement: Validación reporta todas las violaciones
Cuando una petición incumple validaciones de cuerpo o de parámetros, la respuesta
400 SHALL ser un `ProblemDetail` cuyo `detail` contiene el primer mensaje de
violación y que incluye la extensión `errors`: la lista de todas las violaciones
detectadas, cada una con su campo y su mensaje.

#### Scenario: Varias violaciones de validación
- **WHEN** un cliente crea una raid con un cuerpo que incumple dos o más validaciones de campo
- **THEN** la respuesta es 400 con `detail` igual al primer mensaje y `errors` contiene una entrada por cada violación, con campo y mensaje

#### Scenario: Una sola violación de validación
- **WHEN** un cliente crea una raid con un cuerpo que incumple una única validación de campo
- **THEN** la respuesta es 400 con `detail` igual al mensaje de esa violación y `errors` contiene exactamente una entrada