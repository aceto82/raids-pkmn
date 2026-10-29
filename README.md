# Raids PKMN

Aplicación web para jugadores de Pokémon GO: arma el texto de una raid con los datos del gimnasio (ubicación, nivel, horario) para copiarlo y compartirlo en WhatsApp, Discord o Telegram y convocar a otros jugadores.

> **Estado:** el backend expone ya una API REST de gimnasios. La interfaz de usuario todavía no está implementada, así que hoy el flujo completo (armar el texto y copiarlo) no es posible desde el navegador.

## Estado del proyecto

| Parte | Estado |
|-------|--------|
| Backend — API REST de gimnasios (listado, filtros, detalle) | ✅ Implementado y con tests |
| Frontend — Angular | 🚧 Solo el esqueleto; sin interfaz ni conexión al backend |
| Generador del texto de raid y copiado al portapapeles | ⛔ Pendiente |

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

Variables de entorno:

| Variable | Descripción |
|----------|-------------|
| `KEYCLOAK_AUTH_URL` | URL base del servidor Keycloak (por ejemplo `http://localhost:8181`) |
| `KEYCLOAK_REALM` | Realm que autentica a los usuarios |
| `KEYCLOAK_CLIENT_ID` | Client ID del cliente confidencial |
| `KEYCLOAK_CLIENT_SECRET` | Client secret del cliente confidencial |
| `APP_SECURITY_ALLOWED_ORIGINS` | Orígenes del frontend permitidos para CORS con credenciales. Por defecto `http://localhost:4200`; admite varios separados por comas |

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

Queda en <http://localhost:4200>. Hoy solo muestra el esqueleto de la aplicación.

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

## Datos de ejemplo

El backend precarga 6 gimnasios desde `backend/src/main/resources/gyms.json`, disponibles sin configuración externa.

## Tests

Backend:

```bash
cd backend
mvn test        # 21 tests (endpoints de seguridad, repositorio, servicio y carga de datos)
```

Los tests de seguridad levantan un servidor OIDC simulado, por lo que no necesitan un Keycloak real ni variables de entorno.

Frontend: todavía no hay tests. El proyecto Angular se generó sin archivos `*.spec.ts` ni las dependencias del runner, así que `pnpm test` aún no funciona.

## Documentación

- `AGENTS.md` — stack, convenciones y reglas para agentes.
- `openspec/specs/` — especificaciones vivas: `project-structure`, `deployment` y `gym-service`.
- `openspec/changes/archive/` — historial de cambios ya implementados.

## Qué falta

- Interfaz de usuario para introducir los datos de la raid.
- Generación del texto formateado.
- Copiado al portapapeles en un clic.
