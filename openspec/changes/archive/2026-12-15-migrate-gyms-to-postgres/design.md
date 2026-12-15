# Design

## Context

Ver proposal.md (Why) y los artifacts del change. Hoy gym y niveles se cargan de JSON empaquetados en memoria (`GymDataLoader`, `NivelesDataLoader`) con IDs numéricos; `Gym` tiene `raidLevel`. El backend no tiene ninguna base de datos para datos de aplicación (el PostgreSQL de docker-compose es solo de Keycloak, puerto 5433). `deploy.sh` lanza el backend con `spring-boot:run` sin contenedores. `Gimnasios.xlsx` (raíz del repo) contiene la hoja "datos" (87 gimnasios de Barrancabermeja: Nombre, Direccion, Coordenadas "lat, lon", Ciudad) y la hoja "niveles" (8 filas: Descripcion, Icono, Estado A/I; "Nivel 2" está inactiva). El frontend usa `gym.raidLevel` para precargar el nivel (decisión D8 del change original) y `nivel.nivel` (numérico) en el select y en el texto generado.

## Goals / Non-Goals

**Goals:**
- Persistir gimnasios y niveles en PostgreSQL con entidades JPA e IDs UUID.
- Sembrar el catálogo real desde `Gimnasios.xlsx` mediante Flyway, con UUIDs estables.
- Eliminar `raidLevel` del modelo de gimnasio y su filtro `?level=` de la API.
- API de niveles: solo activos, con `descripcion`/`icono`/`estado`, sin campo numérico.
- Alinear frontend y specs con el nuevo modelo.

**Non-Goals:**
- No se toca pokemon-service (sigue en JSON en memoria; sus IDs numéricos se conservan).
- No se cambia Keycloak, la autenticación ni el flujo de login/logout.
- No se crea UI de administración de datos (los datos entran por migración, no por API de escritura).
- No se migra el texto generado más allá de la línea de nivel.

## Decisions

### D1: PostgreSQL como servicio nuevo en docker-compose (`db-raids`)
Servicio `db-raids` (imagen `postgres:18.0`, mismo patrón que `db-keycloak`), BD dedicada (`db_raids`), credenciales vía `.env` (`RAIDS_DB_USERNAME`/`RAIDS_DB_PASSWORD`), puerto host **5434** (5433 ya lo ocupa Keycloak) y volumen persistente.
*Alternativa:* segunda BD dentro del contenedor `db-keycloak`. Descartada: acopla datos de app a la BD de Keycloak y complica credenciales/backup.
*Alternativa:* H2 embebida. Descartada: el usuario eligió PostgreSQL explícitamente.

### D2: Spring Data JPA + Flyway, esquema gestionado por migraciones
Dependencias `spring-boot-starter-data-jpa`, `org.postgresql:postgresql` y `spring-boot-starter-flyway` (o `flyway-core` + `flyway-database-postgresql`). `spring.jpa.hibernate.ddl-auto=validate` (o `none`): el esquema lo crean las migraciones, no Hibernate.
*Alternativa:* Spring Data JDBC o JDBC plano. Descartada: JPA es la convención estándar y el modelo es simple.

### D3: IDs UUID fijos en el seed
Columna `id UUID` en ambas tablas. La migración seed inserta UUIDs concretos y deterministas (generados una vez al convertir el xlsx, por ejemplo v5/v4 fijos) en lugar de `gen_random_uuid()`, para que los IDs sean estables entre entornos y revisables en el diff.

### D4: Seed generado desde el xlsx con dos migraciones
`V1__create_schema.sql` (tablas `gym` y `nivel`) y `V2__seed_data.sql` (87 gimnasios + 8 niveles). El seed se genera leyendo `Gimnasios.xlsx` (openpyxl o parseo stdlib del zip/XML) con un script desechable; el xlsx queda como fuente histórica y el SQL resultante es el artifact versionado. Las coordenadas "lat, lon" se separan en columnas `latitude`/`longitude` (numeric/double) o embebidas; se eligen columnas separadas por consistencia con el modelo actual (`GpsCoordinates`).

### D5: Estado de nivel como columna y filtro en la consulta
Tabla `nivel` con columna `estado` (`A`/`I`, mapeada a un enum o string corto). El repositorio/servicio de niveles consulta solo `estado = 'A'`. La respuesta sigue incluyendo el campo `estado` (el spec lo exige), aunque hoy la API solo devuelva activos.

### D6: Gym sin raidLevel; filtro `?level=` eliminado
La entidad `Gym` no tiene campo `raidLevel`; `GymController` y `GymService` eliminan el parámetro `level` y los métodos `findAllByRaidLevel`/`findAllByCityAndLevel`. El frontend no usaba el filtro, así que no hay ruptura de UI por esto.

### D7: Frontend alineado
- `models/gym.ts`: `id: string`, sin `raidLevel`.
- `models/nivel.ts`: `{ id: string; descripcion: string; icono: string; estado: string }` (sin `nivel` numérico).
- `gym.component.ts`: eliminar `prefillLevel()` (D8 invalidada) y mostrar `nivel.descripcion` en las opciones del select.
- `format.service.ts`: la línea de nivel pasa a `Nivel: ${nivel.descripcion}` ("Nivel: MEGA", "Nivel: ELITE").
- `track gym.id` y las firmas de servicios pasan a string.

### D8: pokemon-service fuera de alcance
`pokemons.json` y su loader siguen igual. Mezclarlo habría ampliado el change sin necesidad (los IDs de pokemon no se citan como UUID y sus sprites dependen del ID numérico en las URLs).

## Risks / Trade-offs

- [El puerto 5434 y las credenciales nuevas requieren actualizar `.env` y la documentación] → seguir el patrón de `db-keycloak` y documentar en README; `.env` está gitignoreado.
- [UUIDs en URLs: si alguien prueba con IDs numéricos antiguos obtendrá 400/404] → comportamiento esperado tras el cambio; los scenarios de spec usan `{uuid}`.
- [Flyway + `ddl-auto=validate` puede fallar si el esquema y las entidades divergen] → mantener `validate` justo para detectar divergencias en arranque; ajustar entidades/migración juntas.
- [El seed se genera con un script desechable: riesgo de error de transcripción del xlsx] → el SQL generado queda versionado y revisable; verificar conteos (87 + 8) y muestreo en tasks.
- [Perder `raidLevel` elimina la precarga de nivel: el usuario deberá elegir nivel siempre] → decisión explícita del usuario (datos reales sin raidLevel).

## Migration Plan

1. Añadir servicio `db-raids` a docker-compose y variables a `.env`; levantar (`docker compose up -d db-raids`).
2. Añadir dependencias al `pom.xml`, entidades, repositorios, configuración de datasource/Flyway y migraciones V1/V2.
3. Eliminar `GymDataLoader`/`NivelesDataLoader`, `GymRepositoryImpl` en memoria (y sus JSON) tras migrar los servicios a JPA.
4. Ajustar frontend (modelos, componente, format service) y verificar con `ng build`/`ng test`.
5. Verificación E2E con usuario de pruebas de Keycloak (credenciales fuera de los artifacts): listado de gimnasios (87, Barrancabermeja), detalle por UUID, niveles solo activos.
Rollback: revertir commits; la BD nueva puede eliminarse con su volumen sin afectar a Keycloak.