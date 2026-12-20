# Raids PKMN

Aplicación web para jugadores de Pokémon GO: arma el texto de una raid con los datos del gimnasio (ubicación, nivel, horario) para copiarlo y compartirlo en WhatsApp, Discord o Telegram y convocar a otros jugadores.

> **Estado:** el backend expone una API REST de gimnasios, Pokémon, niveles y raids (con stream SSE en tiempo real). El frontend (Angular 22) permite seleccionar un gimnasio, rellenar los datos de la raid, generar el texto formateado y copiarlo al portapapeles con un clic, además de listar las raids activas y confirmar asistencia.

## Estado del proyecto

| Parte | Estado |
|-------|--------|
| Backend — API REST de gimnasios, Pokémon y niveles (listado, filtros, detalle) | ✅ Implementado y con tests |
| Backend — API REST de raids (publicar, listar activas, confirmar asistencia, borrar, stream SSE) | ✅ Implementado y con tests |
| Frontend — Angular 22 | ✅ Implementado: selección de gimnasio, formulario de raid, generación y copiado |
| Frontend — listado de raids en tiempo real (SSE) con confirmación de asistencia | ✅ Implementado |
| Generador del texto de raid y copiado al portapapeles | ✅ Implementado |
| Tema claro/oscuro (Material M3) y redirigir a login en 401 | ✅ Implementado |

## Stack

- **Backend:** Java 21, Spring Boot 4.1.1, Maven. Gimnasios, niveles y raids persistidos en PostgreSQL (Spring Data JPA + Flyway); Pokémon sigue en memoria. Autenticación contra Keycloak.
- **Frontend:** Angular 22, gestionado con pnpm.

## Estructura del repositorio

```
.
├── backend/          # API REST (Java 21 + Spring Boot)
├── frontend/         # Aplicación Angular
├── docker-compose.yml  # Keycloak (+ PostgreSQL de Keycloak) y PostgreSQL de la app (db-raids)
├── docs/             # Insumos de seed/diseño: Gimnasios.xlsx (catálogo sembrado) y tipos.svg (iconos de tipos)
├── dev.sh            # Script de arranque en desarrollo local
├── AGENTS.md         # Convenciones del proyecto para agentes
└── openspec/         # Especificaciones y cambios del proyecto
```

## Requisitos previos

### Backend con Keycloak

El backend gestiona el flujo OAuth 2.0 / OpenID Connect (authorization code) contra Keycloak y autoriza las peticiones con una sesión de servidor (cookie `JSESSIONID`). Asegúrate de que los contenedores estén corriendo (Keycloak y la base de datos de la aplicación, `db-raids`) y de que las variables `KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET` y `RAIDS_DB_USERNAME`/`RAIDS_DB_PASSWORD` estén configuradas (por defecto en `docker-compose.yml` / `.env`). Si no existe `.env`, copia `.env.example` a `.env` y rellena los valores reales (`.env` está en `.gitignore`). Luego ejecuta:

```bash
docker compose up -d
./dev.sh backend
```

Al arrancar, Flyway aplica las migraciones de `backend/src/main/resources/db/migration` (esquema + catálogo sembrado desde `docs/Gimnasios.xlsx`: 87 gimnasios de Barrancabermeja y 8 niveles). Las tablas de catálogo (gimnasios y niveles) son de solo lectura para la aplicación; las raids son el único dato de escritura (publicación, confirmaciones y borrado vía API). Un job programado elimina las raids cuya hora ocurrió hace más de 24 horas (retención).

El backend carga automáticamente el archivo `.env` de la raíz del repositorio al arrancar desde `backend/` o desde la raíz; las variables exportadas en el entorno tienen prioridad sobre el archivo. Si alguna variable de Keycloak falta, se usan los valores locales por defecto (`http://localhost:8181`, realm `raid-pkm-realm`, cliente `raids-pkmn-backend`).

Flujo de autenticación:

| Paso | Endpoint | Descripción |
|------|----------|-------------|
| 1 | `GET /oauth2/authorization/keycloak` | Redirige al formulario de login de Keycloak |
| 2 | `GET /oauth2/callback` | Recibe el authorization code, intercambia tokens y establece la sesión |
| 3 | `GET /api/v1/**` | Requiere la cookie de sesión; sin sesión responde `401 Unauthorized` |
| 4 | `POST /logout` | Invalida la sesión y redirige al logout de Keycloak (single sign-out). Solo acepta POST: un `GET /logout` no procesa el logout |

El endpoint de logout de Keycloak se deriva de `KEYCLOAK_AUTH_URL` y `KEYCLOAK_REALM`: `${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/logout`.

El cliente `raids-pkmn-backend` del realm debe tener registrada la redirect URI `http://localhost:8080/oauth2/callback`.

Para el single sign-out, el backend envía `id_token_hint` y `post_logout_redirect_uri` al endpoint de logout de Keycloak. Por eso el origen del frontend (por defecto `http://localhost:4200`, configurable con `APP_SECURITY_FRONTEND_ORIGIN`) debe estar registrado en **Valid post logout redirect URIs** del cliente. Sin el `id_token_hint`, Keycloak muestra una página de confirmación y la sesión SSO sobrevive al logout.

Variables de entorno:

| Variable | Descripción |
|----------|-------------|
| `KEYCLOAK_AUTH_URL` | URL base del servidor Keycloak (por ejemplo `http://localhost:8181`) |
| `KEYCLOAK_REALM` | Realm que autentica a los usuarios |
| `KEYCLOAK_CLIENT_ID` | Client ID del cliente confidencial |
| `KEYCLOAK_CLIENT_SECRET` | Client secret del cliente confidencial |
| `APP_SECURITY_ALLOWED_ORIGINS` | Orígenes del frontend permitidos para CORS con credenciales. Por defecto `http://localhost:4200`; admite varios separados por comas |
| `APP_SECURITY_FRONTEND_ORIGIN` | Origen del frontend usado como `post_logout_redirect_uri` en el single sign-out. Por defecto `http://localhost:4200` |
| `RAIDS_DB_HOST` / `RAIDS_DB_PORT` / `RAIDS_DB_NAME` | Conexión a PostgreSQL de la app. Por defecto `localhost` / `5434` / `db_raids` |
| `RAIDS_DB_USERNAME` / `RAIDS_DB_PASSWORD` | Credenciales de la base de datos de la app (definidas en `.env`) |

CORS: el backend responde con `Access-Control-Allow-Origin` del origen permitido y `Access-Control-Allow-Credentials: true`. El frontend debe enviar las peticiones con credenciales (`withCredentials`) para que viaje la cookie de sesión. La protección CSRF se mantiene activa salvo en `/api/**` (consumida por XHR desde los orígenes permitidos por CORS) y en `/logout` (solo acepta POST; la cookie de sesión `SameSite=Lax` impide el logout forzado cross-site).

## Requisitos previos

- **JDK 21**
- **Maven** — no hace falta instalarlo: el wrapper `mvnw` de `backend/` descarga la versión fijada (3.10.2)
- **Node.js ≥ 22.22.3 o ≥ 24.15.0** (lo exige Angular 22)
- **pnpm** (`packageManager: pnpm@12.30.1` en `frontend/package.json`)

## Cómo ejecutar en local

### Backend

```bash
cd backend
./mvnw spring-boot:run
```

Queda escuchando en <http://localhost:8080>. Requiere que `db-raids` esté corriendo (`docker compose up -d db-raids`): Flyway crea el esquema y siembra el catálogo al arrancar. La configuración de Keycloak y de la base de datos se toma del `.env` del repositorio o de las variables exportadas en el entorno (con valores locales por defecto).

### Empaquetado del backend

```bash
cd backend
./mvnw package    # fat jar ejecutable en target/
```

El jar repackaged (`spring-boot-maven-plugin`) incluye todas las dependencias y se ejecuta con `java -jar target/raids-pkmn-backend-0.0.1-SNAPSHOT.jar`.

### Frontend

```bash
cd frontend
pnpm install
pnpm start
```

Queda en <http://localhost:4200>. El flujo es: elegir un gimnasio → rellenar el formulario de la raid → generar el texto → copiarlo al portapapeles con un clic.

El frontend no guarda tokens: la sesión vive en el backend (cookie `JSESSIONID`). Las peticiones se envían con credenciales y, ante una respuesta `401`, el interceptor redirige a `{backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}`.

### Ambos con el script

```bash
./dev.sh backend       # arranca el backend (bloqueante) -> http://localhost:8080
./dev.sh frontend      # instala dependencias y arranca el dev server con recarga en caliente -> http://localhost:4200
./dev.sh all           # backend en segundo plano (log: .dev/backend.log) + frontend en primer plano; Ctrl+C detiene ambos
```

`dev.sh` es solo para desarrollo local: no compila artefactos de producción ni despliega. Para compilar el frontend sin servirlo, ejecuta `pnpm run build` dentro de `frontend/`.

## API REST

Base: `http://localhost:8080/api/v1`

Todas las rutas requieren una sesión autenticada (cookie `JSESSIONID`). Sin sesión válida la API responde `401 Unauthorized`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/gyms` | Lista paginada de gimnasios |
| `GET` | `/gyms/{id}` | Detalle de un gimnasio por UUID |
| `GET` | `/pokemons` | Búsqueda paginada de Pokémon por nombre (filtros `search`, `page`, `size`) |
| `GET` | `/pokemons/{id}` | Detalle de un Pokémon (con tipos y sprites) |
| `GET` | `/levels` | Lista de niveles de raid activos (incluye MEGA y ELITE) |
| `GET` | `/raids` | Lista paginada de raids activas (con conteo de confirmados y si el usuario actual confirmó) |
| `POST` | `/raids` | Publica una raid |
| `POST` | `/raids/{id}/confirm` | Confirma la asistencia del usuario a una raid (idempotente) |
| `DELETE` | `/raids/{id}/confirm` | Quita la confirmación de asistencia (idempotente) |
| `DELETE` | `/raids/{id}` | Elimina una raid (solo el creador) |
| `GET` | `/raids/stream` | Stream SSE de eventos de raids en tiempo real |

### `GET /gyms`

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `city` | texto | — | Filtra por ciudad (coincidencia exacta) |
| `search` | texto | — | Búsqueda parcial (sin distinguir mayúsculas) por nombre o dirección |
| `page` | entero | `0` | Número de página (base 0) |
| `size` | entero | `20` | Tamaño de página |

Los filtros `city` y `search` son opcionales y combinables. Respuesta `200`:

```bash
curl 'http://localhost:8080/api/v1/gyms?city=Barrancabermeja'
```

```json
{
  "content": [
    {
      "id": "c6a9f5fa-86cd-56b4-948b-0daa8e106eee",
      "name": "A M D I S",
      "address": "Calle 54 con Cra 36 (Barrio 1ro de mayo)",
      "city": "Barrancabermeja",
      "coordinates": { "latitude": 7.06396, "longitude": -73.83995 }
    }
  ],
  "totalPages": 5,
  "totalElements": 87,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `GET /gyms/{id}`

Devuelve el detalle de un gimnasio por su UUID o `404` si no existe:

```bash
curl 'http://localhost:8080/api/v1/gyms/00000000-0000-0000-0000-000000000000'
```

```json
{ "status": 404, "message": "No se encontró el gimnasio con id 00000000-0000-0000-0000-000000000000" }
```

Una paginación inválida (por ejemplo `?page=-1`) devuelve `400` con el mismo formato de error.

### `GET /pokemons`

Búsqueda paginada de Pokémon por nombre (no distingue mayúsculas).

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `search` | texto | — | Filtro por nombre (opcional) |
| `page` | entero | `0` | Número de página (base 0) |
| `size` | entero | `20` | Tamaño de página |

Respuesta `200`:

```bash
curl 'http://localhost:8080/api/v1/pokemons?search=Pikachu'
```

```json
{
  "content": [
    {
      "id": 25,
      "name": "pikachu",
      "types": ["electric"],
      "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/25.png"
    }
  ],
  "totalPages": 1,
  "totalElements": 1,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `GET /pokemons/{id}`

Devuelve el detalle de un Pokémon con sus tipos y sprites (normal y shiny) o `404` si no existe:

```bash
curl 'http://localhost:8080/api/v1/pokemons/25'
```

```json
{
  "id": 25,
  "name": "pikachu",
  "types": ["electric"],
  "sprites": {
    "front_default": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/25.png",
    "front_shiny": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/shiny/25.png"
  }
}
```

### `GET /levels`

Lista los niveles de raid **activos** (los inactivos del catálogo se filtran). Incluye
niveles numéricos y especiales (MEGA, ELITE); no hay campo numérico de nivel. Los
nombres de campo van en inglés, coherentes con el resto de la API (la persistencia
conserva los nombres físicos en español):

```bash
curl 'http://localhost:8080/api/v1/levels'
```

```json
[
  { "id": "<uuid>", "description": "Nivel 1", "icon": "1️⃣", "status": "A" },
  { "id": "<uuid>", "description": "Nivel 3", "icon": "3️⃣", "status": "A" },
  { "id": "<uuid>", "description": "MEGA", "icon": "Ⓜ️🧬", "status": "A" },
  { "id": "<uuid>", "description": "ELITE", "icon": "💥Elite", "status": "A" }
]
```

### `GET /raids`

Lista las raids **activas**: las cuya hora establecida no ocurrió hace más de 20 minutos (una raid permanece activa 20 minutos tras su hora). Paginadas en servidor; cada elemento incluye los datos del gimnasio y del nivel, los sprites del jefe, el conteo de confirmados (`initialConfirmed` más las confirmaciones hechas en la app) y si el usuario actual confirmó. Respuesta `200`:

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `page` | entero | `0` | Número de página (base 0) |
| `size` | entero | `20` | Tamaño de página (se recorta a `100`) |

```bash
curl 'http://localhost:8080/api/v1/raids?page=0&size=20'
```

```json
{
  "content": [
    {
      "id": "9b7f6c2e-1d3a-4e5f-8a9b-0c1d2e3f4a5b",
      "gym": {
        "id": "c6a9f5fa-86cd-56b4-948b-0daa8e106eee",
        "name": "A M D I S",
        "address": "Calle 54 con Cra 36 (Barrio 1ro de mayo)",
        "city": "Barrancabermeja",
        "coordinates": { "latitude": 7.06396, "longitude": -73.83995 }
      },
      "bossId": 25,
      "bossName": "pikachu",
      "bossTypes": ["electric"],
      "bossShiny": false,
      "bossDark": false,
      "sprites": {
        "front_default": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/25.png",
        "front_shiny": "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/shiny/25.png"
      },
      "level": { "id": "<uuid>", "description": "Nivel 3", "icon": "3️⃣", "status": "A" },
      "gymColor": "yellow",
      "weatherBoosted": false,
      "round": 1,
      "raidTime": "2026-12-16T18:30:00-05:00",
      "confirmedCount": 3,
      "confirmedByMe": true,
      "canDelete": false,
      "createdBy": "jugador"
    }
  ],
  "totalPages": 1,
  "totalElements": 1,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `POST /raids`

Publica una raid. Respuesta `201 Created` con la raid creada; difunde el evento `raid_created` a los clientes conectados al stream SSE.

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `gymId` | UUID | Gimnasio de la raid (obligatorio; debe existir, si no `400`) |
| `bossId` | entero | Número de la Pokédex del jefe (positivo) |
| `bossName` | texto | Nombre del jefe (obligatorio, máximo 255 caracteres) |
| `bossTypes` | lista de textos | Tipos del jefe en claves en inglés (máximo 2; p. ej. `["electric", "flying"]`) |
| `bossShiny` | booleano | Jefe shiny |
| `bossDark` | booleano | Jefe en modo oscuro |
| `levelId` | UUID | Nivel de raid (obligatorio; debe existir, si no `400`) |
| `gymColor` | texto | Color del gimnasio: `blue`, `red`, `yellow` o `white` (obligatorio, máximo 10 caracteres) |
| `weatherBoosted` | booleano | Boost meteorológico |
| `round` | entero | Ronda de la raid (entre 1 y 6) |
| `initialConfirmed` | entero | Confirmados iniciales fuera de la app (entre 1 y 20) |
| `raidTime` | texto ISO-8601 | Hora de la raid con el offset de la zona horaria del cliente (obligatoria) |

La hora se valida contra el reloj del servidor: debe estar entre `ahora` y `ahora + 3 horas`; fuera de esa ventana responde `400`.

Los campos se validan con Bean Validation antes de procesar la petición: un cuerpo con campos obligatorios ausentes, valores fuera de rango o de longitud responde `400` con el cuerpo de error estándar `{"status": 400, "message": "..."}` y la raid no se publica.

```bash
curl -X POST 'http://localhost:8080/api/v1/raids' \
  -H 'Content-Type: application/json' \
  -d '{
    "gymId": "c6a9f5fa-86cd-56b4-948b-0daa8e106eee",
    "bossId": 25,
    "bossName": "pikachu",
    "bossTypes": ["electric"],
    "bossShiny": false,
    "bossDark": false,
    "levelId": "<uuid>",
    "gymColor": "yellow",
    "weatherBoosted": false,
    "round": 1,
    "initialConfirmed": 1,
    "raidTime": "2026-12-16T18:30:00-05:00"
  }'
```

### `POST /raids/{id}/confirm`

Confirma la asistencia del usuario a una raid activa. Es **idempotente** por usuario: confirmar dos veces no duplica el conteo. Respuesta `200` con la raid actualizada, o `404` si la raid no existe o ya no está activa. Difunde `raid_attendance_changed` solo cuando el conteo cambia.

### `DELETE /raids/{id}/confirm`

Quita la confirmación de asistencia del usuario. También **idempotente**: si no había confirmado, no modifica el conteo ni difunde eventos. Mismos códigos de respuesta que la confirmación.

### `DELETE /raids/{id}`

Elimina la raid y sus confirmaciones; difunde `raid_deleted`. Solo el creador puede eliminarla: `204 No Content` si se eliminó, `403` si la intenta otro usuario y `404` si no existe.

### `GET /raids/stream`

Stream **SSE** (`text/event-stream`) que difunde en tiempo real los eventos de raids a todos los clientes conectados. La reconexión la gestiona el cliente (`EventSource` nativo).

| Evento | Contenido de `data` |
|--------|---------------------|
| `raid_created` | JSON completo de la raid creada (mismo shape que los elementos de `GET /raids`) |
| `raid_attendance_changed` | `{ "raidId": "<uuid>", "confirmedCount": 3 }` |
| `raid_deleted` | `{ "raidId": "<uuid>" }` |

## Datos de la aplicación

Gimnasios y niveles viven en PostgreSQL (`db-raids`, BD `db_raids`) y se siembran con
las migraciones Flyway generadas desde `docs/Gimnasios.xlsx`: 87 gimnasios de Barrancabermeja
y 8 niveles (la API solo expone los activos). Los IDs son UUID estables (generados con
uuid5 a partir del nombre, mismos entre entornos). Las raids convocadas y sus
confirmaciones se persisten en la misma base de datos (migración `V3`), con una
retención de 24 horas. El catálogo Pokémon (`pokemons.json`)
sigue cargándose en memoria al arrancar.

## Tests

Backend:

```bash
cd backend
./mvnw test     # 156 tests (endpoints de seguridad, servicios, controladores, configuración y validación Bean Validation de raids)
```

Los tests de integración `@SpringBootTest` (controladores y configuración de seguridad) usan un PostgreSQL efímero vía Testcontainers (imagen `postgres:18.0`, la misma del stack de desarrollo): Flyway aplica las migraciones V1–V4 en cada arranque y siembra el catálogo que los tests verifican. La suite no necesita ninguna base de datos preconfigurada — el único prerrequisito es tener Docker disponible.

Los tests de seguridad levantan un servidor OIDC simulado, por lo que no necesitan un Keycloak real ni variables de entorno.

GitHub Actions ejecuta esta suite en cada push a `main` y en cada pull request (`.github/workflows/backend-ci.yml`).

Frontend:

```bash
cd frontend
# ChromeHeadless necesita CHROME_BIN apuntando a un Chromium/Chrome instalado
CHROME_BIN=/usr/bin/chromium pnpm exec ng test --watch=false --browsers=ChromeHeadless
```

229 tests: cubren los interceptores (autenticación y credenciales), la guarda de selección de gimnasio, el servicio de tiempo real (SSE), los servicios HTTP y de formato, los stores del listado de raids y de gimnasios, los componentes de página (gimnasios, formulario, raids), el header, la raíz de la aplicación, las rutas y los componentes compartidos (pager, estado de lista, píldora de tipo, tarjetas de raid/gimnasio y modal de mapa).

## Linting y formato

El frontend usa ESLint (con angular-eslint: reglas de TypeScript, plantillas y accesibilidad) y Prettier para el formato:

```bash
cd frontend
pnpm lint          # comprueba el código con ESLint
pnpm format        # aplica el formato Prettier sobre el código
pnpm format:check  # comprueba el formato sin escribir (útil en CI)
```

## Documentación

- `AGENTS.md` — stack, convenciones y reglas para agentes.
- `openspec/specs/` — especificaciones vivas: `project-structure`, `local-development`, `backend-api-security`, `backend-testing`, `gym-service`, `niveles-service`, `pokemon-service`, `raid-service`, `keycloak-docker-compose` y `frontend`.
- `openspec/changes/archive/` — historial de cambios ya implementados.

## Qué falta

- Pruebas E2E automatizadas (Playwright/Cypress) para el flujo completo (login → selección de gimnasio → formulario → generar → copiar). La verificación manual end-to-end ya está realizada y el texto generado coincide con la especificación.
