# Spec Delta

## ADDED Requirements

### Requirement: Tolerancia a eventos malformados del stream de eventos
El sistema SHALL procesar los eventos del stream SSE de forma tolerante: si un evento llega con un payload que no puede interpretarse (datos no válidos o forma inesperada), la app SHALL omitir ese evento y registrar un aviso, sin interrumpir la conexión ni el procesamiento de los eventos posteriores.

#### Scenario: Evento con payload inválido
- **WHEN** el stream entrega un evento cuyos datos no son un JSON válido
- **THEN** la app registra un aviso, omite ese evento y mantiene la conexión

#### Scenario: Eventos posteriores siguen funcionando
- **WHEN** después de omitir un evento malformado llega un evento válido del stream
- **THEN** la app lo procesa con normalidad (p. ej. actualiza la lista de raids o muestra la notificación)

### Requirement: Indicador visual del estado de la conexión en tiempo real
Cuando la conexión al stream de eventos no está activa después de haberse establecido al menos una vez, la app SHALL informar visualmente al usuario de que las actualizaciones en tiempo real están interrumpidas y de que se está intentando restablecer la conexión. El indicador SHALL desaparecer al restablecerse la conexión.

#### Scenario: La conexión cae tras haber estado activa
- **WHEN** la conexión al stream de eventos se cae después de haberse establecido
- **THEN** la app muestra un indicador visual informando de que las actualizaciones en tiempo real están interrumpidas

#### Scenario: Sin parpadeo en la carga inicial
- **WHEN** la app carga por primera vez y la conexión al stream aún no se ha establecido
- **THEN** la app no muestra el indicador (evita parpadeo antes del primer intento de conexión)

#### Scenario: La conexión se restablece
- **WHEN** la conexión al stream de eventos se restablece tras una caída
- **THEN** el indicador visual desaparece
