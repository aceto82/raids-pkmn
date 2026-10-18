# Proposal

## Why

Los usuarios de Raids PKMN necesitan consultar y seleccionar gimnasios de Pokémon GO para crear convocatorias de raid. Actualmente no existe un módulo backend para almacenar, consultar ni filtrar la lista de gimnasios disponibles, lo que obliga al frontend a hardcodear o solicitar datos externos.

Se crea un microservicio (módulo) de gimnasios en el backend para exponer una API REST con datos de gimnasios preconfigurados por nivel de raid y ciudad.

## What Changes

- Añade un nuevo módulo `gym-service` dentro del backend Spring Boot.
- Expone endpoints REST para listar, obtener detalle, y buscar gimnasios.
- Gimnasios se cargan desde un recurso JSON inicial (datos de ejemplo).
- No requiere base de datos externa en esta fase.

## Capabilities

### New Capabilities

- `gym-service`: CRUD REST básico para gimnasios de Pokémon GO con filtrado por ciudad y nivel de raid.

### Modified Capabilities

<!-- None yet -->

## Impact

- Backend: nuevo paquete `com.raids.pkmn.gym` con controllers, services, models, y repositorio JSON.
- Ningún cambio de breaking en APIs existentes (no hay APIs actuales).
- Sin nuevas dependencias externas (solo Spring Boot starter web ya presente).
