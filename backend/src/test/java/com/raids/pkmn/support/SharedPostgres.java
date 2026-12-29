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
 *
 * <p>Cada contexto Spring cacheado mantiene su propio pool Hikari (default
 * maximumPoolSize=10 conexiones en reposo); con el número de clases de test que
 * hay, el default {@code max_connections=100} de Postgres (97 utilizables tras
 * {@code superuser_reserved_connections}) se agota y aparecen fallos
 * {@code too many clients}. Se eleva el límite con cabezal (change
 * add-backend-observability, task 6.1: la suite completa debe pasar).
 */
public final class SharedPostgres {

    /** Contenedor único de la ejecución de tests; Flyway aplica las migraciones una vez. */
    public static final PostgreSQLContainer INSTANCE =
            new PostgreSQLContainer("postgres:18.0")
                    .withCommand("postgres", "-c", "max_connections=200");

    static {
        INSTANCE.start();
    }

    private SharedPostgres() {
    }
}
