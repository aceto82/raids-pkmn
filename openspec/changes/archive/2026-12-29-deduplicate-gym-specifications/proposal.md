# Proposal

## Why

`GymRepositoryAdapter` concentra tres `Specification` (`specification`,
`mySpecification` y `adminSpecification`) que duplican los mismos predicados
opcionales: ciudad exacta y búsqueda de texto case-insensitive sobre nombre o
dirección. Solo difieren en el predicado obligatorio (estado `ACTIVO`, dueño
`createdBy` o estado opcional). La duplicación hace que cualquier cambio en la
semántica de búsqueda (por ejemplo, un nuevo campo buscable o un cambio de
escape de `LIKE`) deba replicarse en tres sitios.

## What Changes

- Extraer los predicados compartidos como helpers privados dentro de
  `GymRepositoryAdapter` (predicado de ciudad y predicado de búsqueda de
  texto) y componer las tres `Specification` a partir de ellos, manteniendo
  cada una su predicado obligatorio.
- Sin cambios de comportamiento: las consultas generadas, el orden de los
  predicados y la paginación quedan idénticos; `RaidReadService` y el resto
  del backend no se tocan, y no se crea ningún paquete compartido (raid no
  usa `Specification` todavía).

## Capabilities

### New Capabilities

<!-- Ninguna: refactor puro sin cambio de comportamiento. -->

### Modified Capabilities

<!-- Ninguna: no cambia ningún requirement de spec. El change declara
     `skip_specs: true` en su `.openspec.yaml`. -->

## Impact

- Archivo afectado: `backend/src/main/java/com/raids/pkmn/gym/adapter/out/persistence/GymRepositoryAdapter.java`.
- Verificación: `GymRepositoryAdapterTest` (los tres caminos de
  Specification) y build de backend en verde.
