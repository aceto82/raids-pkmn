# Raids PKMN

Aplicación web para jugadores de Pokémon GO: publica raids con los datos del gimnasio (ubicación, nivel y horario) y copia el texto formateado de cada raid desde sus tarjetas para compartirlo en WhatsApp, Discord o Telegram y convocar a otros jugadores.

> **Estado:** el backend expone una API REST de gimnasios, Pokémon, niveles, raids (con stream SSE en tiempo real) y perfil de usuario, con documentación OpenAPI y observabilidad (métricas Prometheus, logging estructurado). El frontend (Angular 22) permite seleccionar un gimnasio, publicar la raid, listar las raids activas en tiempo real, confirmar asistencia, copiar el texto formateado desde las tarjetas y gestionar el perfil de usuario. Backend, frontend y E2E tienen CI propio (tests, lint, formato y build), más CodeQL y Dependabot.

## Estado del proyecto

| Parte | Estado |
|-------|--------|
| Backend — API REST de gimnasios, Pokémon y niveles (listado, filtros, detalle) | ✅ Implementado y con tests |
| Backend — API REST de raids (publicar, listar activas, confirmar asistencia, borrar, stream SSE) | ✅ Implementado y con tests |
| Frontend — selección de gimnasio, publicación de raids, listado en tiempo real y confirmación de asistencia | ✅ Implementado |
| Frontend — accesibilidad por teclado de tarjetas, header y mapas (foco visible, `prefers-reduced-motion` y acciones solo desde botones nativos) | ✅ Implementado |
| Documentación OpenAPI (Swagger UI en `/swagger-ui` y documento en `/v3/api-docs`) | ✅ Implementado |
| Creación y moderación de gimnasios (cuota diaria, estados, panel de administración por rol) | ✅ Implementado |
| Autenticación con Keycloak (sesión de servidor, single sign-out) y tema claro/oscuro | ✅ Implementado |
| CI de backend, frontend, E2E e imágenes Docker (GitHub Actions) | ✅ Implementado |
| Pruebas E2E del flujo completo | ✅ Implementado con Playwright (ver [Pruebas end-to-end](#pruebas-end-to-end)) |
| Artefactos y despliegue en contenedores (same-origin vía nginx) | ✅ Implementado (ver [Despliegue de producción](#despliegue-de-producción)) |
| Perfil de usuario opcional (ciudad de preferencia y equipo) con pantalla `/perfil` | ✅ Implementado y con tests |
| Observabilidad (métricas Prometheus, RequestId por petición, logging estructurado) | ✅ Implementado |
| Seguridad de dependencias (Dependabot, CodeQL, schedules semanales) | ✅ Implementado |
| Header con menú de cuenta (avatar) y acciones de gimnasio en submenu | ✅ Implementado |

## Stack

- **Backend:** Java 21, Spring Boot 4.1.1, Maven (wrapper `mvnw`). Gimnasios, niveles y raids persistidos en PostgreSQL (Spring Data JPA + Flyway); el catálogo Pokémon vive en memoria con refresco asíncrono desde PokeAPI. Autenticación OAuth 2.0 / OpenID Connect contra Keycloak, documentación OpenAPI con Springdoc, errores `ProblemDetail` (RFC 9457) y métricas Micrometer expuestas para Prometheus.
- **Frontend:** Angular 22 (zoneless, componentes standalone, signals, `httpResource` y stores `@ngrx/signals`), gestionado con pnpm. El formulario de gimnasio usa Leaflet con tiles de OpenStreetMap para elegir la ubicación y geocodificación inversa (Nominatim) para rellenar dirección y ciudad.
- **Infraestructura de desarrollo:** PostgreSQL 18 y Keycloak 26.8 vía Docker Compose.
- **Despliegue de producción:** imágenes Docker de backend y frontend, nginx same-origin, provisioning idempotente de Keycloak y Prometheus scrapeando las métricas del backend (ver [Despliegue de producción](#despliegue-de-producción)).

## Diseño

El lenguaje visual del frontend no es original: parte de referencias de Figma consultadas durante el desarrollo, reinterpretadas y adaptadas a la app (no son copias pixel-perfect). Las fuentes utilizadas fueron:

- **Fractal Glassmorphism** (header con blur y gradientes) y las páginas web de **Raycast** (estructura de navegación, buscador, grillas de tarjetas y formulario oscuro): base del tema oscuro y de componentes como el buscador de gimnasios, el paginador y el login de Keycloak.
- **Card de extensión de Raycast** (nodo `3003:974`): estructura de las tarjetas de gimnasio.
- **Diseño de Pokédex de la comunidad** (nodo `679-12481`) y la lámina `tipos.svg` (`docs/`): card del jefe de raid, pills de tipos con sus iconos y etiquetas en español.

Las decisiones de adaptación (qué partes se tomaron y qué se omitió, por ejemplo el icono de favorito de la card del jefe) están documentadas en los cambios archivados de `openspec/changes/archive/`.

## Estructura del repositorio

```
.
├── backend/            # API REST (Java 21 + Spring Boot)
├── frontend/           # Aplicación Angular
├── e2e/                # Suite de pruebas end-to-end (Playwright) + provisioning de identidades
├── docker-compose.yml  # Keycloak (+ PostgreSQL de Keycloak) y PostgreSQL de la app (db-raids)
├── docker-compose.prod.yml  # Override de producción: backend, frontend/nginx y provisioning
├── keycloak/           # Provisioning de producción de Keycloak (job one-shot)
├── dev.sh              # Script de arranque en desarrollo local
├── docs/               # Insumos de seed/diseño: Gimnasios.xlsx (catálogo sembrado) y tipos.svg (iconos de tipos)
├── .github/            # CI (backend-ci, frontend-ci, e2e-ci, docker-build-ci y codeql) y dependabot.yml
├── prometheus/         # Config de Prometheus del despliegue de producción
├── revisiones/         # Informes de revisión del proyecto
├── AGENTS.md           # Convenciones del proyecto para agentes
├── LICENSE             # MIT
└── openspec/           # Especificaciones vivas y cambios del proyecto
```

## Requisitos previos

- **JDK 21**
- **Maven** — no hace falta instalarlo: el wrapper `mvnw` de `backend/` descarga la versión fijada (3.10.2)
- **Node.js ≥ 22.22.3 o ≥ 24.15.0** (lo exige Angular 22)
- **pnpm** (`packageManager: pnpm@12.30.1` en `frontend/package.json`)
- **Docker** — para los servicios de desarrollo (Keycloak y PostgreSQL), la suite de tests del backend (Testcontainers) y la suite E2E (Playwright)

## Cómo ejecutar en local

### Servicios de desarrollo

El stack de desarrollo es solo las dependencias externas (la app se arranca a mano con las secciones siguientes):

```bash
cp .env.example .env   # la primera vez: rellena los valores reales (.env está en .gitignore)
docker compose up -d   # Keycloak (puerto 8181), PostgreSQL de Keycloak y PostgreSQL de la app (puerto 5434)
```

Al arrancar, Flyway aplica las migraciones de `backend/src/main/resources/db/migration` (esquema + catálogo sembrado desde `docs/Gimnasios.xlsx`: 94 gimnasios —87 de Barrancabermeja y 7 del área metropolitana de Bucaramanga— y 8 niveles). Gimnasios y niveles se siembran con las migraciones, pero los gimnasios son escribibles vía API: los usuarios crean gimnasios en estado `PENDIENTE` y un administrador los aprueba (moderación). Las raids son el principal dato de escritura (publicación, confirmaciones y borrado vía API). Un job horario elimina las raids cuya hora ocurrió hace más de 24 horas (retención).

### Backend

```bash
cd backend
./mvnw spring-boot:run
```

Queda escuchando en <http://localhost:8080>. Requiere que `db-raids` esté corriendo (`docker compose up -d db-raids`): Flyway crea el esquema y siembra el catálogo al arrancar. La configuración de Keycloak y de la base de datos se toma del `.env` del repositorio o de las variables exportadas en el entorno (con valores locales por defecto); el backend carga automáticamente el `.env` de la raíz al arrancar desde `backend/` o desde la raíz, y las variables exportadas tienen prioridad sobre el archivo.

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

Queda en <http://localhost:4200>. El flujo es: elegir un gimnasio (`/`) → rellenar el formulario de la raid (`/formato`) → publicar la raid → copiar el texto formateado desde su tarjeta en `/raids`. La pantalla de raids (`/raids`) muestra las raids activas en tiempo real con confirmación de asistencia; la búsqueda del listado de gimnasios se enfoca con `Ctrl+K` (`⌘K` en macOS). El menú de cuenta del header (avatar) da acceso al perfil (`/perfil`), donde el usuario autenticado define su ciudad de preferencia y su equipo. Las acciones principales son operables con teclado: la selección de gimnasio y el mapa de una raid se activan desde botones nativos, sin depender del clic en el cuerpo de las tarjetas.

El frontend no guarda tokens: la sesión vive en el backend (cookie `JSESSIONID`). Las peticiones se envían con credenciales y, ante una respuesta `401`, el interceptor redirige a `{backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}`.

### Ambos con el script

```bash
./dev.sh backend       # arranca el backend (bloqueante) -> http://localhost:8080
./dev.sh frontend      # instala dependencias y arranca el dev server con recarga en caliente -> http://localhost:4200
./dev.sh all           # backend en segundo plano (log: .dev/backend.log) + frontend en primer plano; Ctrl+C detiene ambos
```

`dev.sh` es solo para desarrollo local: no compila artefactos de producción ni despliega. Para compilar el frontend sin servirlo, ejecuta `pnpm run build` dentro de `frontend/`.

## Autenticación y seguridad

### Flujo OAuth 2.0 (Keycloak)

El backend gestiona el flujo de authorization code contra Keycloak y autoriza las peticiones con una sesión de servidor (cookie `JSESSIONID`):

| Paso | Endpoint | Descripción |
|------|----------|-------------|
| 1 | `GET /oauth2/authorization/keycloak` | Redirige al formulario de login de Keycloak |
| 2 | `GET /oauth2/callback` | Recibe el authorization code, intercambia tokens y establece la sesión |
| 3 | `GET /api/v1/**` | Requiere la cookie de sesión; sin sesión responde `401 Unauthorized` |
| 4 | `POST /logout` | Invalida la sesión y redirige al logout de Keycloak (single sign-out). Solo acepta POST: un `GET /logout` no procesa el logout |

El endpoint de logout de Keycloak se deriva de `KEYCLOAK_AUTH_URL` y `KEYCLOAK_REALM`: `${KEYCLOAK_AUTH_URL}/realms/${KEYCLOAK_REALM}/protocol/openid-connect/logout`.

Configuración requerida en el cliente `raids-pkmn-backend` del realm:

- **Valid redirect URIs:** `http://localhost:8080/oauth2/callback`
- **Valid post logout redirect URIs:** el origen del frontend (por defecto `http://localhost:4200`, configurable con `APP_SECURITY_FRONTEND_ORIGIN`). El backend envía `id_token_hint` y `post_logout_redirect_uri` al logout de Keycloak; sin el `id_token_hint`, Keycloak muestra una página de confirmación y la sesión SSO sobrevive al logout.

Tras el login, el backend redirige a la raíz (`HomeController`), que devuelve al frontend a la URL de retorno guardada durante el login (validada contra los orígenes permitidos para evitar open redirect) o al origen del frontend por defecto.

### Variables de entorno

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

### CORS y CSRF

El backend responde con `Access-Control-Allow-Origin` del origen permitido y `Access-Control-Allow-Credentials: true`. El frontend envía las peticiones con credenciales (`withCredentials`) para que viaje la cookie de sesión.

La protección CSRF se mantiene activa salvo en `/api/**` (consumida por XHR desde los orígenes permitidos por CORS) y en `/logout` (solo acepta POST; la cookie de sesión `SameSite=Lax` impide el logout forzado cross-site). La decisión completa, con su modelo de amenaza y el disparador para revisitarla (despliegue cross-site), está documentada en el javadoc de `KeycloakSecurityConfig`.

## API REST

Base: `http://localhost:8080/api/v1`

Todas las rutas requieren una sesión autenticada (cookie `JSESSIONID`). Sin sesión válida la API responde `401 Unauthorized`. La documentación interactiva está en `/swagger-ui` y el documento OpenAPI en `/v3/api-docs`; ambos son públicos. El health y las métricas viven en el puerto de management interno (`9000`), sin exposición vía nginx (ver [Despliegue de producción](#despliegue-de-producción)).

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/gyms` | Lista paginada de gimnasios |
| `GET` | `/gyms/cities` | Ciudades del catálogo de gimnasios |
| `GET` | `/gyms/{id}` | Detalle de un gimnasio por UUID (solo `ACTIVO`) |
| `POST` | `/gyms` | Crea un gimnasio en estado `PENDIENTE` (cuota diaria de 20 por usuario) |
| `GET` | `/gyms/mine` | Gimnasios creados por el usuario actual, en cualquier estado (filtros `city`/`search` y paginación) |
| `GET` | `/gyms/mine/cities` | Ciudades de los gimnasios propios |
| `GET` | `/gyms/admin` | Gimnasios por estado (solo administradores) |
| `PUT` | `/gyms/{id}` | Edita un gimnasio (solo administradores) |
| `PUT` | `/gyms/{id}/status` | Cambia el estado de un gimnasio (solo administradores) |
| `GET` | `/me` | Identidad y roles de la sesión actual |
| `GET` | `/users/me` | Perfil del usuario actual (ciudad de preferencia y equipo) |
| `PATCH` | `/users/me` | Actualiza el perfil (campos opcionales; `team` solo `red`, `yellow` o `blue`) |
| `GET` | `/pokemons` | Búsqueda paginada de Pokémon por nombre (filtros `search`, `page`, `size`) |
| `GET` | `/pokemons/{id}` | Detalle de un Pokémon (con tipos y sprites) |
| `GET` | `/levels` | Lista de niveles de raid activos (incluye MEGA y ELITE) |
| `GET` | `/raids` | Lista paginada de raids activas (con conteo de confirmados y si el usuario actual confirmó) |
| `POST` | `/raids` | Publica una raid |
| `POST` | `/raids/{id}/confirm` | Confirma la asistencia del usuario a una raid (idempotente) |
| `DELETE` | `/raids/{id}/confirm` | Quita la confirmación de asistencia (idempotente) |
| `DELETE` | `/raids/{id}` | Elimina una raid (solo el creador) |
| `GET` | `/raids/stream` | Stream SSE de eventos de raids en tiempo real |

Además, `/v3/api-docs` y `/swagger-ui` están expuestos sin sesión. En el puerto de management interno (`9000`) se exponen sin sesión `GET /actuator/health` (con liveness/readiness probes) y `GET /actuator/prometheus`; el resto de la superficie de Actuator no está expuesta.

### Errores

Todos los errores devuelven un cuerpo `ProblemDetail` (RFC 9457) con `status` y `detail`; los errores de validación añaden la extensión `errors` con una entrada `{ "field", "message" }` por violación:

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "No se encontró el gimnasio con id 00000000-0000-0000-0000-000000000000"
}
```

| Código | Cuándo |
|--------|--------|
| `400` | Cuerpo o parámetros de petición inválidos (Bean Validation, paginación negativa, horario de raid fuera de ventana, referencias inexistentes) |
| `401` | Sin sesión válida |
| `403` | Acceso denegado (p. ej. eliminar una raid ajena) |
| `404` | Recurso inexistente (gimnasio, Pokémon, raid o raid ya expirada) |
| `409` | Conflicto de estado: límite de 20 raids activas por usuario alcanzado al publicar |
| `429` | Límite diario de creación de gimnasios alcanzado (20 por día por usuario) |
| `500` | Error interno inesperado (mensaje genérico; el detalle se registra en los logs del servidor) |

### Paginación

`page` (base 0) y `size` están disponibles en los listados. `size` por defecto es `20` y se recorta a un máximo de `100`; los valores negativos se rechazan con `400`. La respuesta paginada usa el shape `{ content, totalPages, totalElements, pageNumber, pageSize }`.

### `GET /gyms`

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `city` | texto | — | Filtra por ciudad (coincidencia exacta) |
| `search` | texto | — | Búsqueda parcial (sin distinguir mayúsculas) por nombre o dirección |
| `page` | entero | `0` | Número de página (base 0) |
| `lat` | decimal | — | Latitud del punto de cercanía (junto con `lng` y `radiusKm`) |
| `lng` | decimal | — | Longitud del punto de cercanía (junto con `lat` y `radiusKm`) |
| `radiusKm` | entero | — | Radio de cercanía en km: solo `10`, `25`, `40` o `55` (junto con `lat` y `lng`) |
| `size` | entero | `20` | Tamaño de página |

Los filtros `city` y `search` son opcionales y combinables. El filtro de cercanía (`lat`, `lng` y `radiusKm`) se envía todo o nada: con él activo se ignora `city`, los resultados se ordenan por cercanía y cada gimnasio incluye `distanceKm`. Respuesta `200`:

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
      "coordinates": { "latitude": 7.06396, "longitude": -73.83995 },
      "status": "ACTIVO",
      "createdBy": null,
      "createdAt": null
    }
  ],
  "totalPages": 5,
  "totalElements": 87,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `GET /gyms/{id}`

Devuelve el detalle de un gimnasio por su UUID, solo si está `ACTIVO` (los `PENDIENTE` e `INACTIVO` responden `404`), o `404` si no existe:

```bash
curl 'http://localhost:8080/api/v1/gyms/00000000-0000-0000-0000-000000000000'
```

```json
{
  "type": "about:blank",
  "title": "Not Found",
  "status": 404,
  "detail": "No se encontró el gimnasio con id 00000000-0000-0000-0000-000000000000"
}
```

### Creación y moderación de gimnasios

`POST /gyms` crea un gimnasio en estado `PENDIENTE` (invisible en el catálogo público hasta su aprobación) y responde `201 Created`. Cuerpo: `name` y `address` (obligatorios, máx. 255 caracteres), `city` (obligatoria, máx. 100) y `latitude`/`longitude` (dentro de `[-90, 90]`/`[-180, 180]`). La cuota es de 20 gimnasios por día por usuario (zona `America/Bogota`): al superarla responde `429`.

`GET /gyms/mine` lista los gimnasios creados por el usuario actual, en cualquier estado. `GET /gyms/cities` devuelve las ciudades del catálogo.

La moderación es exclusiva de administradores (`ROLE_admin`): `GET /gyms/admin` lista los gimnasios (opcionalmente filtrados por `status`: `PENDIENTE`, `ACTIVO` o `INACTIVO`), `PUT /gyms/{id}` edita sus campos (mismo cuerpo que la creación) y `PUT /gyms/{id}/status` cambia su estado con `{ "status": "ACTIVO" }`. Sin el rol, responden `403`.

### Perfil de usuario

`GET /users/me` devuelve el perfil del usuario autenticado y `PATCH /users/me` lo actualiza. El perfil es opcional y se asocia de forma estable al `sub` de Keycloak; solo el propio usuario puede consultarlos y actualizarlos:

```json
{ "preferredCity": "Barrancabermeja", "team": "yellow" }
```

Ambos campos son opcionales en el `PATCH`: un campo omitido o con `null` queda sin definir. Enviar un `team` distinto de `red`, `yellow` o `blue` responde `400`.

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

Lista los niveles de raid **activos** (los inactivos del catálogo se filtran), en el orden del catálogo. Incluye niveles numéricos y especiales (MEGA, ELITE); no hay campo numérico de nivel. Los nombres de campo van en inglés, coherentes con el resto de la API (la persistencia conserva los nombres físicos en español):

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

Lista las raids **activas**: las cuya hora establecida es futura o ocurrió hace menos de 20 minutos (una raid permanece activa hasta 20 minutos después de su hora). Paginadas en servidor y ordenadas por hora; cada elemento incluye los datos del gimnasio y del nivel, los sprites del jefe, el conteo de confirmados (`initialConfirmed` más las confirmaciones hechas en la app) y si el usuario actual confirmó. Respuesta `200`:

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `city` | texto | — | Filtra por ciudad (coincidencia exacta) |
| `lat` | decimal | — | Latitud del punto de cercanía (junto con `lng` y `radiusKm`) |
| `lng` | decimal | — | Longitud del punto de cercanía (junto con `lat` y `radiusKm`) |
| `radiusKm` | entero | — | Radio de cercanía en km: solo `10`, `25`, `40` o `55` (junto con `lat` y `lng`) |
| `page` | entero | `0` | Número de página (base 0) |
| `size` | entero | `20` | Tamaño de página (se recorta a `100`) |

Con el filtro de cercanía activo se ignora `city`, las raids se ordenan por cercanía al gimnasio y cada una incluye `distanceKm`:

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

Publica una raid. Respuesta `201 Created` con la raid creada; difunde el evento `raid_created` a los clientes conectados al stream SSE (tras el commit de la transacción).

| Campo | Tipo | Descripción |
|-------|------|-------------|
| `gymId` | UUID | Gimnasio de la raid (obligatorio; debe existir, si no `400`) |
| `bossId` | entero | Número de la Pokédex del jefe (positivo) |
| `bossName` | texto | Nombre del jefe (obligatorio, máximo 255 caracteres) |
| `bossTypes` | lista de textos | Tipos del jefe en claves en inglés (máximo 2; p. ej. `["electric", "flying"]`) |
| `bossShiny` | booleano | Jefe shiny |
| `bossDark` | booleano | Jefe en modo oscuro |
| `levelId` | UUID | Nivel de raid (obligatorio; debe existir, si no `400`) |
| `gymColor` | texto | Color del gimnasio: solo `blue`, `red`, `yellow` o `white` (obligatorio) |
| `weatherBoosted` | booleano | Boost meteorológico |
| `round` | entero | Ronda de la raid (entre 1 y 6) |
| `initialConfirmed` | entero | Confirmados iniciales fuera de la app (entre 1 y 20) |
| `raidTime` | texto ISO-8601 | Hora de la raid con el offset de la zona horaria del cliente (obligatoria) |

La hora se valida contra el reloj del servidor: debe estar entre `ahora` y `ahora + 3 horas`; fuera de esa ventana responde `400`. Además, un usuario no puede tener más de **20 raids activas** simultáneas (anti-spam): al superar el límite la petición responde `409 Conflict`.

Los campos se validan con Bean Validation antes de procesar la petición: un cuerpo con campos obligatorios ausentes, valores fuera de rango o de longitud responde `400` con el cuerpo de error estándar y la raid no se publica.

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

Confirma la asistencia del usuario a una raid activa. Es **idempotente** por usuario: confirmar dos veces no duplica el conteo (la inserción es atómica ante confirmaciones concurrentes). Respuesta `200` con la raid actualizada, o `404` si la raid no existe o ya no está activa. Difunde `raid_attendance_changed` solo cuando el conteo cambia.

### `DELETE /raids/{id}/confirm`

Quita la confirmación de asistencia del usuario. También **idempotente**: si no había confirmado, no modifica el conteo ni difunde eventos. Mismos códigos de respuesta que la confirmación.

### `DELETE /raids/{id}`

Elimina la raid y sus confirmaciones; difunde `raid_deleted`. Solo el creador puede eliminarla: `204 No Content` si se eliminó, `403` si la intenta otro usuario y `404` si no existe.

### `GET /raids/stream`

Stream **SSE** (`text/event-stream`) que difunde en tiempo real los eventos de raids a todos los clientes conectados. El servidor envía un heartbeat cada 30 s y detecta las conexiones muertas; la reconexión la gestiona el cliente (`EventSource` nativo). La entrega lleva backpressure: cada suscriptor tiene una cola acotada y el registro un límite global de conexiones simultáneas (configurables con `app.sse.queue-capacity` y `app.sse.max-subscribers`); al alcanzarse alguno de los límites, abrir el stream responde `503`.

| Evento | Contenido de `data` |
|--------|---------------------|
| `raid_created` | JSON completo de la raid creada (mismo shape que los elementos de `GET /raids`) |
| `raid_attendance_changed` | `{ "raidId": "<uuid>", "confirmedCount": 3 }` |
| `raid_deleted` | `{ "raidId": "<uuid>" }` |

## Datos de la aplicación

Gimnasios y niveles viven en PostgreSQL (`db-raids`, BD `db_raids`) y se siembran con las migraciones Flyway generadas desde `docs/Gimnasios.xlsx`: 94 gimnasios (87 de Barrancabermeja y 7 del área metropolitana de Bucaramanga) y 8 niveles (la API pública solo expone los activos). Los gimnasios creados por usuarios nacen `PENDIENTE` y solo se vuelven visibles tras la aprobación de un administrador. Los IDs son UUID estables (generados con uuid5 a partir del nombre, mismos entre entornos).

Las raids convocadas y sus confirmaciones se persisten en la misma base de datos (migración `V3`), con una retención de 24 horas: un job horario las elimina cuando su hora ocurrió hace más de 24 horas (la primera ejecución, una hora después del arranque).

El perfil opcional de usuario se persiste también en la misma base de datos (migración `V8`), asociado de forma estable al `sub` de Keycloak.

El catálogo Pokémon (`pokemons.json`, 1351 entradas con tipos y sprites) se carga en memoria al arrancar desde el snapshot empaquetado y se refresca de forma asíncrona desde PokeAPI tras el arranque; si la API externa falla, se conserva el snapshot. El refresco se puede desactivar con `pokemon.api.refresh-on-startup=false` (los tests lo hacen así para ser herméticos).

## Tests

Backend:

```bash
cd backend
./mvnw test     # 424 tests: endpoints de seguridad, servicios, controladores, configuración, validación Bean Validation de raids y perfil de usuario
```

Los tests de integración `@SpringBootTest` (controladores y configuración de seguridad) usan un PostgreSQL efímero vía Testcontainers (imagen `postgres:18.0`, la misma del stack de desarrollo): Flyway aplica las migraciones V1–V8 en cada arranque y siembra el catálogo que los tests verifican. La suite no necesita ninguna base de datos preconfigurada — el único prerrequisito es tener Docker disponible. `mvn test` también ejecuta el gate de cobertura JaCoCo (90 % de líneas y 75 % de ramas en el bundle; 85 % de líneas en los paquetes de dominio).

Los tests de seguridad levantan un servidor OIDC simulado, por lo que no necesitan un Keycloak real ni variables de entorno.

Frontend:

```bash
cd frontend
pnpm exec ng test --watch=false
```

458 tests en 52 archivos, ejecutados con Vitest sobre jsdom (sin navegador): cubren los interceptores (autenticación y credenciales), la guarda de selección de gimnasio, el servicio de tiempo real (SSE), los servicios HTTP y de formato, los stores del listado de raids y de gimnasios, los componentes de página (gimnasios, formulario, raids, panel de administración, mis gimnasios y perfil de usuario), la geolocalización y el filtro por cercanía, el header (incluido el menú de cuenta), la raíz de la aplicación, las rutas, la accesibilidad por teclado de tarjetas, header y mapas y los componentes compartidos (pager, estado de lista, píldora de tipo, tarjetas de raid/gimnasio y modal de mapa).

## Pruebas end-to-end

La suite E2E (`e2e/`) ejercita la aplicación completa contra el stack de desarrollo real (Keycloak + PostgreSQL + backend + frontend), sin mocks. Son 23 tests en 11 archivos: 3 de autenticación en el proyecto `setup` y 20 en el proyecto `chromium` (10 specs). Cubre los flujos críticos:

| Spec | Flujo que verifica |
|------|--------------------|
| `auth.spec.ts` | Sin sesión, entrar a la app redirige al login de Keycloak |
| `gym-flow.spec.ts` | Buscar gimnasio → formulario → generar formato → el portapapeles contiene el texto |
| `raid-lifecycle.spec.ts` | Publicar → aparecer en `/raids` → confirmar → quitar confirmación → borrar como creador |
| `realtime.spec.ts` | Un usuario ve, sin recargar, la raid que publica el otro (stream SSE) |
| `permissions.spec.ts` | El secundario ve la raid del principal pero no puede borrarla: sin control en la UI y 403 por API |
| `gym-moderation.spec.ts` | Un usuario crea un gimnasio y un administrador lo aprueba; elegir ubicación con clic en el mapa |
| `nearby-filter.spec.ts` | Filtro de cercanía en gimnasios y raids: radio, orden por cercanía, distancias y permiso denegado |
| `keyboard-a11y.spec.ts` | Selección de gimnasio, modal de mapa, marca del header y marcador de cercanía solo con teclado; el clic en el cuerpo de las tarjetas no ejecuta la acción |
| `a11y-axe.spec.ts` | Accesibilidad automatizada con axe: las páginas principales no reportan violaciones de impacto `serious` o `critical` |
| `registration.spec.ts` | Auto-registro desde la página de login de Keycloak hasta la sesión autenticada (email como identificador) |

### Prerrequisitos

- **Docker**: el `globalSetup` levanta `docker compose` (Keycloak + las dos PostgreSQL) y espera sus health checks.
- **Chromium de Playwright**: si no está instalado, ejecuta `pnpm exec playwright install chromium --with-deps` dentro de `e2e/`.
- **Identidades de prueba** en `e2e/.env.e2e` (sección siguiente).
- **Node.js y pnpm**, con la misma versión que el frontend (`pnpm@12.30.1`).

No hace falta levantar el backend ni el frontend a mano: el `webServer` de Playwright los arranca y, con `reuseExistingServer`, reutiliza los que ya tengas levantados.

### Identidades de prueba

El provisioning crea en Keycloak las tres identidades de prueba (principal, secundario y administrador) desde variables de entorno. Copia la plantilla y rellena solo las credenciales:

```bash
cp e2e/.env.e2e.example e2e/.env.e2e   # e2e/.env.e2e está en .gitignore
```

En `e2e/.env.e2e` solo hay que fijar `E2E_PRIMARY_USERNAME`/`E2E_PRIMARY_PASSWORD`, `E2E_SECONDARY_USERNAME`/`E2E_SECONDARY_PASSWORD` y `E2E_ADMIN_USERNAME`/`E2E_ADMIN_PASSWORD`; las variables de infraestructura (`KEYCLOAK_*`) se heredan del `.env` de la raíz, igual que para el backend. El provisioning (`e2e/scripts/provision-keycloak.mjs`) es idempotente: crea o actualiza los usuarios y fija el client secret del cliente del backend en cada ejecución.

### Comandos

```bash
cd e2e
pnpm install
pnpm test        # suite completa: proyecto setup (login) + proyecto chromium (specs)
pnpm test:ui     # modo interactivo con la UI de Playwright
pnpm report      # abre el reporte HTML del último run
pnpm provision   # provisioning manual de identidades (útil para depurar)
pnpm e2e:down    # destruye la infraestructura de compose

# Un solo spec (proyecto chromium, sin repetir el setup de auth):
pnpm exec playwright test tests/realtime.spec.ts --project=chromium
```

El proyecto `setup` hace el login real por UI de las tres identidades y guarda el `storageState` en `e2e/.auth/` (gitignoreado); el proyecto `chromium` consume ese estado y ejecuta los specs. Los tests son **idempotentes**: cada spec que crea raids las limpia vía API al terminar, de modo que dos ejecuciones consecutivas pasan sin intervención manual.

> **Nota:** los specs localizan los elementos por roles, etiquetas y clases CSS ya existentes (sin `data-testid`) y usan gimnasios y Pokémon del catálogo sembrado; los nombres de gimnasio deben ser lo bastante específicos para identificarlos de forma única.

## Linting y formato

El frontend usa ESLint (con angular-eslint: reglas de TypeScript, plantillas y accesibilidad) y Prettier para el formato:

```bash
cd frontend
pnpm lint          # comprueba el código con ESLint
pnpm format        # aplica el formato Prettier sobre el código
pnpm format:check  # comprueba el formato sin escribir (útil en CI)
```

## Integración continua

GitHub Actions ejecuta en cada push a `main` y en cada pull request (con cancelación del run anterior en la misma ref), más una ejecución semanal programada en los workflows de CI:

- **Backend** (`.github/workflows/backend-ci.yml`): `mvn test` con caché del repositorio Maven. La suite usa Testcontainers, para lo que el runner de Ubuntu trae Docker preinstalado.
- **Frontend** (`.github/workflows/frontend-ci.yml`): los cuatro quality gates — `pnpm lint`, `pnpm format:check`, tests unitarios con Vitest sobre jsdom (sin navegador) y build de producción (valida el `fileReplacements` de `environment.prod.ts`). Instala dependencias con `--frozen-lockfile` y usa la versión de pnpm del campo `packageManager`.
- **E2E** (`.github/workflows/e2e-ci.yml`): levanta el stack de desarrollo en el runner (compose + provisioning de identidades), compila el backend con caché `~/.m2`, arranca backend y frontend con el `webServer` de Playwright y ejecuta la suite en Chromium. Sube el reporte HTML y los resultados (trazos, vídeos y capturas) como artefactos cuando algo falla; las credenciales de las identidades de prueba llegan desde GitHub Secrets (ningún literal versionado) y el job se salta en PRs de forks.
- **CodeQL** (`.github/workflows/codeql.yml`): análisis estático de seguridad de Java y JavaScript/TypeScript en push a `main`, pull requests y schedule semanal; publica las alertas en la pestaña de seguridad del repositorio.
- **Dependabot** (`.github/dependabot.yml`): PRs semanales de actualización de dependencias agrupados por ecosistema (Maven, npm y GitHub Actions), sin majors automáticos; las alertas de vulnerabilidades están activas en el repositorio.
- **Imágenes Docker** (`.github/workflows/docker-build-ci.yml`): construye las imágenes del backend y del frontend en cada push a `main` y en cada pull request para validar los Dockerfiles; no publica imágenes a ningún registro.

## Despliegue de producción

El stack de producción se despliega en contenedores bajo un único origen público: nginx sirve la SPA y proxea `/api`, `/oauth2` y `/realms` al backend y a Keycloak, de modo que la sesión por cookie funciona sin CORS (change `add-production-docker-deployment`).

### Componentes

- `backend/Dockerfile`: multi-stage (Maven → JRE 21 Alpine), usuario no root y healthcheck sobre `/actuator/health`.
- `frontend/Dockerfile`: build de Angular con pnpm (el build-arg `FRONTEND_URL` inyecta el origen público en `environment.prod.ts`) y nginx unprivileged sirviendo el `dist/` con el reverse proxy same-origin (`frontend/nginx.conf`).
- `docker-compose.prod.yml`: override de `docker-compose.yml` (que no se modifica). Añade `backend`, `frontend` y el job one-shot `keycloak-provision`; publica solo el puerto de nginx y deja PostgreSQL y Keycloak accesibles únicamente dentro de la red de Compose.
- `keycloak/provisioning/provision-keycloak-prod.mjs`: job idempotente que, tras el import del realm, fija el secreto del cliente y las redirect/post-logout URIs al origen público (`APP_PUBLIC_URL`). No crea usuarios ni roles.
- `prometheus/prometheus.yml`: config de Prometheus del override de producción: scrapea `backend:9000` (puerto de management interno) por la red de Docker; el dato queda en el volumen `prometheus-data`.

### Ejecutar

```bash
cp .env.example .env   # y fijar APP_PUBLIC_URL, APP_HTTP_PORT y los secretos
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

La aplicación queda en `http://localhost` (o el `APP_HTTP_PORT` configurado). Compose falla antes de arrancar si falta una variable obligatoria (`APP_PUBLIC_URL`, `KEYCLOAK_CLIENT_SECRET`, `KEYCLOAK_ADMIN_PASSWORD`, `RAIDS_DB_*`).

Notas:

- El orden de arranque lo garantizan los healthchecks: `db-*` → `keycloak` → `keycloak-provision` → `backend` → `frontend`.
- TLS no está cubierto: se asume terminación delante de nginx (o un LB externo); hasta entonces `KC_HOSTNAME_STRICT` sigue relajado.
- Rollback: detener el stack con el override (`docker compose -f docker-compose.yml -f docker-compose.prod.yml down`) y volver a `docker compose up -d`; la base de desarrollo no se toca.
- Las URIs de Keycloak se separan en públicas (navegador, vía el proxy: `KEYCLOAK_AUTH_URL`) e internas (token/user-info/JWK desde la red de Compose: `KEYCLOAK_INTERNAL_URL`).
- Las métricas del backend (`/actuator/prometheus`) se sirven en el puerto de management interno `9000`, accesible solo desde la red de Compose: Prometheus lo scrapea y nginx no lo publica.

## Documentación

- `AGENTS.md` — stack, convenciones y reglas para agentes.
- `openspec/specs/` — especificaciones vivas: `project-structure`, `local-development`, `backend-api-security`, `backend-observability`, `backend-testing`, `api-error-handling`, `api-documentation`, `gym-service`, `niveles-service`, `pokemon-service`, `raid-service`, `user-profile`, `keycloak-docker-compose`, `frontend`, `frontend-ci`, `ci-security`, `e2e-testing` y `production-deployment`.
- `openspec/changes/archive/` — historial de cambios ya implementados.
- `revisiones/` — informes de revisión del proyecto.

## Qué falta

- **Terminación TLS y publicación de imágenes**: el despliegue same-origin ya existe (ver [Despliegue de producción](#despliegue-de-producción)); falta definir la terminación TLS (certificados, `KC_HOSTNAME_STRICT`, HSTS) y, si se desea, publicar las imágenes a un registro (hoy CI solo las construye).