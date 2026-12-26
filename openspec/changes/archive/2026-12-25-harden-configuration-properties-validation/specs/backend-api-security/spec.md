# Spec Delta

## ADDED Requirements

### Requirement: Configuración de seguridad validada al arrancar
El sistema SHALL validar la configuración de seguridad al arrancar y SHALL fallar el arranque si los orígenes permitidos están ausentes, vacíos o contienen valores en blanco. El origen explícito del frontend sigue siendo opcional.

#### Scenario: Arranque sin orígenes permitidos
- **WHEN** la aplicación arranca sin orígenes permitidos configurados o con la lista vacía
- **THEN** el arranque falla con un error de configuración visible, en vez de aceptar la configuración y fallar después

#### Scenario: Arranque con origen en blanco
- **WHEN** la aplicación arranca con un origen permitido en blanco
- **THEN** el arranque falla con un error de configuración visible

#### Scenario: Arranque con configuración válida
- **WHEN** la aplicación arranca con al menos un origen permitido válido y sin origen explícito del frontend
- **THEN** el arranque tiene éxito y el origen del frontend se resuelve a partir de los orígenes permitidos

### Requirement: CORS con headers explícitos
El sistema SHALL restringir los headers CORS permitidos a los que el frontend usa (Accept y Content-Type), sin wildcard, manteniendo credenciales y los orígenes configurados.

#### Scenario: Petición cross-origin con headers permitidos
- **WHEN** una petición cross-origin desde un origen permitido usa solo headers permitidos y lleva la cookie de sesión
- **THEN** el sistema procesa la petición y devuelve cabeceras CORS que permiten al frontend usar la sesión

#### Scenario: Petición cross-origin con header no permitido
- **WHEN** una petición cross-origin desde un origen permitido usa un header no incluido en la lista permitida
- **THEN** el sistema no refleja ese header en las cabeceras CORS de respuesta
