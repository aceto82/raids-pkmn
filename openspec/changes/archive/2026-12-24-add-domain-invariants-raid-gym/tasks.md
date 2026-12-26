# Tasks

## 1. Excepciones de dominio y mapeo a 400

- [x] 1.1 Crear `InvalidRaidException` y `InvalidGymException` en
  `domain/exception/` de cada feature, siguiendo el patrón de
  `InvalidRaidScheduleException`; verificar que compilan y que
  `GlobalExceptionHandler` las mapea a HTTP 400 con mensaje descriptivo
  (verificar con un test del handler o de controller).
- [x] 1.2 Verificar que ninguna otra excepción de dominio nueva quede sin
  handler (ninguna violación de invariantes puede degradarse a 500).

## 2. Invariantes de `Raid` y `bossTypes`

- [x] 2.1 Añadir guards al constructor público de `Raid` (ids, `createdBy`,
  `bossId > 0`, `bossName` no blanco ≤ 255, `gymColor` en la lista cerrada,
  `round` 1–6, `initialConfirmed` 1–20, instantes no nulos) sin tocar el
  constructor de JPA; verificar con `RaidTest` nuevo que cada invariante
  lanza `InvalidRaidException` y que una raid válida se construye.
- [x] 2.2 Cambiar `Raid` a recibir `bossTypes` como `List<String>`
  (nulo → vacío), normalizarlo (trim, deduplicar preservando orden) y
  rechazar nulos/blancos, elementos con coma, más de 2 tipos o CSV > 100;
  verificar con `RaidTest` los escenarios de la spec `raid-service`.
- [x] 2.3 Adaptar `RaidWriteService` para pasar la lista sin hacer
  `String.join` y actualizar los tests que construían `Raid` con CSV;
  verificar que `RaidWriteServiceTest` y `RaidReadServiceTest` pasan.

## 3. Invariantes de `Gym`

- [x] 3.1 Añadir guards al constructor público de `Gym` (id no nulo, textos
  no blancos dentro de 255/255/100 tras recortar, coordenadas finitas en
  rango, `status` no nulo); verificar con `GymTest` que cada invariante
  lanza `InvalidGymException` y que el constructor de precarga sigue
  produciendo `ACTIVO` sin autor.
- [x] 3.2 Añadir guards a `Gym.updateDetails` y `Gym.changeStatus` con los
  mismos límites; verificar con `GymTest` que una edición inválida no
  altera el estado previo y que `changeStatus(null)` se rechaza.

## 4. Verificación de integración

- [x] 4.1 Ejecutar la suite completa de backend (`./mvnw test` en
  `backend/`) y verificar que no hay regresiones y que los tests de
  validación web existentes siguen en verde.
- [x] 4.2 Confirmar que `openspec validate add-domain-invariants-raid-gym`
  pasa y que los escenarios de las specs delta están cubiertos por los
  tests añadidos en los grupos 2 y 3.
