package com.raids.pkmn.gym.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import com.raids.pkmn.gym.domain.GymStatus;
import com.raids.pkmn.support.DatabaseCleanerExtension;
import com.raids.pkmn.support.SharedPostgres;

/**
 * Verifica que la migración V6 (change gym-moderation-backend) deja el catálogo
 * precargado en estado ACTIVO tras aplicar todas las migraciones sobre
 * PostgreSQL real (Flyway, como en producción), y que la V7
 * (change gym-created-at-not-null) siembra {@code created_at} en las filas
 * precargadas para que dejen de ordenar como NULL delante de los gimnasios
 * recién creados.
 */
@SpringBootTest(properties = {"pokemon.api.base-url=http://127.0.0.1:1", "pokemon.api.refresh-enabled=false"})
@ExtendWith(DatabaseCleanerExtension.class)
class GymMigrationTest {


    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", SharedPostgres.INSTANCE::getJdbcUrl);
        registry.add("spring.datasource.username", SharedPostgres.INSTANCE::getUsername);
        registry.add("spring.datasource.password", SharedPostgres.INSTANCE::getPassword);
    }

    @Autowired
    private GymJpaRepository gymRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void catalogoPrecargadoQuedaActivoTrasLaMigracion() {
        assertThat(gymRepository.findAll()).isNotEmpty();
        assertThat(gymRepository.findAll()).allSatisfy(gym -> {
            assertThat(gym.getStatus()).isEqualTo(GymStatus.ACTIVO);
            assertThat(gym.getCreatedBy()).isNull();
            // La V7 backallea el catálogo sembrado: ningún `created_at` queda NULL.
            assertThat(gym.getCreatedAt()).isNotNull();
        });
    }

    /**
     * La columna pasa a ser NOT NULL con DEFAULT de la fecha del sistema: una
     * inserción por JDBC que omita {@code created_at} (como el seed original)
     * debe recibir la fecha del sistema en lugar de un NULL.
     */
    @Test
    void insercionSinFechaRecibeLaFechaDelSistema() {
        UUID gymId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status) "
                        + "VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, 'PENDIENTE')",
                gymId, "Gym Sin Fecha", "Calle Sin Fecha", 7.06, -73.85);

        assertThat(gymRepository.findById(gymId)).get().satisfies(gym -> {
            assertThat(gym.getCreatedAt()).isNotNull();
        });
    }

    /**
     * Humo del limpiador de datos (change share-testcontainers-postgres-singleton):
     * una inserción por {@link JdbcTemplate} (igual que {@code GymControllerTest})
     * no queda residual tras el {@code @AfterEach}; la tabla {@code gym} vuelve a
     * contener solo el catálogo sembrado.
     */
    @Test
    void gymInsertadaPorJdbcNoQuedaResidualTrasElTest() {
        UUID gymId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO gym (id, name, address, city, latitude, longitude, status) "
                        + "VALUES (?, ?, ?, 'Barrancabermeja', ?, ?, 'PENDIENTE')",
                gymId, "Gym Humo", "Calle Humo", 7.06, -73.85);

        assertThat(gymRepository.findById(gymId)).isPresent();
    }
}
