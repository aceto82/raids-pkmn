# Tasks

## 1. Backend: detalle público por id

- [x] 1.1 Implementar `RaidReadService.getById(UUID)` reutilizando `RaidRepository.findById` y los directorios, con `confirmedByMe=false`, `canDelete=false` y 404 (`RaidNotFoundException`) si no existe o no está activa; verificar con tests unitarios del servicio (activa, inexistente e inactiva)
- [x] 1.2 Exponer `GET /api/v1/raids/{id}` en `RaidController` sin `Principal`, mapeando con el assembler existente; verificar con un test web que responde 200 con los indicadores en falso y 404 ante id inexistente

## 2. Backend: página OpenGraph y seguridad

- [x] 2.1 Agregar el adaptador web `GET /r/{id}` (`text/html`) que genera `og:title`, `og:description`, `og:image` (shiny si `bossShiny`, si no normal) y redirect a la vista de la SPA, reutilizando el caso de uso público; verificar con tests que cubren shiny, normal, sin sprite, inexistente e inactiva
- [x] 2.2 Acotar `permitAll` en `KeycloakSecurityConfig` a `GET /api/v1/raids/{id:uuid}` y `GET /r/{id:uuid}` sin hacer público `/api/v1/raids/stream` ni el listado; verificar con tests de seguridad sin sesión (200 en los públicos, autenticación exigida en el listado y en el stream)

## 3. Frontend: vista pública y card

- [x] 3.1 Agregar `RaidsService.getRaidRequest(id)` y la ruta lazy `raids/:id` sin guard ni enlace en el navbar; verificar con tests de rutas y del servicio
- [x] 3.2 Crear `PublicRaidDetailComponent` con `httpResource` que muestra `RaidCardComponent` en modo público y el mapa inline debajo, con estado de no encontrada ante 404; verificar con tests del componente (éxito y 404)
- [x] 3.3 Agregar el input `publicMode` a `RaidCardComponent` que oculta confirmar y el botón de mapa conservando copiar y compartir; verificar con tests de la card en ambos modos
- [x] 3.4 Extraer `GymMapEmbedComponent` desde `buildOsmEmbedUrl` y usarlo en la vista pública y en `RaidMapModalComponent`; verificar con tests del embed y del modal

## 4. Frontend: compartir y sesión

- [x] 4.1 Agregar el botón Compartir junto al de copiar en `RaidCardComponent` que comparte `${backendUrl}/r/{id}` con Web Share API y copia al portapapeles como alternativa; verificar con tests (con y sin `navigator.share`)
- [x] 4.2 Evitar que `RaidRealtimeService` conecte ni redirija a login mientras la ruta actual es el detalle público, reconectando al salir; verificar con tests del servicio (ruta pública anónima y listado autenticado)

## 5. Verificación de integración

- [x] 5.1 Ejecutar la suite backend (`mvn test`) y verificar que quede en verde
- [x] 5.2 Ejecutar `pnpm test`, `pnpm lint` y `pnpm format:check` en `frontend/` y verificar que queden en verde
- [x] 5.3 Verificar manualmente el flujo completo: crear una raid, compartir `/r/{id}` sin sesión (vista previa con sprite y datos), abrir la vista pública con card y mapa, y confirmar que el listado y el login siguen intactos

## Workflow follow-up

- Archivar el change tras satisfacer los requisitos de revisión del proyecto.
