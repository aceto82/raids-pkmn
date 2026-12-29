# Proposal

## Why

En `docker-compose.yml` (base, usado para desarrollo y E2E) los dos servicios
PostgreSQL declaran `restart: unless-stopped`, pero el servicio `keycloak` no
declara ninguna política de reinicio. Si el contenedor de Keycloak se detiene
(crash, reinicio del host, fallo transitorio), queda caído hasta que alguien lo
levanta manualmente, mientras que el resto del stack se recupera solo. El
override de producción (`docker-compose.prod.yml`) ya cubre este caso, por lo
que el gap afecta únicamente al stack base.

## What Changes

- Agregar `restart: unless-stopped` al servicio `keycloak` en
  `docker-compose.yml`, alineándolo con `db-keycloak` y `db-raids`.
- Documentar el comportamiento en la spec `keycloak-docker-compose` con un
  requirement nuevo sobre la política de reinicio del servicio Keycloak en el
  stack base.
- Sin cambios en `docker-compose.prod.yml` (ya define `restart: unless-stopped`
  para `keycloak`), ni en el realm, el provisioning ni las credenciales.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio se apoya en una capability existente. -->

### Modified Capabilities

- `keycloak-docker-compose`: nuevo requirement que exige que el servicio
  `keycloak` del `docker-compose.yml` base declare `restart: unless-stopped`,
  de modo que se recupere automáticamente tras una detención no intencional.

## Impact

- Archivo afectado: `docker-compose.yml` (una línea en el servicio `keycloak`).
- Sin cambios de API, base de datos, realm ni de despliegue de producción.
- Validación: `docker compose config` y, si es posible, `docker compose up -d`
  para confirmar que Keycloak levanta y queda healthy.
