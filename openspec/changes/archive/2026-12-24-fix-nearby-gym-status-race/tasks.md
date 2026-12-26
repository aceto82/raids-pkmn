# Tasks

## 1. Filtrado y ordenamiento por cercanía

- [x] 1.1 En `RaidReadService.listActiveNearby`, descartar tras `findAllByIds`
  las raids cuyo gimnasio no se resolvió, antes de calcular distancias y
  ordenar, y verificar que el resto del método trabaja solo sobre el
  subconjunto filtrado
- [x] 1.2 Ordenar reutilizando el mapa de distancias precalculado (sin
  recalcular Haversine en el comparador), conservando los desempates por hora
  establecida y luego id, y verificar que los tests existentes de ordenación
  por distancia siguen verdes
- [x] 1.3 Añadir un test en `RaidReadServiceTest` que stubbee `findAllByIds`
  con un mapa parcial (un gimnasio ausente) y verifique que la respuesta es
  HTTP-equivalente a éxito (sin excepción), excluye la raid del gimnasio
  ausente y que `totalElements` refleja solo el subconjunto restante

## 2. Verificación

- [x] 2.1 Ejecutar `backend` con `./mvnw test -Dtest=RaidReadServiceTest` y
  verificar que todos los tests de la clase pasan
- [x] 2.2 Ejecutar `./mvnw test` completo en `backend/` y verificar BUILD
  SUCCESS sin fallos ni errores

## Workflow follow-up

- Archivar el change tras verificar que la implementación cumple el delta de
  spec de `raid-service` y que la suite completa pasa.
