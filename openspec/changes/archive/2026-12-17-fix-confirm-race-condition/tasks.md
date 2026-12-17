# Tasks

## 1. Capa de repositorio

- [x] 1.1 Añadir `insertIfAbsent(UUID raidId, String username, OffsetDateTime confirmedAt)` a `RaidConfirmationJpaRepository`: `@Modifying` + `@Query` nativo `INSERT INTO raid_confirmation (raid_id, username, confirmed_at) VALUES (...) ON CONFLICT (raid_id, username) DO NOTHING`, devolviendo `int` (filas insertadas), con javadoc que deje constar que es específico de PostgreSQL y la premisa del catch FK→404 del servicio. Verificación: `mvn -q test-compile` compila sin errores.
- [x] 1.2 Test de repositorio sobre PostgreSQL efímero (Testcontainers, patrón `@SpringBootTest` + `@ServiceConnection` de `RaidControllerTest`; el slice H2 no soporta `ON CONFLICT`): `insertIfAbsent` devuelve 1 en la primera llamada y 0 en la segunda para el mismo `(raidId, username)`, y la fila queda única. Verificación: el test nuevo pasa en verde.

## 2. Servicio

- [x] 2.1 Sustituir el check-then-act de `RaidService.confirm` por `insertIfAbsent` (`newlyConfirmed = inserted == 1`), manteniendo la publicación del evento `raid_attendance_changed` solo cuando se insertó la fila; adaptar `confirmActiveRaidSavesConfirmationAndBroadcastsAttendance` (stub → 1, evento publicado) y `confirmWhenAlreadyConfirmedDoesNotDuplicateNorBroadcast` (stub → 0, sin evento) en `RaidServiceTest`. Verificación: ambos tests adaptados pasan.
- [x] 2.2 Envolver la llamada a `insertIfAbsent` en `confirm` con un catch de `DataIntegrityViolationException` que relance `RaidNotFoundException` (raid borrada entre la validación y el insert → 404); test nuevo de servicio que stubbee la excepción y verifica el `RaidNotFoundException`. Verificación: el test nuevo pasa y el resto de la suite de `RaidServiceTest` sigue verde.

## 3. Verificación de integración

- [x] 3.1 Ejecutar la suite completa del backend (`mvn verify`, tests contra PostgreSQL efímero): `RaidControllerTest.confirmTwiceDoesNotDoubleCount` debe seguir en verde ejercitando de punta a punta la ruta de 0 filas insertadas, sin regresiones en el resto de endpoints de raids. Verificación: suite completa en verde.
- [x] 3.2 Añadir el test de concurrencia real (dos hilos con barrera sobre PostgreSQL, transacciones independientes y limpieza de las filas commiteadas por los hilos): ambas confirmaciones 200, conteo incrementado una sola vez y única fila de confirmación. Si resultara frágil en CI, excluirlo y documentar el motivo en la PR (la garantía la da la sentencia `ON CONFLICT`, no el test). Verificación: el test pasa en verde, o la exclusión queda documentada.

## Workflow follow-up

- Sincronizar el delta de `raid-service` con el spec principal (`openspec sync` o el flujo habitual del proyecto).
- Archivar el change cuando la revisión del proyecto lo dé por satisfecho.
- Verificar el resultado archivado (spec principal actualizado, change en `archive/`).
