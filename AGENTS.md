# Agents - Raids PKMN

## Descripción de la Aplicación

**Raids PKMN** es una aplicación web que permite a los jugadores de Pokémon GO crear textos formateados con la información de una raid que desean realizar, para copiarlos al portapapeles y compartirlos fácilmente en chats de WhatsApp, Discord, Telegram u otras redes sociales, con el fin de convocar a otras personas a participar en la raid.

## Stack Tecnológico

### Backend
- **Java 21**
- **Spring Boot 4**

### Frontend
- **Angular 22**

## Funcionalidad Principal

1. El usuario ingresa los datos de la raid de Pokémon GO que quiere realizar (ubicación, nivel de raid, horario, gym, etc.).
2. La aplicación genera un texto formateado y listo para compartir.
3. El usuario puede copiar el texto al portapapeles con un solo clic.
4. El texto copiado se pega directamente en cualquier chat o red social para convocar a otros jugadores.

## Reglas para Agentes

- **Skills de buenas prácticas**: Antes de implementar o revisar código, revisar los skills disponibles — `.agents/skills/` del repo y `~/.agents/skills/` del usuario — cuyos temas correspondan a la tarea (backend Spring Boot/Java, frontend Angular, testing, arquitectura, patrones de diseño, Docker, etc.), leer su `SKILL.md` y seguir las buenas prácticas que documentan.
- **Backend**: Seguir las convenciones de Spring Boot 4 y Java 21 (records, sealed classes, pattern matching, virtual threads cuando aplique), aplicar principios SOLID.
- **Backend — estructura por features (hexagonal lite)**: el backend se organiza por feature (`com.raids.pkmn.<feature>`) con tres capas:
  - `domain/`: agregados y política de negocio. La entidad JPA **es** el agregado (sin modelo de persistencia duplicado); las reglas viven en el dominio (métodos del agregado y clases de política como `RaidSchedule`), no en los servicios. Excepciones de dominio en `domain/exception/`.
  - `application/`: casos de uso y puertos de salida. Un servicio de escritura y uno de lectura por feature cuando conviene separar ambos (`RaidWriteService`/`RaidReadService`); los servicios NO reciben DTOs web como parámetro: el controller mapea el `@RequestBody` validado a un command propio del feature (`<Accion>Command` en `application/`); Bean Validation permanece en el borde web. Los servicios devuelven vistas propias de aplicación (p. ej. `RaidDetailView`), nunca DTOs web. Los puertos de salida viven en `application/port/out/` (interfaces de capacidad, p. ej. `GymDirectory`, `RaidRepository`) y devuelven views propias del feature (`<Feature>View`, records sin tipos ajenos); la aplicación no importa Spring Data, JPA ni tipos web.
  - `adapter/`: únicos que conocen infraestructura. `in/web/` (controller, request, responses y el assembler que mapea vistas → DTOs, p. ej. `RaidResponseAssembler`; los tipos de respuesta de otra feature —`GymResponse`, `LevelResponse`, `GpsCoordinates`— solo se usan ahí, para ensamblar respuestas de la API). `out/persistence/` (repositorios JPA + adapters que implementan los puertos, traduciendo `Page`/`Pageable` a tipos propios como `RaidPage`). `out/directory/`, `out/streaming/` (eventos, SSE) y `out/scheduling/` (jobs) para el resto de infraestructura.
  - Dirección de dependencias: `adapter.in → application → port.out ← adapter.out`. Los únicos que conocen repositorios y tipos de otra feature son los adapters de salida: delegan y mapean entidad → view. Un servicio que importe `*.repository`, `*.entity` o `*.web` de otra feature es un hallazgo.
  - `PokemonRepository` es una interfaz provider-side heredada; el acceso cruzado nuevo sigue el patrón puerto-en-el-consumidor (ver `PokemonDirectory`), no se duplica el patrón provider-side.
  - Las features `raid`, `pokemon`, `gym` y `level` cumplen esta estructura y son la referencia.
- **Frontend**: Seguir las convenciones de Angular 22 (signals, standalone components, control flow syntax `@if`/`@for`).
- **Frontend — convenciones establecidas**: la app es zoneless (`provideZonelessChangeDetection`) con componentes standalone y rutas lazy (`loadComponent`); los componentes usan `ChangeDetectionStrategy.OnPush` y signals (`signal`, `computed`, `toSignal`, `httpResource`) en lugar de RxJS para el estado:
  - El estado de cliente vive en stores `@ngrx/signals` (`src/app/store/<nombre>.store.ts`) con su `.spec.ts` colocalizado; el estado de servidor se resuelve con `httpResource`/`resource`, sin caché ni suscripciones manuales.
  - El estado derivado se expresa con `computed`/`linkedSignal`; `effect()` se reserva a side-effects y solo es excepción documentada (change `document-effect-state-sync-exception`) cuando: emite un `output()` al resolver un recurso async, escribe un `FormGroup` imperativo (`patchValue`) desde una señal, o sincroniza `httpResource → store` en un store que admite mutaciones imperativas (SSE, optimistas con rollback, cache de restore) que una derivación sobrescribiría. Cada sitio que use `effect()` por una de estas excepciones lo cita en un comentario; un `effect()` sin encaje es un hallazgo de revisión.
  - Las dependencias inyectadas en componentes son `private readonly` salvo que la plantilla las use.
  - Los imports solo de tipos usan `import type`; no se usan casts `as` innecesarios cuando el `httpResource<T>` ya tipa la respuesta.
  - Los imports cruzados entre directorios usan los aliases de ruta de `tsconfig.json` (`@app/*` → `src/app/*`, `@comp/*` → `src/app/component/*`, `@env/*` → `src/environments/*`); los imports al propio directorio (`./`) se conservan y no se usan rutas relativas `../`.
  - Styles/templates se externalizan a `.html`/`.scss` cuando crecen; los atajos de teclado usan el objeto `host` del decorador antes que `@HostListener` de documento.
- **Frontend — lint y format**: Antes de commitear cambios del frontend, ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde (Prettier con `printWidth: 100` y `singleQuote: true`; `pnpm format:check` verifica sin escribir).
- **API REST**: Comunicación entre frontend y backend mediante endpoints REST con JSON.
- **No guardar datos sensibles**: La aplicación no almacena información personal del usuario.
- **Priorizar usabilidad**: El flujo debe ser rápido y simple — ingresar datos, generar texto, copiar, listo.
