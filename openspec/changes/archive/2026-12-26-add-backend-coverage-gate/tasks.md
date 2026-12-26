# Tasks

## 1. Tests directos de los componentes sin cubrir

- [x] 1.1 Revisar los skills aplicables antes de escribir tests (`java-junit`,
  `java-springboot` en `.agents/skills/` y `~/.agents/skills/`) y verificar
  que sus buenas prácticas se siguen en los tests de este grupo
- [x] 1.2 Crear `RaidCleanupJobTest` (paquete
  `raid/adapter/out/scheduling`) con `RaidWriteService` mockeado: verificar
  la delegación en `cleanupExpiredRaids()` con retorno 0 y positivo, y
  verificar que el test pasa con `mvn -Dtest=RaidCleanupJobTest test`
- [x] 1.3 Crear `RaidRepositoryAdapterTest` (paquete
  `raid/adapter/out/persistence`) con mocks de `RaidJpaRepository` y
  `JdbcTemplate`: verificar la traducción de paginación a
  `shared.pagination.Page`, la delegación de los métodos simples y la
  emisión de la query `pg_advisory_xact_lock` con el `createdBy` como
  parámetro, y verificar que el test pasa con
  `mvn -Dtest=RaidRepositoryAdapterTest test`
- [x] 1.4 Crear `RaidEventListenerTest` (paquete `raid/adapter/out/streaming`)
  con `RaidEventStreamRegistry` mockeado: verificar la difusión del evento y,
  por reflexión, que el método conserva
  `@TransactionalEventListener(phase = AFTER_COMMIT)` con
  `fallbackExecution = false`, y verificar que el test pasa con
  `mvn -Dtest=RaidEventListenerTest test`

## 2. Gate de cobertura JaCoCo

- [x] 2.1 Añadir al plugin `jacoco-maven-plugin` de `backend/pom.xml` la
  ejecución `check` en la fase `test`, declarada después de `report`, con
  regla `BUNDLE` (líneas ≥ 0.90, ramas ≥ 0.75) y regla `PACKAGE` restringida
  a paquetes de dominio (líneas ≥ 0.85), excluyendo `**/*Application.class`;
  verificar que `mvn test` pasa con el gate activo
- [x] 2.2 Medir la cobertura tras los tests nuevos
  (`target/site/jacoco/index.html` o `jacoco.xml`) y confirmar que los
  umbrales se cumplen con la medición nueva; si el `includes` de la regla
  `PACKAGE` no restringe a los paquetes de dominio, enumerarlos
  explícitamente y verificar que `mvn test` sigue en verde

## 3. Verificación integral

- [x] 3.1 Ejecutar la suite completa con `mvn test` y verificar que pasa
  incluyendo el gate de cobertura
- [x] 3.2 Verificar el comportamiento negativo del gate: elevar
  temporalmente un umbral (p. ej. líneas del bundle a 1.0), confirmar que
  `mvn test` falla reportando el umbral incumplido, y revertir el cambio
- [x] 3.3 Confirmar con `git diff --stat` que el cambio solo toca
  `backend/pom.xml` y los tres tests nuevos: sin código de producción ni
  cambios en `.github/workflows/`

## Workflow follow-up

- Sincronizar el delta de `backend-testing` y archivar el change al cerrar
  la implementación (fuera del alcance de las tareas de apply).
