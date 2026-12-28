# backend-api-security Specification

## Purpose
Proporcionar autenticación y control de acceso basado en roles para todos los endpoints de la API del backend usando Keycloak.

## Requirements

### Requirement: Integración con Keycloak
El sistema SHALL integrar Keycloak como proveedor de autenticación mediante el flujo de autorización de OAuth 2.0 gestionado por Spring Security: el backend redirige al user-agent a Keycloak para autenticarse, intercambia el código de autorización por tokens en el callback y autoriza las peticiones de API mediante la sesión de usuario resultante.

#### Scenario: Redirección de login
- **WHEN** un user-agent no autenticado solicita el endpoint de login OAuth 2.0 del backend
- **THEN** el sistema SHALL redirigir al user-agent al endpoint de autorización de Keycloak para el realm y el client configurados

#### Scenario: Autenticación correcta
- **WHEN** Keycloak redirige al user-agent de vuelta al callback del backend con un código de autorización válido
- **THEN** el sistema SHALL intercambiar el código por tokens y establecer una sesión de usuario autenticada para el user-agent

#### Scenario: Petición de API autenticada
- **WHEN** un user-agent con una sesión de usuario válida realiza una petición de API
- **THEN** el sistema SHALL aceptar la petición y procesarla

#### Scenario: Token inválido o ausente
- **WHEN** el callback llega con un código de autorización inválido o ausente
- **THEN** el sistema SHALL rechazar el login y responder con HTTP 401 Unauthorized

#### Scenario: Petición de API no autenticada
- **WHEN** una petición de API no incluye una sesión de usuario válida
- **THEN** el sistema SHALL responder con HTTP 401 Unauthorized

### Requirement: Terminación de la sesión de usuario
El sistema SHALL terminar la sesión de usuario autenticada al hacer logout y coordinar
el single sign-out con Keycloak. El endpoint de logout SHALL aceptar solo peticiones POST;
las peticiones GET al endpoint de logout SHALL NOT procesarse como un logout y SHALL NOT
invalidar la sesión, de modo que una sesión no pueda terminarse por una navegación GET
pasiva o accidental (por ejemplo un recurso embebido o un enlace fraudulento).

#### Scenario: Logout
- **WHEN** un usuario autenticado envía una petición POST al endpoint de logout
- **THEN** el sistema SHALL invalidar la sesión y redirigir al user-agent al
  endpoint de logout de Keycloak, coordinando el single sign-out

#### Scenario: Una petición GET no termina la sesión
- **WHEN** se realiza una petición GET al endpoint de logout
- **THEN** el sistema SHALL NOT procesarla como un logout y la sesión de usuario SHALL
  permanecer válida

### Requirement: Soporte de sesión cross-origin
El sistema SHALL permitir peticiones cross-origin desde los orígenes del frontend configurados y permitir que la cookie de sesión de usuario sea llevada por esas peticiones.

#### Scenario: Petición cross-origin con sesión
- **WHEN** una petición se origina en un origen de frontend permitido y lleva la cookie de sesión de usuario
- **THEN** el sistema SHALL procesar la petición y devolver cabeceras CORS que permiten al frontend usar la sesión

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

### Requirement: Roles de realm de Keycloak en la sesión
El sistema SHALL reconocer los roles de realm de Keycloak (`ROLE_ADMIN`, `ROLE_USER`) de la sesión autenticada y SHALL aplicarlos como autoridades de autorización usando el nombre del rol tal cual, sin añadir prefijos. Un usuario sin rol `ROLE_ADMIN` SHALL actuar como usuario común.

#### Scenario: Sesión con rol admin
- **WHEN** un usuario autenticado con el rol de realm `ROLE_ADMIN` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL aceptar la petición y procesarla

#### Scenario: Sesión sin rol admin en endpoint de administrador
- **WHEN** un usuario autenticado sin el rol de realm `ROLE_ADMIN` realiza una petición a un endpoint restringido a administradores
- **THEN** el sistema SHALL responder con HTTP 403 Forbidden

#### Scenario: Rol asignado fuera de la sesión
- **WHEN** un usuario autenticado no tiene asignado ningún rol de realm en Keycloak
- **THEN** el sistema SHALL tratarlo como usuario común y SHALL no concederle acceso a endpoints de administrador

### Requirement: Identidad y roles del usuario autenticado
El sistema SHALL exponer, para un usuario autenticado, su identidad y los roles de realm que posee, para que el cliente distinga administradores de usuarios comunes.

#### Scenario: Consultar la identidad autenticada
- **WHEN** un usuario autenticado consulta su identidad
- **THEN** la respuesta es HTTP 200 con su identificador de usuario y la lista de sus roles de realm

#### Scenario: Consultar la identidad sin autenticación
- **WHEN** un cliente no autenticado consulta la identidad
- **THEN** la respuesta es HTTP 401 Unauthorized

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

### Requirement: Headers de seguridad explícitos
El sistema SHALL enviar en cada respuesta los headers de seguridad `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer` y `Permissions-Policy` deshabilitando cámara, micrófono y geolocalización, además de `Cache-Control` sin almacenamiento en caché y `X-XSS-Protection` desactivado.

#### Scenario: Respuesta HTTP con headers de seguridad
- **WHEN** un user-agent realiza una petición HTTP al backend, autenticada o no
- **THEN** la respuesta SHALL incluir `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `Permissions-Policy` con `camera=()`, `microphone=()` y `geolocation=()`, `Cache-Control: no-cache, no-store, max-age=0, must-revalidate` y `X-XSS-Protection: 0`

#### Scenario: Petición HTTP sin HSTS
- **WHEN** un user-agent realiza una petición sobre HTTP (sin TLS)
- **THEN** la respuesta SHALL no incluir el header `Strict-Transport-Security`

#### Scenario: Petición HTTPS con HSTS
- **WHEN** un user-agent realiza una petición sobre HTTPS
- **THEN** la respuesta SHALL incluir `Strict-Transport-Security` con `max-age=31536000` e `includeSubDomains`

#### Scenario: Respuesta sin Content-Security-Policy
- **WHEN** un user-agent realiza cualquier petición al backend, incluida la documentación de API
- **THEN** la respuesta SHALL no incluir el header `Content-Security-Policy`

### Requirement: Endpoints públicos de raid por id
El sistema SHALL permitir sin sesión únicamente el detalle público de una raid (`GET /api/v1/raids/{id}`) y la página de compartir (`GET /r/{id}`); el resto de la API, incluido el listado y las mutaciones de raids, SHALL seguir requiriendo autenticación.

#### Scenario: Detalle público sin sesión
- **WHEN** un cliente sin sesión consulta `GET /api/v1/raids/{id}`
- **THEN** el sistema procesa la petición sin redirigir al login

#### Scenario: Página de compartir sin sesión
- **WHEN** un cliente sin sesión consulta `GET /r/{id}`
- **THEN** el sistema responde la página HTML sin redirigir al login

#### Scenario: Listado de raids sin sesión sigue protegido
- **WHEN** un cliente sin sesión consulta el listado `GET /api/v1/raids`
- **THEN** el sistema exige autenticación como hasta ahora
