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

- **Backend:** Java 21, Spring Boot 4.1.1, Maven. Datos en memoria (sin base de datos ni servicios externos).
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

Para habilitar la autenticación con Keycloak, asegúrate de que el contenedor de Keycloak esté corriendo y de que las variables de entorno `KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `KEYCLOAK_CLIENT_SECRET` y `KEYCLOAK_AUTH_URL` estén configuradas (por defecto en `docker-compose.yml`). Luego ejecuta:

```bash
docker-compose up -d
cd backend
mvn spring-boot:run
```

La API ahora requerirá un token válido en el encabezado `Authorization: Bearer <token>`. Para probar, puedes usar el token generado por el cliente Keycloak en el panel de administración.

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

Queda escuchando en <http://localhost:8080>. No requiere ninguna configuración: los gimnasios de ejemplo se cargan al arrancar.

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
mvn test        # 23 tests (endpoints, repositorio, servicio y carga de datos)
```

Frontend: todavía no hay tests. El proyecto Angular se generó sin archivos `*.spec.ts` ni las dependencias del runner, así que `pnpm test` aún no funciona.

## Documentación

- `AGENTS.md` — stack, convenciones y reglas para agentes.
- `openspec/specs/` — especificaciones vivas: `project-structure`, `deployment` y `gym-service`.
- `openspec/changes/archive/` — historial de cambios ya implementados.

## Qué falta

- Interfaz de usuario para introducir los datos de la raid.
- Generación del texto formateado.
- Copiado al portapapeles en un clic.
