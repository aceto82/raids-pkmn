# Spec Delta

## ADDED Requirements

### Requirement: Pausa del sondeo de respaldo cuando la pestaña está oculta
El sondeo de respaldo de la lista de raids (cada 60 segundos) SHALL pausarse mientras la pestaña del navegador esté oculta, y al volver a ser visible la app SHALL resincronizar la lista con el servidor antes de reanudar el sondeo, para no seguir consumiendo backend con la pestaña en segundo plano ni mostrar datos obsoletos al volver.

#### Scenario: El sondeo se pausa en segundo plano
- **WHEN** el usuario cambia a otra pestaña y transcurre el intervalo de 60 segundos
- **THEN** la app no realiza peticiones de sondeo al backend mientras la pestaña permanece oculta

#### Scenario: Resincronización al volver a la pestaña
- **WHEN** el usuario vuelve a la pestaña de la app después de haberla dejado oculta
- **THEN** la app resincroniza la lista de raids con el estado actual del servidor y reanuda el sondeo

#### Scenario: El stream SSE sigue siendo la vía principal
- **WHEN** la pestaña vuelve a ser visible y el stream SSE está conectado
- **THEN** la resincronización no duplica actualizaciones ya recibidas por el stream (la lista refleja el estado del servidor sin parpadeos ni entradas duplicadas)

### Requirement: Salida del stream SSE ante sesión caducada
Cuando la conexión al stream de eventos SSE recibe un 401 (sesión caducada o inexistente), la app SHALL cerrar la conexión y redirigir al navegador al login de Keycloak, en línea con el requisito "Autenticación fina", en lugar de reintentar la conexión indefinidamente. Los demás errores de la conexión conservan el comportamiento de reconexión con backoff acotado.

#### Scenario: 401 redirige al login sin reintentar
- **WHEN** el stream de eventos SSE recibe una respuesta 401
- **THEN** la app cierra la conexión, no programa ningún reintento y redirige al login de Keycloak

#### Scenario: Otros errores HTTP siguen con backoff
- **WHEN** el stream de eventos SSE recibe un error distinto de 401 (p. ej. 503)
- **THEN** la app aplica la reconexión con backoff acotado existente y muestra el indicador de conexión interrumpida