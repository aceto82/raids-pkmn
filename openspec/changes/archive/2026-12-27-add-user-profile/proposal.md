# Proposal

## Why

El backend hoy no tiene ningún modelo de usuario: la identidad autenticada es solo el
`preferred_username` de Keycloak en memoria de sesión, y no existe dónde guardar
preferencias opcionales de la cuenta (ciudad de preferencia, equipo del juego). Sin un
perfil persistido asociado de forma estable a la cuenta de Keycloak, esas preferencias
no pueden ofrecerse ni reutilizarse en el resto de la aplicación.

## What Changes

- Nueva feature backend `com.raids.pkmn.user` (hexagonal-lite, como `raid`, `gym` y
  `level`) con un perfil de usuario por cuenta de Keycloak.
- El perfil se asocia con el **`sub`** (identificador inmutable del ID token de
  Keycloak), no con el `preferred_username`, que puede cambiar. La extracción del `sub`
  se hace solo dentro de esta feature; `raid.created_by`, `gym.created_by`, las
  confirmaciones y `GET /api/v1/me` siguen usando `preferred_username` para mostrar.
- El usuario autenticado puede consultar y actualizar sus datos opcionales:
  - **Ciudad de preferencia**: texto libre, opcional.
  - **Equipo** de la cuenta principal en el juego: `RED`, `YELLOW` o `BLUE`, opcional.
- Migración Flyway `V8__create_user_profile.sql` con la tabla del perfil.
- Endpoints autenticados sobre la identidad del `Principal` (nunca del cuerpo de la
  petición): `GET /api/v1/users/me` y `PATCH /api/v1/users/me`. La consulta devuelve
  un perfil vacío si el usuario aún no lo creó; la actualización hace upsert perezoso
  (crea el perfil en la primera edición, sin crear nada en el login).
- Sin cambios en frontend en este cambio: la API queda lista para una UI posterior.

## Capabilities

### New Capabilities

- `user-profile`: perfil opcional del usuario autenticado asociado al `sub` de Keycloak
  (ciudad de preferencia y equipo), con consulta y actualización por el propio usuario.

### Modified Capabilities

Ninguna. No se modifican requisitos de specs existentes: `backend-api-security`,
`raid-service` y `gym-service` conservan su comportamiento actual.

## Impact

- **Backend**: nuevo paquete `com.raids.pkmn.user` (`domain`, `application`,
  `adapter/in/web`, `adapter/out/persistence`) y una migración Flyway nueva.
  Sin cambios en `KeycloakOidcUserService`, `KeycloakSecurityConfig` ni en las features
  existentes. Los endpoints nuevos caen bajo la regla `anyRequest().authenticated()`
  ya vigente.
- **Datos**: tabla nueva `user_profile`. No se guarda información sensible: ciudad y
  equipo son preferencias no personales; no se almacenan credenciales ni tokens.
- **Frontend / E2E**: sin cambios en este cambio.
- **API**: dos endpoints nuevos bajo `/api/v1/users/me`; sin cambios ni breaking en los
  existentes.
