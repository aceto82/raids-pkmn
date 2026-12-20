# Proposal

## Why

El proyecto tiene tests unitarios e integración (backend: 159, frontend: 235) con CI, pero el flujo end-to-end completo (login OIDC contra Keycloak → selección de gimnasio → formulario de raid → generar texto → copiar al portapapeles → publicar → confirmar asistencia → tiempo real vía SSE) solo se ha verificado manualmente. No hay red de seguridad automatizada para los flujos que cruzan las tres piezas (Keycloak, backend y frontend), que son justamente las que los tests por capa no cubren: sesión de servidor, redirecciones post-login, portapapeles y difusión SSE entre usuarios.

## What Changes

- Nuevo paquete `e2e/` independiente en la raíz del repositorio (propio `package.json` y lockfile, gestionado con pnpm) con `@playwright/test`. No afecta a los package.json de backend ni de frontend.
- Arranque del stack de pruebas sobre la infraestructura de desarrollo: `globalSetup` levanta `docker compose` (Keycloak + bases de datos) y espera sus health checks; Playwright `webServer` arranca backend (`mvnw spring-boot:run`) y frontend (`pnpm start`) con reutilización de servidores ya existentes en local (`reuseExistingServer`) y `baseURL` configurable por variable de entorno.
- Provisioning de identidades de prueba sin secretos en el repositorio: realm-export versionado (sin credenciales) importado por Keycloak al arrancar, más un script que crea los dos usuarios de pruebas y fija el client secret vía la Admin REST de Keycloak, usando credenciales leídas de variables de entorno (`e2e/.env.e2e`, gitignoreado).
- Autenticación de los tests mediante un proyecto `setup` que hace el login real por UI y guarda el `storageState` en `e2e/.auth/` (gitignoreado), reutilizado por el resto de la suite.
- Suite inicial con dos usuarios de prueba: redirección a login sin sesión; flujo gimnasio → formulario → generar → verificación del contenido del portapapeles; ciclo de vida de una raid (publicar, confirmar, quitar confirmación, borrar por el creador); tiempo real SSE (la raid publicada por un usuario aparece en la lista del segundo usuario sin recargar); y permisos de borrado (el segundo usuario recibe 403 por API y no ve el control de borrado).
- Workflow de CI `e2e-ci.yml` (push a `main` y pull requests) siguiendo las convenciones de `frontend-ci.yml`, con subida del reporte HTML y los traces como artefactos en fallos.
- Modificación del stack de desarrollo: Keycloak arranca con el realm de la aplicación ya provisto (import del realm-export), eliminando la configuración manual del cliente en la consola que hoy documenta el README.
- Actualización del README: la sección "Qué falta" refleja que el E2E existe y se documenta cómo ejecutarlo en local.

Fuera de alcance: E2E contra entornos desplegados (el `baseURL` configurable lo permite en el futuro sin cambios de código), browsers distintos de Chromium, regresión visual y flujos secundarios (tema, atajos de teclado).

## Capabilities

### New Capabilities

- `e2e-testing`: contrato de verificación end-to-end del sistema — stack de pruebas reproducible, identidades de prueba provisionadas sin secretos en el repo, suite inicial de flujos cubiertos y su integration continua.

### Modified Capabilities

- `keycloak-docker-compose`: Keycloak SHALL arrancar con el realm de la aplicación provisto mediante el import de un realm-export versionado sin secretos, de modo que el flujo de autenticación funcione sin configuración manual en la consola (hoy requerida para redirect URIs y post-logout URIs del cliente).

## Impact

- Nuevo código: paquete `e2e/` (configuración de Playwright, `globalSetup`, script de provisioning, realm-export, specs de test) y `.github/workflows/e2e-ci.yml`.
- `docker-compose.yml`: el servicio Keycloak pasa a arrancar con import del realm (cambio de comando/entrypoint de desarrollo).
- `.gitignore`: entradas para `e2e/.auth/` y `e2e/.env.e2e` (y el reporte HTML de Playwright).
- `README.md`: sección de E2E y actualización de "Qué falta".
- Dependencias nuevas solo en `e2e/` (`@playwright/test`); backend y frontend no cambian sus dependencias.
- No se modifica código de aplicación (backend ni frontend): los tests se apoyan en roles, labels y URLs existentes.