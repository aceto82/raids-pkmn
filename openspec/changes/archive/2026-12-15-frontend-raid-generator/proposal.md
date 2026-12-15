# Proposal

## Why

El proyecto **Raids PKMN** ya tiene un backend Spring Boot 4 que expone la consulta de gimnasios, pero **no tiene frontend**: el usuario no puede todavía buscar un gimnasio, rellenar los datos de la raid y generar el texto formateado para compartirlo. Además, el frontend depende de datos de **Pokémon** y de **niveles de incursión** que el backend aún no sirve. Este cambio construye el frontend en Angular 22 y añade los endpoints de backend que necesita.

## What Changes

- **Nuevo endpoint `GET /api/v1/pokemons`**: lista paginada y buscable de Pokémon (por nombre).
- **Nuevo endpoint `GET /api/v1/pokemons/{id}`**: detalle de un Pokémon con sus sprites (normal y shiny).
- **Nuevo endpoint `GET /api/v1/niveles`**: lista de niveles de incursión (id, número de nivel, descripción, icono, estado).
- **Nuevo frontend Angular 22** (componentes standalone, signals, `@if`/`@for`):
  - Página de selección de gimnasio (buscar, listar, seleccionar y navegar al formulario).
  - Página del formulario de la raid (jefe, nivel, tipo normal/oscuro, color del gimnasio, clima, ronda, hora, cantidad confirmados).
  - Generación del **texto formateado** de la raid y **copiado al portapapeles** con un clic.
  - Mapas de OpenStreetMap y sprites del Pokémon en el formulario.
- **Capa fina de autenticación**: el frontend redirige al login de Keycloak al recibir `401` y expone un logout. La sesión la gestiona el backend (cookie JSESSIONID).
- **Diseño moderno** con Angular Material 22, responsive y con **modo oscuro**.

## Capabilities

### New Capabilities
- `pokemon-service`: API REST de consulta de Pokémon (lista paginada y buscable, y detalle con sprites).
- `niveles-service`: API REST de consulta de niveles de incursión.
- `frontend`: la aplicación web en Angular 22 (selección de gimnasio, formulario de la raid, generación del texto formateado, copiado al portapapeles, autenticación fina y tema oscuro).

### Modified Capabilities
- (ninguno). El frontend consume `gym-service` (`/api/v1/gyms`) sin cambiar su comportamiento; no se alteran requisitos existentes.

## Impact

- **Backend**: nuevos controladores, servicios, modelos y respuestas para Pokémon y niveles; carga de datos para ambos. No se modifica `GymController` ni `GymService`.
- **Frontend**: aplicación completa nueva en `frontend/` (componentes, servicios, enrutamiento, interceptor de autenticación, tema).
- **Dependencias nuevas (frontend)**: `@angular/material`, `@angular/cdk` (clipboard), y temas Material.
- **Dependencia de implementación**: el frontend consume los nuevos endpoints de Pokémon/niveles, por lo que esos endpoints deben implementarse antes (o en paralelo) que el frontend; el orden de tareas refleja backend primero.
