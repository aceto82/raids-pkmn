# Proposal

## Why

El listado de raids por cercanía (`listActiveNearby`) resuelve los gimnasios
dentro del radio y, después, los datos de esos gimnasios en dos lecturas
separadas. Si un administrador cambia el estado de un gimnasio de `ACTIVO` a
`INACTIVO`/`PENDIENTE` entre ambas, el gimnasio deja de resolverse, la
distancia queda en `null` y el ordenamiento por cercanía lanza
`NullPointerException` (HTTP 500) para esa petición. Además, la distancia se
recalcula dentro del comparador en vez de reutilizar el mapa ya calculado.

## What Changes

- En el filtro de cercanía, las raids cuyo gimnasio ya no se resuelve como
  activo durante la consulta se **descartan** del resultado (en lugar de
  fallar), y los metadatos de paginación reflejan solo el subconjunto
  restante.
- El ordenamiento por cercanía reutiliza las distancias ya calculadas, sin
  recalcular la distancia Haversine en cada comparación.
- Cobertura de test para el caso de gimnasio no resuelto (mapa parcial de
  gimnasios) y para la exclusión de esas raids.

## Capabilities

### New Capabilities

<!-- Ninguna: el cambio refina el comportamiento de una capability existente. -->

### Modified Capabilities

- `raid-service`: el requirement "Filtrar raids activas por cercanía" pasa a
  especificar que las raids cuyo gimnasio deja de resolverse como activo
  durante la consulta se excluyen del resultado en lugar de provocar un
  error.

## Impact

- **Código**: `backend/src/main/java/com/raids/pkmn/raid/application/RaidReadService.java`
  (método `listActiveNearby` y su ordenamiento); sin cambios en API, esquema
  de base de datos ni dependencias.
- **Tests**: `backend/src/test/java/com/raids/pkmn/raid/application/RaidReadServiceTest.java`.
- **Comportamiento**: en el caso normal (sin cambio de estado a mitad de
  consulta) la respuesta es idéntica; solo cambia el comportamiento ante la
  carrera, de HTTP 500 a exclusión de las raids afectadas.
