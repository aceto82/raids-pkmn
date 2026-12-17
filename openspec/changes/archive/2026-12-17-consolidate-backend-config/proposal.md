# Proposal

## Why

El backend coexisten dos archivos de configuración Spring en `backend/src/main/resources/`:
`application.yml` (nombre de la aplicación, import del `.env` vía `spring.config.import`,
registro OAuth2 de Keycloak y `app.security.*`) y `application.properties` (puerto del
servidor, datasource, JPA/Flyway y catálogo Pokémon). La única clave duplicada es
`spring.application.name`, con el mismo valor en ambos, de modo que hoy no hay divergencia
funcional — pero la documentación de Spring Boot establece que, coexistiendo ambos formatos
en la misma ubicación, `.properties` tiene prioridad sobre YAML, y recomienda explícitamente
usar un único formato para toda la aplicación (hallazgo de higiene #11 del informe de
revisión consolidada). Mantener dos archivos divide la configuración en dos lugares y
arriesga que un cambio futuro en el "otro" archivo pase desapercibido.

## What Changes

- Consolidar **toda** la configuración en `backend/src/main/resources/application.yml` y
  eliminar `application.properties`:
  - Del `.properties` pasan al yml: `server.port`, datasource (`spring.datasource.*` con sus
    placeholders `RAIDS_DB_*`), `spring.jpa.hibernate.ddl-auto`, `spring.flyway.locations`
    y `pokemon.api.*`.
  - Se conserva la clave `spring.application.name` única (ya está en el yml).
  - Se conservan los comentarios con historia (referencias a los changes que originaron
    cada bloque) y el mecanismo de import del `.env` (`spring.config.import` con las rutas
    `./.env` y `../.env`), que ya vive en el yml.
- Sin cambios de comportamiento: la única clave compartida hoy (`spring.application.name`)
  tiene el mismo valor en ambos archivos; los overrides por variable de entorno
  (`RAIDS_DB_*`, `KEYCLOAK_*`, `APP_SECURITY_*`) siguen resolviéndose con los placeholders
  existentes dentro del yml.
- Ningún otro archivo referencia `application.properties` (verificado en README, `dev.sh`,
  docker-compose y tests), así que la consolidación es autónoma.

**Fuera de alcance:** perfiles (`application-dev.yml` y compañía — otro asunto de higiene),
`@ConfigurationProperties` para las propiedades sueltas (hallazgo aparte) y la config de
producción del frontend (F1, que es de alcance frontend).

## Capabilities

### New Capabilities

(ninguna)

### Modified Capabilities

- `project-structure`: nuevo requirement — el backend consolida su configuración de Spring
  en un único archivo, con el formato YAML.

## Impact

- **Backend** (`backend/src/main/resources/`): `application.yml` ampliado;
  `application.properties` eliminado. Sin cambios en código Java, tests ni migraciones.
- **Verificación**: suite completa `mvn test` en verde (101 tests); arranque del backend con
  el `.env` del repositorio (flujo de `dev.sh`); comprobación de que un env var override
  (p. ej. `RAIDS_DB_PORT`) sigue surtiendo efecto.
- **Riesgo**: mínimo — consolidación de formato sin cambio de valores; el orden de carga de
  Spring Boot resuelve el yml único sin ambigüedad.