# Design

## Context

Ver `proposal.md` (Why) y los delta specs de `user-profile` y `frontend`.
Estado actual relevante:

- El backend ya implementa `GET`/`PATCH /api/v1/users/me` (change
  `add-user-profile`, archivado): perfil opcional por `sub` de Keycloak con
  `preferredCity` (≤ 100 caracteres, no en blanco si está presente) y `team`
  (`red` | `yellow` | `blue` | `null`); `PATCH` es reemplazo completo de los
  dos campos y un campo omitido o `null` queda «sin definir». `GET` sin
  perfil devuelve 200 con campos `null`.
- El header (`frontend/src/app/shell/header/`) es un `MatToolbar` con botones
  de icono sueltos: `home`, `add_location_alt` (Crear gimnasio), `list_alt`
  (Mis gimnasios), `admin_panel_settings` (solo admin), `emoji_events`
  (Raids convocadas), toggle de tema y `logout`. No existe ningún `MatMenu`
  en la app. Los tests de header (`header.component.spec.ts`) buscan esos
  botones por `aria-label`.
- La identidad visible viene de `CurrentUserService` (`GET /api/v1/me` →
  `username`, `roles`, `isAdmin`), ya usado por el header.
- Las features frontend siguen el patrón `features/<feature>/` con rutas
  lazy (`loadComponent`), servicios HTTP que exponen descriptores
  `HttpResourceRequest` para lectura con `httpResource` y `Observable` para
  escrituras, y componentes standalone `OnPush` con formularios reactivos
  (`FormBuilder`). Las rutas viven en `app.routes.ts` y en archivos
  `*.routes.ts` por feature. No hay ninguna ruta ni servicio de perfil.
- El logout actual crea un formulario POST oculto a
  `${backendUrl}/logout` (solo acepta POST); ese mecanismo se conserva, solo
  cambia su punto de entrada.

## Goals / Non-Goals

**Goals:**

- Pantalla `/perfil` para consultar y actualizar el perfil propio, precargada
  y con guardado de reemplazo completo.
- Header reorganizado: submenú de gimnasios, «Raids convocadas» junto a
  «Inicio» y avatar con inicial + submenú de perfil/cierre de sesión.
- Reutilizar los patrones frontend existentes (servicio con `httpResource`
  para lectura, `HttpClient` para escritura, formularios reactivos,
  `MatMenu`) sin tocar backend.

**Non-Goals:**

- Prellenar otros formularios (raid, gimnasio) con la ciudad o el equipo del
  perfil: el diseño backend lo dejó fuera de alcance y no se pide aquí.
- Cambios de backend, de la API de perfil o del mecanismo de logout.
- Avatar con foto o color por equipo: solo la inicial en mayúscula.
- Cambiar la visibilidad de «Raids convocadas» (sigue visible sin sesión) ni
  la entrada de administración (sigue solo para `ADMIN`).

## Decisions

### 1. Feature `user-profile` en `features/user-profile/`

Nueva carpeta siguiendo el layout de `gyms`/`raids`: `user-profile.routes.ts`
(ruta `''` → `UserProfileComponent`), `user-profile.service.ts` y
`user-profile.component.ts` (+ `.html`/`.scss` y specs colocalizados). La
ruta `perfil` se registra en `app.routes.ts` con `loadChildren`, como
`formato` y `raids`. Alternativa descartada: meter la pantalla en `shell/` o
en `core/`, porque es una feature de usuario con ruta propia, no chrome de
la app.

### 2. Lectura con `httpResource`, escritura con `HttpClient`

`UserProfileService` expone `profileRequest(): HttpResourceRequest` para
`GET /api/v1/users/me` (consumido con `httpResource` en el componente, como
`GymsService.listGymsRequest`) y `updateProfile(request): Observable` con
`PATCH` (como `GymsService.createGym`). El componente precarga el formulario
desde la señal resuelta; la sincronización señal → `FormGroup` es uno de los
`effect()` permitidos por AGENTS.md (escritura imperativa desde una señal
async), y se citará en el comentario del sitio, igual que en `gym-form`.

### 3. Formulario de reemplazo completo con validación espejo

El formulario tiene dos controles: ciudad (texto, `maxLength` 100,
`Validators.maxLength(100)` y rechazo de solo-espacios antes de enviar) y
equipo (`MatSelect` con opción «Sin definir» y los tres valores en
minúsculas). Al guardar se envía siempre el objeto completo
`{ preferredCity, team }` con `null` cuando el campo está vacío, espejando el
contrato del backend; el guardado fallido conserva los valores y muestra el
error, sin navegar. El equipo se valida por construcción (select cerrado),
no por entrada libre.

### 4. Submenús con `MatMenu` (primer uso en la app)

Ambos submenús usan `MatMenuModule` con `[matMenuTriggerFor]`: un botón de
icono para gimnasios y el avatar para el usuario. Los ítems de gimnasios son
`routerLink` (`/nuevo`, `/mios`) y los del avatar son «Actualizar perfil»
(`routerLink` a `/perfil`) y «Cerrar sesión» (`(click)` que invoca el
`logout()` existente, sin cambios en su implementación). Se conserva la
visibilidad condicional: submenú de gimnasios y avatar solo con
`currentUser.user()`; admin solo con `isAdmin()`.

### 5. Inicial del avatar desde `CurrentUserService.username`

La inicial es la primera letra de `username` en mayúscula (derivada con
`computed`, sin estado nuevo). Si no hay `username` (sin sesión o aún
cargando), no se renderiza el avatar: no hay fallback de letra, porque una
inicial inventada («?») sugeriría una sesión inexistente. El avatar es un
botón con `aria-label` que identifica al usuario («Cuenta de <username>»).

### 6. Orden del header

```
[marca]  ...  [home] [raids] [gyms ▾] [admin?] [tema]  (D)
```

«Raids convocadas» pasa a segunda posición, junto a «Inicio»; el disparador
de gimnasios ocupa el lugar de los dos botones que reemplaza; admin y tema
conservan su comportamiento y el avatar cierra la barra. El indicador de
stream offline se mantiene donde está.

## Risks / Trade-offs

- [Los tests de header que buscan botones por `aria-label` fallan al pasar a
  menús] → Mitigación: reescribir `header.component.spec.ts` para abrir los
  menús (disparador → ítems) y verificar visibilidad con/sin sesión y por
  rol; los ítems de menú solo existen en el DOM tras abrirlo.
- [`MatMenu` es un primer uso: sin precedente de estilos ni de tests en el
  repo] → Mitigación: seguir la documentación de Angular Material 22 y
  cubrir apertura, navegación y logout en el spec del header; revisar
  `pnpm lint`/`pnpm format` antes de commitear (AGENTS.md).
- [El `effect()` de precarga puede sobrescribir ediciones si la señal se
  re-emite] → Mitigación: precargar solo una vez (guardia de «ya precargado»)
  o con `linkedSignal`-equivalente según lo que permita el patrón del repo;
  si se usa `effect()`, citar la excepción documentada en AGENTS.md.
- [El avatar depende de `CurrentUserService`, que carga de forma asíncrona]
  → Mitigación: el avatar aparece cuando `user()` resuelve; durante la carga
  el header muestra el resto de acciones sin avatar, sin bloquear la
  navegación.

## Migration Plan

Sin migración de datos ni de backend. El despliegue es solo frontend: la
ruta `/perfil` y los submenús aparecen con el nuevo build; las URLs
existentes (`/nuevo`, `/mios`, `/raids`, `/admin`) no cambian. Rollback:
revertir el commit frontend; el backend no depende de esta UI.

## Open Questions

Ninguna pendiente: la ubicación de la pantalla (`/perfil`), el disparador de
gimnasios (icono + `MatMenu`) y el alcance (solo ciudad + equipo, sin
prellenar otros formularios) quedaron confirmados durante la exploración.
