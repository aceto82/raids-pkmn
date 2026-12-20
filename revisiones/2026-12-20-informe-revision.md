# Informe de revisión — 2026-12-20

Revisión completa del proyecto (backend, frontend y la nueva suite E2E) siguiendo las
buenas prácticas de `AGENTS.md` y los skills del repo
(`707-technologies-hexagonal-architecture`, `angular-best-practices`, `java-springboot`).
Contrasta con el informe del 2026-12-18 (`2026-12-18-informe-revision.md`): desde entonces
se aplicó el change `add-e2e-testing` (suite E2E con Playwright + realm de Keycloak + CI) y
varios cambios harden/fix que cerraron la mayoría de los hallazgos abiertos entonces.

## Estado general

El proyecto está **en muy buen estado**. La calidad automatizada pasa limpia y la suite E2E
—el bloque que quedaba pendiente de la revisión— quedó implementada, verificada en local
(arranque en frío) y confirmada funcionando en el CI de GitHub.

## Quality gates (verificados el 2026-12-20)

| Comprobación | Resultado |
|---|---|
| Backend `mvn test` | ✅ **156 tests, 0 fallos, 0 errores** (BUILD SUCCESS) |
| Backend `mvn package` (fat jar) | ✅ `raids-pkmn-backend-0.0.1-SNAPSHOT.jar` (~62 MB) |
| Frontend `ng test` (Karma/ChromeHeadless) | ✅ **235 tests, 0 fallos** |
| Frontend `pnpm lint` | ✅ Verde |
| Frontend `pnpm format:check` | ✅ Verde |
| Frontend `pnpm build` | ✅ Verde |
| Suite E2E (Playwright) | ✅ 7 tests (local + CI GitHub) |

> Nota: los tests del frontend requieren `CHROME_BIN` apuntando a un Chrome/Chromium
> (local: `/usr/bin/chromium`) y el launcher `ChromeHeadlessNoSandbox`; el CI lo resuelve
> con `browser-actions/setup-chrome`. Sin `CHROME_BIN` el runner de Karma aborta con
> "No binary for Chrome browser" (no es un fallo de código).

## Arquitectura y convenciones (verificadas)

**Backend — hexagonal por features:**
- Sin violaciones de layering: ningún servicio importa `repository`/`entity`/`web` de otra
  feature (verificado con grep sobre `*/service/*.java`).
- El patrón puerto-en-el-consumidor está en su sitio: `raid` es el consumidor (posee `port`
  + `adapter`); `gym`/`level`/`pokemon` son providers. Los `response` de otra feature se usan
  solo para ensamblar respuestas (excepción documentada en `AGENTS.md`).
- Cero `TODO`/`FIXME`/`XXX`/`HACK` en `backend/src/main`.

**Frontend — Angular 22:**
- Zoneless (`provideZonelessChangeDetection`) ✓; stores `@ngrx/signals` (`GymsListStore`,
  `RaidListStore`) ✓; componentes standalone ✓.
- Las lecturas de estado de servidor se resuelven con `httpResource()` (los servicios lo
  documentan); sin caché ni suscripciones manuales para estado.
- 0 imports relativos a padre (`../`); los imports cross-directorio usan los aliases
  (`@app/*`, `@comp/*`, `@env/*`) ✓.
- 11 de 12 componentes con `ChangeDetectionStrategy.OnPush` (ver hallazgos).

## Hallazgos del 2026-12-18 — estado

La mayoría de los 25 hallazgos abiertos el 18-12 fueron **cerrados** por los cambios
posteriores. Verificados directamente:

- **Backend**: acoplamiento de `RaidService` resuelto con puertos/views/command
  (`10dd6bb`); `pom.xml` con `spring-boot-maven-plugin` + JaCoCo + wrapper `mvnw`
  (`0b64a82`); Actuator (`42a8237`); virtual threads (`01be383`); handlers 403/500 con shape
  `ErrorResponse` (`cae28bb`); validación de `gymColor` (`f711a90`); condición redundante en
  `GymService.search` (`e35cbf8`); índice compuesto `(created_by, raid_time)` (`88caa52`);
  README actualizado (`b799704`).
- **Frontend**: `GymComponent` con dependencias `private readonly`; atajos de teclado con el
  objeto `host` del decorador (en vez de `@HostListener` de documento); `markAllAsTouched()`
  en `generate()`; flags legacy de `tsconfig` (`experimentalDecorators`,
  `useDefineForClassFields`) removidos; CI de frontend (`add-frontend-ci`); Page Visibility
  considerado en `raids.component.ts` (`fromEvent(document, 'visibilitychange')`).

Quedan **abiertos** (menores o ligados a despliegue):
- `environment.prod.ts` sigue siendo placeholder (ver "Pendiente").
- `format.service.ts:5` importa el tipo `RaidFormData` dentro de un import mixto (junto a
  valores) sin modificador `type` — cosmético.

## Hallazgos actuales (nuevos, menores)

### Frontend

**Bajo**

1. **`app.component.ts` sin `ChangeDetectionStrategy.OnPush`**: es el único de los 12
   componentes que no lo usa. Es el shell raíz (`<app-header>` + `<router-outlet>`;
   inyecta `RaidRealtimeService` para mantener viva la conexión SSE a nivel de app). Con
   zoneless el impacto es mínimo, pero por consistencia con el resto convendría añadirle
   `OnPush`.

### Observación (no es violación)

- **RxJS en 7 archivos**: el uso es mayormente legítimo e intencional — interceptor
  (`catchError`/`throwError`), difusión de eventos SSE vía `Subject` en
  `raid-realtime.service`, debounce de búsqueda (`debounceTime`/`distinctUntilChanged`),
  mutaciones HTTP (`Observable.subscribe`) y eventos DOM (`fromEvent`). Las **lecturas** de
  estado de servidor sí usan `httpResource()` (sin suscripciones manuales para estado), de
  modo que el híbrido es razonable y coherente con la convención de signals.

## Pendiente

- **Estrategia de despliegue a producción** — único ítem marcado en el README ("Qué falta"):
  `frontend/src/environments/environment.prod.ts` es un placeholder documentado (aún no
  existe servidor de producción); no hay Dockerfiles ni configuración de reverse proxy. Al
  desplegar hay que completar el entorno de producción, registrar los orígenes en
  `APP_SECURITY_ALLOWED_ORIGINS` y en el cliente de Keycloak, y definir el pipeline de
  build/entrega.

## Recomendaciones priorizadas

1. **Estrategia de despliegue a producción** (único pendiente real): completar
   `environment.prod.ts`, Dockerfiles/reverse proxy y pipeline de build/entrega.
2. **`app.component.ts` a `OnPush`** (bajo): consistencia con el resto de componentes.
3. **`format.service.ts`**: separar `RaidFormData` a un `import type` propio (cosmético).

En conjunto: el proyecto supera con holgura el listón de buenas prácticas para su tamaño.
Lo único realmente pendiente es la **estrategia de despliegue a producción**; el resto son
pulidos menores de consistencia.