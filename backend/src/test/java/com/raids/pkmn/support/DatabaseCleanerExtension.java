package com.raids.pkmn.support;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Aislamiento entre clases de tests de integración que comparten el contenedor
 * {@link SharedPostgres} (change share-testcontainers-postgres-singleton).
 *
 * <p>Captura una única vez por ejecución de la clase los ids de los gimnasios
 * existentes (el catálogo sembrado por Flyway) y, después de cada test, elimina
 * las filas creadas por ese test (confirmaciones, raids y gimnasios), preservando
 * el catálogo sembrado. La limpieza se ejecuta aunque el test falle, de modo que
 * un aserto roto no deja filas residuales que contaminen a las clases o tests
 * siguientes.
 *
 * <p>El snapshot es estático porque las escrituras {@code NOT_SUPPORTED} (fuera
 * de rollback) de un test no se ven reflejadas en el snapshot del test siguiente:
 * al capturarse una sola vez por clase, {@code beforeEach} no "contamina" el
 * snapshot con la fuga del test anterior.
 *
 * <p>Solo debe registrarse en las clases que escriben en la base:
 * {@code GymControllerTest} y {@code RaidControllerTest}. Las clases de solo
 * lectura observan el catálogo sembrado sin modificarlo.
 */
public final class DatabaseCleanerExtension implements BeforeEachCallback, AfterEachCallback {

    private final JdbcTemplate jdbcTemplate;

    /** Snapshot por test: los ids de gimnasios capturados en {@code beforeEach}. */
    private Set<UUID> seededGymIds;

    /**
     * Constructor público sin argumentos: JUnit lo usa al registrar la extensión
     * con {@code @ExtendWith}. Se construye sobre un datasource del mismo
     * contenedor que resuelve {@link SharedPostgres}.
     */
    public DatabaseCleanerExtension() {
        this.jdbcTemplate = new JdbcTemplate(
                new org.springframework.jdbc.datasource.DriverManagerDataSource(
                        SharedPostgres.INSTANCE.getJdbcUrl(),
                        SharedPostgres.INSTANCE.getUsername(),
                        SharedPostgres.INSTANCE.getPassword()));
    }

    /**
     * Captura el catálogo sembrado una sola vez por ejecución de la clase, en el
     * primer test que corre (la base está limpia al inicio). Capturarlo una vez
     * evita que la fuga de un test {@code NOT_SUPPORTED} anterior se consolide en
     * el snapshot y ya no se pueda borrar.
     */
    @Override
    public void beforeEach(ExtensionContext context) {
        if (seededGymIds == null) {
            seededGymIds = jdbcTemplate.query("SELECT id FROM gym",
                    (rs, rowNum) -> rs.getObject("id", UUID.class)).stream()
                    .collect(Collectors.toSet());
        }
    }

    /**
     * Borra los datos creados por el test, incluso si el test falló: primero las
     * confirmaciones (raids fuera del snapshot), después las raids fuera del
     * snapshot y por último los gimnasios fuera del snapshot. Se ejecuta contra
     * el snapshot de la clase, así que la fuga de un test anterior se limpia en el
     * {@code afterEach} del siguiente.
     */
    @Override
    public void afterEach(ExtensionContext context) {
        String seedIds = seededGymIds == null ? "''" : seededGymIds.stream()
                .map(id -> "'" + id + "'")
                .collect(Collectors.joining(", "));
        jdbcTemplate.update("""
                DELETE FROM raid_confirmation
                WHERE raid_id IN (SELECT id FROM raid WHERE id NOT IN (%s))
                """.formatted(seedIds));
        jdbcTemplate.update(
                "DELETE FROM raid WHERE id NOT IN (%s)".formatted(seedIds));
        jdbcTemplate.update(
                "DELETE FROM gym WHERE id NOT IN (%s)".formatted(seedIds));
    }
}
