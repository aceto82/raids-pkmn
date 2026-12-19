# Tasks

## 1. Crear el archivo Docker Compose

- [x] 1.1 Crear `docker-compose.yml` con los servicios Keycloak y PostgreSQL según lo definido en la spec. Verificar que el archivo incluye ...
- [x] 1.2 Asegurar que el archivo esté ubicado en la raíz del proyecto para que pueda ser usado por CI y desarrolladores locales.

## 2. Validar el despliegue

- [x] 2.1 Ejecutar `docker compose up -d` en el directorio que contiene el archivo compose. Verificar que ambos servicios arrancan y están healthy.
- [x] 2.2 Verificar que Keycloak es accesible en el puerto 8181 y que la base de datos PostgreSQL es accesible para Keycloak.
- [x] 2.3 Ejecutar `docker compose down` para detener los servicios y eliminar los contenedores, asegurando que el volumen con nombre persiste para los datos de Postgres.