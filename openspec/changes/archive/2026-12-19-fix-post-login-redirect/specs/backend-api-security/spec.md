# Spec Delta

## ADDED Requirements

### Requirement: Redirección post-login al frontend
Tras completar con éxito el login OAuth 2.0 contra Keycloak, el sistema SHALL redirigir al user-agent a la URL del frontend — la `returnUrl` validada y guardada en la sesión durante el login, o el origen del frontend por defecto si no existe — y NO a una petición de API previamente guardada en el `RequestCache`. La redirección pasa siempre por la raíz del backend (`HomeController`), que resuelve el destino final.

#### Scenario: Sesión caducada con petición de API guardada
- **WHEN** la sesión caduca, el user-agent realiza una petición de API no autenticada (que el `RequestCache` guarda) y completa después el login de Keycloak
- **THEN** el sistema redirige al user-agent a la raíz del backend y de ahí al frontend (`returnUrl` de sesión u origen por defecto), sin aterrizar en la petición de API guardada

#### Scenario: Login sin petición guardada
- **WHEN** el user-agent completa el login de Keycloak sin ninguna petición guardada en el `RequestCache`
- **THEN** el sistema redirige a la raíz del backend y de ahí al frontend (`returnUrl` de sesión u origen por defecto); comportamiento existente, intacto

#### Scenario: returnUrl inválido o ausente
- **WHEN** el login completa y la sesión no tiene una `returnUrl` válida (origen no permitido o ausente)
- **THEN** el sistema redirige al origen del frontend por defecto; comportamiento existente de `HomeController`, intacto