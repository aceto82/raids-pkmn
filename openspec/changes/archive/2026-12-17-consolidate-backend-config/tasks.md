# Tasks

## 1. Consolidación de la configuración

- [x] 1.1 Volcar al `application.yml` todas las claves de `application.properties` (`server.port`, `spring.datasource.*` con sus placeholders `RAIDS_DB_*`, `spring.jpa.hibernate.ddl-auto`, `spring.flyway.locations` y `pokemon.api.*`), conservando los comentarios con historia (referencias a los changes de origen) y sin duplicar `spring.application.name`; verificar que el YAML parsea
- [x] 1.2 Eliminar `application.properties` y verificar el arranque real: backend con el `.env` del repositorio levanta y resuelve el datasource (responde a una petición), y un override por variable de entorno (p. ej. `RAIDS_DB_PORT` apuntando a un puerto cerrado) cambia el comportamiento esperable (fallo de conexión)

## 2. Verificación

- [x] 2.1 Ejecutar la suite completa `mvn test` en verde (101 tests, sin regresiones)

## Workflow follow-up

- Archivar el change (`openspec archive consolidate-backend-config`) cuando se cumplan los requisitos de revisión del proyecto; el sync añadirá el requirement al spec principal `project-structure`.