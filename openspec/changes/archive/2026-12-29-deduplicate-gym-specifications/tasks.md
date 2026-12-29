# Tasks

## 1. Deduplicación de Specifications en GymRepositoryAdapter

- [x] 1.1 Extraer los predicados compartidos de `GymRepositoryAdapter`
      (ciudad exacta y búsqueda de texto case-insensitive sobre nombre o
      dirección, reutilizando `likePattern`) como helpers privados y
      reescribir `specification`, `mySpecification` y `adminSpecification`
      como composición de esos helpers más su predicado obligatorio
      (estado `ACTIVO`, `createdBy` o estado opcional). Sin cambios en los
      métodos públicos ni en el resto de la clase.
- [x] 1.2 Verificar que `GymRepositoryAdapterTest` pasa completo y que el
      build de backend queda en verde (`./mvnw test` filtrando por
      `GymRepositoryAdapterTest`, luego `./mvnw verify -DskipTests` o el
      build completo según convenga).
