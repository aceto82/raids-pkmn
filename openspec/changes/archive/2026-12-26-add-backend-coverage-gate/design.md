# Design

## Context

Ver `proposal.md` para la motivación. Estado actual verificado en el repo:

- `backend/pom.xml` configura `jacoco-maven-plugin` 0.8.12 con solo dos
  ejecuciones: `prepare-agent` (fase `initialize`) y `report` (fase `test`).
  No hay ejecución `check`, ni ArchUnit, ni checkstyle/spotbugs.
- Cobertura medida en el último `target/site/jacoco/jacoco.xml`: bundle de
  líneas 93.1% y ramas 78.3%; paquetes de dominio entre 88.7% y 100% de
  líneas; `raid/adapter/out/scheduling` al 50% de líneas; `gym/adapter/in/web`
  al 73.7% (motivo por el que el piso por paquete no se aplica a todos los
  paquetes). El paquete raíz `com.raids.pkmn` (clase de arranque) está al
  33.3% de líneas.
- El workflow `backend-ci.yml` ejecuta `mvn -B -ntp test`: cualquier gate
  ligado a una fase posterior a `test` no se haría cumplir sin cambiar CI.
- Patrones de test ya establecidos: `PokemonCatalogRefreshJobTest` (job que
  delega) y `GymRepositoryAdapterTest` (adapter con mocks de repositorio JPA
  y `JdbcTemplate`). `RaidRepositoryTest` prueba el repositorio JPA crudo con
  H2, donde `pg_advisory_xact_lock` no existe.

## Goals / Non-Goals

**Goals:**

- Hacer que `mvn test` falle cuando la cobertura global o la de los paquetes
  de dominio caiga por debajo de los umbrales decididos.
- Cubrir directamente los tres componentes sin test: `RaidCleanupJob`,
  `RaidRepositoryAdapter` y `RaidEventListener`, con tests unitarios que
  sigan los patrones existentes y sin levantar contexto de Spring ni base de
  datos.
- Dejar la calibración documentada y medible: los umbrales se fijan sobre la
  cobertura medida tras añadir los tests, no sobre la del informe.

**Non-Goals:**

- ArchUnit, checkstyle y SpotBugs (fuera de alcance por decisión de la
  propuesta).
- Tests de integración transaccional real para `RaidEventListener` (la
  semántica `AFTER_COMMIT` se protege con aserción de anotación; un test de
  commit/rollback real queda fuera).
- Subir la cobertura de `gym/adapter/in/web` o de otros paquetes no dominio:
  el gate no los pisos por paquete, solo el bundle y el dominio.

## Decisions

### 1. Ejecución `check` en la fase `test`, después de `report`

Se añade una tercera ejecución al plugin JaCoCo ya declarado:

```xml
<execution>
    <id>check</id>
    <phase>test</phase>
    <goals><goal>check</goal></goals>
</execution>
```

Declarada después de `report`, corre tras la generación del reporte en la
misma fase (las ejecuciones de un plugin en la misma fase se ejecutan en
orden de declaración), leyendo el `jacoco.exec` producido por los tests.
Alternativa descartada: ligar `check` a `verify` (convención habitual) y
cambiar el workflow a `mvn verify` — añadiría un punto de cambio en CI sin
beneficio hoy, porque no hay tests Failsafe ni fases posteriores que proteger.

### 2. Reglas: un `BUNDLE` global y un `PACKAGE` solo para dominio

```xml
<rules>
    <rule>
        <element>BUNDLE</element>
        <limits>
            <limit><counter>LINE</counter><value>COVEREDRATIO</value><minimum>0.90</minimum></limit>
            <limit><counter>BRANCH</counter><value>COVEREDRATIO</value><minimum>0.75</minimum></limit>
        </limits>
    </rule>
    <rule>
        <element>PACKAGE</element>
        <includes> <!-- restringido a paquetes de dominio -->
        </includes>
        <limits>
            <limit><counter>LINE</counter><value>COVEREDRATIO</value><minimum>0.85</minimum></limit>
        </limits>
    </rule>
</rules>
```

La regla `PACKAGE` usa `includes` para restringir el piso del 85% a los
paquetes de dominio (`..domain..`, incluidos `..domain.exception`). Si durante
la implementación el filtrado por `includes` no restringe como se espera,
enumerar explícitamente los paquetes de dominio actuales en lugar de un
patrón genérico — el umbral y el alcance no cambian. La clase de arranque
(`**/*Application.class`) se excluye de la medición del gate mediante
`excludes` de la ejecución `check`.

Alternativas descartadas: un único umbral global (un paquete débil puede
regresionar compensado por otros) y un piso `PACKAGE` para todos los paquetes
(fallaría hoy en `gym/adapter/in/web`, 73.7%, y expandiría el cambio a tests
de controladores fuera de alcance).

### 3. `RaidCleanupJobTest`: delegación con mock del servicio

Se instancia el job con un `RaidWriteService` mockeado y se invoca
`cleanupExpiredRaids()` con retornos 0 y positivo, verificando la delegación
en ambos casos. El log condicional no es observable desde fuera; el test
cubre ambas ramas del `if` sin afirmar sobre el log. Sigue el patrón de
`PokemonCatalogRefreshJobTest`.

### 4. `RaidRepositoryAdapterTest`: mocks de JPA y `JdbcTemplate`

Se mockean `RaidJpaRepository` y `JdbcTemplate` (patrón de
`GymRepositoryAdapterTest`):

- Para cada método paginado, el mock devuelve un `PageImpl` y se afirma la
  traducción a `com.raids.pkmn.shared.pagination.Page` (contenido, número,
  tamaño, total de elementos y páginas).
- Para `lockCreationLimitForUser`, se verifica que se llama a
  `jdbcTemplate.query` con la query `pg_advisory_xact_lock` y el `createdBy`
  como parámetro. No se levanta H2: la función es exclusiva de PostgreSQL y
  ya está cubierta en integración por los tests de `RaidWriteService` sobre
  el contenedor compartido.
- El resto de métodos delegan directamente; se verifica la delegación con
  `verify` sin aserciones de traducción.

### 5. `RaidEventListenerTest`: delegación + aserción de anotación

Con `RaidEventStreamRegistry` mockeado se verifica que `onRaidEvent` difunde
el evento recibido. Además, una aserción por reflexión sobre el método
confirma `@TransactionalEventListener(phase = AFTER_COMMIT)` y
`fallbackExecution = false` (el default), de modo que una relajación de la
anotación rompa el test aunque la delegación siga intacta. No se levanta
contexto de Spring ni transacción real.

## Risks / Trade-offs

- [Los umbrales se calibraron sobre un reporte que puede estar desactualizado
  respecto a la rama de trabajo] → La primera tarea de implementación mide la
  cobertura tras añadir los tests y confirma que el gate pasa; si algún
  umbral no se cumple, se ajusta el diseño con la medición nueva antes de
  cerrar, no se fuerza el cambio.
- [La regla `PACKAGE` con `includes` puede no restringir como se espera] →
  Ver Decisión 2: fallback a enumeración explícita de paquetes de dominio.
- [Un gate en la fase `test` falla builds locales más de lo habitual] →
  Es el comportamiento deseado (feedback temprano); el reporte JaCoCo sigue
  generándose antes del `check`, así que el diagnóstico está disponible en la
  misma ejecución.
- [El test del listener no prueba el comportamiento transaccional real] →
  Aceptado deliberadamente: la garantía de fondo ya se probó en el cambio
  `fix-sse-events-after-commit`; este cambio solo blinda la anotación y la
  delegación.

## Migration Plan

Sin migración: el cambio es solo configuración de build y tests nuevos. No
hay código de producción, migraciones ni cambios de CI que desplegar. Si el
gate resulta demasiado estricto en la práctica, el rollback es revertir la
ejecución `check` del `pom` (los tests nuevos se mantienen).
