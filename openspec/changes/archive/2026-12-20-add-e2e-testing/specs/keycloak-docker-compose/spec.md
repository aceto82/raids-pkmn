# Spec Delta

## ADDED Requirements

### Requirement: Keycloak arranca con el realm de la aplicación provisto
El servicio Keycloak de docker-compose SHALL arrancar con el realm de la aplicación provisto mediante el import de un realm-export versionado sin secretos; el export SHALL definir el realm y el cliente del backend, incluidas sus redirect URIs y post-logout URIs. El secreto del cliente y las credenciales de los usuarios de prueba SHALL fijarse o crearse en tiempo de ejecución desde variables de entorno, de modo que la autenticación funcione sin configuración manual en la consola.

#### Scenario: Primer arranque sin configuración manual
- **WHEN** un desarrollador ejecuta `docker compose up -d` sobre volúmenes nuevos de Keycloak
- **THEN** Keycloak arranca con el realm y el cliente de la aplicación ya creados y el flujo de login funciona sin pasos manuales en la consola

#### Scenario: Export sin secretos
- **WHEN** se inspecciona el realm-export versionado
- **THEN** no contiene secretos de cliente ni contraseñas de usuario

#### Scenario: Reinicios sin perder datos
- **WHEN** Keycloak se reinicia sobre datos existentes
- **THEN** el import no destruye ni duplica el realm ni sus datos existentes