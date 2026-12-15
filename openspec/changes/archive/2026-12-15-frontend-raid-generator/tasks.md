# Tasks

## 1. Backend — Pokémon API

- [x] 1.1 Create `PokemonInfoRecord` (id, name, spriteUrl, sprites) and the response records `PokemonSummary`, `PokemonResponse`, `PokemonPageResponse` under `com.raids.pkmn.pokemon`; verify they compile (`mvn compile`).
- [x] 1.2 Create `PokemonDataLoader` (`@PostConstruct`) that loads `classpath:pokemons.json`, plus a `pokemons.json` with a curated set of Pokémon (id, name, spriteUrl, sprites.front_default/front_shiny); verify the app boots and the Pokémon list is non-empty.
- [x] 1.3 Create `PokemonRepository` (interface) + `PokemonRepositoryImpl` with paginated search by name (case-insensitive) and `findById`; verify with unit tests.
- [x] 1.4 Create `PokemonService` (search + get, throwing `PokemonNotFoundException` when missing); verify unit tests pass.
- [x] 1.5 Create `PokemonController` with `GET /api/v1/pokemons` (search/page/size) and `GET /api/v1/pokemons/{id}`, both `@PreAuthorize("isAuthenticated()")`; verify it compiles.
- [x] 1.6 Add unit tests for `PokemonService` and `PokemonController` (list, search, empty result, detail, not-found, and 401 when unauthenticated); verify `mvn test` passes.

## 2. Backend — Niveles API

- [x] 2.1 Create `NivelInfoRecord` (id, nivel, descripcion, icono) and `NivelResponse` record under `com.raids.pkmn.niveles`; verify they compile.
- [x] 2.2 Create `NivelesDataLoader` (`@PostConstruct`) that loads `classpath:niveles.json`, plus a `niveles.json` with levels 1-5 (id, nivel, descripcion, icono); verify the app boots and the levels list is non-empty.
- [x] 2.3 Create `NivelesService` (get list) and `NivelesController` with `GET /api/v1/niveles`, `@PreAuthorize("isAuthenticated()")`; verify it compiles.
- [x] 2.4 Add unit tests for `NivelesService`/`NivelesController` (list, and 401 when unauthenticated); verify `mvn test` passes.

## 3. Frontend — Setup & dependencies

- [x] 3.1 Add `@angular/material` and `@angular/cdk` to `frontend/package.json` and run `pnpm install`; verify the install succeeds.
- [x] 3.2 Create `frontend/src/environments/environment.ts` (and `.prod.ts`) with `backendUrl` and `frontendUrl`; verify the app builds with the new env files.
- [x] 3.3 Configure `app.config.ts` to provide `HttpClient` (withCredentials), `provideRouter` and the new services; verify `ng build` succeeds.
- [x] 3.4 Add global styles (import an Angular Material theme and base styles); verify the app builds and renders.

## 4. Frontend — Services

- [x] 4.1 Create `GymsService` (`listGyms`, `getGym`) using `HttpClient`; verify it compiles and calls `/api/v1/gyms`.
- [x] 4.2 Create `PokemonsService` (`searchPokemons`, `getPokemon`); verify it compiles and calls `/api/v1/pokemons`.
- [x] 4.3 Create `NivelesService` (`getNiveles`); verify it compiles and calls `/api/v1/niveles`.
- [x] 4.4 Create `GymSelectionService` (signal holding the selected gym); verify it compiles and the signal updates.
- [x] 4.5 Create `ThemeService` (signal for dark/light, respects `prefers-color-scheme`); verify it compiles and toggles.
- [x] 4.6 Create `FormatService.buildFormat(...)` as a pure function and add unit tests covering the full text, optional sections, oscuro/shiny, and 12h time; verify `ng test` passes.
- [x] 4.7 Create `AuthInterceptor` that redirects to `{backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}` on 401; verify the interceptor fires on a 401 response (unit test).

## 5. Frontend — Gym selection page

- [x] 5.1 Create `GymsComponent` (list gyms, search by name/address, select → navigate, copy coords); verify it renders the gym list and selection navigates to `/formato`.
- [x] 5.2 Create `PokemonSearchComponent` (autocomplete over `PokemonsService`); verify it filters and emits a selected Pokémon.
- [x] 5.3 Wire routing (`/` → `GymsComponent`, `/formato` → `GymComponent`); verify navigation works.

## 6. Frontend — Raid form page

- [x] 6.1 Create `GymComponent` (map, form fields, generate, copy) using a form group and `GymSelectionService`; verify it loads the selected gym and shows the map.
- [x] 6.2 Wire `FormatService` into the "Generar formato" action and copy to clipboard via CDK; verify generating produces the expected text and copies it.
- [x] 6.3 Implement level prefill from `gym.raidLevel` (match `nivel.nivel`); verify the level field is prefilled correctly.
- [x] 6.4 Implement the shiny toggle switching the sprite (normal/shiny); verify the sprite updates.

## 7. Frontend — Auth, theme & polish

- [x] 7.1 Create `HeaderComponent` (brand, theme toggle, logout); verify the header renders and the theme toggles.
- [x] 7.2 Implement dark/light theme application (Material theme switch); verify the theme changes visually.
- [x] 7.3 Add loading/error/empty states to the gym list and Pokémon search; verify they render in the respective states.
- [x] 7.4 Add a guard in `GymComponent` that redirects to `/` when no gym is selected; verify it works.

## 8. Integration & docs

- [x] 8.1 Run the full stack (backend + frontend) and verify the end-to-end flow: login → search gym → select → fill form → generate → copy; verify the copied text matches the spec.
- [x] 8.2 Update the README to document how to run the frontend and the new backend endpoints; verify the documented steps are accurate.

## Workflow follow-up

- Archive the change after the project's review requirements are satisfied.
- Verify the archived result.
