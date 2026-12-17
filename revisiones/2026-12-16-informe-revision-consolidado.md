# Informe de revisión consolidado — Raids PKMN

**Fecha:** 2026-12-16
**Alcance:** `backend/` (Java 21 + Spring Boot 4.1.1, ~40 clases), `frontend/` (Angular 22, ~20 componentes/servicios), infraestructura (`docker-compose`, `deploy.sh`, configuración, repo) y tests.
**Método:** revisión completa del código fuente (39 archivos main + 15 archivos de test en backend, todo `src/app/**` en frontend), configuración e infraestructura. Los hallazgos críticos fueron verificados manualmente sobre el código.
**Nota de consolidación:** este documento fusiona los dos informes de buenas prácticas y de revisión del mismo día (los originales han sido eliminados tras la consolidación), deduplicando hallazgos repetidos y conservando el detalle de ambos. Cuando las dos revisiones asignaron severidades distintas a un mismo hallazgo, se mantiene la más alta y se anotan los matices. Solo informe: no se modificó nada.

---

## Valoración general

El proyecto está **por encima de la media y es sólido y bien documentado** para una app de este tamaño: estructura por features, DTOs en todas las respuestas, inyección por constructor impecable, tests que prueban comportamiento (no implementación), seguridad bien pensada (whitelist CORS, protección open redirect, single sign-out real), frontend muy moderno (signals-first, control flow `@if`/`@for`, cero `any`) y un flujo openspec bien mantenido.

Los problemas se concentran en **cuatro áreas**:

1. **Robustez de la API** — validación ausente, CSRF, tope de paginación.
2. **Build y despliegue de producción** — environments rotos, `deploy.sh` que no despliega.
3. **Hermeticidad de los tests** — dependencia de PostgreSQL externo hace imposible el CI.
4. **Falta de automatización** — sin CI/CD, sin linting, sin Maven wrapper.

---

## 🔴 Hallazgos críticos

### Backend

#### B1. Cero Bean Validation en la API de raids → errores 500 evitables
- `raid/web/RaidCreateRequest.java:14-27`: el record **no tiene ninguna anotación** de validación (`@NotNull`, `@Positive`, `@Size`…). `gymId`, `nivelId`, `raidTime` son objetos → `null` pasa; `bossId`, `round`, `initialConfirmed` aceptan negativos.
- `raid/web/RaidController.java:59`: `@RequestBody RaidCreateRequest request` **sin `@Valid`**.
- `pom.xml` **no incluye `spring-boot-starter-validation`**, así que ni siquiera podría funcionar.
- El frontend limita `round` a 1–6 y `initialConfirmed` a 1–20, pero el backend no impone ningún límite.
- Consecuencia real: un `POST` con `bossName: null` o `gymColor: null` llega a la BD y falla contra columnas `NOT NULL` (`V3__create_raid_tables.sql:8,16`) → `DataIntegrityViolationException` → **500 con stack trace**, no 400. Igual con `initialConfirmed: -99` (conteos de confirmados negativos).
- La validación manual de horarios en `RaidService.validateSchedule` (`RaidService.java:229-241`) se duplica con lo que `@NotNull` + un validador custom resolverían en la capa web.
- **Arreglo:** añadir `spring-boot-starter-validation`, anotar el record (`@NotNull`, `@Positive`, `@Size` con los límites del frontend), `@Valid` en el controller.

#### B2. Los tests `@SpringBootTest` exigen PostgreSQL externo sembrado → CI imposible
- `RaidControllerTest.java:44-47`, `KeycloakSecurityConfigTest.java:33`, `PokemonControllerTest.java:24`, `NivelesControllerTest.java:20` arrancan la app completa **sin overrides de datasource**: conectan al PostgreSQL de desarrollo (puerto 5434) con Flyway corriendo.
- `RaidControllerTest.java:42` lo admite explícitamente ("el gimnasio y el nivel se toman del catálogo sembrado por Flyway") y `:109-118` tolera "raids residuales de uso manual" en la base de desarrollo. Los tests escriben (aunque reviertan) y leen del dataset vivo del desarrollador.
- En CI no hay Postgres en `localhost:5434` → toda la suite falla. Además, el `@DataJpaTest` de `RaidRepositoryTest` usa H2 con Flyway deshabilitado: **las migraciones V1–V3 no están cubiertas por ningún test**.
- **Arreglo:** Testcontainers con PostgreSQL real (además valida migraciones y dialecto).

#### B3. Eventos SSE emitidos dentro de la transacción activa → eventos fantasma
- `RaidService.java:107` (`create`), `:168` (`confirm`), `:183` (`unconfirm`), `:202` (`delete`): `eventStream.broadcast(...)` se ejecuta **antes del commit** dentro de `@Transactional`. Si el commit falla (constraint, desconexión), los clientes SSE ya recibieron `raid_created`/`raid_deleted` para datos que nunca se persistieron.
- Peor en `confirm`: `toResponse` (`:166`) hace `countByRaidId` después del save; si algo posterior lanza, el evento lleva un conteo no confirmado.
- **Arreglo:** publicar vía `TransactionSynchronizationManager.registerSynchronization(...afterCommit)` o `@TransactionalEventListener(phase = AFTER_COMMIT)`.

#### B4. Race condition check-then-act en `confirm` → 500 donde el contrato promete 200
- `RaidService.java:162-164`: `existsByRaidIdAndUsername` → `save`. Dos confirmaciones concurrentes del mismo usuario (doble clic, dos dispositivos) pasan ambas el `exists` y la segunda revienta contra la PK compuesta `(raid_id, username)` (`V3__create_raid_tables.sql:29`) → 500 en vez del idempotente 200 que promete el contrato (`RaidController.java:64-65`).
- **Arreglo:** capturar `DataIntegrityViolationException` y tratarla como ya-confirmado, o insert con `ON CONFLICT DO NOTHING`.
- *Nota: una revisión lo clasifica como crítico, la otra como menor; se mantiene la severidad alta por ser una violación del contrato de la API bajo concurrencia real.*

#### B5. CSRF deshabilitado en `/api/**` con autenticación por cookie de sesión
- `KeycloakSecurityConfig`: los endpoints de mutación (POST/DELETE raids) dependen solo de CORS. CORS mitiga ataques de lectura, pero un formulario simple cross-origin podría alcanzar endpoints de escritura.
- **Matiz:** una revisión lo considera riesgo mitigado en la práctica (CORS whitelist + JSON no-simple) y recomienda como mucho documentarlo en el javadoc de la config; la otra lo sube a alto. Esta consolidación mantiene la severidad alta.
- **Arreglo:** no ignorar CSRF para endpoints de mutación, o pasar a tokens (Bearer) en lugar de sesión por cookie. Si se mantiene la exclusión, documentar la decisión y sus premisas en el javadoc.

### Frontend

#### F1. El build de producción está roto
- `src/environments/environment.prod.ts:3-4` apunta a `http://localhost:8080` / `http://localhost:4200`, idéntico al de desarrollo.
- `angular.json:44-59`: la configuración `production` **no define `fileReplacements`**; nadie importa `environment.prod.ts` (código muerto). El build productivo usa `environment.ts` con URLs de localhost.
- Impacto en cascada: todos los servicios (`gyms.service.ts:15`, `raids.service.ts:16`…), el interceptor de login (`auth.interceptor.ts:13-15`), el logout (`header.component.ts:177`) y el EventSource (`raid-realtime.service.ts:52`) apuntarán a `localhost:8080` en producción.
- **Arreglo:** `fileReplacements` en `angular.json` con un `environment.prod.ts` real (o variables `define`/`replace` de `@angular/build`, o API relativa con reverse proxy), y eliminar o completar el archivo muerto.

#### F2. El interceptor de auth traga el 401 y lo emite como valor exitoso
- `src/app/service/auth.interceptor.ts:55`: `return of(error as HttpEvent<unknown>)` — tras redirigir al login, entrega el `HttpErrorResponse` al `next()` del suscriptor. Los llamadores no pueden distinguir error de éxito.
- Ejemplo verificado: en `gym.component.ts:668-669` un 401 en `createRaid` dispararía el `next` y **navegaría a `/raids` como si hubiera publicado**; en `raids.component.ts:539-540` el `next` haría `list.map(...)` sobre un error.
- **Arreglo:** `navigateToLogin(getLoginUrl()); return throwError(() => error)`.
- Secundario: `auth.interceptor.ts:24-33` usa una variable global mutable (`let navigateToLogin`) como hook de tests; contaminar estado de módulo es frágil.
- Relacionado: `RaidRealtimeService` abre el `EventSource` en el constructor incluso sin sesión (401 → `onerror` silencioso).

#### F3. Uso de API privada de Angular (`ɵbypassSanitizationTrustResourceUrl`)
- `gym.component.ts:4,500,564`, `raids.component.ts:2,623`, `raid-map-modal.component.ts:2,95`. El prefijo `ɵ` marca API **privada**: puede cambiar o romperse en cualquier minor sin aviso, y el linter de Angular lo prohíbe por defecto. Pasar URLs remotas por bypass de sanitization es un riesgo si el backend se ve comprometido.
- **Arreglo:** `DomSanitizer.bypassSecurityTrustResourceUrl()` (API pública y estable) en un `computed`, o validar el origen de las URLs de sprite en el backend.

---

## 🟡 Hallazgos importantes

### Backend

1. **`size` de paginación sin tope**: los tres listados permiten a un cliente pedir `size=1000000`. Capear a un máximo (ej. 100).
2. **`PokemonDataLoader` carga ~1300 Pokémon de PokeAPI de forma bloqueante en `@PostConstruct`** (≈14 páginas HTTP): arranque lento y dependencia de red en cada deploy. Considerar cachear en la BD (tabla `pokemon`) con refresh programado, o carga asíncrona con el snapshot disponible de inmediato. Además, el fallback lazy no es thread-safe (campo no `volatile`, `load()` sin sincronizar).
3. **Tres `@RestControllerAdvice` duplicados + `ErrorResponse` mal ubicado + handler global por accidente**:
   - `GymExceptionHandler`, `PokemonExceptionHandler`, `RaidExceptionHandler` repiten el mismo boilerplate, y `ErrorResponse` vive en `com.raids.pkmn.gym.response` pero lo importan pokemon y raid — un DTO de error genérico no debería pertenecer a una feature.
   - `GymExceptionHandler` gobierna la app entera por accidente (sin `basePackages`/`assignableTypes`) y `RaidExceptionHandler.java:15-18` lo documenta como dependencia implícita.
   - La validación de negocio de raids lanza `IllegalArgumentException` genérica (`RaidService.java:84,87,231,234,238`) — cualquier `IllegalArgumentException` accidental de una librería se traduce a 400 con mensaje interno potencialmente sensible.
   - **Arreglo:** unificar en un `GlobalExceptionHandler` con jerarquía sellada (`sealed interface DomainNotFoundException` que implementen las tres `NotFoundException`), excepciones de dominio propias (p. ej. `InvalidScheduleException`), mover `ErrorResponse` a un paquete `shared`/`common`, y valorar `ProblemDetail` (RFC 9457) en lugar del DTO propio.
4. **Sin `@ConfigurationProperties`**: el mismo `split(",") + trim + filter` de `allowed-origins` aparece en `KeycloakSecurityConfig.java:76-79`, `ReturnUrlFilter.java:39-42` y `HomeController.java:48-51`. Doble fuente de verdad para el origen del frontend: el logout usa `app.security.frontend-origin` pero `HomeController` usa el primero de allowed-origins con default hardcodeado. Si alguien configura solo `allowed-origins=a,b`, home y logout apuntan a orígenes distintos. `PokemonDataLoader.java:63-68` tiene 6 `@Value` en el constructor.
5. **SSE sin heartbeat ni timeout**: `RaidEventStreamRegistry.java:65` usa `new SseEmitter(0L)` (sin timeout) y la limpieza solo vía callbacks; con timeout 0 nunca hay `onTimeout`. Si un cliente muere sin cerrar TCP (móvil en tunnel), el emitter queda acumulado hasta que un `send` falle — y Tomcat bufferiza los envíos, así que un socket muerto puede no lanzar excepción durante días. **Arreglo:** heartbeat programado (comentario SSE cada ~30 s) que además fuerce `IOException` en conexiones muertas, o timeout moderado con `retry` enviado al cliente.
6. **Virtual threads no activados**: ni `spring.threads.virtual.enabled=true` ni `SimpleAsyncTaskExecutor` de threads virtuales, pese a que el AGENTS.md los exige. Con SSE + trabajo bloqueante de BD es exactamente el caso de uso para el que Spring Boot lo expone en una línea.
7. **Build incompleto**: sin `mvnw`/wrapper (`backend/.gitignore` ignora incluso `maven-wrapper.jar`; `deploy.sh` lo comprueba pero no existe); sin spring-boot-starter-actuator (health/metrics); sin jacoco (métrica de cobertura); los `@SpringBootTest` corren bajo surefire mezclados con unitarios — la convención es `*IT` + failsafe para que `mvn verify` los aísle. Dato positivo menor: `spring-data-commons` explícito en `pom.xml:30-32` es redundante (ya viene con `spring-boot-starter-data-jpa`).
8. **Logging casi inexistente en el módulo raid** (único logger en toda la app: `PokemonDataLoader`): `RaidCleanupJob.java:24-27` ignora el `int` devuelto (debería loguear "N raids expiradas eliminadas"); `RaidEventStreamRegistry.java:50-52` tiene `catch (Exception e)` silencioso; sin log de auditoría de quién creó/borró raids. El estilo que sí hay (SLF4J con parámetros) es correcto, solo falta aplicar.
9. **Acoplamiento entre features en `RaidService`**: inyecta `GymJpaRepository` y `NivelJpaRepository` (repositorios de otras features) y `RaidResponse` compone `GymResponse`/`NivelResponse`. Funciona, pero raids conoce los internals de gym/niveles; una fachada (`GymApi`/`NivelApi` por feature) habría desacoplado. Además `RaidService.java:32` importa `RaidCreateRequest` del paquete `web` — inversión de capas: el servicio depende de un DTO de la capa web en vez de un command propio.
10. **`pokemonCatalog` no es realmente en lote** (`RaidService`): itera `findById` por cada boss y el repositorio en memoria es escaneo lineal O(n) (~1300 elementos). Un `Map<Long, PokemonInfoRecord>` construido en el constructor lo vuelve O(1), o exponer `findAllByIds` en `PokemonRepository`.
11. **Doble configuración Spring**: coexisten `application.properties` y `application.yml` en el backend; `spring.application.name` está en ambos. Las propiedades tienen prioridad sobre YAML, lo que divide la configuración en dos lugares. Tampoco hay perfiles (`application-dev.yml`): la config de desarrollo es la única y los tests la heredan (ver B2 crítico).
12. **Nombres mezclados español/inglés**: columnas/entidad `nivel` en español (`descripcion`, `icono`, `estado`) mezclado con inglés en el resto; `RaidFormData.bossOscuro` vs `Raid.bossDark`; `NivelesService` vs `FormatService`. Definir una convención antes de que se propaguen más.
13. **Sin límite de raids por usuario**: spam posible.

### Frontend

1. **Componentes monolíticos con template+styles inline**: `gym.component.ts` (682 líneas), `raids.component.ts` (634), `gyms.component.ts` (530). Extraer a `.html`/`.scss` separados y subcomponentes (`raid-card`, `gym-card`, `pager`, `type-pill`) — además `typeColor`/`typeLabel`/`typeTextColor`/`typeIcon` se duplican en 3 componentes (ya existe `pokemon-type-colors.ts`; falta un pipe/directiva o componente único).
2. **Sigue con zone.js** (`provideZoneChangeDetection`) cuando la app ya es signals-first. Angular 22 soporta `provideZonelessChangeDetection()`; migrar mejoraría performance y alinearía con la best practice actual.
3. **Ningún componente usa `ChangeDetectionStrategy.OnPush`** (`gym`, `gyms`, `raids`, `raid-map-modal`, `pokemon-search`, `header`). Con señales el beneficio es menor, pero sigue siendo la práctica recomendada y elimina CD de árboles Material grandes.
4. **Sin lazy loading ni ruta comodín**: `app.routes.ts:3-12` importa los 3 componentes eagerly (peso inicial con Material en el bundle); no existe `{ path: '**', redirectTo: '' }` — cualquier URL inválida deja la página en blanco sin mensaje.
5. **Búsqueda de Pokémon con race condition y suscripción sin desuscribir**: `pokemon-search.component.ts:135-164` hace `searchControl.valueChanges.pipe(debounceTime, distinctUntilChanged).subscribe(...)` y **nunca se desuscribe** (ni `takeUntilDestroyed`, ni `ngOnDestroy`). Además usa `subscribe` anidado en vez de `switchMap` hacia `searchPokemons`: si el usuario teclea rápido, una respuesta vieja puede sobrescribir a la nueva. **Arreglo:** `switchMap((term) => this.pokemonsService.searchPokemons(term).pipe(catchError(...)))` + `takeUntilDestroyed`, o migrar a `resource()`/`httpResource()`.
6. **Llamadas a métodos en templates dentro de `@for`** (`raids.component.ts:106-112,82,121-123`): `typeColor`, `typeTextColor` (calcula luminancia en `pokemon-type-colors.ts:69-75` en cada ciclo), `typeLabel`, `typeIcon`, `firstTypeColor`, `panelColor`, `spriteUrl` por ítem por render; `formatTime(raid.raidTime)` debería ser un `DatePipe` con locale `es`. Igual en `gym.component.ts:106-112,526-541`. **Arreglo:** pipes memoizados o precomputar un `Record` derivado.
7. **Estado async gestionado a mano; `resource()`/`httpResource()` sin usar**: tripletas `loading`/`error`/`data` + `subscribe` manual repetidas 4+ veces (`gyms.component.ts:435-436,491-508`, `raids.component.ts:440-441,469-481`, `pokemon-search.component.ts:113-116,150-162`). `httpResource` colapsa ese boilerplate y da cancelación y dedupe gratis. Los servicios devuelven el shape del backend (Spring `Page` con `content/totalPages/...`) directamente a los componentes sin mapeo de DTO — aceptable al ser full-stack mismo equipo, pero conviene documentarlo como decisión.
8. **`GymsComponent`: timer de búsqueda sin limpiar y props inyectadas públicas**: `searchTimer` con `setTimeout` no se limpia en `ngOnDestroy` (el componente no lo implementa, `gyms.component.ts:438,460-465`); las props inyectadas (`gymsService`, `router`, `clipboard`…) son públicas y mutables, deberían ser `private readonly`; el debounce manual con `setTimeout` sería más idiomático con RxJS o `resource`.
9. **`@ngrx/signals` subutilizado**: solo existe `store/gyms-list.store.ts` (caché simple, sin `withEntities`). La lista de raids (`raids.component.ts:439`), la del buscador y la selección de gym son estado huérfano. Para `Raid[]` indexed por id que se actualiza por eventos SSE con `update`/`map`/`filter` manual (`raids.component.ts:484-508`), el patrón `withEntities` encaja perfecto y eliminaría la lógica manual de upsert.
10. **Doble fuente de verdad jefe/formulario en `GymComponent`**: la señal `pokemon` y los `FormControl` `bossId`/`bossName` guardan lo mismo y se sincronizan a mano en `onPokemonSelected` (`gym.component.ts:482,445-446,588-598`). Derivar los controles desde la señal. Además `gym.component.ts:620`: cast sin verificar `this.gymColorControl.value as GymColor` — usar `FormControl<GymColor>` con opciones tipadas.
11. **`GymsService.getGym(id: number)`** pero el id de gimnasio es un UUID (`string` en el modelo). Inconsistencia de tipos (el método parece no usarse; eliminarlo o tiparlo `string`).
12. **`GymComponent.publish()` no resetea `publishing` en éxito** (solo navega); si la navegación falla queda bloqueado. `loadNiveles` traga el error en silencio (`niveles.set([])` sin avisar). `timeControl` no valida el formato `HH:MM` (solo `required`).
13. **Iconos Material vía CDN de Google Fonts** (`index.html:10`): dependencia externa en runtime, render-blocking, sin SRI, y la fuente de ligaduras está deprecada (M3 recomienda Material Symbols). El proyecto ya autohospeda Inter con `@fontsource`; debería autohospedar `@fontsource/material-symbols-outlined`.
14. **SSE sin manejo de expiración de sesión**: `raid-realtime.service.ts:63` ante `onerror` solo marca `isConnected = false`. Si la sesión JSESSIONID expira, el stream muere en silencio y el usuario no ve raids nuevas ni se le redirige a login (el `authInterceptor` no cubre EventSource). Tras N reintentos fallidos, disparar el redirect. Además `:118-119`: `.onAction().subscribe()` nunca se desuscribe, y `:85`: `JSON.parse(...) as T` sin `try/catch` — evento malformado se pierde silenciosamente.
15. **Polling fijo de 60 s ignorando visibilidad del documento**: `raids.component.ts:28,457` sigue pidiendo `/api/v1/raids` con la pestaña en background. Considerar Page Visibility API o solo confiar en resync + SSE.
16. **`raid-map-modal.component.ts:85`**: `inject<Raid>(MAT_DIALOG_DATA)` sin contrato — cualquier cambio en la forma de datos que pasa `openMap` no se valida. Definir `interface RaidMapModalData { raid: Raid }`.
17. **`@Input` setter legacy y muerto**: `pokemon-search.component.ts:126-133` — setter/getter `@Input() disabled` que ningún llamador usa. Eliminarlo.
18. **El parámetro `city` del backend nunca se usa desde el frontend** (el servicio lo soporta). O se expone en la UI o se quita.

### Infraestructura / configuración

1. **README desactualizado**: el módulo `raid` tiene 6 endpoints (`GET /api/v1/raids`, `POST /api/v1/raids`, `POST/DELETE /{id}/confirm`, `DELETE /{id}`, `GET /raids/stream` SSE) que **no aparecen** en la tabla de API ni en la tabla de estado del README.
2. **`deploy.sh` no despliega y `deploy.sh all` está roto**: `deploy_backend` ejecuta `mvn spring-boot:run` (bloqueante), así que `deploy_frontend` nunca se alcanza en la rama `all`; el script solo ejecuta `spring-boot:run` y `pnpm build`. O renombrarlo (`dev.sh`) o convertirlo en despliegue real (jar + nginx/contenedor).
3. **Sin CI/CD**: no hay `.github/workflows`; los tests existentes no se ejecutan automáticamente.
4. **Sin linting en el frontend**: no hay ESLint ni Prettier configurados (Angular 22 los trae de serie al crear el proyecto).
5. **`.env` con secretos reales y claves ajenas al proyecto**: contiene `KEYCLOAK_CLIENT_SECRET`, `RAIDS_DB_PASSWORD` reales y residuos de otros proyectos (`EUREKA_*`, `MYSQL_*`, `GRAFANA_*`, `DB_USERNAME=aceto`). Está correctamente en `.gitignore` (verificado con `git check-ignore`), pero conviene limpiarlo y proveer un `.env.example` sin valores reales.
6. **docker-compose**: Keycloak sin healthcheck (el comentado en `:51-59`), modo `start-dev`, y `db-keycloak` con puerto mapeado 5433→5433 + `command -p 5433` (innecesariamente inusual; el healthcheck usa `pg_isready -p 5433` coherente, pero complica la lectura). No hay servicio de backend/frontend en compose → no hay un "deploy" reproducible.
7. **Archivos sueltos en la raíz del repo**: `Gimnasios.xlsx` y `tipos.svg`; si son insumos de seed/diseño, moverlos a `docs/` o al migration.
8. **`KeycloakSecurityConfig` está en el paquete raíz** mientras existe un paquete `security`; moverlo para consistencia.

---

## 🟢 Hallazgos menores (resumen)

**Backend:**
- `Gym` y `Raid` sin `equals`/`hashCode` (riesgo bajo, no se usan como claves; inconsistente con `RaidConfirmationId` que sí lo tiene).
- `@PreAuthorize("isAuthenticated()")` redundante en los 4 controllers frente a `anyRequest().authenticated()` en la config — elegir uno.
- `GET /logout` habilitado (logout-forzado por `<img src>`; molestia menor). Restringir a POST.
- `RaidCleanupJob` sin `initialDelay` (limpieza inmediata en cada arranque).
- Java 21 infrautilizado fuera de records/pattern-matching simple: ni una sealed interface/class, ni text blocks.
- `spring-data-commons` explícito en `pom.xml` es redundante (ya viene con `spring-boot-starter-data-jpa`).

**Frontend:**
- Lógica de mapa duplicada (bbox OSM con magic number `0.005` en `gym.component.ts:492-502` y `raid-map-modal.component.ts:91-97`) — extraer a helper compartido.
- **Lógica de hora duplicada**: `formatTime` en `RaidsComponent` vs `formatTime12h` en `FormatService` (una opera sobre `Date`, otra sobre string). Unificar en un helper.
- `@for` de un solo elemento como hack de re-render (`gym.component.ts:126`).
- Archivos muertos: `src/styles/theme-light.scss` (no está en `angular.json`), `src/main.css` (vacío).
- `@ViewChild` en vez de signal query (`gyms.component.ts:402`).
- Sin `import type` en ninguna importación de interfaces.
- Tests con fuga global: `auth.interceptor.spec.ts:11-16` instala el spy `setNavigateToLogin` en `beforeEach` pero nunca restaura el real en `afterEach`; mock `searchPokemons` en `gym.component.spec.ts:36,173` devuelve `number`/`size` que no coincide con `PokemonPageResponse` (`pageNumber`/`pageSize`) — el mock miente sobre el contrato; abuso de `as never` en specs de gym; tests de `RaidRealtimeService` duplican `TestBed.inject` (ruido).
- Cobertura de tests faltante: sin specs para `header.component`, `gym-selected.guard` (crítico para navegación), `credentials.interceptor`, `gyms/niveles/pokemons/gym-selection/theme` services, `app.component`; en backend falta `GymControllerTest` (el resto de controladores sí lo tiene).
- `tsconfig.json:13,18`: `experimentalDecorators` y `useDefineForClassFields: false` son opciones legacy.
- Detección de macOS vía `navigator.userAgent` para badge ⌘/Ctrl (cosmético).

---

## ✅ Qué está bien hecho (no tocar)

### Backend
1. Estructura por features limpia y consistente: `gym/`, `niveles/`, `pokemon/`, `raid/` con `entity|repository|service|web|response` simétricos, y separación clara entity → repository → service → web/response.
2. DTOs en todas las respuestas: ningún controller expone entidades JPA; records con factory `from()`; páginas con metadatos planos (no `Page` serializado); inmutabilidad en responses y `List.copyOf`.
3. Inyección impecable: constructor injection en el 100%, campos `final`, sin `@Autowired` de campo.
4. Buen uso de Java moderno: records para DTOs y responses (`GymResponse`, `RaidResponse`, `RaidEvent`), pattern matching (`instanceof OidcUser oidcUser`).
5. `RaidService.listActive` sin N+1: conteos de confirmaciones en lote (`findByRaidIdIn`), gyms/niveles con `findAllById` a DISTINCT y agregación en mapas.
6. Persistencia cuidada y migraciones Flyway correctas: índices en `city`, `estado`, `raid_time`, `gym_id`; FKs con `ON DELETE CASCADE`; UUIDs deterministas (uuid5) en el seed; timestamps `TIMESTAMPTZ`; `ddl-auto=validate` delegando el esquema a Flyway.
7. Seguridad bien pensada: OAuth2/OIDC contra Keycloak; 401 (no redirect) para `/api/**` con `DelegatingAuthenticationEntryPoint`; CORS con orígenes explícitos + credentials; logout con `id_token_hint` para single-sign-out real; `ReturnUrlFilter` protege contra open redirect validando contra la whitelist con 5 tests dedicados.
8. Operaciones idempotentes bien diseñadas (confirm/unconfirm) y testeadas.
9. `RaidConfirmation` modelada correctamente: PK compuesta que garantiza "una confirmación por usuario y raid" a nivel de BD.
10. Tests de calidad genuina: 91 `@Test` en 13 archivos con corte slices (`@DataJpaTest` + H2), `MockRestServiceServer` y mock de Authorization Server. `RaidServiceTest` prueba comportamiento (ventana de horario en bordes, cutoff con `ArgumentCaptor`, idempotencia, 403 por no-creador); `KeycloakSecurityConfigTest` ejerce el flujo OIDC completo contra un `MockAuthorizationServer` con JWKS firmado, sin Keycloak real.
11. `PokemonDataLoader` resiliente: fallback a snapshot empaquetado si PokeAPI no responde, timeouts configurables; el arranque nunca falla por la API externa.
12. Códigos HTTP correctos donde hay manejo: 201 al crear, 204 al borrar, 404/400/403 en los flujos de raid.
13. Decisiones documentadas en Javadoc (ventanas de 20 min / 3 h / 24 h, CSV para tipos, etc.).

### Frontend
1. TypeScript base sólida: `strict: true`, `noImplicitReturns`, `noPropertyAccessFromIndexSignature`, `strictTemplates`, `strictInjectionParameters`. Cero `any` en código de producción.
2. Señales por todas partes de forma idiomática; `readonly` en estado expuesto; `toSignal` bien aplicado con comentario justificativo. **No hay ni un `effect()`** (ni anti-pattern de sincronizar estado).
3. Control flow moderno: 100% `@if`/`@for`/`@switch`, todos los `@for` con `track` correcto. Cero `*ngIf`/`*ngFor`.
4. Componentes standalone, `inject()` en todas partes, `output()` donde corresponde, `afterNextRender`; interceptors funcionales correctos (`HttpInterceptorFn` + `withInterceptors`), sin class-based legacy.
5. NgRx SignalStore usado con criterio (restauración del estado del listado).
6. RxJS razonable donde se usa: `distinctUntilChanged` + `debounceTime` en búsqueda, `startWith` en toSignal, suscripciones gestionadas en `ngOnDestroy` de `RaidsComponent`.
7. UX robusta: actualización optimista con rollback en confirmación/borrado, guard contra doble envío (`pendingToggles`), debounce con reset de paginación, restauración de scroll con `afterNextRender`, agrupación de notificaciones SSE en ráfaga, resync al reconectar EventSource.
8. A11y notable: `aria-label` en botones de icono, `aria-hidden` en decorativos, `aria-pressed` en toggle, `focus-visible` en tarjetas, navegación por teclado en tarjetas de raid, atajo Ctrl/⌘+K, `role="img"` en logo, `lang="es"`, iframes con `title`.
9. Temado moderno: Material 3 con `mat.theme()` + `light-dark()`, tokens CSS por tema (`--rp-*`), respeto de `prefers-color-scheme`, fallback `@supports` para `backdrop-filter`.
10. Bundle budgets definidos, `outputHashing: all` en producción.
11. Tests de calidad: specs de raids cubren eventos SSE, rollback y `stopPropagation`; `FakeEventSource` completo con reloj de Jasmine; format.service cubre casos borde (medianoche/mediodía) con funciones puras testeables; nombres de tests en español describen comportamiento.

### Infraestructura / proceso
- `.env` correctamente gitignoreado (verificado); commits semánticos; flujo openspec bien mantenido con reglas anti-credenciales en `config.yaml`; specs vivas por feature.

---

## 🎯 Roadmap sugerido consolidado

El código base está sano; el mayor salto de calidad ahora viene de **automatización y robustez, no de reescritas**:

1. **Semana 1 — Robustez de API y build de producción**: Bean Validation en raids (B1), configuración de producción real (F1), semántica del 401 en el interceptor (F2), decisión sobre CSRF/tokens (B5) y tope de paginación. Arreglos pequeños con impacto directo en producción.
2. **Semana 2 — Desbloquear CI**: Testcontainers (B2) + GitHub Actions que ejecuten `mvn verify` y `ng test` en cada push. Añadir `mvnw`, jacoco y failsafe. Convertir los tests existentes en red de seguridad real.
3. **Semana 3 — Correctitud de tiempo real**: eventos post-commit (B3), idempotencia de confirm (B4), race del buscador (F5), heartbeat SSE y manejo de expiración de sesión (importantes backend 5 / frontend 14).
4. **Después — Higiene y arquitectura**: unificar exception handlers (+ `ProblemDetail`), `@ConfigurationProperties`, consolidar config en un solo archivo con perfiles, ESLint, actualizar README, limpiar `.env` + añadir `.env.example`, docker-compose y `deploy.sh` reales, lazy routes + OnPush, migración a zoneless, dividir los 3 componentes monolíticos, mover `Gimnasios.xlsx`/`tipos.svg` y completar los specs que faltan.

### Consejo de proceso

El AGENTS.md pide Java 21 moderno (sealed classes, virtual threads) y apenas hay huella de ello — o se aplican, o se ajusta el AGENTS.md para que refleje lo que el proyecto realmente usa. Lo mismo con los nombres: la mezcla español/inglés (`bossOscuro` vs `bossDark`, `NivelesService` vs `FormatService`) conviene unificarla en una sola convención antes de que se propaguen más.

---

**Fecha de la revisión consolidada:** 16 de diciembre de 2026