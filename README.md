# Raids PKMN

Aplicación web para jugadores de Pokémon GO: arma el texto de una raid con los datos del gimnasio (ubicación, nivel, horario) para copiarlo y compartirlo en WhatsApp, Discord o Telegram y convocar a otros jugadores.

> **Estado:** el backend expone una API REST de gimnasios, Pokémon y niveles. El frontend (Angular 22) permite seleccionar un gimnasio, rellenar los datos de la raid, generar el texto formateado y copiarlo al portapapeles con un clic.

## Estado del proyecto

| Parte | Estado |
|-------|--------|
| Backend — API REST de gimnasios, Pokémon y niveles (listado, filtros, detalle) | ✅ Implementado y con tests |
| Frontend — Angular 22 | ✅ Implementado: selección de gimnasio, formulario de raid, generación y copiado |
| Generador del texto de raid y copiado al portapapeles | ✅ Implementado |
| Tema claro/oscuro (Material M3) y redirigir a login en 401 | ✅ Implementado |

## Stack

- **Backend:** Java 21, Spring Boot 4.1.1, Maven. Datos en memoria (sin base de datos) y autenticación contra Keycloak.
- **Frontend:** Angular 22, gestionado con pnpm.

## Estructura del repositorio

```
.
├── backend/          # API REST (Java 21 + Spring Boot)
├── frontend/         # Aplicación Angular
├── deploy.sh         # Script de arranque/despliegue
├── AGENTS.md         # Convenciones del proyecto para agentes
└── openspec/         # Especificaciones y cambios del proyecto
```

## Requisitos previos

### Backend con Keycloak

El backend gestiona el flujo OAuth 2.0 / OpenID Connect (authorization code) contra Keycloak y autoriza las peticiones con una sesión de servidor (cookie `JSESSIONID`). Asegúrate de que el contenedor de Keycloak esté corriendo y de que las variables `KEYCLOAK_AUTH_URL`, `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET` estén configuradas (por defecto en `docker-compose.yml` / `.env`). Luego ejecuta:

```bash
docker-compose up -d
./deploy.sh backend
```

El backend carga automáticamente el archivo `.env` de la raíz del repositorio al arrancar desde `backend/` o desde la raíz; las variables exportadas en el entorno tienen prioridad sobre el archivo. Si alguna variable de Keycloak falta, se usan los valores locales por defecto (`http://localhost:8181`, realm `raid-pkm-realm`, cliente `raids-pkmn-backend`).

Flujo de autenticación:

| Paso | Endpoint | Descripción |
|------|----------|-------------|
| 1 | `GET /oauth2/authorization/keycloak` | Redirige al formulario de login de Keycloak |
| 2 | `GET /oauth2/callback` | Recibe el authorization code, intercambia tokens y establece la sesión |
| 3 | `GET /api/v1/**` | Requiere la cookie de sesión; sin sesión responde `401 Unauthorized` |
| 4 | `GET /logout` o `POST /logout` | Invalida la sesión y redirige al logout de Keycloak (single sign-out) |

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

CORS: el backend responde con `Access-Control-Allow-Origin` del origen permitido y `Access-Control-Allow-Credentials: true`. El frontend debe enviar las peticiones con credenciales (`withCredentials`) para que viaje la cookie de sesión. La protección CSRF se mantiene activa salvo en `/api/**`, que es una API de solo lectura consumida por XHR.

## Requisitos previos

- **JDK 21**
- **Maven** (probado con 3.10.0; no hay wrapper `mvnw`)
- **Node.js ≥ 22.22.3 o ≥ 24.15.0** (lo exige Angular 22)
- **pnpm** (`packageManager: pnpm@11.24.0` en `frontend/package.json`)

## Cómo ejecutar en local

### Backend

```bash
cd backend
mvn spring-boot:run
```

Queda escuchando en <http://localhost:8080>. Los gimnasios de ejemplo se cargan al arrancar. La configuración de Keycloak se toma del `.env` del repositorio o de las variables exportadas en el entorno (con valores locales por defecto).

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
./deploy.sh backend    # arranca el backend -> http://localhost:8080
./deploy.sh frontend   # instala y compila el frontend
./deploy.sh all        # backend y frontend
```

`deploy.sh frontend` solo instala dependencias y compila (`pnpm install && pnpm run build`); para trabajar en el frontend en caliente usa `pnpm start`.

## API REST

Base: `http://localhost:8080/api/v1`

Todas las rutas requieren una sesión autenticada (cookie `JSESSIONID`). Sin sesión válida la API responde `401 Unauthorized`.

| Método | Ruta | Descripción |
|--------|------|-------------|
| `GET` | `/gyms` | Lista paginada de gimnasios |
| `GET` | `/gyms/{id}` | Detalle de un gimnasio |
| `GET` | `/pokemons` | Búsqueda paginada de Pokémon por nombre (filtros `search`, `page`, `size`) |
| `GET` | `/pokemons/{id}` | Detalle de un Pokémon (con sprites) |
| `GET` | `/niveles` | Lista de niveles de raid (1-5) |

### `GET /gyms`

| Parámetro | Tipo | Por defecto | Descripción |
|-----------|------|-------------|-------------|
| `city` | texto | — | Filtra por ciudad |
| `level` | entero | — | Filtra por nivel de raid |
| `page` | entero | `0` | Número de página (base 0) |
| `size` | entero | `20` | Tamaño de página |

Los filtros `city` y `level` son opcionales y se pueden combinar. Respuesta `200`:

```bash
curl 'http://localhost:8080/api/v1/gyms?city=Madrid&level=5'
```

```json
{
  "content": [
    {
      "id": 1,
      "name": "Parque del Retiro - Palacio de Cristal",
      "address": "P.º de España, 5, 28008 Madrid",
      "city": "Madrid",
      "raidLevel": 5,
      "coordinates": { "latitude": 40.4153, "longitude": -3.6845 }
    }
  ],
  "totalPages": 1,
  "totalElements": 1,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `GET /gyms/{id}`

Devuelve el detalle de un gimnasio o `404` si no existe:

```bash
curl 'http://localhost:8080/api/v1/gyms/999'
```

```json
{ "status": 404, "message": "No se encontró el gimnasio con id 999" }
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
      "id": 1,
      "name": "Pikachu",
      "spriteUrl": "https://raw.githubusercontent.com/PokeAPI/sprites/master/pokemon/1.png"
    }
  ],
  "totalPages": 1,
  "totalElements": 1,
  "pageNumber": 0,
  "pageSize": 20
}
```

### `GET /pokemons/{id}`

Devuelve el detalle de un Pokémon con sus sprites (normal y shiny) o `404` si no existe:

```bash
curl 'http://localhost:8080/api/v1/pokemons/1'
```

```json
{
  "id": 1,
  "name": "Pikachu",
  "sprites": {
    "front_default": "https://raw.githubusercontent.com/PokeAPI/sprites/master/pokemon/1.png",
    "front_shiny": "https://raw.githubusercontent.com/PokeAPI/sprites/master/pokemon/1-shiny.png"
  }
}
```

### `GET /niveles`

Lista de niveles de raid (1-5):

```bash
curl 'http://localhost:8080/api/v1/niveles'
```

```json
[
  { "id": 1, "nivel": 1, "descripcion": "Raid común", "icono": "🥉" },
  { "id": 2, "nivel": 2, "descripcion": "Raid avanzada", "icono": "🥈" },
  { "id": 3, "nivel": 3, "descripcion": "Raid experta", "icono": "🥇" },
  { "id": 4, "nivel": 4, "descripcion": "Raid máxima", "icono": "💎" },
  { "id": 5, "nivel": 5, "descripcion": "Raid legendaria", "icono": "🌈" }
]
```

## Datos de ejemplo

El backend precarga 6 gimnasios desde `backend/src/main/resources/gyms.json`, disponibles sin configuración externa.

## Tests

Backend:

```bash
cd backend
mvn test        # 44 tests (endpoints de seguridad, repositorios, servicios y carga de datos)
```

Los tests de seguridad levantan un servidor OIDC simulado, por lo que no necesitan un Keycloak real ni variables de entorno.

Frontend:

```bash
cd frontend
pnpm test -- --browsers ChromeHeadless --no-source-map --watch=false
```

Cubre el servicio de formato (texto completo, secciones opcionales, oscuro/shiny, hora 12h) y el interceptor de autenticación (redirección en 401).

## Documentación

- `AGENTS.md` — stack, convenciones y reglas para agentes.
- `openspec/specs/` — especificaciones vivas: `project-structure`, `deployment` y `gym-service`.
- `openspec/changes/archive/` — historial de cambios ya implementados.

## Qué falta

- Pruebas E2E automatizadas (Playwright/Cypress) para el flujo completo (login → selección de gimnasio → formulario → generar → copiar). La verificación manual end-to-end ya está realizada y el texto generado coincide con la especificación.
