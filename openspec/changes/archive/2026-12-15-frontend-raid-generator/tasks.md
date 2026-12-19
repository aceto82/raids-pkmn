# Tasks

## 1. Backend — API de Pokémon

- [x] 1.1 Crear `PokemonInfoRecord` (id, name, spriteUrl, sprites) y los records de respuesta `PokemonSummary`, `PokemonResponse`, `PokemonPageResponse` bajo `com.raids.pkmn.pokemon`; verificar que compilan (`mvn compile`).
- [x] 1.2 Crear `PokemonDataLoader` (`@PostConstruct`) que carga `classpath:pokemons.json`, además de un `pokemons.json` con un conjunto curado de Pokémon (id, name, spriteUrl, sprites.front_default/front_shiny); verificar que la app arranca y que la lista de Pokémon no está vacía.
- [x] 1.3 Crear `PokemonRepository` (interfaz) + `PokemonRepositoryImpl` con búsqueda paginada por nombre (case-insensitive) y `findById`; verificar con tests unitarios.
- [x] 1.4 Crear `PokemonService` (search + get, lanzando `PokemonNotFoundException` cuando falta); verificar que los tests unitarios pasan.
- [x] 1.5 Crear `PokemonController` con `GET /api/v1/pokemons` (search/page/size) y `GET /api/v1/pokemons/{id}`, ambos `@PreAuthorize("isAuthenticated()")`; verificar que compila.
- [x] 1.6 Añadir tests unitarios para `PokemonService` y `PokemonController` (list, search, resultado vacío, detail, not-found y 401 cuando no está autenticado); verificar que `mvn test` pasa.

## 2. Backend — API de Niveles

- [x] 2.1 Crear `NivelInfoRecord` (id, nivel, descripcion, icono) y el record `NivelResponse` bajo `com.raids.pkmn.niveles`; verificar que compilan.
- [x] 2.2 Crear `NivelesDataLoader` (`@PostConstruct`) que carga `classpath:niveles.json`, además de un `niveles.json` con los niveles 1-5 (id, nivel, descripcion, icono); verificar que la app arranca y que la lista de niveles no está vacía.
- [x] 2.3 Crear `NivelesService` (get list) y `NivelesController` con `GET /api/v1/niveles`, `@PreAuthorize("isAuthenticated()")`; verificar que compila.
- [x] 2.4 Añadir tests unitarios para `NivelesService`/`NivelesController` (list y 401 cuando no está autenticado); verificar que `mvn test` pasa.

## 3. Frontend — Setup y dependencias

- [x] 3.1 Añadir `@angular/material` y `@angular/cdk` a `frontend/package.json` y ejecutar `pnpm install`; verificar que la instalación tiene éxito.
- [x] 3.2 Crear `frontend/src/environments/environment.ts` (y `.prod.ts`) con `backendUrl` y `frontendUrl`; verificar que la app compila con los nuevos archivos env.
- [x] 3.3 Configurar `app.config.ts` para proporcionar `HttpClient` (withCredentials), `provideRouter` y los nuevos servicios; verificar que `ng build` tiene éxito.
- [x] 3.4 Añadir estilos globales (importar un theme de Angular Material y estilos base); verificar que la app compila y renderiza.

## 4. Frontend — Servicios

- [x] 4.1 Crear `GymsService` (`listGyms`, `getGym`) usando `HttpClient`; verificar que compila y llama a `/api/v1/gyms`.
- [x] 4.2 Crear `PokemonsService` (`searchPokemons`, `getPokemon`); verificar que compila y llama a `/api/v1/pokemons`.
- [x] 4.3 Crear `NivelesService` (`getNiveles`); verificar que compila y llama a `/api/v1/niveles`.
- [x] 4.4 Crear `GymSelectionService` (signal que contiene el gym seleccionado); verificar que compila y que el signal se actualiza.
- [x] 4.5 Crear `ThemeService` (signal para dark/light, respeta `prefers-color-scheme`); verificar que compila y alterna.
- [x] 4.6 Crear `FormatService.buildFormat(...)` como una función pura y añadir tests unitarios que cubran el texto completo, secciones opcionales, oscuro/shiny y hora 12h; verificar que `ng test` pasa.
- [x] 4.7 Crear `AuthInterceptor` que redirige a `{backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}` en 401; verificar que el interceptor se dispara en una respuesta 401 (unit test).

## 5. Frontend — Página de selección de gym

- [x] 5.1 Crear `GymsComponent` (listar gyms, buscar por nombre/dirección, seleccionar → navegar, copiar coords); verificar que renderiza la lista de gyms y que la selección navega a `/formato`.
- [x] 5.2 Crear `PokemonSearchComponent` (autocomplete sobre `PokemonsService`); verificar que filtra y emite un Pokémon seleccionado.
- [x] 5.3 Cablear el routing (`/` → `GymsComponent`, `/formato` → `GymComponent`); verificar que la navegación funciona.

## 6. Frontend — Página del formulario de raid

- [x] 6.1 Crear `GymComponent` (mapa, campos del formulario, generar, copiar) usando un form group y `GymSelectionService`; verificar que carga el gym seleccionado y muestra el mapa.
- [x] 6.2 Cablear `FormatService` en la acción "Generar formato" y copiar al portapapeles vía CDK; verificar que generar produce el texto esperado y lo copia.
- [x] 6.3 Implementar el prefill del nivel desde `gym.raidLevel` (match `nivel.nivel`); verificar que el campo de nivel se rellena correctamente.
- [x] 6.4 Implementar el toggle shiny que cambia el sprite (normal/shiny); verificar que el sprite se actualiza.

## 7. Frontend — Auth, theme y pulido

- [x] 7.1 Crear `HeaderComponent` (marca, toggle de theme, logout); verificar que el header renderiza y que el theme alterna.
- [x] 7.2 Implementar la aplicación del theme dark/light (switch de theme de Material); verificar que el theme cambia visualmente.
- [x] 7.3 Añadir estados loading/error/empty a la lista de gyms y a la búsqueda de Pokémon; verificar que renderizan en sus respectivos estados.
- [x] 7.4 Añadir un guard en `GymComponent` que redirige a `/` cuando no hay gym seleccionado; verificar que funciona.

## 8. Integración y docs

- [x] 8.1 Ejecutar el stack completo (backend + frontend) y verificar el flujo end-to-end: login → buscar gym → seleccionar → rellenar formulario → generar → copiar; verificar que el texto copiado coincide con la spec.
- [x] 8.2 Actualizar el README para documentar cómo ejecutar el frontend y los nuevos endpoints del backend; verificar que los pasos documentados son correctos.

## Seguimiento del workflow

- Archivar el change cuando se satisfagan los requisitos de revisión del proyecto.
- Verificar el resultado archivado.