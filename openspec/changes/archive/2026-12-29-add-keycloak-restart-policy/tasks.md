# Tasks

## 1. Política de reinicio en el stack base

- [x] 1.1 Agregar `restart: unless-stopped` al servicio `keycloak` en
      `docker-compose.yml`, espejando la posición de los servicios
      PostgreSQL. Verificar con `docker compose config` que el servicio
      `keycloak` resuelto declara `restart: unless-stopped` y que
      `docker-compose.prod.yml` no requiere cambios.
- [x] 1.2 Levantar el stack base con `docker compose up -d` y confirmar que
      Keycloak queda healthy y accesible en su puerto publicado, sin
      cambios en el comportamiento del import del realm ni de los demás
      servicios.
