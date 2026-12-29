# Spec Delta

## MODIFIED Requirements

### Requirement: Las identidades de prueba se provisionan sin dejar secretos en el repositorio
El sistema SHALL provisionar en tiempo de ejecución las identidades de prueba (usuarios) y el secreto del cliente que utiliza la suite, a partir de credenciales leídas de variables de entorno (archivo de entorno gitignoreado o variables exportadas). El repositorio SHALL contener únicamente artefactos sin secretos (export del realm y script de provisioning). No SHALL commitarse credenciales, contraseñas ni secretos, incluso de usuarios de prueba. En la ejecución de CI, las credenciales SHALL leerse de GitHub Secrets; ningún workflow versionado SHALL contener credenciales literales de las identidades de prueba.

#### Scenario: Artefactos versionados sin secretos
- **WHEN** se inspeccionan los archivos versionados del repositorio relacionados con las pruebas end-to-end
- **THEN** no contienen credenciales, contraseñas, tokens ni secretos de ningún tipo

#### Scenario: Provisioning en el primer arranque
- **WHEN** la suite se ejecuta contra un Keycloak que aún no tiene el realm ni los usuarios de prueba
- **THEN** el provisioning crea el realm, el cliente y los usuarios de prueba antes de ejecutar los tests

#### Scenario: Faltan credenciales de prueba
- **WHEN** la suite se ejecuta sin las variables de entorno con las credenciales de los usuarios de prueba
- **THEN** la suite falla con un mensaje claro y accionable que indica qué falta, sin exponer ningún secreto

#### Scenario: Credenciales de CI desde GitHub Secrets
- **WHEN** la integración continua ejecuta la suite end-to-end
- **THEN** las credenciales de las identidades de prueba llegan desde GitHub Secrets y el workflow versionado no contiene ningún literal de credenciales
