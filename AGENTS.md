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
- **Backend — estructura por features (hexagonal)**: el backend se organiza por feature (`com.raids.pkmn.<feature>`) con subpaquetes `entity`, `repository`, `service`, `web`, `response`, `exception` y, cuando hay acceso cruzado entre features, `port` y `adapter`:
  - Los servicios NO reciben DTOs web como parámetro: el controller mapea el `@RequestBody` validado a un command propio del feature (`<Accion>Command` en `service`); Bean Validation permanece en el borde web.
  - El acceso a datos de otra feature pasa por puertos owned by el consumidor (`<feature>/port`, interfaces de capacidad tipo `GymDirectory`) que devuelven views propias del feature (`<Feature>View`, records sin tipos ajenos); nunca entidades de otra feature.
  - Los únicos que conocen repositorios y tipos de otra feature son los adapters (`<feature>/adapter`): delegan y mapean entidad → view. Dirección de dependencias: `web → service → port ← adapter → repository de la otra feature`. Un servicio que importa `*.repository`, `*.entity` o `*.web` de otra feature es un hallazgo.
  - Excepción aceptada: los tipos de respuesta de otra feature (`GymResponse`, `LevelResponse`, `GpsCoordinates`) pueden usarse para ensamblar respuestas de la API (reutilización de contrato, no acoplamiento de infraestructura); su uso debe quedar documentado en el change.
  - `PokemonRepository` es una interfaz provider-side heredada; el acceso cruzado nuevo sigue el patrón puerto-en-el-consumidor (ver `PokemonDirectory`), no se duplica el patrón provider-side.
- **Frontend**: Seguir las convenciones de Angular 22 (signals, standalone components, control flow syntax `@if`/`@for`).
- **Frontend — convenciones establecidas**: la app es zoneless (`provideZonelessChangeDetection`) con componentes standalone y rutas lazy (`loadComponent`); los componentes usan `ChangeDetectionStrategy.OnPush` y signals (`signal`, `computed`, `toSignal`, `httpResource`) en lugar de RxJS para el estado:
  - El estado de cliente vive en stores `@ngrx/signals` (`src/app/store/<nombre>.store.ts`) con su `.spec.ts` colocalizado; el estado de servidor se resuelve con `httpResource`/`resource`, sin caché ni suscripciones manuales.
  - Las dependencias inyectadas en componentes son `private readonly` salvo que la plantilla las use.
  - Los imports solo de tipos usan `import type`; no se usan casts `as` innecesarios cuando el `httpResource<T>` ya tipa la respuesta.
  - Los imports cruzados entre directorios usan los aliases de ruta de `tsconfig.json` (`@app/*` → `src/app/*`, `@comp/*` → `src/app/component/*`, `@env/*` → `src/environments/*`); los imports al propio directorio (`./`) se conservan y no se usan rutas relativas `../`.
  - Styles/templates se externalizan a `.html`/`.scss` cuando crecen; los atajos de teclado usan el objeto `host` del decorador antes que `@HostListener` de documento.
- **Frontend — lint y format**: Antes de commitear cambios del frontend, ejecutar `pnpm format` y `pnpm lint` en `frontend/` y verificar que ambos queden en verde (Prettier con `printWidth: 100` y `singleQuote: true`; `pnpm format:check` verifica sin escribir).
- **API REST**: Comunicación entre frontend y backend mediante endpoints REST con JSON.
- **No guardar datos sensibles**: La aplicación no almacena información personal del usuario.
- **Priorizar usabilidad**: El flujo debe ser rápido y simple — ingresar datos, generar texto, copiar, listo.
