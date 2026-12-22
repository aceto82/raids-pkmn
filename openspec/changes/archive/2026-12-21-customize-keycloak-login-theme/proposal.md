# Proposal

## Why

La página de inicio de sesión que muestra Keycloak expone el título del realm
(`realm.displayName`, con fallback al nombre del realm) en el encabezado de todas
las pantallas de login. Para esta aplicación, una pantalla de autenticación
propia y sin ese título es un requisito de presentación. Hoy no existe ninguna
forma versionada de personalizar ese tema: el realm no define `loginTheme` y el
contenedor no monta ningún directorio de temas.

## What Changes

- Nuevo login theme hijo versionado en el repositorio (`keycloak-themes/raids-pkmn/login/`),
  que hereda de `keycloak` y sobrescribe `template.ftl` eliminando el bloque
  `#kc-header` (el título del realm). El resto del formulario queda intacto.
- `docker-compose.yml`: el servicio `keycloak` monta el directorio de temas en
  `/opt/keycloak/themes` (solo lectura).
- `e2e/keycloak/raid-pkm-realm-realm.json`: el realm exportado declara
  `"loginTheme": "raids-pkmn"`.
- `e2e/scripts/provision-keycloak.mjs`: el provisioning fija el `loginTheme` del
  realm vía la Admin REST de Keycloak, de modo que el tema personalizado se
  aplique también sobre bases de datos ya existentes (el `--import-realm` solo
  importa en el primer arranque), sin configuración manual en consola.

## Capabilities

### New Capabilities

<!-- Ninguna: la personalización del tema de login pertenece a la capacidad
     de despliegue de Keycloak ya existente. -->

### Modified Capabilities

- `keycloak-docker-compose`: se añaden requisitos sobre el login theme
  personalizado (tema versionado montado en el contenedor, asignado al realm,
  encabezado sin título del realm y aplicación idempotente del tema sobre datos
  existentes sin pasos manuales en consola).

## Impact

- Archivos afectados: `docker-compose.yml`, nuevo directorio `keycloak-themes/`,
  `e2e/keycloak/raid-pkm-realm-realm.json` y `e2e/scripts/provision-keycloak.mjs`.
- Sin cambios en backend ni frontend: el flujo de autenticación (redirect del
  frontend al backend y a Keycloak) no se altera; solo cambia la presentación
  de la página de login de Keycloak.
- El `<title>` de la pestaña del navegador queda fuera de alcance (lo define
  cada página de login); solo se oculta el encabezado visible.
- Requiere reiniciar el contenedor de Keycloak tras montar el tema, porque en
  modo `start` los temas se cachean.
