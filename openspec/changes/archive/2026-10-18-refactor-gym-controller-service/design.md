# Design

## Context

`GymController` es un record con inyección por constructor que hoy hace: parseo de params (`city`, `level`, `page`, `size`), construcción de `PageRequest`, dispatch if/else a los 5 métodos de `GymRepository`, lanzamiento de `GymNotFoundException` y mapeo a DTOs. El repositorio, el loader y los DTOs no cambian. Ver proposal.md — Why.

## Goals / Non-Goals

**Goals:**
- Responsabilidad única por clase: controller = HTTP, service = lógica de uso, repositorio = acceso a datos.
- `GymService` unit-testeable sin contexto Spring web.
- Respuestas HTTP/JSON byte-idénticas a las actuales.

**Non-Goals:**
- Cambiar la API o cualquier comportamiento observable (validaciones nuevas, p. ej. `size` máximo, van en un change aparte).
- Interfaz para `GymService` — YAGNI: una sola implementación, se extrae cuando exista una segunda.
- Modificar repositorio, loader o DTOs.

## Decisions

1. **Clase concreta `@Service`, sin interfaz** — `GymService` es una clase concreta con constructor único (inyección implícita de Spring) e `@Service`. *Alternativa:* interfaz + impl — se descarta por specular generality; no hay segunda implementación prevista.

2. **Dispatch en el service (Opción A)** — El service construye `PageRequest.of(page, size)` y decide qué método del repositorio invocar según el combo (city, level): `findAll`, `findAllByCity`, `findAllByRaidLevel`, `findAllByCityAndLevel`. *Alternativas:* `search()` único en el repo (absorbe semántica de filtros opcionales en la interfaz de datos) o strategy-por-filtro (overkill con 2 filtros) — ambas descartadas.

3. **El service devuelve dominio, nunca DTOs** — Firma: `Page<GymInfoRecord> search(String city, Integer level, int page, int size)` y `GymInfoRecord getGym(Long id)` (lanza `GymNotFoundException`). El mapeo `GymResponse.from` / `GymPageResponse.from` vive en el controller. Así el service es agnóstico de transporte y los records DTO permanecen en la capa web.

4. **Controller como clase** — Se convierte de record a clase (campos `private final`, constructor con `@Service`-style inyección única). Justificación: coherencia con tratar records como tipos de datos (model y response lo son) y dejar de usar `final` del record en la capa que puede crecer. La constante `DEFAULT_PAGE_SIZE = 20` permanece en el controller porque alimenta el `defaultValue` de la anotación `@RequestParam` (debe ser constante en tiempo de compilación).

5. **Lógica de error en el service** — `getGym` lanza `GymNotFoundException`; el manejo HTTP (404 JSON) sigue en `GymExceptionHandler`, que no cambia.

## Risks / Trade-offs

[Risk] Diferencia sutil de comportamiento en el dispatch → [Mitigación] Los 8 tests MockMvc existentes verifican cada combinación de filtros por HTTP; deben pasar sin tocarlos.
[Trade-off] Una capa más para dos endpoints — aceptado: es la base para futuras reglas de negocio (el siguiente cambio de comportamiento ya tiene dónde vivir).

## Migration Plan

Fase única: crear service, adelgazar controller, añadir `GymServiceTest`, correr suite completa. Rollback trivial (refactor local, sin datos ni API).

## Open Questions

Ninguna.
