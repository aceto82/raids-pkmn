# Proposal

## Why

La feature `pokemon` sigue en la estructura plana heredada (`data`/`model`/
`repository`/`service`/`web`/`response`) que `AGENTS.md` dejó como migración
pendiente tras la reorganización hexagonal lite de `raid`. Hoy el servicio
devuelve `Page<PokemonInfoRecord>` de Spring Data, los DTOs web se construyen
desde el modelo con métodos `from(...)`, y `PokemonRepository` actúa como
interfaz provider-side: el único consumidor cruzado,
`PokemonDirectoryAdapter` de `raid`, depende directamente de ese repositorio y
de `PokemonInfoRecord`/`PokemonSprites` en lugar de la aplicación de
`pokemon`. Conviene cerrar esa migración ahora, con el patrón ya probado en
`raid`, antes de que el acoplamiento se multiplique.

## What Changes

- Reorganización de la feature `pokemon` en backend hacia una estructura
  hexagonal lite: `domain/` (entrada del catálogo y excepciones de dominio),
  `application/` (caso de uso de lectura y puerto de salida propio, sin tipos
  de Spring Data) y `adapter/` (`in/web` con controller y assembler, y
  `out/catalog` con el adapter en memoria, el loader PokeAPI/snapshot y sus
  propiedades).
- Un único servicio de aplicación de lectura (`PokemonReadService`): no hay
  escritura ni agregado JPA, por lo que no se crea un servicio de escritura
  ni comandos de creación; el puerto de salida (`PokemonCatalog`) devuelve
  páginas y views propias del feature, no `Page<PokemonInfoRecord>`.
- Desacoplamiento del consumidor cruzado: `PokemonDirectoryAdapter` de `raid`
  deja de depender de `pokemon.repository.PokemonRepository` y pasa a delegar
  en la aplicación de `pokemon` (servicio de lectura), mapeando sus views a
  `PokemonView` de `raid`; el puerto consumidor `PokemonDirectory` y su
  vocabulario (`int bossId`) se conservan.
- El mapeo de las vistas de aplicación a los DTOs de respuesta web
  (`PokemonResponse`, `PokemonSummary`, `PokemonPageResponse`) pasa a un
  assembler en el adapter de entrada; los DTOs dejan de construirse desde el
  modelo del catálogo.
- Reubicación de los tests de `pokemon` (y del test de
  `PokemonDirectoryAdapter`) para seguir los nuevos paquetes, sin cambiar su
  cobertura ni sus aserciones de comportamiento.
- Actualización de `AGENTS.md`: `pokemon` deja de figurar como migración
  pendiente (quedan `gym` y `level`).
- No cambia ningún contrato: rutas, payloads JSON, paginación, códigos de
  estado y comportamiento del catálogo (snapshot empaquetado y refresco
  asíncrono desde PokeAPI) se conservan exactamente. Es un refactor interno
  de organización y dependencias.

## Capabilities

### New Capabilities

<!-- Ninguna: no se introduce comportamiento nuevo. -->

### Modified Capabilities

<!-- Ninguna: ninguna requirement de comportamiento cambia. El catálogo ya está
     cubierto por la capability `pokemon-service` (listado paginado/buscable y
     detalle por ID); este cambio solo reorganiza la implementación interna. -->

## Impact

- **Backend (único alcance):** todos los archivos de
  `backend/src/main/java/com/raids/pkmn/pokemon/` y sus tests en
  `backend/src/test/java/com/raids/pkmn/pokemon/` se mueven o se reescriben
  internamente; también se toca
  `backend/src/main/java/com/raids/pkmn/raid/adapter/out/directory/PokemonDirectoryAdapter.java`
  (y su test) para delegar en la aplicación de `pokemon` en lugar del
  repositorio, además de los imports de `PokemonProperties` y
  `PokemonNotFoundException` en `RaidsPkmnApplication` y
  `GlobalExceptionHandler`.
- **Sin cambios en API:** `PokemonController` mantiene rutas, métodos,
  validación y códigos de estado; el frontend no se ve afectado.
- **Sin cambios en configuración:** `pokemon.*` en `application.yml` y el
  registro de `PokemonProperties` se conservan; solo cambia el paquete.
- **Documentación:** `AGENTS.md` se actualiza en la nota de migración
  pendiente; el resto de la documentación del repo no cambia.
- **Riesgo principal:** regresiones de comportamiento por el movimiento de
  clases; se mitiga ejecutando la suite completa de tests de backend y
  manteniendo el contrato observable intacto.
