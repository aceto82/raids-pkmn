# Tasks

## 1. Infraestructura de base de datos

- [x] 1.1 Añadir servicio `db-raids` (postgres:18.0, BD `db_raids`, puerto host 5434, volumen persistente) a `docker-compose.yml` siguiendo el patrón de `db-keycloak`, y variables `RAIDS_DB_USERNAME`/`RAIDS_DB_PASSWORD` a `.env`; verificar con `docker compose up -d db-raids` que el contenedor arranca healthy y acepta conexión

## 2. Backend: persistencia JPA + Flyway

- [x] 2.1 Añadir dependencias `spring-boot-starter-data-jpa`, driver PostgreSQL y Flyway (con soporte PostgreSQL) al `pom.xml` y configurar datasource + `ddl-auto=validate` en `application.properties`; verificar con `mvn -q compile` que el proyecto compila
- [x] 2.2 Crear entidades JPA `Gym` (id UUID, name, address, city, latitude, longitude; sin raidLevel) y `Nivel` (id UUID, descripcion, icono, estado) con sus repositorios Spring Data; verificar compilación y que el esquema generado por Flyway coincide con las entidades (`ddl-auto=validate` arranca sin errores)
- [x] 2.3 Generar las migraciones `V1__create_schema.sql` y `V2__seed_data.sql` desde `Gimnasios.xlsx` (script desechable): 87 gimnasios con coordenadas separadas en lat/lon y 8 niveles (8 activos + "Nivel 2" inactiva), con UUIDs fijos deterministas; verificar que Flyway aplica ambas migraciones y que los conteos en BD son 87 y 8
- [x] 2.4 Migrar `GymService`/`GymController`/repositorio a JPA: IDs UUID en lista y detalle, eliminación del parámetro `?level=` y de los métodos por raidLevel, 404 para UUID inexistente; verificar con requests autenticados (usuario de pruebas de Keycloak, credenciales fuera de los artifacts): listado paginado, filtro por ciudad, detalle por UUID y 404
- [x] 2.5 Migrar `NivelesService`/`NivelesController` a JPA: listado solo con `estado = 'A'`, respuesta con `id` UUID, `descripcion`, `icono` y `estado`; verificar que "Nivel 2" (inactiva) no aparece en la respuesta
- [x] 2.6 Eliminar `gyms.json`, `niveles.json`, `GymDataLoader`, `NivelesDataLoader` y `GymRepositoryImpl` en memoria; verificar `mvn -q compile` y la suite de tests existente sin errores

## 3. Frontend

- [x] 3.1 Actualizar `models/gym.ts` (id string, sin raidLevel) y `models/nivel.ts` (id string, descripcion, icono, estado; sin campo numérico); verificar `ng build` sin errores de tipos
- [x] 3.2 Actualizar `gym.component.ts` (eliminar `prefillLevel()` y mostrar `nivel.descripcion` en el selector) y `format.service.ts` (línea `Nivel: ${nivel.descripcion}`); verificar que el texto generado con un nivel MEGA incluye "Nivel: MEGA"
- [x] 3.3 Ejecutar `ng build` y `ng test` sin errores; verificar manualmente que el selector de nivel muestra Nivel 1..6, MEGA y ELITE y que no hay precarga al abrir el formulario

## 4. Verificación integral

- [x] 4.1 Verificación E2E completa con un usuario de pruebas de Keycloak (pedir credenciales al usuario; no usar las escritas en el repo): login, listado de gimnasios de Barrancabermeja (87), detalle de un gimnasio por UUID, lista de niveles solo activos, generación de texto con nivel MEGA y copia al portapapeles, en tema claro y oscuro