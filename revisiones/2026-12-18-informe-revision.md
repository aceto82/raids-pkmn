# Informe de revisión — 2026-12-18

Revisión completa del proyecto (backend y frontend) siguiendo las buenas prácticas de
`AGENTS.md` y los skills del repo (`java-springboot`, `angular-best-practices`,
`java-junit`, `141-java-refactoring-with-modern-features`). Contrastado contra el
informe consolidado del 2026-12-16 (`2026-12-16-informe-revision-consolidado.md`):
desde entonces se han aplicado 93 commits que corrigieron la mayoría de sus hallazgos.

## Estado general

El proyecto está **en muy buen estado**. Los 8 hallazgos críticos del informe anterior
(B1–B5, F1–F3) están **todos corregidos y verificados**, y la mayoría de los hallazgos
importantes/minores también. La calidad automatizada pasa limpia:

| Comprobación | Resultado |
|---|---|
| Backend `mvn test` (Testcontainers + H2) | ✅ **127 tests, 0 fallos** |
| Frontend `ng test` (Karma/ChromeHeadless) | ✅ **229 tests, 0 fallos** |
| Frontend `pnpm lint` | ✅ Verde |
| Frontend `pnpm format:check` | ✅ Verde |

## Corregido desde el informe del 16-12 (verificado)

- **B1** Bean Validation en `RaidCreateRequest` (anotaciones completas) + `GlobalExceptionHandler` con mapeo 400/404/409.
- **B2** Tests de integración con Testcontainers (`postgres:18.0`) + slices `@DataJpaTest` con H2; la suite ya no requiere BD externa.
- **B3** Eventos SSE publicados post-commit vía `RaidEventListener` (`@TransactionalEventListener(AFTER_COMMIT)`).
- **B4** Race de confirmación resuelta con `insertIfAbsent` (`ON CONFLICT DO NOTHING`) — javadoc explicativo en `RaidConfirmationJpaRepository.java:55`.
- **B5** CSRF: decisión documentada con modelo de amenaza en `KeycloakSecurityConfig` + cookie `SameSite=Lax`.
- **F1** Build de producción arreglado (`fileReplacements` en `angular.json`).
- **F2** `auth.interceptor.ts` propaga el error con `throwError` tras redirigir.
- **F3** Sanitización vía API pública `DomSanitizer.bypassSecurityTrustResourceUrl` (en `gym.component.ts` y `raid-card.component.ts`).
- Y los importantes: zoneless (`provideZonelessChangeDetection`), rutas lazy + wildcard, OnPush en todas las pages, migración a `httpResource`, stores `@ngrx/signals` (`RaidListStore`, `GymsListStore`), SSE con heartbeat/backoff/indicador offline, paginación con tope `MAX_PAGE_SIZE`, límite 20 raids/usuario, logout POST-only, `SecurityProperties` como fuente única, iconos self-hosted, etc.

## Hallazgos aún abiertos

### Backend

**Medio**

1. **Acoplamiento entre features en `RaidService`** (`raid/service/RaidService.java`): inyecta `GymJpaRepository` y `LevelJpaRepository` directamente y `create()` recibe el DTO web `RaidCreateRequest` como parámetro. Invierte el layering (service → web) y rompe las fronteras feature-based que sigue el resto del código. Lo idóneo: un puerto/servicio de gimnasios y niveles, y un command/DTO propio del feature `raid`.
2. **`pom.xml` sin sección `<build>`**: no hay `spring-boot-maven-plugin` (no se puede generar el fat jar ejecutable), ni JaCoCo, ni separación failsafe (`*IT`). Tampoco existe wrapper `mvnw` (el README lo admite y `dev.sh` hace fallback a `mvn` del sistema).
3. **README desactualizado**: documentaba `GET /api/v1/niveles` cuando el endpoint real es `/api/v1/levels`, además de formas de respuesta obsoletas (paginación de raids, `nivelId` vs `levelId`, campos de niveles en español) y conteo de tests incorrecto. *(Corregido el 2026-12-18; ver nota final.)*
4. **Sin Spring Actuator**: ni health check ni métricas; útil para despliegue y para que un proxy/load balancer sondee el servicio.
5. **Virtual threads no habilitadas**: `application.yml` no tiene `spring.threads.virtual.enabled: true`, pese a que AGENTS.md las menciona. Con SSE y llamadas RestClient al catálogo Pokémon es un win casi gratis.
6. **`GlobalExceptionHandler.java:97-98`**: javadoc huérfano (`/** Validaciones de negocio de raids... */`) apilado sobre el javadoc de `handleRaidLimitExceeded`. Cosmético.
7. **Faltan handlers de `Exception` genérico y `AccessDeniedException`**: los 500 y los 403 no devuelven la shape `ErrorResponse` que usan el resto de endpoints (inconsistencia para el frontend).
8. **`gymColor` sin validar contra valores permitidos**: `RaidCreateRequest` acepta cualquier string de ≤10 caracteres; el README (y el frontend) solo admiten `blue|red|yellow|white`. Un `@Pattern` o enum lo cierra.
9. **Búsqueda lineal en `pokemonCatalog`**: `RaidService` recorre `findById` por cada `bossId` distinto, y `PokemonRepositoryImpl.findById` es O(n) sobre la lista en memoria. Con catálogo pequeño no duele, pero un `Map<Integer, PokemonInfoRecord>` en el loader lo vuelve O(1).
10. **`GymService.search`**: condición redundante `if (hasSearch || (hasCity && search != null))`.
11. **Sin índice en `raid.created_by`**: `countByCreatedByAndRaidTimeAfter` (límite 20/usuario) filtra por `created_by` + `raid_time`; la migración V3 solo indexa `raid_time` y `gym_id`. Un índice compuesto `(created_by, raid_time)` lo blindaría a medida que crezca la tabla.
12. **Trade-off aceptado** (no es hallazgo): la columna `nivel_id`/`descripcion`/`icono` en español en las tablas de catálogo, coherente con el dominio pero inconsistente con el resto del esquema en inglés.

### Frontend

**Medio**

13. **`GymComponent` inyecta todo como `public`** (`component/gym/gym.component.ts`): `fb`, `gymSelection`, `levelService`, `formatService`, `clipboard`, `router`, `snackBar`, `raidsService`, `sanitizer`. Verificado con grep que **ninguno** se usa en la plantilla → todos deberían ser `private readonly`, como ya se hizo en `GymsComponent` y `RaidsComponent`. Es la inconsistencia más visible con el resto del código.
14. **`environment.prod.ts` con `frontendUrl: ''`**: el flujo de login construiría `returnUrl=` vacío en producción. O se documenta el reverse proxy que lo inyecta, o se fija un valor por defecto.
15. **Sin CI de frontend**: `.github/workflows/` solo tiene `backend-ci.yml`. Nadie ejecuta `lint`, `format:check`, `test` ni `build` del frontend automáticamente. Además los tests requieren Chrome (`CHROME_BIN`/`ChromeHeadless`): en un runner de GitHub Actions haría falta instalar Chromium o configurar `karma.conf` con `ChromeHeadlessNoSandbox`.

**Bajo**

16. **Polling de 60 s en `raids.component.ts` ignora Page Visibility**: sigue pidiendo datos con la pestaña en segundo plano. Un `visibilitychange` que pause/reanude el intervalo (o que dispare un resync al volver) es lo idóneo, sobre todo teniendo ya el stream SSE.
17. **SSE sin salida ante 401 persistente**: `raid-realtime.service.ts` reintenta con backoff indefinidamente aunque la sesión caduque; nunca redirige a login. Y el `EventSource` se abre eager desde el constructor de `AppComponent` aunque no haya sesión.
18. **Plantillas/estilos inline en `pokemon-search.component.ts` (~70 líneas de estilos) y `header.component.ts` (~90 líneas)**: inconsistente con la externalización a `.html`/`.scss` que se hizo en gyms/gym/raids.
19. **Casts `as` innecesarios**: `this.listResource.value() as GymPageResponse` (gyms), `as RaidPage` (raids), `(POKEMON_TYPE_COLORS as Record<string, string>)[type]` (raid-card). Con `httpResource<Tipado>` el tipado llega solo.
20. **`@HostListener('document:keydown...')` para Ctrl/Cmd+K en `gyms.component.ts`**: el skill de Angular prefiere el objeto `host` del decorador.
21. **Flags legacy en `tsconfig.json`**: `experimentalDecorators: true` y `useDefineForClassFields: false` siguen activos; Angular 22 con zoneless no los necesita.
22. **`navigateToLogin` mutable a nivel de módulo** en `auth.interceptor.ts` con hooks `set/reset` para tests: un token de DI (`InjectionToken`) sería más limpio y testeable sin estado global.
23. **`format.service.ts:5`** importa el tipo `RaidFormData` sin el modificador `type` (el resto del proyecto ya usa `import type`).
24. **`generate()` en `gym.component.ts`** retorna en silencio si el formulario es inválido; convendría `markAllAsTouched()` para que el usuario vea qué falta (skill 10.2).

### Infraestructura

25. **Sin estrategia de artefactos de producción**: sin `spring-boot-maven-plugin` (punto 2) no hay jar ejecutable; el `environment.prod.ts` es un placeholder documentado. Si el despliegue es manual vía reverse proxy, conviene documentarlo; si no, falta definir el pipeline de build.

## Recomendaciones priorizadas

1. **README** (punto 3): corregir `/niveles` → `/levels`, las formas de respuesta y el conteo de tests. *[Hecho el 2026-12-18.]*
2. **`GymComponent` a `private readonly`** (punto 13): consistencia y encapsulación, coste mínimo.
3. **CI de frontend** (punto 15): workflow con `pnpm install --frozen-lockfile`, `lint`, `format:check`, `test` (ChromeHeadless) y `build`. Hoy la mitad del repo no tiene red de seguridad automática.
4. **`pom.xml`**: añadir `spring-boot-maven-plugin` (repackage), JaCoCo y wrapper `mvnw`. Desbloquea jar ejecutable y métricas de cobertura.
5. **Layering de `RaidService`** (punto 1): extraer puertos para gym/level y un DTO propio del feature. Refactor mediano pero acota el acoplamiento antes de que el backend crezca.
6. **Handlers de error 500/403** (punto 7) + `@Pattern` en `gymColor` (punto 8) + índice `created_by` (punto 11): grupo de mejoras de robustez baratas.
7. **Page Visibility + salida de SSE ante 401** (puntos 16–17): pulido de la experiencia en tiempo real.

En conjunto: el código supera con holgura el listón de buenas prácticas para un proyecto
de su tamaño; lo que queda es principalmente **consistencia** (puntos 13, 18),
**documentación viva** (punto 3) y **automatización de CI/producción** (puntos 2, 15, 25).

---

**Nota posterior (2026-12-18):** el punto 3 (README) quedó corregido en el árbol de
trabajo de esta misma fecha: `/niveles` → `/levels`, respuestas paginadas de raids,
`levelId`, campos de niveles en inglés, `search` en `/gyms`, logout POST-only,
ejemplos de Pokémon alineados con `pokemons.json` y conteos de tests reales
(backend 127, frontend 229).