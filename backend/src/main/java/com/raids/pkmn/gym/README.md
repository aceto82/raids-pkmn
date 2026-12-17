# Gym API — Raids PKMN

API REST de consulta de gimnasios de Pokémon GO. Los datos se persisten en PostgreSQL
(base `db_raids`, contenedor `db-raids` del docker-compose) y el esquema/catálogo se
gestionan con migraciones Flyway (`src/main/resources/db/migration`), sembradas desde
`docs/Gimnasios.xlsx` (change migrate-gyms-to-postgres). La aplicación es de solo lectura:
no hay endpoints de escritura.

Base URL: `http://localhost:8080/api/v1/gyms`

## Endpoints

### `GET /api/v1/gyms`

Lista gimnasios con paginación y filtrado opcional por ciudad.

| Query param | Tipo    | Requerido | Default | Descripción                        |
|-------------|---------|-----------|---------|------------------------------------|
| `city`      | string  | No        | —       | Filtra por ciudad (coincidencia exacta) |
| `page`      | integer | No        | `0`     | Página (base 0)                    |
| `size`      | integer | No        | `20`    | Tamaño de página                   |

Ejemplo: `GET /api/v1/gyms?city=Barrancabermeja&page=0&size=10`

**Respuesta 200:**

```json
{
  "content": [
    {
      "id": "c6a9f5fa-86cd-56b4-948b-0daa8e106eee",
      "name": "A M D I S",
      "address": "Calle 54 con Cra 36 (Barrio 1ro de mayo)",
      "city": "Barrancabermeja",
      "coordinates": {
        "latitude": 7.06396,
        "longitude": -73.83995
      }
    }
  ],
  "totalPages": 9,
  "totalElements": 87,
  "pageNumber": 0,
  "pageSize": 10
}
```

### `GET /api/v1/gyms/{id}`

Devuelve el detalle de un gimnasio por su UUID.

**Respuesta 200:**

```json
{
  "id": "c6a9f5fa-86cd-56b4-948b-0daa8e106eee",
  "name": "A M D I S",
  "address": "Calle 54 con Cra 36 (Barrio 1ro de mayo)",
  "city": "Barrancabermeja",
  "coordinates": {
    "latitude": 7.06396,
    "longitude": -73.83995
  }
}
```

**Respuesta 404** (gimnasio inexistente):

```json
{
  "status": 404,
  "message": "No se encontró el gimnasio con id 00000000-0000-0000-0000-000000000000"
}
```

**Respuesta 400** (parámetros inválidos, p. ej. `page=-1`):

```json
{
  "status": 400,
  "message": "Page index must not be less than zero"
}
```

## Estructura

```
com.raids.pkmn.gym
├── entity/Gym               # Entidad JPA (tabla gym, id UUID; sin raidLevel)
├── model/GpsCoordinates     # Record de coordenadas para la respuesta
├── repository/GymJpaRepository  # Spring Data JPA (buscador por ciudad paginado)
├── response/                # DTOs de respuesta (GymResponse, GymPageResponse)
└── web/                     # GymController (REST)
```

El manejo de errores de la API (`ErrorResponse` y `GlobalExceptionHandler`) vive en
`com.raids.pkmn.shared` desde el change harden-pagination-and-exception-handling.