# Design

## Context

El backend Spring Boot 4 ya expone `/api/v1/gyms` (lista paginada con filtros por ciudad/nivel, y detalle por ID), protegido por Keycloak (OAuth2/OIDC, sesión por cookie JSESSIONID, CORS con credenciales, origen permitido `http://localhost:4200`). El frontend en `frontend/` es un esqueleto Angular 22 vacío. Ver motivación en `proposal.md`.

## Goals / Non-Goals

**Goals:**
- Implementar los endpoints de backend para Pokémon y niveles (catálogo estático cargado al arranque), siguiendo el patrón de `GymDataLoader`.
- Construir el frontend Angular 22: selección de gimnasio, formulario de la raid, generación del texto formateado y copiado al portapapeles.
- Capa fina de autenticación y tema oscuro.

**Non-Goals:**
- No se modifica la API de gimnasios existente.
- No se persiste ningún dato del usuario.
- No se implementa la generación del texto en el backend (queda en el cliente).
- No se hace i18n.

## Decisions

### D1. Fuente de datos de Pokémon y niveles: catálogo estático en JSON
El backend carga un catálogo de Pokémon y un catálogo de niveles desde archivos JSON en el classpath al arrancar (`@PostConstruct`), replicando el patrón de `GymDataLoader`/`gyms.json`.

- **Razón**: coherencia con el patrón existente; determinista y testable; sin dependencia externa en tiempo de ejecución; compatible con la carga en frío.
- **Alternativa descartada**: proxy a PokeAPI en el backend. Ofrecería la lista completa de Pokémon, pero introduce una dependencia externa en cada petición (latencia, disponibilidad del CDN) y complejidad en el mapeo de respuestas. Para una comunidad local, un catálogo curado es suficiente.

### D2. Formatos de respuesta del backend
- `GET /api/v1/pokemons?search=&page=&size=` → `PokemonPageResponse` = `{ content: PokemonSummary[], totalPages, totalElements, pageNumber, pageSize }`, donde `PokemonSummary` = `{ id, name, spriteUrl }`.
- `GET /api/v1/pokemons/{id}` → `PokemonResponse` = `{ id, name, sprites: { front_default, front_shiny } }`.
- `GET /api/v1/niveles` → lista plana de `NivelResponse` = `{ id, nivel, descripcion, icono }`.
- El campo `nivel` (entero) se incluye deliberadamente para que el frontend pueda prellenar el nivel desde el `raidLevel` del gimnasio (ver D8).

### D3. Autenticación en los nuevos endpoints
Los nuevos endpoints (`/api/v1/pokemons`, `/api/v1/niveles`) se protegen con `@PreAuthorize("isAuthenticated()")`, igual que `GymController`. La seguridad global (`anyRequest().authenticated()`) ya los cubre; se añade la anotación explícita para coherencia.

### D4. Arquitectura del frontend
- Componentes **standalone**, **signals** para estado y control flow `@if`/`@for` (convención Angular 22 de AGENTS.md).
- **Forms reactivos** (`FormGroup`) para el formulario de la raid.
- `HttpClient` con `withCredentials: true` para enviar la cookie de sesión.
- Angular Material 22 para los componentes (forms, select, slider, buttons, toast).
- `@angular/cdk/clipboard` para copiar al portapapeles.
- URL del backend y origen del frontend definidos en `environment.ts`/`environment.prod.ts`.

### D5. Estado compartido
- **`GymSelectionService`** (inyectable, con señal) guarda el gimnasio seleccionado. `GymsComponent` lo setea al seleccionar; `GymComponent` lo lee al iniciar. Mismo patrón que `setGymSel`/`getGymSel` de raids-bcabja.
- El estado del formulario vive en un `FormGroup` dentro de `GymComponent`.
- El tema (dark/light) se gestiona en un `ThemeService` (señal) compartido por el header y la app.

### D6. Autenticación fina (capa del frontend)
- Un **`HttpInterceptor`** intercepta las respuestas **401** y redirige el navegador al login del backend: `{backendUrl}/oauth2/authorization/keycloak?returnUrl={frontendUrl}`. El parámetro `returnUrl` hace que, tras la autenticación en Keycloak, el usuario vuelva al frontend.
- El botón **Cerrar sesión** llama a `{backendUrl}/logout`.
- El frontend no guarda tokens ni estado de sesión; la sesión vive en el backend (cookie JSESSIONID).
- **Nota de implementación**: Spring Security valida la `returnUrl` para evitar open redirects. Si el redirect cruzado de origen (`http://localhost:4200`) no se acepta, se configurará el backend para permitir el origen del frontend como URL de retorno válida (cambio pequeño en `KeycloakSecurityConfig`). Se verifica en implementación.

### D7. Tema oscuro
- Se implementa con el **tema Material** (`@angular/material`): se alterna entre un tema claro y uno oscuro aplicando la clase/variable correspondiente en el documento. El toggle vive en el header.
- Se respeta `prefers-color-scheme` al arranque (como en raids-bcabja) y se puede forzar con el botón.

### D8. Prefill del nivel desde el gimnasio
- Al cargar el formulario, se busca en la lista de niveles el nivel cuyo campo `nivel` sea igual al `raidLevel` del gimnasio seleccionado, y se asigna su `id` al campo `nivel` del formulario.
- Si no hay coincidencia, el campo queda vacío.
- **Razón**: `nivel.id` es un identificador distinto de `raidLevel` (decisión del usuario); el campo `nivel` (número) permite el mapeo correcto.

### D9. Generación del texto (formato)
- Una función **pura** en `FormatService.buildFormat(data: RaidFormData, gym: Gym, nivel: Nivel): string` que recibe los datos y devuelve el texto. No depende de HTTP; es testable.
- La hora se formatea en 12h con AM/PM. El color del gimnasio se mapea a emoji (💛/💙/❤/🤍). Las secciones opcionales (clima, ronda, URL mapa, cantidad) solo se incluyen si están activas.

### D10. Mapa y sprite
- **Mapa**: iframe de OpenStreetMap centrado en las coordenadas del gimnasio (mismo enfoque que raids-bcabja).
- **Sprite del jefe**: se obtiene de los sprites que devuelve el backend (`front_default`/`front_shiny`); se muestra la variante normal o shiny según el toggler.

### D11. Estructura de componentes
```
app.component.ts                 -> <app-header> + <router-outlet>
component/
  header/header.component.ts     -> marca, toggle de tema, login/logout
  gyms/gyms.component.ts         -> búsqueda + lista + seleccionar
  gym/gym.component.ts           -> mapa + formulario + generar + copiar
  pokemon-search/pokemon-search.component.ts -> autocomplete reutilizable
service/
  gyms.service.ts                -> listGyms, getGym
  pokemons.service.ts            -> searchPokemons, getPokemon
  niveles.service.ts             -> getNiveles
  gym-selection.service.ts       -> señal del gimnasio seleccionado
  theme.service.ts               -> señal del tema
  format.service.ts              -> generación pura del texto
  auth-interceptor.ts            -> manejo de 401
```
Rutas: `/` → `GymsComponent`; `/formato` → `GymComponent` (si no hay gimnasio seleccionado, redirige a `/`).

## Risks / Trade-offs

- **Redirect de post-login cruzado de origen** → El `returnUrl` puede ser rechazado por la validación de Spring Security. *Mitigación*: configurar el backend para permitir el origen del frontend como URL de retorno; verificar en implementación antes de avanzar.
- **Catálogo estático de Pokémon limitado** → No cubre todos los Pokémon. *Mitigación*: extender el JSON o, si se necesita la lista completa, cambiar a un proxy de PokeAPI (cambio de decisión D1).
- **Sprites desde CDN externo** → Si el CDN de sprites cae, la imagen no se carga. *Mitigación*: imagen de fallback y manejo de error en la carga.
- **Cookies cruzadas de origen** → La sesión depende de que la cookie `JSESSIONID` sea enviada entre `localhost:4200` y `localhost:8080`. *Mitigación*: confirmar CORS con `allowCredentials` y que la cookie no sea `SameSite=Strict`; probar el flujo completo en desarrollo.
- **Dependencia backend→frontend** → El frontend depende de los nuevos endpoints. *Mitigación*: implementar los endpoints primero (orden de tareas) y usar mocks para el desarrollo paralelo del frontend.

## Migration Plan

1. **Backend**: implementar endpoints de Pokémon y niveles (controladores, servicios, modelos, respuestas, loaders de datos). Desplegar/arrancar el backend.
2. **Frontend**: desarrollar componentes, servicios, enrutamiento, interceptor y tema.
3. **Integración**: verificar el flujo completo (login → buscar gimnasio → formulario → generar → copiar) contra el backend real.
4. **Rollback**: el frontend es aditivo; si hay problemas, se puede revertir a la app vacía sin afectar al backend existente.

## Open Questions

- **Contenido del catálogo de Pokémon**: qué Pokémon concretos incluir en el JSON. No afecta specs, enfoque ni tareas; se decide durante la implementación (recomendación: los jefes de raid más comunes + Pokémon populares).
