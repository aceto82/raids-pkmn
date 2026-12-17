# Spec Delta

## ADDED Requirements

### Requirement: Cookie de sesión con atributos endurecidos
El sistema SHALL emitir la cookie de sesión del usuario autenticado (JSESSIONID) con los
atributos `SameSite=Lax` y `HttpOnly` explícitos, configurados en la aplicación y no
delegados al default del navegador. El sistema SHALL operar bajo la premisa de despliegue
same-site entre frontend y API: los requests cross-origin pero same-site (distinto puerto
u host del mismo registrable domain) de los orígenes permitidos continúan llevando la
cookie de sesión, y los requests cross-site no la llevan.

#### Scenario: Atributos de la cookie de sesión
- **WHEN** el sistema establece la sesión de un usuario autenticado
- **THEN** la cookie JSESSIONID se emite con los atributos `SameSite=Lax` y `HttpOnly`

#### Scenario: Sesión transportada en requests cross-origin same-site
- **WHEN** el frontend, desde un origen permitido y same-site con la API, realiza una
  petición con credenciales hacia un endpoint de la API
- **THEN** la petición lleva la cookie de sesión y se procesa con la sesión del usuario
