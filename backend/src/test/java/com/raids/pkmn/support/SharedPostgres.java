package com.raids.pkmn.support;

import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * PostgreSQL efímero compartido por toda la ejecución de los tests de integración
 * (change share-testcontainers-postgres-singleton): un único contenedor arrancado
 * una vez por JVM de tests, en lugar de uno por clase de test.
 *
 * <p>Ryuk (el sidecar de limpieza de Testcontainers) detiene el contenedor al
 * salir la JVM; no se anota con {@code @Container} porque la extensión de JUnit
 * lo detendría tras la primera clase.
 *
 * <p>El aislamiento entre clases lo garantiza {@link DatabaseCleaner}, que
 * elimina los datos creados por las clases que escriben y preserva el catálogo
 * sembrado por las migraciones.
 */
public final class SharedPostgres {

    /** Contenedor único de la ejecución de tests; Flyway aplica las migraciones una vez. */
    public static final PostgreSQLContainer INSTANCE =
            new PostgreSQLContainer("postgres:18.0");

    static {
        INSTANCE.start();
    }

    private SharedPostgres() {
    }
}
