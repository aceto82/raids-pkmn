# Proposal

## Why

Hoy el único camino para obtener una cuenta en el realm de la aplicación es
que un administrador la cree manualmente (consola o provisioning de e2e), lo
que bloquea el registro de nuevos jugadores y obliga a intervención manual
para cada alta. Habilitar el auto-registro en Keycloak permite que cualquier
jugador cree su cuenta desde la propia página de login, sin cambios en el
backend ni en el frontend: el registro continúa el mismo flujo de
authorization code que ya maneja Spring Security.

## What Changes

- Habilitar el auto-registro en el realm de la aplicación
  (`registrationAllowed`), con el email como identificador de usuario
  (`registrationEmailAsUsername`) y sin verificación de email
  (`verifyEmail: false`, ya que el despliegue no tiene SMTP configurado).
- Garantizar que la página de registro use el mismo login theme
  personalizado `raids-pkmn` que la página de login, aprovechando la
  herencia por archivo de temas de Keycloak (el `register.ftl` se hereda
  del tema padre `keycloak`, pero `template.ftl` y `login.css` se resuelven
  desde el tema hijo). Solo se añade un `register.ftl` propio si la
  verificación visual detecta desajustes.
- Fijar la configuración de registro de forma idempotente sobre datos
  existentes mediante el script de provisioning de Keycloak, igual que ya
  hace con `loginTheme` (el `--import-realm` solo aplica en el primer
  arranque).
- Añadir cobertura e2e del flujo de registro: un usuario nuevo se registra
  desde la página de login y queda autenticado en la aplicación.
- Renombrar los roles del realm `admin`/`user` a `ROLE_ADMIN`/`ROLE_USER`
  y asignar `ROLE_USER` como rol por defecto de los usuarios nuevos
  (auto-registrados y creados por provisioning), manteniendo
  `ROLE_ADMIN` solo por asignación explícita.
- Ajustar el mapeo de autoridades del backend (la autoridad se toma del
  nombre del rol tal cual, sin prefijar `ROLE_`) y las comprobaciones de
  administrador en backend (`GymController`) y frontend (`isAdmin`).
- Sin cambios en la API REST ni en el flujo OIDC: el enlace de registro
  aparece automáticamente en la página de login de Keycloak y el alta
  completa el mismo flujo OIDC.

## Capabilities

### New Capabilities

_(ninguna: el auto-registro es comportamiento del realm y del tema de
Keycloak, ya cubiertos por capacidades existentes)_

### Modified Capabilities

- `keycloak-docker-compose`: el realm SHALL permitir el auto-registro con
  email como identificador y sin verificación de email, la página de
  registro SHALL usar el mismo login theme personalizado que el login, y
  la configuración de registro SHALL fijarse de forma idempotente sobre
  datos existentes. Además, los roles del realm SHALL renombrarse a
  `ROLE_USER` y `ROLE_ADMIN`, con `ROLE_USER` como rol por defecto.
- `backend-api-security`: el backend SHALL derivar las autoridades de
  sesión del nombre de los roles de realm tal cual (`ROLE_ADMIN`,
  `ROLE_USER`), sin añadir un prefijo `ROLE_`.
- `e2e-testing`: la suite SHALL cubrir el flujo de auto-registro desde la
  página de login hasta la sesión autenticada en la aplicación.

## Impact

- `e2e/keycloak/raid-pkm-realm-realm.json`: campos de registro del realm
  exportado (sin secretos).
- `e2e/scripts/provision-keycloak.mjs`: fijación idempotente de la
  configuración de registro sobre datos existentes.
- `keycloak-themes/raids-pkmn/login/`: solo si la verificación visual lo
  requiere, un `register.ftl` propio.
- `e2e/tests/`: nuevo test de registro (credenciales de prueba generadas
  en tiempo de ejecución, nunca versionadas).
- `backend/`: mapeo de roles en `KeycloakOidcUserService`, comprobación
  `ROLE_ADMIN` en `GymController` y sus tests.
- `frontend/`: `isAdmin` en `current-user.service.ts` (y su spec) pasa a
  revisar `ADMIN` en la respuesta de `/me`.
- Sin impacto en `docker-compose.yml` ni en la API pública. En despliegues
  con realm administrado fuera de este repositorio, la misma configuración
  de registro y de roles debe fijarse en la consola/Admin API.
