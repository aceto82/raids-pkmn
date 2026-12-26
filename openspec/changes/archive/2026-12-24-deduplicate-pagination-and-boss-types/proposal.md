# Proposal

## Why

El informe de revisión `revisiones/2026-12-23-informe-revision-backend.md` (hallazgo 8) detecta duplicación: el parseo de los tipos del jefe (`splitTypes`) está copiado idéntico en `RaidReadService` y `RaidWriteService`, y los tres records de paginación de aplicación (`RaidPage`, `GymPage`, `PokemonPage`) son idénticos salvo nombre y paquete. Hoy es inocuo; mañana un cambio de forma de la página o del parseo deberá replicarse en tres o dos sitios, con riesgo de divergencia silenciosa.

## What Changes

- El dominio `Raid` pasa a exponer los tipos del jefe como `List<String>` (parseo del CSV persistido, inverso de la normalización ya existente); se eliminan los dos métodos privados `splitTypes` de los servicios de raid.
- Se introduce un único record de paginación de aplicación compartido, `Page<T>` en `com.raids.pkmn.shared.pagination`, y se eliminan `RaidPage`, `GymPage` y `PokemonPage`; los puertos, servicios, adapters y tests que los usaban pasan a referenciar `Page`.
- Los adapters de salida traducen la paginación de Spring Data (o el corte en memoria del catálogo Pokémon) a `Page` sin que la capa de aplicación conozca tipos de Spring Data.
- No se cambia ningún contrato REST: los records `*PageResponse` de `adapter/in/web` (tipados por feature) y la forma JSON de las respuestas quedan intactos.

## Capabilities

### New Capabilities

Ninguna. Refactor interno sin cambio de comportamiento observable.

### Modified Capabilities

Ninguna. Ningún requisito de spec cambia: la normalización de `bossTypes` y la paginación de las tres features conservan exactamente su semántica actual. Por ello el cambio declara `skip_specs: true` en `.openspec.yaml`.

## Impact

- **Backend (solo)**: `raid/domain/Raid.java`, `raid/application/RaidReadService.java`, `raid/application/RaidWriteService.java`, los puertos `RaidRepository`, `GymRepository` y `PokemonCatalog`, los adapters `RaidRepositoryAdapter`, `GymRepositoryAdapter` y `PokemonCatalogAdapter`, los read services y controllers/assemblers que referencian los `*Page`, y los tests que los usan (`RaidTest`, `RaidRepositoryTest`, `RaidReadServiceTest`, `RaidWriteServiceTest`, `GymReadServiceTest`, `GymRepositoryAdapterTest`, `PokemonReadServiceTest`, `PokemonCatalogAdapterTest`).
- **Sin impacto**: API REST, frontend, esquema de base de datos, dependencias y configuración.
- **Verificación**: suite de tests del backend en verde (`./mvnw test` en `backend/`); `openspec validate`.
