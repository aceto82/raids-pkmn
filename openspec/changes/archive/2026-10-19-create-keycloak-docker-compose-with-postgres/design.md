# Design

## Context

El proyecto actualmente carece de un mecanismo de despliegue estandarizado y automatizado para Keycloak. La infraestructura existente se basa en comandos Docker run manuales o scripts separados, lo que vuelve engorroso el desarrollo local y los entornos de CI.

## Goals / Non-Goals

**Goals:**

- Proporcionar un único docker-compose.yml que define los servicios Keycloak y PostgreSQL con la configuración adecuada.
- Asegurar que los servicios estén correctamente conectados en red y que se usen volúmenes persistentes para los datos de Postgres.
- Mantener la configuración mínima pero suficiente para el desarrollo local y el uso en CI.

**Non-Goals:**

- Configuración completa de Keycloak más allá del archivo Docker Compose (p. ej., importaciones de realm, usuarios, configs de client).
- Funcionalidades avanzadas de despliegue como escalado, clustering o entornos HA.
- Integración con los pipelines de CI/CD existentes más allá del comando `docker compose up`.

## Decisions

- **Imágenes:** Usar `quay.io/keycloak/keycloak:latest` para Keycloak y `postgres:15` para PostgreSQL.
- **Variables de entorno:** Proporcionar KEYCLOAK_ADMIN y KEYCLOAK_ADMIN_PASSWORD para el acceso de administrador; exponer las credenciales de Postgres vía POSTGRES_USER y POSTGRES_PASSWORD. Keycloak las consumirá a través de sus variables de entorno (`KEYCLOAK_DB_VENDOR`, `KEYCLOAK_DB_USER`, etc.).
- **Volúmenes:** Crear un volumen con nombre `keycloak-data` para la persistencia de datos de PostgreSQL. No se necesita volumen para Keycloak salvo que se requiera configuración personalizada.
- **Red:** Crear una red dedicada `keycloak_net` para aislar los servicios.
- **Puertos:** Exponer Keycloak en el puerto 8181 del host y la db en el puerto 5433.

## Risks / Trade-offs

- **Riesgo de pérdida de datos:** Si se elimina el volumen `keycloak-data`, se perderán los datos de Postgres. Mitigación: documentar el uso del volumen y los procedimientos de backup.
- **Exposición de credenciales:** Las variables de entorno se exponen en el archivo compose. Mitigación: aconsejar usar archivos `.env` o Docker secrets en producción.
- **Compatibilidad de versiones:** Las imágenes elegidas pueden cambiar de comportamiento. Mitigación: fijar los tags de las imágenes o actualizar y probar regularmente.