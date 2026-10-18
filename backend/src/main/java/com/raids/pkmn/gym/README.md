# Gym API — Raids PKMN

API REST de consulta de gimnasios de Pokémon GO. Los datos se cargan al arrancar la aplicación desde `src/main/resources/gyms.json` (no hay base de datos). Para añadir o modificar gimnasios basta con editar ese archivo.

Base URL: `http://localhost:8080/api/v1/gyms`

## Endpoints

### `GET /api/v1/gyms`

Lista gimnasios con paginación y filtrado opcional.

| Query param | Tipo    | Requerido | Default | Descripción                        |
|-------------|---------|-----------|---------|------------------------------------|
| `city`      | string  | No        | —       | Filtra por ciudad (coincidencia exacta) |
| `level`     | integer | No        | —       | Filtra por nivel de raid (1-5)     |
| `page`      | integer | No        | `0`     | Página (base 0)                    |
| `size`      | integer | No        | `20`    | Tamaño de página                   |

Ejemplo: `GET /api/v1/gyms?city=Madrid&level=5&page=0&size=10`

**Respuesta 200:**

```json
{
  "content": [
    {
      "id": 1,
      "name": "Parque del Retiro - Palacio de Cristal",
      "address": "P.º de España, 5, 28008 Madrid",
      "city": "Madrid",
      "raidLevel": 5,
      "coordinates": {
        "latitude": 40.4153,
        "longitude": -3.6845
      }
    }
  ],
  "totalPages": 1,
  "totalElements": 1,
  "pageNumber": 0,
  "pageSize": 10
}
```

### `GET /api/v1/gyms/{id}`

Devuelve el detalle de un gimnasio por su ID.

**Respuesta 200:**

```json
{
  "id": 1,
  "name": "Parque del Retiro - Palacio de Cristal",
  "address": "P.º de España, 5, 28008 Madrid",
  "city": "Madrid",
  "raidLevel": 5,
  "coordinates": {
    "latitude": 40.4153,
    "longitude": -3.6845
  }
}
```

**Respuesta 404** (gimnasio inexistente):

```json
{
  "status": 404,
  "message": "No se encontró el gimnasio con id 999"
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
├── data/GymDataLoader      # Carga gyms.json al arrancar (classpath)
├── model/                  # Registros de dominio (GymInfoRecord, GpsCoordinates)
├── repository/             # GymRepository (interfaz) + GymRepositoryImpl (en memoria, Streams)
├── response/               # DTOs de respuesta (GymResponse, GymPageResponse, ErrorResponse)
└── web/                    # GymController (REST) + GymExceptionHandler (404/400)
```
