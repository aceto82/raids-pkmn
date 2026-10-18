# Gym API

REST API for querying Pokémon GO gyms. Data is loaded from `src/main/resources/gyms.json` at startup — edit that file to add or modify gyms.

## Endpoints

### `GET /api/v1/gyms`

List gyms with pagination and optional filters.

| Param  | Type    | Default | Description                    |
|--------|---------|---------|--------------------------------|
| `page` | int     | 0       | Page number (0-based)          |
| `size` | int     | 20      | Page size                      |
| `city` | string  | —       | Filter by city (case-insensitive) |
| `level`| integer | —       | Filter by raid level           |

**Response** `200 OK`:

```json
{
  "content": [
    {
      "id": 1,
      "name": "Plaza Central Gym",
      "address": "123 Main St",
      "city": "Madrid",
      "raidLevel": 3,
      "latitude": 40.42,
      "longitude": -3.7025
    }
  ],
  "totalPages": 1,
  "totalElements": 5,
  "pageNumber": 0,
  "pageSize": 20
}
```

**Errors**: `400 Bad Request` if `page < 0` or `size <= 0`.

### `GET /api/v1/gyms/{id}`

Get a single gym by ID.

**Response** `200 OK`:

```json
{
  "id": 1,
  "name": "Plaza Central Gym",
  "address": "123 Main St",
  "city": "Madrid",
  "raidLevel": 3,
  "latitude": 40.42,
  "longitude": -3.7025
}
```

**Errors**: `404 Not Found` with body `{ "status": 404, "error": "...", "timestamp": "..." }` if the gym does not exist.
