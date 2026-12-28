# Spec Delta

## ADDED Requirements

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
